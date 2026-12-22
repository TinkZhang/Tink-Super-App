package app.tinks.tink.speaking

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

class SpeakingEngineTest {

    private data class SynthWordSpec(
        val word: String,
        val durationMs: Double,
        val gain: Double,
        val startSemitone: Double,
        val endSemitone: Double,
        val pauseAfterMs: Double,
    )

    private fun synthesizeVoicedUtterance(
        baseF0Hz: Double,
        words: List<SynthWordSpec>,
        sampleRate: Double = ProsodyFeatureExtractor.SAMPLE_RATE,
    ): Pair<FloatArray, List<WordTiming>> {
        val prePadSamples = (0.10 * sampleRate).toInt()
        val postPadSamples = (0.12 * sampleRate).toInt()
        val samples = ArrayList<Float>(sampleRate.toInt() * 3)
        repeat(prePadSamples) { samples.add(0f) }

        val timings = mutableListOf<WordTiming>()
        var phase = 0.0

        for (spec in words) {
            val startMs = samples.size / sampleRate * 1000.0
            val wordSamples = (spec.durationMs / 1000.0 * sampleRate).toInt().coerceAtLeast(160)
            for (i in 0 until wordSamples) {
                val progress = i.toDouble() / maxOf(1, wordSamples - 1).toDouble()
                val semitone = spec.startSemitone + (spec.endSemitone - spec.startSemitone) * progress
                val freq = baseF0Hz * 2.0.pow(semitone / 12.0)
                val attack = min(1.0, i / (0.015 * sampleRate))
                val release = min(1.0, (wordSamples - 1 - i) / (0.020 * sampleRate))
                val env = spec.gain * attack * release
                phase += 2.0 * PI * freq / sampleRate
                val harmonic = 0.72 * sin(phase) + 0.20 * sin(2.0 * phase) + 0.08 * sin(3.0 * phase)
                samples.add((harmonic * env).toFloat())
            }
            val endMs = samples.size / sampleRate * 1000.0
            timings += WordTiming(word = spec.word, startMs = startMs, endMs = endMs)

            val pauseSamples = (spec.pauseAfterMs / 1000.0 * sampleRate).toInt()
            repeat(pauseSamples) { samples.add(0f) }
        }

        repeat(postPadSamples) { samples.add(0f) }
        val out = FloatArray(samples.size)
        for (i in samples.indices) out[i] = samples[i]
        return out to timings
    }

