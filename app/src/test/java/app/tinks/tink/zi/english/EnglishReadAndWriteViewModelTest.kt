package app.tinks.tink.zi.english

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

internal class FakeEnglishLettersRepository(
    initial: EnglishLettersSnapshot = EnglishLettersSnapshot(),
) : EnglishLettersRepository {
    private val _snapshot = MutableStateFlow(initial)
    override val snapshot: StateFlow<EnglishLettersSnapshot> = _snapshot.asStateFlow()

    override fun recordReadHit(letter: Char) {
        val u = letter.uppercaseChar()
        val cur = _snapshot.value
        val prev = cur.progressFor(u)
        _snapshot.value = cur.copy(
            progress = cur.progress + (u to prev.copy(readCount = prev.readCount + 1, needsReview = false)),
        )
    }

    override fun recordWriteHit(letter: Char) {
        val u = letter.uppercaseChar()
        val cur = _snapshot.value
        val prev = cur.progressFor(u)
        _snapshot.value = cur.copy(
            progress = cur.progress + (u to prev.copy(writeCount = prev.writeCount + 1, needsReview = false)),
        )
    }

    override fun markNeedsReview(letter: Char) {
        val u = letter.uppercaseChar()
        val cur = _snapshot.value
        val prev = cur.progressFor(u)
        _snapshot.value = cur.copy(
            progress = cur.progress + (u to prev.copy(needsReview = true)),
        )
    }

    override fun saveGameSpeed(speed: EnglishGameSpeed) {
        _snapshot.value = _snapshot.value.copy(gameSpeed = speed)
    }

    override fun saveGameCaseMode(caseMode: EnglishGameCaseMode) {
        _snapshot.value = _snapshot.value.copy(gameCaseMode = caseMode)
    }

    override fun recordGameStageResult(
        stageNumber: Int,
        score: Int,
        stars: Int,
        missedLetters: List<Char>,
    ): EnglishLettersSnapshot {
        val cur = _snapshot.value
        val nextProgress = cur.progress.toMutableMap()
        missedLetters.forEach {
            val u = it.uppercaseChar()
            val prev = nextProgress[u] ?: EnglishLetterProgress(u)
            nextProgress[u] = prev.copy(needsReview = true)
        }
        val updated = cur.copy(
            progress = nextProgress,
            highestUnlockedStage = maxOf(cur.highestUnlockedStage, stageNumber + 1),
            bestScore = maxOf(cur.bestScore, score),
            stageStars = cur.stageStars + (stageNumber to maxOf(cur.stageStars[stageNumber] ?: 0, stars)),
        )
        _snapshot.value = updated
        return updated
    }
}

internal class FakeEnglishVoiceModelProvider(
    private val ready: Boolean = true,
) : EnglishVoiceModelProvider {
    private val fakeFiles = EnglishVoiceModelFiles("enc", "dec", "join", "tok")
    override fun isModelReady(): Boolean = ready
    override fun modelFilesOrNull(): EnglishVoiceModelFiles? = if (ready) fakeFiles else null
    override fun ensureModelReady(): Flow<EnglishVoiceModelState> = flowOf(EnglishVoiceModelState.Ready)
}

internal class FakeEnglishSpeechEngine : EnglishSpeechEngine {
    var startedCount = 0
    var stopCount = 0
    var resetCount = 0

    override fun start(
        modelFiles: EnglishVoiceModelFiles,
        onPartialText: (String) -> Unit,
        onMicLevel: (Float) -> Unit,
        onError: (String) -> Unit,
    ) {
        startedCount++
    }

    override fun resetUtterance() {
        resetCount++
    }

    override fun stop() {
        stopCount++
    }
}

private class FakeEnglishInkRecognizer(
    var nextCandidates: List<String> = emptyList(),
) : EnglishInkRecognizer {
    override suspend fun ensureModelReady() = Unit
    override suspend fun recognize(strokes: List<List<EnglishInkPoint>>): List<String> = nextCandidates
    override fun close() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class EnglishReadAndWriteViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun readViewModelDefaultsToSingleCasedLetterAndRecognizesStrictly() = runTest {
        val repo = FakeEnglishLettersRepository()
        val speech = FakeEnglishSpeechEngine()
        val vm = EnglishReadViewModel(repo, FakeEnglishVoiceModelProvider(true), speech)
        advanceUntilIdle()

        assertEquals(EnglishReadCaseMode.MixedSingle, vm.uiState.value.caseMode)
        assertEquals(1, vm.uiState.value.displayText.length)

        val target = vm.uiState.value.currentLetter
        // Non-letter chatter is ignored
        vm.onSpeechRecognized("hello how are you")
        assertEquals(EnglishReadFeedbackKind.Ignored, vm.uiState.value.feedbackKind)
        assertEquals(0, vm.uiState.value.sessionHitCount)

        // Wrong letter gives wrong feedback
        val wrong = if (target == 'A') 'B' else 'A'
        vm.onSpeechRecognized(wrong.toString())
        assertEquals(EnglishReadFeedbackKind.Wrong, vm.uiState.value.feedbackKind)
        assertEquals(0, vm.uiState.value.sessionHitCount)

        // Correct letter records hit and advances after delay
        vm.onSpeechRecognized(target.toString())
        assertEquals(EnglishReadFeedbackKind.Hit, vm.uiState.value.feedbackKind)
        assertEquals(1, vm.uiState.value.sessionHitCount)
        assertTrue(repo.snapshot.value.progressFor(target).readMastered)

        advanceTimeBy(1000)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.currentLetter != target)
    }

    @Test
    fun writeViewModelDefaultsToAnyCaseAndVerifiesInk() = runTest {
        val repo = FakeEnglishLettersRepository()
        val ink = FakeEnglishInkRecognizer()
        val vm = EnglishWriteViewModel(repo, ink)
        advanceUntilIdle()

        assertEquals(EnglishWriteCaseMode.AnyCase, vm.uiState.value.caseMode)
        assertEquals(EnglishInkModelState.Ready, vm.uiState.value.modelState)

        val target = vm.uiState.value.targetLetter
        // Wrong letter keeps strokes for retry
        val wrong = if (target == 'A') "Z" else "A"
        ink.nextCandidates = listOf(wrong)
        vm.beginStroke()
        vm.finishStroke(listOf(EnglishInkPoint(0.2f, 0.3f, 1L), EnglishInkPoint(0.7f, 0.8f, 20L)))
        advanceTimeBy(600)
        advanceUntilIdle()
        assertEquals(EnglishWriteResultState.Wrong, vm.uiState.value.resultState)
        assertEquals(1, vm.uiState.value.strokes.size)

        // Lowercase candidate still matches in default AnyCase mode
        ink.nextCandidates = listOf(target.lowercase())
        vm.beginStroke()
        vm.finishStroke(listOf(EnglishInkPoint(0.3f, 0.2f, 30L), EnglishInkPoint(0.6f, 0.7f, 50L)))
        advanceTimeBy(600)
        advanceUntilIdle()
        assertEquals(EnglishWriteResultState.Correct, vm.uiState.value.resultState)
        assertEquals(1, vm.uiState.value.sessionHitCount)
        assertTrue(repo.snapshot.value.progressFor(target).writeMastered)

        // Peek toggle works cleanly
        assertFalse(vm.uiState.value.showPeekHint)
        vm.togglePeekHint()
        assertTrue(vm.uiState.value.showPeekHint)
    }
}
