package app.tinks.tink.zi.english

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EnglishMissileGameViewModelTest {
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
    fun correctLetterFiresMissileLocksTargetAndExplodesOnImpact() = runTest {
        val repo = FakeEnglishLettersRepository()
        val speech = FakeEnglishSpeechEngine()
        val vm = EnglishMissileGameViewModel(repo, FakeEnglishVoiceModelProvider(true), speech)
        vm.updateMicPermission(true)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.canStartGame)
        vm.startGame()
        assertEquals(EnglishGamePhase.Playing, vm.uiState.value.phase)
        val firstTile = requireNotNull(vm.uiState.value.currentTile)

        // Non-letter noise is ignored without wobbling or firing
        vm.onSpeechRecognized("what a nice day")
        assertNull(vm.uiState.value.activeMissile)
        assertEquals(0f, vm.uiState.value.currentTile!!.wobbleTime)
        assertEquals(EnglishGameFeedbackKind.Ignored, vm.uiState.value.feedbackKind)

        // Wrong letter wobbles tile without firing missile
        val wrong = if (firstTile.letter == 'A') 'B' else 'A'
        vm.onSpeechRecognized(wrong.toString())
        assertNull(vm.uiState.value.activeMissile)
        assertTrue(vm.uiState.value.currentTile!!.wobbleTime > 0f)
        assertEquals(EnglishGameFeedbackKind.Wrong, vm.uiState.value.feedbackKind)

        // Correct letter locks target & fires homing missile
        vm.onSpeechRecognized(firstTile.letter.toString())
        val missile = vm.uiState.value.activeMissile
        assertNotNull(missile)
        assertTrue(vm.uiState.value.currentTile!!.locked)
        assertEquals(EnglishGameFeedbackKind.MissileFired, vm.uiState.value.feedbackKind)

        // Advance ticks so missile reaches target and detonates
        repeat(10) { vm.tick(0.04f) }
        assertNull(vm.uiState.value.activeMissile)
        assertEquals(1, vm.uiState.value.hitCount)
        assertEquals(1, vm.uiState.value.completedCount)
        assertEquals(100, vm.uiState.value.score)
        assertEquals(1, vm.uiState.value.combo)
        assertTrue(vm.uiState.value.particles.isNotEmpty())
        assertTrue(repo.snapshot.value.progressFor(firstTile.letter).readMastered)
    }

    @Test
    fun missedLetterAdvancesAndSavesLocallyOnStageFinish() = runTest {
        val repo = FakeEnglishLettersRepository()
        val speech = FakeEnglishSpeechEngine()
        val vm = EnglishMissileGameViewModel(repo, FakeEnglishVoiceModelProvider(true), speech)
        vm.updateMicPermission(true)
        vm.selectSpeed(EnglishGameSpeed.Fast)
        advanceUntilIdle()

        vm.startGame()
        val missedFirst = requireNotNull(vm.uiState.value.currentTile).letter

        // Let the first letter fall to the ground defense line
        repeat(140) {
            if (vm.uiState.value.completedCount == 0) vm.tick(0.05f)
        }
        assertEquals(1, vm.uiState.value.completedCount)
        assertEquals(0, vm.uiState.value.hitCount)
        assertEquals(listOf(missedFirst), vm.uiState.value.missedLetters)

        // Hit remaining 25 letters via missile to finish the stage
        var safety = 0
        while (vm.uiState.value.phase == EnglishGamePhase.Playing && safety < 1500) {
            safety++
            val tile = vm.uiState.value.currentTile
            if (tile != null && !tile.locked) {
                vm.onSpeechRecognized(tile.letter.toString())
            }
            vm.tick(0.05f)
        }

        assertEquals(EnglishGamePhase.Result, vm.uiState.value.phase)
        assertEquals(26, vm.uiState.value.completedCount)
        assertEquals(25, vm.uiState.value.hitCount)
        assertEquals(2, vm.uiState.value.highestUnlockedStage)
        assertTrue(repo.snapshot.value.progressFor(missedFirst).needsReview)
    }
}
