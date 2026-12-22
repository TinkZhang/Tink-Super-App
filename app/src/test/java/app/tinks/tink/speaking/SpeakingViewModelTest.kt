package app.tinks.tink.speaking

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

private class FakeSpeakingDataSource(
    private val manifest: SpeakingCorpusManifest,
    initialProgress: PersistedSpeakingState = PersistedSpeakingState(),
) : SpeakingDataSource {
    var savedState: PersistedSpeakingState = initialProgress

    override suspend fun loadCorpus(): SpeakingCorpusManifest = manifest

    override suspend fun loadProgress(): PersistedSpeakingState = savedState

    override suspend fun saveProgress(state: PersistedSpeakingState) {
        savedState = state
    }
}

private class FakeSpeakingAudioEngine : SpeakingAudioEngine {
    val playedSentences = mutableListOf<String>()
    val playedCues = mutableListOf<VoiceFeedbackCue>()
    val playedEarcons = mutableListOf<EarconKind>()
    val queuedCaptures = ArrayDeque<MicCaptureOutcome>()
    var foregroundActive = false

    override suspend fun playSentenceAudio(audioFilename: String) {
        playedSentences += audioFilename
    }

    override suspend fun playVoiceCue(cue: VoiceFeedbackCue) {
        playedCues += cue
    }

    override suspend fun playEarcon(kind: EarconKind) {
        playedEarcons += kind
    }

    override suspend fun recordUtterance(
        onMeter: (level: Float, hasSpoken: Boolean) -> Unit,
    ): MicCaptureOutcome {
        onMeter(0.5f, true)
        return if (queuedCaptures.isNotEmpty()) {
            queuedCaptures.removeFirst()
        } else {
            MicCaptureOutcome.SilenceTimeout
        }
    }

    override fun updateForegroundSession(title: String, subtitle: String, isPlaying: Boolean) {
        foregroundActive = isPlaying
    }

    override fun stopForegroundSession() {
        foregroundActive = false
    }

    override fun stopAll() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class SpeakingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun makeCleanSineWave(freqHz: Double = 125.0, durationSec: Double = 0.9): FloatArray {
        val sr = ProsodyFeatureExtractor.SAMPLE_RATE
        val n = (sr * durationSec).toInt()
        val arr = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            phase += 2.0 * PI * freqHz / sr
            arr[i] = (0.35 * sin(phase) + 0.10 * sin(2.0 * phase)).toFloat()
        }
        return arr
    }

    private fun sampleManifest(referenceWave: FloatArray): SpeakingCorpusManifest {
        val fp = ProsodyFeatureExtractor.buildFingerprint(
            rawSamples16k = referenceWave,
            expectedScript = "Let me check that",
        )
        val pack1 = SpeakingPack(
            id = "shopping-returns",
            title = "Shopping & Returns · 购物与退换货",
            subtitle = "尺码询问、退换货",
            categoryBadge = "Shopping",
            sentences = listOf(
                SpeakingSentenceItem(
                    id = "sr-01",
                    packId = "shopping-returns",
                    order = 1,
                    text = "Let me check that",
                    chineseMeaning = "让我查一下。",
                    prosodyFocus = "重读 check。",
                    voiceName = "Andrew (US Male)",
                    audioFilename = "sr-01.m4a",
                    fingerprint = fp,
                ),
                SpeakingSentenceItem(
                    id = "sr-02",
                    packId = "shopping-returns",
                    order = 2,
                    text = "Let me check that",
                    chineseMeaning = "让我核对一下。",
                    prosodyFocus = "句尾自然降调。",
                    voiceName = "Brian (US Male)",
                    audioFilename = "sr-02.m4a",
                    fingerprint = fp,
                ),
            ),
        )
        val pack2 = SpeakingPack(
            id = "work-standups",
            title = "Work Standups · 职场沟通",
            subtitle = "站会同步",
            categoryBadge = "Work",
            sentences = listOf(
                SpeakingSentenceItem(
                    id = "ws-01",
                    packId = "work-standups",
                    order = 1,
                    text = "Let me check that",
                    chineseMeaning = "我来确认一下。",
                    prosodyFocus = "连读顺滑。",
                    voiceName = "Andrew (US Male)",
                    audioFilename = "ws-01.m4a",
                    fingerprint = fp,
                ),
            ),
        )
        return SpeakingCorpusManifest(packs = listOf(pack1, pack2))
    }

    @Test
    fun loadsSavedPackResumeIndexAndPersistsThresholdAndPackSwitch() = runTest {
        val wave = makeCleanSineWave()
        val dataSource = FakeSpeakingDataSource(
            manifest = sampleManifest(wave),
            initialProgress = PersistedSpeakingState(
                selectedPackId = "shopping-returns",
                lastIndexByPackId = mapOf("shopping-returns" to 1),
                passThreshold = 85,
            ),
        )
        val audio = FakeSpeakingAudioEngine()
        val vm = SpeakingViewModel(dataSource, audio).also { it.computeDispatcher = dispatcher }
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals("shopping-returns", vm.uiState.value.selectedPackId)
        assertEquals(1, vm.uiState.value.currentIndex)
        assertEquals(85, vm.uiState.value.passThreshold)

        vm.updatePassThreshold(90)
        advanceUntilIdle()
        assertEquals(90, dataSource.savedState.passThreshold)

        vm.selectPack("work-standups")
        advanceUntilIdle()
        assertEquals("work-standups", vm.uiState.value.selectedPackId)
        assertEquals(0, vm.uiState.value.currentIndex)
        assertEquals("work-standups", dataSource.savedState.selectedPackId)
    }

    @Test
    fun handsFreeLoopPassesFirstSentenceThenBookmarksSecondAfterThreeLowAttempts() = runTest {
        val refWave = makeCleanSineWave(freqHz = 128.0)
        // Too-short noise clip triggers 0 score (< 80) deterministically
        val tooShortClip = FloatArray(500) { 0f }

        val dataSource = FakeSpeakingDataSource(manifest = sampleManifest(refWave))
        val audio = FakeSpeakingAudioEngine()
        // Sentence 1: pass with matching wave; Sentence 2: fail 3 times -> auto-bookmarked & finished
        audio.queuedCaptures.addLast(MicCaptureOutcome.Captured(refWave))
        audio.queuedCaptures.addLast(MicCaptureOutcome.Captured(tooShortClip))
        audio.queuedCaptures.addLast(MicCaptureOutcome.Captured(tooShortClip))
        audio.queuedCaptures.addLast(MicCaptureOutcome.Captured(tooShortClip))

        val vm = SpeakingViewModel(dataSource, audio).also { it.computeDispatcher = dispatcher }
        advanceUntilIdle()

        vm.requestStartOrToggleHandsFree(hasMicPermission = true)
        advanceUntilIdle()

        assertTrue("sr-01 should be marked completed", "sr-01" in vm.uiState.value.completedSentenceIds)
        assertTrue(audio.playedCues.contains(VoiceFeedbackCue.PASS))
        assertEquals(1, vm.uiState.value.reviewItems.size)
        assertEquals("sr-02", vm.uiState.value.reviewItems.first().sentence.id)
        assertEquals(LoopPhase.Completed, vm.uiState.value.phase)
        assertFalse(audio.foregroundActive)

        vm.removeReviewBookmark("sr-02")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.reviewItems.isEmpty())
    }
}
