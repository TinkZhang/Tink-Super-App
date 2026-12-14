package app.tinks.tink.zi.english

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.tinks.tink.ui.theme.TinkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class EnglishLettersScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun hubOpensAllThreeModesAndSpeaksLetterFromGrid() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                EnglishLettersHubScreen(
                    snapshot = EnglishLettersSnapshot(),
                    onOpenRead = { actions += "read" },
                    onOpenWrite = { actions += "write" },
                    onOpenGame = { actions += "game" },
                    onSpeakLetter = { actions += "speak:$it" },
                )
            }
        }
        compose.onNodeWithTag("english_mode_read").performClick()
        compose.onNodeWithTag("english_mode_write").performClick()
        compose.onNodeWithTag("english_mode_game").performClick()
        compose.onNodeWithTag("english_grid_A").performClick()
        assertEquals(listOf("read", "write", "game", "speak:A"), actions)
    }

    @Test
    fun readScreenShowsSingleCasedLetterAndHandlesActions() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                EnglishReadScreen(
                    state = EnglishReadUiState(
                        currentLetter = 'B',
                        showLowercase = true,
                        caseMode = EnglishReadCaseMode.MixedSingle,
                        hasMicPermission = true,
                        modelState = EnglishVoiceModelState.Ready,
                        isListening = true,
                    ),
                    onSelectCaseMode = { actions += "case:${it.name}" },
                    onSpeakSample = { actions += "speak" },
                    onToggleMic = { actions += "mic" },
                    onNext = { actions += "next" },
                )
            }
        }
        compose.onNodeWithText("b").assertExists()
        compose.onNodeWithTag("english_read_speak_button").performClick()
        compose.onNodeWithTag("english_read_mic_toggle").performClick()
        compose.onNodeWithTag("english_read_next_button").performClick()
        assertEquals(listOf("speak", "mic", "next"), actions)
    }

    @Test
    fun writeScreenShowsAnyCasePromptAndPeekToggle() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                EnglishWriteScreen(
                    state = EnglishWriteUiState(
                        targetLetter = 'G',
                        caseMode = EnglishWriteCaseMode.AnyCase,
                        showPeekHint = true,
                        modelState = EnglishInkModelState.Ready,
                    ),
                    onReplayAudio = { actions += "replay" },
                    onTogglePeek = { actions += "peek" },
                    onNext = { actions += "next" },
                )
            }
        }
        compose.onNodeWithText("请写出听到的字母（大小写均可）").assertExists()
        compose.onNodeWithTag("english_write_peek_glyph").assertExists()
        compose.onNodeWithTag("english_write_replay_button").performClick()
        compose.onNodeWithTag("english_write_peek_button").performClick()
        compose.onNodeWithTag("english_write_next").performClick()
        assertEquals(listOf("replay", "peek", "next"), actions)
    }

    @Test
    fun missileGameLobbyAndResultExposeStableTags() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                EnglishMissileGameScreen(
                    state = EnglishMissileGameUiState(
                        phase = EnglishGamePhase.Lobby,
                        highestUnlockedStage = 2,
                        hasMicPermission = true,
                        modelState = EnglishVoiceModelState.Ready,
                    ),
                    onSelectStage = { actions += "stage:$it" },
                    onStartGame = { actions += "start" },
                )
            }
        }
        compose.onNodeWithText("字母导弹保卫战").assertExists()
        compose.onNodeWithTag("english_game_stage_2").performClick()
        compose.onNodeWithTag("english_game_start_button").performClick()
        assertEquals(listOf("stage:2", "start"), actions)
    }
}
