package app.tinks.tink.speaking

sealed interface LoopPhase {
    data object Idle : LoopPhase
    data class PlayingTarget(val sentenceIndex: Int, val attempt: Int) : LoopPhase
    data class Listening(val sentenceIndex: Int, val attempt: Int) : LoopPhase
    data class Evaluating(val sentenceIndex: Int, val attempt: Int) : LoopPhase
    data class Feedback(val sentenceIndex: Int, val attempt: Int) : LoopPhase
    data class Paused(val sentenceIndex: Int, val attempt: Int) : LoopPhase
    data object Completed : LoopPhase
}

sealed interface LoopTransitionEffect {
    data object None : LoopTransitionEffect
    data class PlayTargetSentence(val sentenceIndex: Int, val attempt: Int) : LoopTransitionEffect
    data class PlayReadyEarconAndStartListening(val sentenceIndex: Int, val attempt: Int) : LoopTransitionEffect
    data class PlayPassFeedbackAndAdvance(val result: ProsodyEvaluationResult, val nextSentenceIndex: Int) : LoopTransitionEffect
    data class PlayPassFeedbackAndFinishSession(val result: ProsodyEvaluationResult) : LoopTransitionEffect
    data class PlayRetryFeedbackAndReplay(val result: ProsodyEvaluationResult, val sentenceIndex: Int, val nextAttempt: Int) : LoopTransitionEffect
    data class PlayAutoSkipToNextAfterMaxRetries(val result: ProsodyEvaluationResult, val nextSentenceIndex: Int) : LoopTransitionEffect
    data class PlayAutoSkipAndFinishSession(val result: ProsodyEvaluationResult) : LoopTransitionEffect
    data class ReplayAfterSilence(val sentenceIndex: Int, val attempt: Int) : LoopTransitionEffect
    data class AutoPauseAfterSilence(val sentenceIndex: Int, val attempt: Int) : LoopTransitionEffect
}

