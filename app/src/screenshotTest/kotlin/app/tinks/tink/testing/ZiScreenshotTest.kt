package app.tinks.tink.testing

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.tinks.tink.ui.theme.TinkTheme
import app.tinks.tink.zi.HandwritingState
import app.tinks.tink.zi.InkModelState
import app.tinks.tink.zi.WrittenZiListState
import app.tinks.tink.zi.ZiDashboard
import app.tinks.tink.zi.ZiHandwritingScreen
import app.tinks.tink.zi.ZiUiState
import app.tinks.tink.zi.Zi
import app.tinks.tink.zi.english.ENGLISH_ALPHABET
import app.tinks.tink.zi.english.EnglishFallingTile
import app.tinks.tink.zi.english.EnglishGameFeedbackKind
import app.tinks.tink.zi.english.EnglishGameLevels
import app.tinks.tink.zi.english.EnglishGamePhase
import app.tinks.tink.zi.english.EnglishInkModelState
import app.tinks.tink.zi.english.EnglishLetterProgress
import app.tinks.tink.zi.english.EnglishLettersHubScreen
import app.tinks.tink.zi.english.EnglishLettersSnapshot
import app.tinks.tink.zi.english.EnglishMissile
import app.tinks.tink.zi.english.EnglishMissileGameScreen
import app.tinks.tink.zi.english.EnglishMissileGameUiState
import app.tinks.tink.zi.english.EnglishMissileTrailDot
import app.tinks.tink.zi.english.EnglishReadCaseMode
import app.tinks.tink.zi.english.EnglishReadScreen
import app.tinks.tink.zi.english.EnglishReadUiState
import app.tinks.tink.zi.english.EnglishVoiceModelState
import app.tinks.tink.zi.english.EnglishWriteCaseMode
import app.tinks.tink.zi.english.EnglishWriteScreen
import app.tinks.tink.zi.english.EnglishWriteUiState
import app.tinks.tink.zi.game.ZiFallingTile
import app.tinks.tink.zi.game.ZiGameLevels
import app.tinks.tink.zi.game.ZiGamePhase
import app.tinks.tink.zi.game.ZiGameScreen
import app.tinks.tink.zi.game.ZiGameUiState
import app.tinks.tink.zi.game.ZiMissedChar
import app.tinks.tink.zi.game.ZiVoiceModelState
import com.android.tools.screenshot.PreviewTest
import kotlinx.datetime.LocalDate

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun ZiDashboardPreview() {
    TinkTheme(dynamicColor = false) {
        Surface {
            ZiDashboard(
                uiState = ZiUiState(
                    isLoading = false,
                    showDialog = false,
                    learntZiNum = 126,
                    reviewList = listOf("春", "山", "书", "云", "光", "月").map {
                        Zi(it, LocalDate(2026, 1, 1), 2)
                    },
                ),
                written = WrittenZiListState(listOf("土", "山"), isLoading = false),
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun ZiHandwritingCandidatePreview() {
    TinkTheme(dynamicColor = false) {
        Surface {
            ZiHandwritingScreen(
                state = HandwritingState(
                    model = InkModelState.Ready,
                    candidates = listOf("土", "士", "王"),
                    queuedCharacters = listOf("山", "木", "水", "火"),
                ),
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun ZiGameLobbyPreview() {
    TinkTheme(dynamicColor = false) {
        ZiGameScreen(
            state = ZiGameUiState(
                phase = ZiGamePhase.Lobby,
                selectedStage = ZiGameLevels.stageForNumber(3),
                highestUnlockedStage = 10,
                stageStars = mapOf(1 to 3, 2 to 2, 3 to 3),
                bestScore = 1850,
                readablePoolSize = 128,
                totalCharsInStage = 20,
                isLoadingPool = false,
                hasMicPermission = true,
                modelState = ZiVoiceModelState.Ready,
            ),
        )
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun ZiGamePlayingPreview() {
    TinkTheme(dynamicColor = false) {
        ZiGameScreen(
            state = ZiGameUiState(
                phase = ZiGamePhase.Playing,
                selectedStage = ZiGameLevels.stageForNumber(6),
                totalCharsInStage = 20,
                completedCount = 4,
                hitCount = 4,
                score = 460,
                combo = 4,
                isListening = true,
                micLevel = 0.55f,
                currentTile = ZiFallingTile(zi = "木", pinyin = "mù", xFraction = 0.5f, yFraction = 0.42f),
            ),
        )
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun ZiGameResultPreview() {
    TinkTheme(dynamicColor = false) {
        ZiGameScreen(
            state = ZiGameUiState(
                phase = ZiGamePhase.Result,
                selectedStage = ZiGameLevels.stageForNumber(9),
                highestUnlockedStage = 10,
                newlyUnlockedStage = ZiGameLevels.stageForNumber(10),
                totalCharsInStage = 20,
                completedCount = 20,
                hitCount = 18,
                score = 1920,
                maxCombo = 9,
                missedChars = listOf(
                    ZiMissedChar("森", "sēn", selectedForReview = true),
                    ZiMissedChar("桥", "qiáo", selectedForReview = true),
                ),
            ),
        )
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun EnglishLettersHubPreview() {
    val progress = ENGLISH_ALPHABET.associateWith { ch ->
        when {
            ch in setOf('G', 'Q', 'W') -> EnglishLetterProgress(ch, needsReview = true)
            ch <= 'J' -> EnglishLetterProgress(ch, readCount = 3, writeCount = 2)
            ch <= 'O' -> EnglishLetterProgress(ch, readCount = 1, writeCount = 0)
            else -> EnglishLetterProgress(ch)
        }
    }
    TinkTheme(dynamicColor = false) {
        Surface {
            EnglishLettersHubScreen(snapshot = EnglishLettersSnapshot(progress = progress))
        }
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun EnglishReadPreview() {
    TinkTheme(dynamicColor = false) {
        Surface {
            EnglishReadScreen(
                state = EnglishReadUiState(
                    currentLetter = 'B',
                    showLowercase = true,
                    caseMode = EnglishReadCaseMode.MixedSingle,
                    sessionHitCount = 4,
                    masteredCount = 15,
                    hasMicPermission = true,
                    modelState = EnglishVoiceModelState.Ready,
                    isListening = true,
                    micLevel = 0.45f,
                ),
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun EnglishWritePreview() {
    TinkTheme(dynamicColor = false) {
        Surface {
            EnglishWriteScreen(
                state = EnglishWriteUiState(
                    targetLetter = 'G',
                    caseMode = EnglishWriteCaseMode.AnyCase,
                    showPeekHint = true,
                    modelState = EnglishInkModelState.Ready,
                    sessionHitCount = 3,
                    masteredCount = 12,
                ),
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun EnglishMissileGamePlayingPreview() {
    TinkTheme(dynamicColor = false) {
        EnglishMissileGameScreen(
            state = EnglishMissileGameUiState(
                phase = EnglishGamePhase.Playing,
                selectedStage = EnglishGameLevels.stageForNumber(4),
                totalLettersInStage = 26,
                completedCount = 6,
                hitCount = 6,
                score = 740,
                combo = 4,
                isListening = true,
                micLevel = 0.6f,
                currentTile = EnglishFallingTile(
                    letter = 'M',
                    displayText = "M",
                    xFraction = 0.58f,
                    yFraction = 0.28f,
                    locked = true,
                ),
                activeMissile = EnglishMissile(
                    startX = 0.5f,
                    startY = 0.90f,
                    targetX = 0.58f,
                    targetY = 0.28f,
                    progress = 0.55f,
                    targetLetter = 'M',
                    trail = listOf(
                        EnglishMissileTrailDot(0.51f, 0.78f, 0.14f),
                        EnglishMissileTrailDot(0.53f, 0.66f, 0.18f),
                        EnglishMissileTrailDot(0.55f, 0.54f, 0.22f),
                    ),
                ),
                feedbackBanner = "锁定字母 M！导弹发射！",
                feedbackKind = EnglishGameFeedbackKind.MissileFired,
            ),
        )
    }
}
