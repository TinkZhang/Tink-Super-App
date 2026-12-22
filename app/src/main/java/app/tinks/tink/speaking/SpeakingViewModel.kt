package app.tinks.tink.speaking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

data class SpeakingUiState(
    val isLoading: Boolean = true,
    val selectedTab: SpeakingTab = SpeakingTab.Practice,
    val packs: List<SpeakingPack> = emptyList(),
    val selectedPackId: String = "",
    val activeSentences: List<SpeakingSentenceItem> = emptyList(),
    val currentIndex: Int = 0,
    val currentAttempt: Int = 1,
    val phase: LoopPhase = LoopPhase.Idle,
    val passThreshold: Int = 80,
    val voiceHintsEnabled: Boolean = true,
    val latestResult: ProsodyEvaluationResult? = null,
    val statusBanner: String = "点击下方主按钮开启自动跟读循环，可直接按电源键熄屏练习",
    val liveMicLevel: Float = 0f,
    val isDetectingVoice: Boolean = false,
    val searchQuery: String = "",
    val isSettingsSheetOpen: Boolean = false,
    val isReviewPracticeMode: Boolean = false,
    val bestScores: Map<String, Int> = emptyMap(),
    val completedSentenceIds: Set<String> = emptySet(),
    val lastIndexByPackId: Map<String, Int> = emptyMap(),
    val reviewItems: List<ReviewBookmarkedItem> = emptyList(),
    val needsMicPermissionPrompt: Boolean = false,
) {
    val selectedPack: SpeakingPack?
        get() = packs.firstOrNull { it.id == selectedPackId } ?: packs.firstOrNull()

    val currentSentence: SpeakingSentenceItem?
        get() = activeSentences.getOrNull(currentIndex)

    val isRunningHandsFree: Boolean
        get() = when (phase) {
            is LoopPhase.PlayingTarget,
            is LoopPhase.Listening,
            is LoopPhase.Evaluating,
            is LoopPhase.Feedback -> true
            LoopPhase.Idle, is LoopPhase.Paused, LoopPhase.Completed -> false
        }

    val isPaused: Boolean
        get() = phase is LoopPhase.Paused

    val totalSentenceCount: Int
        get() = packs.sumOf { it.sentences.size }

    fun completedCountInPack(pack: SpeakingPack): Int =
        pack.sentences.count { it.id in completedSentenceIds }

    fun savedSentenceIndexForPack(packId: String): Int =
        lastIndexByPackId[packId] ?: 0
}