class ShadowingLoopMachine(
    var sentences: List<SpeakingSentenceItem>,
    var passThreshold: Int = 80,
    val maxAttemptsPerSentence: Int = 3,
    val maxConsecutiveSilenceTimeouts: Int = 2,
) {
    var phase: LoopPhase = LoopPhase.Idle
        private set
    var currentIndex: Int = 0
        private set
    var currentAttempt: Int = 1
        private set
    var consecutiveSilences: Int = 0
        private set

    private val _bestScoreBySentenceId = mutableMapOf<String, Int>()
    val bestScoreBySentenceId: Map<String, Int> get() = _bestScoreBySentenceId

    private val _passedSentenceIds = mutableSetOf<String>()
    val passedSentenceIds: Set<String> get() = _passedSentenceIds

    private val _reviewQueue = mutableListOf<ReviewBookmarkedItem>()
    val reviewQueue: List<ReviewBookmarkedItem> get() = _reviewQueue

    val currentSentence: SpeakingSentenceItem?
        get() = sentences.getOrNull(currentIndex)

    val isRunningHandsFree: Boolean
        get() = when (phase) {
            is LoopPhase.PlayingTarget,
            is LoopPhase.Listening,
            is LoopPhase.Evaluating,
            is LoopPhase.Feedback -> true
            LoopPhase.Idle, is LoopPhase.Paused, LoopPhase.Completed -> false
        }

    fun setCurrentIndexIdle(index: Int) {
        if (sentences.isEmpty()) return
        currentIndex = index.coerceIn(0, sentences.lastIndex)
        currentAttempt = 1
        consecutiveSilences = 0
        phase = LoopPhase.Idle
    }

    fun start(atIndex: Int = 0): LoopTransitionEffect {
        if (sentences.isEmpty()) {
            phase = LoopPhase.Completed
            return LoopTransitionEffect.None
        }
        currentIndex = atIndex.coerceIn(0, sentences.lastIndex)
        currentAttempt = 1
        consecutiveSilences = 0
        phase = LoopPhase.PlayingTarget(currentIndex, 1)
        return LoopTransitionEffect.PlayTargetSentence(currentIndex, 1)
    }

    fun stop() {
        phase = LoopPhase.Idle
        consecutiveSilences = 0
    }

    fun togglePause(): LoopTransitionEffect = when (val p = phase) {
        is LoopPhase.Paused -> {
            currentIndex = p.sentenceIndex
            currentAttempt = p.attempt
            consecutiveSilences = 0
            phase = LoopPhase.PlayingTarget(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.PlayTargetSentence(p.sentenceIndex, p.attempt)
        }
        is LoopPhase.PlayingTarget -> {
            phase = LoopPhase.Paused(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.None
        }
        is LoopPhase.Listening -> {
            phase = LoopPhase.Paused(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.None
        }
        is LoopPhase.Evaluating -> {
            phase = LoopPhase.Paused(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.None
        }
        is LoopPhase.Feedback -> {
            phase = LoopPhase.Paused(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.None
        }
        LoopPhase.Idle, LoopPhase.Completed -> start(currentIndex)
    }

    fun onTargetPlaybackFinished(): LoopTransitionEffect {
        val p = phase as? LoopPhase.PlayingTarget ?: return LoopTransitionEffect.None
        phase = LoopPhase.Listening(p.sentenceIndex, p.attempt)
        return LoopTransitionEffect.PlayReadyEarconAndStartListening(p.sentenceIndex, p.attempt)
    }

    fun onSpeechCapturedBeginEvaluating() {
        val p = phase as? LoopPhase.Listening ?: return
        consecutiveSilences = 0
        phase = LoopPhase.Evaluating(p.sentenceIndex, p.attempt)
    }

    fun onSilenceTimeout(): LoopTransitionEffect {
        val p = phase as? LoopPhase.Listening ?: return LoopTransitionEffect.None
        consecutiveSilences += 1
        return if (consecutiveSilences >= maxConsecutiveSilenceTimeouts) {
            phase = LoopPhase.Paused(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.AutoPauseAfterSilence(p.sentenceIndex, p.attempt)
        } else {
            phase = LoopPhase.PlayingTarget(p.sentenceIndex, p.attempt)
            LoopTransitionEffect.ReplayAfterSilence(p.sentenceIndex, p.attempt)
        }
    }

    fun onEvaluationCompleted(result: ProsodyEvaluationResult): LoopTransitionEffect {
        val sentence = currentSentence ?: return LoopTransitionEffect.None
        consecutiveSilences = 0

        val prevBest = _bestScoreBySentenceId[sentence.id] ?: 0
        val newBest = maxOf(prevBest, result.overallScore)
        _bestScoreBySentenceId[sentence.id] = newBest

        val isPass = result.overallScore >= passThreshold && result.completenessRatio >= 0.70
        return if (isPass) {
            _passedSentenceIds.add(sentence.id)
            _reviewQueue.removeAll { it.sentence.id == sentence.id }
            if (currentIndex + 1 < sentences.size) {
                val nextIdx = currentIndex + 1
                phase = LoopPhase.Feedback(currentIndex, currentAttempt)
                currentIndex = nextIdx
                currentAttempt = 1
                LoopTransitionEffect.PlayPassFeedbackAndAdvance(result, nextIdx)
            } else {
                phase = LoopPhase.Completed
                LoopTransitionEffect.PlayPassFeedbackAndFinishSession(result)
            }
        } else {
            if (currentAttempt < maxAttemptsPerSentence) {
                val nextAtt = currentAttempt + 1
                phase = LoopPhase.Feedback(currentIndex, currentAttempt)
                currentAttempt = nextAtt
                LoopTransitionEffect.PlayRetryFeedbackAndReplay(result, currentIndex, nextAtt)
            } else {
                upsertReviewItem(sentence, newBest, result, currentAttempt)
                if (currentIndex + 1 < sentences.size) {
                    val nextIdx = currentIndex + 1
                    phase = LoopPhase.Feedback(currentIndex, currentAttempt)
                    currentIndex = nextIdx
                    currentAttempt = 1
                    LoopTransitionEffect.PlayAutoSkipToNextAfterMaxRetries(result, nextIdx)
                } else {
                    phase = LoopPhase.Completed
                    LoopTransitionEffect.PlayAutoSkipAndFinishSession(result)
                }
            }
        }
    }

    fun advanceAfterFeedbackTransition(): LoopTransitionEffect {
        if (phase !is LoopPhase.Feedback) return LoopTransitionEffect.None
        phase = LoopPhase.PlayingTarget(currentIndex, currentAttempt)
        return LoopTransitionEffect.PlayTargetSentence(currentIndex, currentAttempt)
    }

    fun skipToNextSentence(): LoopTransitionEffect {
        if (sentences.isEmpty()) return LoopTransitionEffect.None
        val nextIdx = (currentIndex + 1) % sentences.size
        currentIndex = nextIdx
        currentAttempt = 1
        consecutiveSilences = 0
        phase = LoopPhase.PlayingTarget(nextIdx, 1)
        return LoopTransitionEffect.PlayTargetSentence(nextIdx, 1)
    }

    fun replayCurrentSentence(): LoopTransitionEffect {
        if (sentences.isEmpty()) return LoopTransitionEffect.None
        consecutiveSilences = 0
        phase = LoopPhase.PlayingTarget(currentIndex, currentAttempt)
        return LoopTransitionEffect.PlayTargetSentence(currentIndex, currentAttempt)
    }

    private fun upsertReviewItem(
        sentence: SpeakingSentenceItem,
        bestScore: Int,
        latest: ProsodyEvaluationResult,
        attempts: Int,
    ) {
        val item = ReviewBookmarkedItem(sentence, bestScore, latest, attempts)
        val idx = _reviewQueue.indexOfFirst { it.sentence.id == sentence.id }
        if (idx >= 0) _reviewQueue[idx] = item else _reviewQueue.add(item)
    }
}