    @Test
    fun crossGenderSemitoneNormalizationPassesMatchingProsodyAndPenalizesFlatChoppySpeech() {
        val script = "I was gonna ask"
        val targetSpecs = listOf(
            SynthWordSpec("I", durationMs = 135.0, gain = 0.14, startSemitone = -1.6, endSemitone = -1.0, pauseAfterMs = 12.0),
            SynthWordSpec("was", durationMs = 145.0, gain = 0.15, startSemitone = -1.0, endSemitone = -0.4, pauseAfterMs = 12.0),
            SynthWordSpec("gonna", durationMs = 285.0, gain = 0.44, startSemitone = 0.6, endSemitone = 3.8, pauseAfterMs = 15.0),
            SynthWordSpec("ask", durationMs = 345.0, gain = 0.52, startSemitone = 3.4, endSemitone = -3.4, pauseAfterMs = 0.0),
        )
        // High-pitched target speaker (~205 Hz)
        val (targetAudio, targetTimings) = synthesizeVoicedUtterance(baseF0Hz = 205.0, words = targetSpecs)
        val targetFingerprint = ProsodyFeatureExtractor.buildFingerprint(
            rawSamples16k = targetAudio,
            rawWordTimings = targetTimings,
            expectedScript = script,
        )

        // Low-pitched male user (~118 Hz) matching relative contour, stress & linking at 1.08x tempo
        val maleMatchingSpecs = targetSpecs.map {
            it.copy(durationMs = it.durationMs * 1.08, pauseAfterMs = it.pauseAfterMs * 1.05)
        }
        val (maleAudio, _) = synthesizeVoicedUtterance(baseF0Hz = 118.0, words = maleMatchingSpecs)
        val goodResult = ProsodyScorer.evaluate(
            sentenceId = "test-01",
            expectedScript = script,
            target = targetFingerprint,
            userSamples16k = maleAudio,
            passThreshold = 80,
        )

        assertTrue("Expected cross-pitch prosody match >= 84, got ${goodResult.overallScore}", goodResult.overallScore >= 84)
        assertTrue(goodResult.passed)
        assertTrue("Intonation score should be high: ${goodResult.dimensions.intonation}", goodResult.dimensions.intonation >= 82)

        // Monotone + choppy pauses user (~122 Hz, flat 0 st, 320ms extra pauses between words)
        val flatChoppySpecs = listOf(
            SynthWordSpec("I", durationMs = 250.0, gain = 0.28, startSemitone = 0.0, endSemitone = 0.05, pauseAfterMs = 320.0),
            SynthWordSpec("was", durationMs = 250.0, gain = 0.28, startSemitone = 0.05, endSemitone = 0.0, pauseAfterMs = 320.0),
            SynthWordSpec("gonna", durationMs = 240.0, gain = 0.25, startSemitone = 0.0, endSemitone = -0.05, pauseAfterMs = 320.0),
            SynthWordSpec("ask", durationMs = 240.0, gain = 0.25, startSemitone = -0.05, endSemitone = 0.0, pauseAfterMs = 0.0),
        )
        val (choppyAudio, choppyTimings) = synthesizeVoicedUtterance(baseF0Hz = 122.0, words = flatChoppySpecs)
        val badResult = ProsodyScorer.evaluate(
            sentenceId = "test-01",
            expectedScript = script,
            target = targetFingerprint,
            userSamples16k = choppyAudio,
            recognizedWords = choppyTimings,
            passThreshold = 80,
        )

        assertTrue("Expected flat choppy speech < 76, got ${badResult.overallScore}", badResult.overallScore < 76)
        assertFalse(badResult.passed)
        val cue = VoiceFeedbackCue.forRetryResult(badResult)
        assertTrue(
            cue in setOf(
                VoiceFeedbackCue.INTONATION,
                VoiceFeedbackCue.STRESS,
                VoiceFeedbackCue.RHYTHM,
                VoiceFeedbackCue.TIMING,
            ),
        )
    }

    @Test
    fun shadowingLoopMachineAdvancesOnPassAndBookmarksAfterThreeRetries() {
        val dummyFp = TargetProsodyFingerprint(contour64 = List(64) { 0.0 }, energyContour64 = List(64) { 0.0 })
        val s1 = SpeakingSentenceItem("s1", "pack-a", 1, "First line.", "第一句", "Focus 1", "Andrew (US Male)", "s1.m4a", dummyFp)
        val s2 = SpeakingSentenceItem("s2", "pack-a", 2, "Second line.", "第二句", "Focus 2", "Brian (US Male)", "s2.m4a", dummyFp)
        val machine = ShadowingLoopMachine(listOf(s1, s2), passThreshold = 80, maxAttemptsPerSentence = 3)

        assertEquals(LoopTransitionEffect.PlayTargetSentence(0, 1), machine.start(0))
        assertEquals(LoopTransitionEffect.PlayReadyEarconAndStartListening(0, 1), machine.onTargetPlaybackFinished())
        machine.onSpeechCapturedBeginEvaluating()

        val passRes = ProsodyEvaluationResult(
            sentenceId = "s1",
            overallScore = 88,
            passed = true,
            passThreshold = 80,
            dimensions = ProsodyDimensionScores(90, 86, 88, 87),
            completenessRatio = 1.0,
            recognizedText = "First line.",
            words = emptyList(),
            targetContour64 = List(64) { 0.0 },
            userContour64 = List(64) { 0.0 },
            voiceCoachTip = "Nice!",
            detailedFeedback = listOf("达标"),
        )
        val effect1 = machine.onEvaluationCompleted(passRes)
        assertTrue(effect1 is LoopTransitionEffect.PlayPassFeedbackAndAdvance)
        assertEquals(1, machine.currentIndex)
        assertTrue("s1" in machine.passedSentenceIds)

        // Move into sentence 2 and fail 3 times -> auto-bookmarked to reviewQueue
        assertEquals(LoopTransitionEffect.PlayTargetSentence(1, 1), machine.advanceAfterFeedbackTransition())
        val lowRes = passRes.copy(
            sentenceId = "s2",
            overallScore = 68,
            passed = false,
            dimensions = ProsodyDimensionScores(72, 61, 70, 69),
            voiceCoachTip = "More word stress.",
        )

        // Attempt 1 fail
        machine.onTargetPlaybackFinished()
        machine.onSpeechCapturedBeginEvaluating()
        assertTrue(machine.onEvaluationCompleted(lowRes) is LoopTransitionEffect.PlayRetryFeedbackAndReplay)
        assertEquals(2, machine.currentAttempt)

        // Attempt 2 fail
        machine.advanceAfterFeedbackTransition()
        machine.onTargetPlaybackFinished()
        machine.onSpeechCapturedBeginEvaluating()
        assertTrue(machine.onEvaluationCompleted(lowRes) is LoopTransitionEffect.PlayRetryFeedbackAndReplay)
        assertEquals(3, machine.currentAttempt)

        // Attempt 3 fail -> bookmarked & session completed
        machine.advanceAfterFeedbackTransition()
        machine.onTargetPlaybackFinished()
        machine.onSpeechCapturedBeginEvaluating()
        val finalEffect = machine.onEvaluationCompleted(lowRes)
        assertTrue(finalEffect is LoopTransitionEffect.PlayAutoSkipAndFinishSession)
        assertEquals(LoopPhase.Completed, machine.phase)
        assertEquals(1, machine.reviewQueue.size)
        assertEquals("s2", machine.reviewQueue.first().sentence.id)
    }