@HiltViewModel
class SpeakingViewModel @Inject constructor(
    private val repository: SpeakingDataSource,
    private val audioEngine: SpeakingAudioEngine,
) : ViewModel() {

    internal var computeDispatcher: CoroutineDispatcher = Dispatchers.Default

    private val _uiState = MutableStateFlow(SpeakingUiState())
    val uiState: StateFlow<SpeakingUiState> = _uiState.asStateFlow()

    private var machine = ShadowingLoopMachine(emptyList(), passThreshold = 80)
    private var loopJob: Job? = null

    init {
        loadInitialData()
        observeServiceCommands()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val manifest = repository.loadCorpus()
            val saved = repository.loadProgress()
            val initialPack = manifest.packs.firstOrNull { it.id == saved.selectedPackId }
                ?: manifest.packs.firstOrNull()
            val packId = initialPack?.id.orEmpty()
            val resumeIdx = saved.lastIndexByPackId[packId] ?: 0

            machine = ShadowingLoopMachine(
                sentences = initialPack?.sentences.orEmpty(),
                passThreshold = saved.passThreshold,
                maxAttemptsPerSentence = 3,
            )
            machine.setCurrentIndexIdle(resumeIdx)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    packs = manifest.packs,
                    selectedPackId = packId,
                    activeSentences = machine.sentences,
                    currentIndex = machine.currentIndex,
                    currentAttempt = 1,
                    phase = machine.phase,
                    passThreshold = saved.passThreshold,
                    voiceHintsEnabled = saved.voiceHintsEnabled,
                    bestScores = saved.bestScores,
                    completedSentenceIds = saved.completedSentenceIds,
                    lastIndexByPackId = saved.lastIndexByPackId,
                    reviewItems = saved.reviewItems,
                )
            }
        }
    }

    private fun observeServiceCommands() {
        viewModelScope.launch {
            SpeakingServiceBridge.commands.collect { cmd ->
                when (cmd) {
                    RemoteMediaCommand.TOGGLE_PAUSE -> toggleHandsFreeSession()
                    RemoteMediaCommand.SKIP_NEXT -> skipNext()
                    RemoteMediaCommand.REPLAY_CURRENT -> replayCurrentTargetOnly()
                    RemoteMediaCommand.STOP -> stopSession()
                }
            }
        }
    }

    fun selectTab(tab: SpeakingTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSettingsSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsSheetOpen = open) }
    }

    fun updatePassThreshold(threshold: Int) {
        machine.passThreshold = threshold
        _uiState.update { it.copy(passThreshold = threshold) }
        persistCurrentProgress()
    }

    fun updateVoiceHintsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceHintsEnabled = enabled) }
        persistCurrentProgress()
    }

    fun dismissPermissionPrompt() {
        _uiState.update { it.copy(needsMicPermissionPrompt = false) }
    }

    fun selectPack(packId: String, startAtIndex: Int? = null, autoStart: Boolean = false) {
        val pack = _uiState.value.packs.firstOrNull { it.id == packId } ?: return
        stopSessionInternal(keepTab = true)

        val resumeIdx = startAtIndex ?: (_uiState.value.lastIndexByPackId[pack.id] ?: 0)
        machine = ShadowingLoopMachine(
            sentences = pack.sentences,
            passThreshold = _uiState.value.passThreshold,
            maxAttemptsPerSentence = 3,
        )
        machine.setCurrentIndexIdle(resumeIdx)

        val updatedMap = _uiState.value.lastIndexByPackId + (pack.id to machine.currentIndex)
        _uiState.update {
            it.copy(
                selectedTab = SpeakingTab.Practice,
                selectedPackId = pack.id,
                isReviewPracticeMode = false,
                activeSentences = pack.sentences,
                currentIndex = machine.currentIndex,
                currentAttempt = 1,
                phase = LoopPhase.Idle,
                latestResult = null,
                lastIndexByPackId = updatedMap,
                statusBanner = "已切换至 ${pack.title}（第 ${machine.currentIndex + 1}/${pack.sentences.size} 句）",
            )
        }
        persistCurrentProgress()
        if (autoStart) {
            startHandsFreeSession(machine.currentIndex)
        }
    }

    fun jumpToSentence(sentence: SpeakingSentenceItem, autoStart: Boolean = false) {
        val pack = _uiState.value.packs.firstOrNull { it.id == sentence.packId } ?: return
        val idx = pack.sentences.indexOfFirst { it.id == sentence.id }.coerceAtLeast(0)
        selectPack(pack.id, startAtIndex = idx, autoStart = autoStart)
    }

    fun startReviewQueueSession() {
        val items = _uiState.value.reviewItems
        if (items.isEmpty()) return
        stopSessionInternal(keepTab = true)
        val sentences = items.map { it.sentence }
        machine = ShadowingLoopMachine(
            sentences = sentences,
            passThreshold = _uiState.value.passThreshold,
            maxAttemptsPerSentence = 3,
        )
        _uiState.update {
            it.copy(
                selectedTab = SpeakingTab.Practice,
                isReviewPracticeMode = true,
                activeSentences = sentences,
                currentIndex = 0,
                currentAttempt = 1,
                latestResult = null,
            )
        }
        startHandsFreeSession(0)
    }

    fun removeReviewBookmark(sentenceId: String) {
        _uiState.update { state ->
            state.copy(reviewItems = state.reviewItems.filterNot { it.sentence.id == sentenceId })
        }
        persistCurrentProgress()
    }

    fun onMicPermissionResult(granted: Boolean) {
        if (granted) {
            _uiState.update { it.copy(needsMicPermissionPrompt = false) }
            startHandsFreeSession(machine.currentIndex)
        } else {
            _uiState.update {
                it.copy(
                    needsMicPermissionPrompt = false,
                    statusBanner = "需要开启麦克风权限才能进行跟读打分",
                )
            }
        }
    }

    fun requestStartOrToggleHandsFree(hasMicPermission: Boolean) {
        if (!machine.isRunningHandsFree && machine.phase !is LoopPhase.Paused && !hasMicPermission) {
            _uiState.update { it.copy(needsMicPermissionPrompt = true) }
            return
        }
        toggleHandsFreeSession()
    }

    fun toggleHandsFreeSession() {
        when {
            machine.isRunningHandsFree -> pauseSession()
            machine.phase is LoopPhase.Paused -> resumeSession()
            else -> startHandsFreeSession(machine.currentIndex)
        }
    }

    fun startHandsFreeSession(startAt: Int = machine.currentIndex) {
        loopJob?.cancel()
        audioEngine.stopAll()
        val effect = machine.start(startAt)
        syncMachineToUi()
        updateForegroundNotification(isPlaying = true)
        loopJob = viewModelScope.launch {
            executeEffect(effect)
        }
    }

    fun pauseSession() {
        loopJob?.cancel()
        loopJob = null
        audioEngine.stopAll()
        machine.togglePause()
        _uiState.update {
            it.copy(
                phase = machine.phase,
                liveMicLevel = 0f,
                isDetectingVoice = false,
                statusBanner = "已暂停（点击继续或按耳机播放键恢复）",
            )
        }
        updateForegroundNotification(isPlaying = false)
    }

    private fun resumeSession() {
        loopJob?.cancel()
        val effect = machine.togglePause()
        syncMachineToUi()
        updateForegroundNotification(isPlaying = true)
        loopJob = viewModelScope.launch {
            executeEffect(effect)
        }
    }

    fun stopSession() {
        stopSessionInternal(keepTab = true)
        _uiState.update { it.copy(statusBanner = "已停止循环，可随时重新开启熄屏跟读") }
    }

    private fun stopSessionInternal(keepTab: Boolean) {
        loopJob?.cancel()
        loopJob = null
        audioEngine.stopAll()
        machine.stop()
        audioEngine.stopForegroundSession()
        _uiState.update {
            it.copy(
                phase = LoopPhase.Idle,
                liveMicLevel = 0f,
                isDetectingVoice = false,
                selectedTab = if (keepTab) it.selectedTab else SpeakingTab.Practice,
            )
        }
    }

    fun skipNext() {
        if (machine.sentences.isEmpty()) return
        if (machine.isRunningHandsFree) {
            loopJob?.cancel()
            audioEngine.stopAll()
            val effect = machine.skipToNextSentence()
            syncMachineToUi()
            persistCurrentProgress()
            updateForegroundNotification(isPlaying = true)
            loopJob = viewModelScope.launch { executeEffect(effect) }
        } else {
            loopJob?.cancel()
            audioEngine.stopAll()
            val nextIdx = (machine.currentIndex + 1) % machine.sentences.size
            machine.setCurrentIndexIdle(nextIdx)
            val packId = _uiState.value.selectedPackId
            val updatedLast = if (!_uiState.value.isReviewPracticeMode && packId.isNotEmpty()) {
                _uiState.value.lastIndexByPackId + (packId to nextIdx)
            } else {
                _uiState.value.lastIndexByPackId
            }
            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    currentAttempt = 1,
                    latestResult = null,
                    lastIndexByPackId = updatedLast,
                    statusBanner = "已切换至第 ${nextIdx + 1}/${machine.sentences.size} 句",
                )
            }
            persistCurrentProgress()
        }
    }

    fun replayCurrentTargetOnly() {
        val sentence = machine.currentSentence ?: return
        if (machine.isRunningHandsFree) {
            loopJob?.cancel()
            audioEngine.stopAll()
            val effect = machine.replayCurrentSentence()
            syncMachineToUi()
            loopJob = viewModelScope.launch { executeEffect(effect) }
        } else {
            loopJob?.cancel()
            audioEngine.stopAll()
            loopJob = viewModelScope.launch {
                _uiState.update { it.copy(statusBanner = "正在试听示范句…") }
                audioEngine.playSentenceAudio(sentence.audioFilename)
                if (coroutineContext.isActive) {
                    _uiState.update { it.copy(statusBanner = "试听完毕，点击主按钮可开启熄屏自动跟读") }
                }
            }
        }
    }

    private suspend fun executeEffect(effect: LoopTransitionEffect) {
        if (!coroutineContext.isActive) return
        when (effect) {
            LoopTransitionEffect.None -> Unit

            is LoopTransitionEffect.PlayTargetSentence -> {
                val sentence = machine.sentences.getOrNull(effect.sentenceIndex) ?: return
                syncMachineToUi(
                    banner = "正在朗读第 ${effect.sentenceIndex + 1}/${machine.sentences.size} 句（第 ${effect.attempt} 次尝试）…",
                )
                updateForegroundNotification(isPlaying = true)
                audioEngine.playSentenceAudio(sentence.audioFilename)
                if (!coroutineContext.isActive) return
                delay(150L)
                val next = machine.onTargetPlaybackFinished()
                executeEffect(next)
            }

            is LoopTransitionEffect.PlayReadyEarconAndStartListening -> {
                audioEngine.playEarcon(EarconKind.READY_TO_SPEAK)
                if (!coroutineContext.isActive) return
                delay(50L)
                syncMachineToUi(banner = "请开口跟读（说完停顿自动打分 · 第 ${effect.attempt}/3 次）")

                val outcome = audioEngine.recordUtterance { level, spoken ->
                    _uiState.update { it.copy(liveMicLevel = level, isDetectingVoice = spoken) }
                }
                _uiState.update { it.copy(liveMicLevel = 0f, isDetectingVoice = false) }
                if (!coroutineContext.isActive) return

                when (outcome) {
                    is MicCaptureOutcome.Captured -> {
                        val sentence = machine.currentSentence ?: return
                        machine.onSpeechCapturedBeginEvaluating()
                        syncMachineToUi(banner = "正在端侧计算语调、重音与节奏相似度…")
                        val threshold = _uiState.value.passThreshold
                        val result = withContext(computeDispatcher) {
                            ProsodyScorer.evaluate(
                                sentenceId = sentence.id,
                                expectedScript = sentence.text,
                                target = sentence.fingerprint,
                                userSamples16k = outcome.samples16k,
                                passThreshold = threshold,
                            )
                        }
                        val postEvalEffect = machine.onEvaluationCompleted(result)
                        recordScoreAndBookmarks(sentence, result)
                        executeEffect(postEvalEffect)
                    }
                    MicCaptureOutcome.SilenceTimeout -> {
                        val next = machine.onSilenceTimeout()
                        executeEffect(next)
                    }
                    MicCaptureOutcome.PermissionDenied -> {
                        stopSessionInternal(keepTab = true)
                        _uiState.update {
                            it.copy(
                                needsMicPermissionPrompt = true,
                                statusBanner = "请授予麦克风权限后再开始跟读",
                            )
                        }
                    }
                    is MicCaptureOutcome.Error -> {
                        stopSessionInternal(keepTab = true)
                        _uiState.update { it.copy(statusBanner = outcome.message) }
                    }
                }
            }

            is LoopTransitionEffect.PlayPassFeedbackAndAdvance -> {
                _uiState.update { it.copy(latestResult = effect.result) }
                syncMachineToUi(banner = "${effect.result.overallScore} 分达标！即将自动朗读第 ${effect.nextSentenceIndex + 1} 句…")
                persistCurrentProgress()
                updateForegroundNotification(isPlaying = true)
                audioEngine.playEarcon(EarconKind.PASSED)
                if (_uiState.value.voiceHintsEnabled) {
                    audioEngine.playVoiceCue(VoiceFeedbackCue.PASS)
                }
                delay(300L)
                executeEffect(machine.advanceAfterFeedbackTransition())
            }

            is LoopTransitionEffect.PlayPassFeedbackAndFinishSession -> {
                _uiState.update { it.copy(latestResult = effect.result) }
                syncMachineToUi(banner = "本场景全部完成！最后一句 ${effect.result.overallScore} 分")
                persistCurrentProgress()
                audioEngine.playEarcon(EarconKind.SESSION_COMPLETE)
                if (_uiState.value.voiceHintsEnabled) {
                    audioEngine.playVoiceCue(VoiceFeedbackCue.COMPLETE)
                }
                audioEngine.stopForegroundSession()
            }

            is LoopTransitionEffect.PlayRetryFeedbackAndReplay -> {
                _uiState.update { it.copy(latestResult = effect.result) }
                syncMachineToUi(banner = "${effect.result.overallScore} 分（目标 ${_uiState.value.passThreshold}）：${effect.result.voiceCoachTip}")
                updateForegroundNotification(isPlaying = true)
                audioEngine.playEarcon(EarconKind.RETRY)
                if (_uiState.value.voiceHintsEnabled) {
                    audioEngine.playVoiceCue(VoiceFeedbackCue.forRetryResult(effect.result))
                }
                delay(280L)
                executeEffect(machine.advanceAfterFeedbackTransition())
            }

            is LoopTransitionEffect.PlayAutoSkipToNextAfterMaxRetries -> {
                _uiState.update { it.copy(latestResult = effect.result) }
                mergeMachineReviewQueue()
                syncMachineToUi(banner = "已连练 3 次（${effect.result.overallScore}分），记入待复习本并进入第 ${effect.nextSentenceIndex + 1} 句")
                persistCurrentProgress()
                updateForegroundNotification(isPlaying = true)
                audioEngine.playEarcon(EarconKind.AUTO_SKIPPED)
                if (_uiState.value.voiceHintsEnabled) {
                    audioEngine.playVoiceCue(VoiceFeedbackCue.SKIP)
                }
                delay(300L)
                executeEffect(machine.advanceAfterFeedbackTransition())
            }

            is LoopTransitionEffect.PlayAutoSkipAndFinishSession -> {
                _uiState.update { it.copy(latestResult = effect.result) }
                mergeMachineReviewQueue()
                syncMachineToUi(banner = "本组练习结束（未过关短句已存入待复习本）")
                persistCurrentProgress()
                audioEngine.playEarcon(EarconKind.SESSION_COMPLETE)
                audioEngine.stopForegroundSession()
            }

            is LoopTransitionEffect.ReplayAfterSilence -> {
                syncMachineToUi(banner = "未检测到跟读人声，正在重播第 ${effect.sentenceIndex + 1} 句…")
                delay(240L)
                executeEffect(LoopTransitionEffect.PlayTargetSentence(effect.sentenceIndex, effect.attempt))
            }

            is LoopTransitionEffect.AutoPauseAfterSilence -> {
                syncMachineToUi(banner = "连续未检测到跟读，已自动省电暂停")
                if (_uiState.value.voiceHintsEnabled) {
                    audioEngine.playVoiceCue(VoiceFeedbackCue.PAUSED)
                }
                updateForegroundNotification(isPlaying = false)
            }
        }
    }

    private fun syncMachineToUi(banner: String? = null) {
        val packId = _uiState.value.selectedPackId
        val updatedLast = if (!_uiState.value.isReviewPracticeMode && packId.isNotEmpty()) {
            _uiState.value.lastIndexByPackId + (packId to machine.currentIndex)
        } else {
            _uiState.value.lastIndexByPackId
        }
        _uiState.update {
            it.copy(
                currentIndex = machine.currentIndex,
                currentAttempt = machine.currentAttempt,
                phase = machine.phase,
                lastIndexByPackId = updatedLast,
                statusBanner = banner ?: it.statusBanner,
            )
        }
    }

    private fun recordScoreAndBookmarks(sentence: SpeakingSentenceItem, result: ProsodyEvaluationResult) {
        _uiState.update { state ->
            val prevBest = state.bestScores[sentence.id] ?: 0
            val nextBest = state.bestScores + (sentence.id to maxOf(prevBest, result.overallScore))
            val nextCompleted = if (result.passed) state.completedSentenceIds + sentence.id else state.completedSentenceIds
            val nextReviews = if (result.passed) {
                state.reviewItems.filterNot { it.sentence.id == sentence.id }
            } else {
                state.reviewItems
            }
            state.copy(
                latestResult = result,
                bestScores = nextBest,
                completedSentenceIds = nextCompleted,
                reviewItems = nextReviews,
            )
        }
        mergeMachineReviewQueue()
        persistCurrentProgress()
    }

    private fun mergeMachineReviewQueue() {
        if (machine.reviewQueue.isEmpty()) return
        _uiState.update { state ->
            val map = state.reviewItems.associateBy { it.sentence.id }.toMutableMap()
            for (item in machine.reviewQueue) {
                map[item.sentence.id] = item
            }
            state.copy(reviewItems = map.values.toList())
        }
    }

    private fun updateForegroundNotification(isPlaying: Boolean) {
        val s = machine.currentSentence ?: return
        val packTitle = if (_uiState.value.isReviewPracticeMode) {
            "错题复习"
        } else {
            _uiState.value.selectedPack?.title ?: "口语跟读"
        }
        val scoreSummary = _uiState.value.latestResult?.let { "上句 ${it.overallScore} 分 · " } ?: ""
        audioEngine.updateForegroundSession(
            title = s.text,
            subtitle = "$scoreSummary$packTitle (${machine.currentIndex + 1}/${machine.sentences.size})",
            isPlaying = isPlaying,
        )
    }

    private fun persistCurrentProgress() {
        val s = _uiState.value
        val persisted = PersistedSpeakingState(
            selectedPackId = s.selectedPackId,
            lastIndexByPackId = s.lastIndexByPackId,
            passThreshold = s.passThreshold,
            voiceHintsEnabled = s.voiceHintsEnabled,
            bestScores = s.bestScores,
            completedSentenceIds = s.completedSentenceIds,
            reviewItems = s.reviewItems,
        )
        viewModelScope.launch {
            repository.saveProgress(persisted)
        }
    }

    override fun onCleared() {
        loopJob?.cancel()
        audioEngine.stopAll()
        audioEngine.stopForegroundSession()
        super.onCleared()
    }
}
