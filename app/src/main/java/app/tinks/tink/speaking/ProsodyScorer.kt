package app.tinks.tink.speaking

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ProsodyScorer {
    fun evaluate(
        sentenceId: String,
        expectedScript: String,
        target: TargetProsodyFingerprint,
        userSamples16k: FloatArray,
        recognizedWords: List<WordTiming> = emptyList(),
        passThreshold: Int = 80,
    ): ProsodyEvaluationResult {
        if (userSamples16k.size < (ProsodyFeatureExtractor.SAMPLE_RATE * 0.22).toInt()) {
            return emptyFailureResult(sentenceId, target, passThreshold)
        }

        val userInitial = ProsodyFeatureExtractor.buildFingerprint(
            rawSamples16k = userSamples16k,
            rawWordTimings = recognizedWords,
            expectedScript = if (recognizedWords.isEmpty()) expectedScript else "",
        )

        val effectiveUser: TargetProsodyFingerprint
        val completeness: Double
        val matchedPairs: List<Pair<Int, Int?>>
        val recognizedText: String

        if (recognizedWords.isNotEmpty()) {
            val alignment = alignTokens(
                targetWords = target.words.map { it.normalizedWord },
                userWords = userInitial.words.map { it.normalizedWord },
            )
            matchedPairs = alignment.first
            completeness = alignment.second
            effectiveUser = userInitial
            recognizedText = recognizedWords.joinToString(" ") { it.word }
        } else {
            val projectedTimings = projectWordsViaBandedDTW(target = target, user = userInitial)
            val trimmed = ProsodyFeatureExtractor.preprocessAndTrim(userSamples16k)
            effectiveUser = ProsodyFeatureExtractor.buildFingerprint(
                rawSamples16k = trimmed.samples,
                rawWordTimings = projectedTimings,
                expectedScript = expectedScript,
            )
            matchedPairs = target.words.indices.map { idx ->
                idx to (if (idx < effectiveUser.words.size) idx else null)
            }
            val voicedCount = effectiveUser.semitoneFrames.count { it != null }
            val activeRatio = voicedCount.toDouble() / max(1, effectiveUser.semitoneFrames.size).toDouble()
            completeness = if (activeRatio > 0.16) 1.0 else 0.35
            recognizedText = expectedScript
        }

        val (alignedTarget64, alignedUser64) = buildPiecewiseAlignedContours64(
            target = target,
            user = effectiveUser,
            pairs = matchedPairs,
        )

        val intonationScore = computeIntonationScore(
            target = target,
            user = effectiveUser,
            target64 = alignedTarget64,
            user64 = alignedUser64,
        )
        val stressScore = computeStressScore(
            targetWords = target.words,
            userWords = effectiveUser.words,
            pairs = matchedPairs,
        )
        val rhythmScore = computeRhythmScore(
            target = target,
            user = effectiveUser,
            pairs = matchedPairs,
        )
        val timingScore = computeTimingScore(
            target = target,
            user = effectiveUser,
            pairs = matchedPairs,
        )

        val dims = ProsodyDimensionScores(
            intonation = intonationScore.coerceIn(0, 100),
            stress = stressScore.coerceIn(0, 100),
            rhythm = rhythmScore.coerceIn(0, 100),
            timing = timingScore.coerceIn(0, 100),
        )

        val rawWeighted = 0.32 * dims.intonation +
            0.28 * dims.stress +
            0.22 * dims.rhythm +
            0.18 * dims.timing

        val completenessMultiplier = when {
            completeness >= 0.85 -> 1.0
            completeness >= 0.50 -> 0.65 + 0.35 * ((completeness - 0.50) / 0.35)
            else -> max(0.25, completeness)
        }

        val overall = (rawWeighted * completenessMultiplier).roundToInt().coerceIn(0, 100)
        val passed = overall >= passThreshold && completeness >= 0.70

        val wordDiagnostics = buildWordDiagnostics(
            targetWords = target.words,
            userWords = effectiveUser.words,
            pairs = matchedPairs,
        )
        val (voiceTip, bullets) = generateCoachingFeedback(
            overall = overall,
            passed = passed,
            dims = dims,
            completeness = completeness,
            target = target,
            user = effectiveUser,
            words = wordDiagnostics,
        )

        return ProsodyEvaluationResult(
            sentenceId = sentenceId,
            overallScore = overall,
            passed = passed,
            passThreshold = passThreshold,
            dimensions = dims,
            completenessRatio = completeness,
            recognizedText = recognizedText,
            words = wordDiagnostics,
            targetContour64 = alignedTarget64,
            userContour64 = alignedUser64,
            voiceCoachTip = voiceTip,
            detailedFeedback = bullets,
        )
    }

    private fun computeIntonationScore(
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
        target64: List<Double>,
        user64: List<Double>,
    ): Int {
        val corr = pearsonCorrelation(target64, user64)
        val rmse = rootMeanSquareError(target64, user64)

        val corrComponent = if (target.pitchStdSemitones < 0.85) {
            max(35.0, 100.0 - rmse * 13.0)
        } else {
            val normCorr = ((corr + 0.15) / 1.02).coerceIn(0.0, 1.0)
            val rmseScore = (105.0 - rmse * 13.5).coerceIn(0.0, 100.0)
            0.58 * (25.0 + 75.0 * normCorr.pow(0.85)) + 0.42 * rmseScore
        }

        val tStd = max(0.7, target.pitchStdSemitones)
        val uStd = max(0.25, user.pitchStdSemitones)
        val rangeRatio = uStd / tStd
        val rangeScore = when {
            rangeRatio in 0.72..1.45 -> 100.0 - abs(1.0 - min(1.25, rangeRatio)) * 22.0
            rangeRatio < 0.72 -> max(20.0, 94.0 * (rangeRatio / 0.72))
            else -> max(45.0, 100.0 - (rangeRatio - 1.45) * 35.0)
        }

        val tSlope = target.terminalSlopeSemitonesPerSec
        val uSlope = user.terminalSlopeSemitonesPerSec
        val boundaryScore = when {
            abs(tSlope) < 3.0 -> max(60.0, 100.0 - max(0.0, abs(uSlope) - 4.0) * 4.0)
            tSlope * uSlope > 0.0 -> {
                val magRatio = min(abs(uSlope), abs(tSlope)) / max(abs(uSlope), abs(tSlope))
                78.0 + 22.0 * magRatio
            }
            else -> {
                val diff = min(20.0, abs(tSlope - uSlope))
                max(30.0, 72.0 - diff * 2.1)
            }
        }

        return (0.60 * corrComponent + 0.22 * rangeScore + 0.18 * boundaryScore).roundToInt()
    }

    private fun computeStressScore(
        targetWords: List<WordProsodyProfile>,
        userWords: List<WordProsodyProfile>,
        pairs: List<Pair<Int, Int?>>,
    ): Int {
        val tVec = mutableListOf<Double>()
        val uVec = mutableListOf<Double>()
        for ((tIdx, uIdx) in pairs) {
            if (uIdx != null && uIdx < userWords.size) {
                tVec += targetWords[tIdx].prominence
                uVec += userWords[uIdx].prominence
            }
        }
        if (tVec.size < 2) return if (tVec.isEmpty()) 45 else 85

        val cosSim = cosineSimilarity(tVec, uVec)
        val rankCorr = pearsonCorrelation(tVec, uVec)
        val maxTargetProm = tVec.maxOrNull() ?: 1.0
        val uMax = max(0.25, uVec.maxOrNull() ?: 0.5)

        var primaryHits = 0.0
        var primaryTotal = 0.0
        for (i in tVec.indices) {
            if (tVec[i] >= maxTargetProm * 0.82) {
                primaryTotal += 1.0
                primaryHits += min(1.0, (uVec[i] / uMax) / 0.78)
            }
        }
        val nuclearHitScore = if (primaryTotal > 0.0) (primaryHits / primaryTotal) * 100.0 else 85.0
        val distScore = 20.0 + 80.0 * (0.55 * cosSim + 0.45 * max(0.0, (rankCorr + 0.2) / 1.1)).coerceIn(0.0, 1.0)
        return (0.58 * distScore + 0.42 * nuclearHitScore).roundToInt()
    }

    private fun computeRhythmScore(
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
        pairs: List<Pair<Int, Int?>>,
    ): Int {
        val envCorr = pearsonCorrelation(target.energyContour64, user.energyContour64)
        val envScore = 35.0 + 65.0 * ((envCorr + 0.15) / 0.95).coerceIn(0.0, 1.0)
        if (pairs.size < 2) return envScore.roundToInt()

        var boundaryPenalties = 0.0
        var boundaryCount = 0.0
        for (idx in 0 until pairs.lastIndex) {
            val (tIdx, uIdx) = pairs[idx]
            if (uIdx == null || uIdx >= user.words.size) continue
            boundaryCount += 1.0
            val tPause = target.words[tIdx].pauseAfterMs
            val uPause = user.words[uIdx].pauseAfterMs

            when {
                tPause < 80.0 && uPause > 165.0 -> boundaryPenalties += min(1.0, (uPause - 140.0) / 260.0)
                tPause >= 180.0 && uPause < 70.0 -> boundaryPenalties += 0.55
                abs(tPause - uPause) > 140.0 -> boundaryPenalties += min(0.6, (abs(tPause - uPause) - 140.0) / 350.0)
            }
        }
        val pauseMatchScore = if (boundaryCount > 0.0) {
            max(25.0, 100.0 - (boundaryPenalties / boundaryCount) * 78.0)
        } else {
            envScore
        }
        return (0.62 * pauseMatchScore + 0.38 * envScore).roundToInt()
    }

    private fun computeTimingScore(
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
        pairs: List<Pair<Int, Int?>>,
    ): Int {
        val tShares = mutableListOf<Double>()
        val uShares = mutableListOf<Double>()
        for ((tIdx, uIdx) in pairs) {
            if (uIdx != null && uIdx < user.words.size) {
                tShares += target.words[tIdx].relativeDuration
                uShares += user.words[uIdx].relativeDuration
            }
        }
        val tSum = max(1e-6, tShares.sum())
        val uSum = max(1e-6, uShares.sum())
        var l1Distance = 0.0
        for (i in tShares.indices) {
            l1Distance += abs((tShares[i] / tSum) - (uShares[i] / uSum))
        }
        val shareScore = (104.0 - l1Distance * 115.0).coerceIn(25.0, 100.0)

        val tempoRatio = user.trimmedDurationMs / max(100.0, target.trimmedDurationMs)
        val tempoScore = when {
            tempoRatio in 0.78..1.25 -> 100.0 - abs(1.0 - tempoRatio) * 20.0
            tempoRatio < 0.78 -> max(30.0, 95.0 - (0.78 - tempoRatio) * 140.0)
            else -> max(35.0, 95.0 - (tempoRatio - 1.25) * 75.0)
        }
        return (0.68 * shareScore + 0.32 * tempoScore).roundToInt()
    }

    private fun alignTokens(
        targetWords: List<String>,
        userWords: List<String>,
    ): Pair<List<Pair<Int, Int?>>, Double> {
        val n = targetWords.size
        val m = userWords.size
        if (n == 0) return emptyList<Pair<Int, Int?>>() to 1.0
        if (m == 0) return targetWords.indices.map { it to null } to 0.0

        val dp = Array(n + 1) { DoubleArray(m + 1) }
        for (i in 0..n) dp[i][0] = i * -1.0
        for (j in 0..m) dp[0][j] = j * -0.8

        for (i in 1..n) {
            for (j in 1..m) {
                val sim = tokenSimilarity(targetWords[i - 1], userWords[j - 1])
                val matchScore = if (sim >= 0.72) 1.5 * sim else -0.7
                dp[i][j] = maxOf(
                    dp[i - 1][j - 1] + matchScore,
                    dp[i - 1][j] - 1.0,
                    dp[i][j - 1] - 0.8,
                )
            }
        }

        var i = n
        var j = m
        val mapping = arrayOfNulls<Int>(n)
        var matchedCount = 0.0
        while (i > 0 && j > 0) {
            val sim = tokenSimilarity(targetWords[i - 1], userWords[j - 1])
            val matchScore = if (sim >= 0.72) 1.5 * sim else -0.7
            when {
                abs(dp[i][j] - (dp[i - 1][j - 1] + matchScore)) < 1e-6 -> {
                    if (sim >= 0.60) {
                        mapping[i - 1] = j - 1
                        matchedCount += sim
                    }
                    i--; j--
                }
                abs(dp[i][j] - (dp[i - 1][j] - 1.0)) < 1e-6 -> i--
                else -> j--
            }
        }
        val pairs = (0 until n).map { it to mapping[it] }
        return pairs to min(1.0, matchedCount / n.toDouble())
    }

    private val contractionGroups = listOf(
        setOf("gonna", "going"),
        setOf("wanna", "want"),
        setOf("kinda", "kind"),
        setOf("gotta", "got"),
        setOf("cause", "because"),
        setOf("cuz", "because"),
    )

    private fun tokenSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (contractionGroups.any { a in it && b in it }) return 0.92
        val dist = levenshtein(a, b)
        return max(0.0, 1.0 - dist.toDouble() / max(a.length, b.length).toDouble())
    }

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val curr = IntArray(b.length + 1)
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            prev = curr
        }
        return prev[b.length]
    }

    private fun projectWordsViaBandedDTW(
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
    ): List<WordTiming> {
        val n = target.energyDbFrames.size
        val m = user.energyDbFrames.size
        if (n <= 2 || m <= 2 || target.words.isEmpty()) return emptyList()

        val band = max(25, (max(n, m) * 0.28).toInt())
        val inf = 1e12
        val dp = Array(n) { DoubleArray(m) { inf } }

        fun frameCost(i: Int, j: Int): Double {
            val eDiff = abs(target.energyDbFrames[i] - user.energyDbFrames[j]) / 12.0
            val tSt = target.semitoneFrames.getOrNull(i)
            val uSt = user.semitoneFrames.getOrNull(j)
            val vPenalty = when {
                tSt != null && uSt != null -> abs(tSt - uSt) / 8.0
                tSt == null && uSt == null -> 0.0
                else -> 0.65
            }
            return 0.65 * eDiff + 0.35 * vPenalty
        }

        dp[0][0] = frameCost(0, 0)
        for (i in 0 until n) {
            val centerJ = ((i.toDouble() / max(1, n - 1).toDouble()) * (m - 1)).toInt()
            val jLo = max(0, centerJ - band)
            val jHi = min(m - 1, centerJ + band)
            for (j in jLo..jHi) {
                if (i == 0 && j == 0) continue
                var best = inf
                if (i > 0) best = min(best, dp[i - 1][j])
                if (j > 0) best = min(best, dp[i][j - 1])
                if (i > 0 && j > 0) best = min(best, dp[i - 1][j - 1])
                dp[i][j] = best + frameCost(i, j)
            }
        }

        var i = n - 1
        var j = m - 1
        val sumUser = DoubleArray(n)
        val cntUser = IntArray(n)
        sumUser[i] += j.toDouble()
        cntUser[i] += 1

        while (i > 0 || j > 0) {
            val diag = if (i > 0 && j > 0) dp[i - 1][j - 1] else inf
            val up = if (i > 0) dp[i - 1][j] else inf
            val left = if (j > 0) dp[i][j - 1] else inf
            when {
                diag <= up && diag <= left -> { i--; j-- }
                up <= left -> i--
                else -> j--
            }
            sumUser[i] += j.toDouble()
            cntUser[i] += 1
        }

        fun mapMs(targetMs: Double): Double {
            val tFrame = (targetMs / 10.0).roundToInt().coerceIn(0, n - 1)
            return if (cntUser[tFrame] > 0) {
                (sumUser[tFrame] / cntUser[tFrame]) * 10.0
            } else {
                (targetMs / max(20.0, target.trimmedDurationMs)) * user.trimmedDurationMs
            }
        }

        var prevEnd = 0.0
        return target.words.mapIndexed { idx, w ->
            val s = max(prevEnd, mapMs(w.startMs))
            val rawEnd = if (idx == target.words.lastIndex) user.trimmedDurationMs else mapMs(w.endMs)
            val e = max(s + 20.0, min(max(s + 20.0, user.trimmedDurationMs), rawEnd))
            prevEnd = min(max(0.0, user.trimmedDurationMs - 20.0), e)
            WordTiming(word = w.word, startMs = s, endMs = e, confidence = 0.75)
        }
    }

    private fun buildPiecewiseAlignedContours64(
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
        pairs: List<Pair<Int, Int?>>,
    ): Pair<List<Double>, List<Double>> {
        val matched = pairs.mapNotNull { (tIdx, uIdx) ->
            if (uIdx != null && uIdx < user.words.size) target.words[tIdx] to user.words[uIdx] else null
        }
        if (matched.size < 2 || target.semitoneFrames.isEmpty() || user.semitoneFrames.isEmpty()) {
            return target.contour64 to user.contour64
        }
        val tFilled = ProsodyFeatureExtractor.resampleSeriesTo64(target.semitoneFrames, max(8, target.semitoneFrames.size))
        val uFilled = ProsodyFeatureExtractor.resampleSeriesTo64(user.semitoneFrames, max(8, user.semitoneFrames.size))

        val totalShare = max(1e-6, matched.sumOf { it.first.relativeDuration })
        val tAligned = mutableListOf<Double>()
        val uAligned = mutableListOf<Double>()
        matched.forEachIndexed { idx, (tw, uw) ->
            val pts = if (idx == matched.lastIndex) {
                max(2, 64 - tAligned.size)
            } else {
                max(2, (64.0 * tw.relativeDuration / totalShare).roundToInt())
            }
            tAligned += sliceContour(tFilled, tw.startMs, tw.endMs, pts)
            uAligned += sliceContour(uFilled, uw.startMs, uw.endMs, pts)
        }
        return ProsodyFeatureExtractor.resampleDenseTo64(tAligned, 64) to
            ProsodyFeatureExtractor.resampleDenseTo64(uAligned, 64)
    }

    private fun sliceContour(dense10ms: List<Double>, startMs: Double, endMs: Double, count: Int): List<Double> {
        if (dense10ms.isEmpty()) return List(count) { 0.0 }
        val lo = floor(startMs / 10.0).toInt().coerceIn(0, dense10ms.lastIndex)
        val hi = ceil(endMs / 10.0).toInt().coerceIn(lo, dense10ms.lastIndex)
        return ProsodyFeatureExtractor.resampleDenseTo64(dense10ms.subList(lo, hi + 1), count)
    }

    private fun buildWordDiagnostics(
        targetWords: List<WordProsodyProfile>,
        userWords: List<WordProsodyProfile>,
        pairs: List<Pair<Int, Int?>>,
    ): List<WordEvaluationResult> {
        val maxTargetProm = targetWords.maxOfOrNull { it.prominence } ?: 1.0
        return pairs.mapIndexed { idx, (tIdx, uIdx) ->
            val tw = targetWords[tIdx]
            if (uIdx == null || uIdx >= userWords.size) {
                WordEvaluationResult(
                    index = idx,
                    word = tw.word,
                    targetStress = tw.prominence,
                    userStress = 0.0,
                    durationRatio = 0.0,
                    pauseAfterMs = 0.0,
                    targetPauseAfterMs = tw.pauseAfterMs,
                    pitchMovement = PitchMovement.FLAT,
                    issue = WordDiagnosticIssue.MISSED_WORD,
                )
            } else {
                val uw = userWords[uIdx]
                val durRatio = uw.relativeDuration / max(0.02, tw.relativeDuration)
                val issue = when {
                    tw.prominence >= maxTargetProm * 0.80 && uw.prominence < tw.prominence * 0.65 -> WordDiagnosticIssue.WEAK_STRESS
                    !tw.isContentWord && tw.prominence < 0.38 && uw.prominence > 0.78 -> WordDiagnosticIssue.EXTRA_STRESS
                    idx < pairs.lastIndex && tw.pauseAfterMs < 80.0 && uw.pauseAfterMs > 180.0 -> WordDiagnosticIssue.EXTRA_PAUSE
                    idx < pairs.lastIndex && tw.pauseAfterMs >= 190.0 && uw.pauseAfterMs < 65.0 -> WordDiagnosticIssue.MISSED_PAUSE
                    durRatio < 0.52 && tw.isContentWord -> WordDiagnosticIssue.RUSHED
                    durRatio > 1.85 && !tw.isContentWord -> WordDiagnosticIssue.DRAGGED
                    else -> WordDiagnosticIssue.GOOD
                }
                WordEvaluationResult(
                    index = idx,
                    word = tw.word,
                    targetStress = tw.prominence,
                    userStress = uw.prominence,
                    durationRatio = durRatio,
                    pauseAfterMs = uw.pauseAfterMs,
                    targetPauseAfterMs = tw.pauseAfterMs,
                    pitchMovement = uw.pitchMovement,
                    issue = issue,
                )
            }
        }
    }

    private fun generateCoachingFeedback(
        overall: Int,
        passed: Boolean,
        dims: ProsodyDimensionScores,
        completeness: Double,
        target: TargetProsodyFingerprint,
        user: TargetProsodyFingerprint,
        words: List<WordEvaluationResult>,
    ): Pair<String, List<String>> {
        if (completeness < 0.70) {
            return "Read the full line." to listOf("未完整识别整句话，请在提示音后清晰跟读完整短句。")
        }
        if (passed) {
            return "Nice!" to listOf(
                "语调走势（${dims.intonation}）与重音节奏（${dims.stress}）已贴近示范音。",
                "达标通过（$overall 分），自动朗读下一句。",
            )
        }
        val bullets = mutableListOf<String>()
        var voiceTip: String? = null

        words.firstOrNull { it.issue == WordDiagnosticIssue.WEAK_STRESS }?.let { weak ->
            voiceTip = "More word stress."
            bullets += "重音不足：关键词 \"${weak.word}\" 需要更明显的音高抬升与元音拉长。"
        }
        words.firstOrNull { it.issue == WordDiagnosticIssue.EXTRA_PAUSE }?.let { pw ->
            if (pw.index + 1 < words.size) {
                val nextWord = words[pw.index + 1].word
                if (voiceTip == null) voiceTip = "Link smoothly."
                bullets += "节奏断句：\"${pw.word}\" 与 \"$nextWord\" 之间多了 ${pw.pauseAfterMs.toInt()}ms 停顿，尝试顺滑连读。"
            }
        }
        if (user.pitchStdSemitones < target.pitchStdSemitones * 0.62) {
            if (voiceTip == null) voiceTip = "Watch the melody."
            bullets += "语调偏平：整体音高起伏较窄，注意重读词抬高音调、虚词轻读。"
        } else if (abs(target.terminalSlopeSemitonesPerSec) >= 3.5 &&
            target.terminalSlopeSemitonesPerSec * user.terminalSlopeSemitonesPerSec <= 0.0
        ) {
            val dir = if (target.terminalSlopeSemitonesPerSec > 0) "升调" else "降调"
            if (voiceTip == null) voiceTip = "Watch the melody."
            bullets += "句尾语调：示范句尾为明显$dir，注意模仿末尾音高走向。"
        }

        if (bullets.isEmpty()) {
            val weakest = listOf(
                Triple(dims.intonation, "Watch the melody.", "语调曲线仍有偏差，注意句中音高起伏。"),
                Triple(dims.stress, "More word stress.", "实词重读与虚词弱读的强弱反差可以更鲜明。"),
                Triple(dims.rhythm, "Link smoothly.", "减少词间卡顿，保持重音计时节奏。"),
                Triple(dims.timing, "Check your pace.", "重读词适当拉长，介词冠词轻滑带过。"),
            ).minBy { it.first }
            voiceTip = weakest.second
            bullets += weakest.third
        }
        return (voiceTip ?: "Watch the melody.") to bullets
    }

    private fun emptyFailureResult(
        sentenceId: String,
        target: TargetProsodyFingerprint,
        passThreshold: Int,
    ): ProsodyEvaluationResult = ProsodyEvaluationResult(
        sentenceId = sentenceId,
        overallScore = 0,
        passed = false,
        passThreshold = passThreshold,
        dimensions = ProsodyDimensionScores(0, 0, 0, 0),
        completenessRatio = 0.0,
        recognizedText = "",
        words = emptyList(),
        targetContour64 = target.contour64,
        userContour64 = List(64) { 0.0 },
        voiceCoachTip = "Read the full line.",
        detailedFeedback = listOf("未检测到有效语音，请在轻提示音后开口跟读。"),
    )

    private fun pearsonCorrelation(x: List<Double>, y: List<Double>): Double {
        val n = min(x.size, y.size)
        if (n <= 1) return 0.0
        var sx = 0.0
        var sy = 0.0
        for (i in 0 until n) { sx += x[i]; sy += y[i] }
        val mx = sx / n
        val my = sy / n
        var num = 0.0
        var dx2 = 0.0
        var dy2 = 0.0
        for (i in 0 until n) {
            val a = x[i] - mx
            val b = y[i] - my
            num += a * b
            dx2 += a * a
            dy2 += b * b
        }
        val denom = sqrt(dx2 * dy2)
        return if (denom > 1e-9) (num / denom).coerceIn(-1.0, 1.0) else 0.0
    }

    private fun cosineSimilarity(x: List<Double>, y: List<Double>): Double {
        val n = min(x.size, y.size)
        if (n == 0) return 0.0
        var dot = 0.0
        var nx = 0.0
        var ny = 0.0
        for (i in 0 until n) {
            dot += x[i] * y[i]
            nx += x[i] * x[i]
            ny += y[i] * y[i]
        }
        val denom = sqrt(nx * ny)
        return if (denom > 1e-9) (dot / denom).coerceIn(0.0, 1.0) else 0.0
    }

    private fun rootMeanSquareError(x: List<Double>, y: List<Double>): Double {
        val n = min(x.size, y.size)
        if (n == 0) return 10.0
        var sumSq = 0.0
        for (i in 0 until n) {
            val d = x[i] - y[i]
            sumSq += d * d
        }
        return sqrt(sumSq / n)
    }
}