    @Test
    fun shadowingLoopMachineReplaysThenAutoPausesOnSilenceTimeouts() {
        val dummyFp = TargetProsodyFingerprint()
        val s1 = SpeakingSentenceItem("s1", "pack-a", 1, "Hello there.", "你好", "Focus", "Andrew (US Male)", "s1.m4a", dummyFp)
        val machine = ShadowingLoopMachine(listOf(s1), passThreshold = 80, maxConsecutiveSilenceTimeouts = 2)

        machine.start(0)
        machine.onTargetPlaybackFinished()
        assertEquals(LoopTransitionEffect.ReplayAfterSilence(0, 1), machine.onSilenceTimeout())

        machine.onTargetPlaybackFinished()
        assertEquals(LoopTransitionEffect.AutoPauseAfterSilence(0, 1), machine.onSilenceTimeout())
        assertTrue(machine.phase is LoopPhase.Paused)
    }

    @Test
    fun bundledCorpusManifestAndMaleAudioAssetsAreComplete() {
        val assetsRoot = listOf(
            File("src/main/assets/speaking"),
            File("app/src/main/assets/speaking"),
        ).firstOrNull { it.exists() }
        assertTrue("speaking assets directory must exist", assetsRoot != null && assetsRoot.isDirectory)
        val dir = assetsRoot!!

        val manifestFile = File(dir, "bundled_corpus.json")
        assertTrue("bundled_corpus.json must exist", manifestFile.isFile && manifestFile.length() > 100_000L)

        val manifest = Gson().fromJson(manifestFile.readText(Charsets.UTF_8), SpeakingCorpusManifest::class.java)
        assertEquals(20, manifest.packs.size)

        val allSentences = manifest.packs.flatMap { it.sentences }
        assertEquals(1000, allSentences.size)
        assertEquals(1000, allSentences.map { it.id }.toSet().size)

        val audioDir = File(dir, "audio")
        for (sentence in allSentences) {
            assertTrue(
                "Expected Male voice for ${sentence.id}, got ${sentence.voiceName}",
                sentence.voiceName.contains("Male"),
            )
            assertEquals(64, sentence.fingerprint.contour64.size)
            val audioFile = File(audioDir, sentence.audioFilename)
            assertTrue("Missing or empty audio asset: ${audioFile.path}", audioFile.isFile && audioFile.length() > 400L)
        }

        val cuesDir = File(dir, "cues")
        for (cue in VoiceFeedbackCue.entries) {
            val cueFile = File(cuesDir, cue.assetFileName)
            assertTrue("Missing or empty cue asset: ${cueFile.path}", cueFile.isFile && cueFile.length() > 400L)
        }
    }
}
