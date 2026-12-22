package app.tinks.tink.speaking

import android.app.Application
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.tinks.tink.ui.theme.TinkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class SpeakingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val sampleFingerprint = TargetProsodyFingerprint(
        contour64 = List(64) { i -> kotlin.math.sin(i / 8.0) * 2.5 },
        energyContour64 = List(64) { 0.0 },
    )

    private val sampleSentence = SpeakingSentenceItem(
        id = "sr-01",
        packId = "shopping-returns",
        order = 1,
        text = "Do you happen to have this jacket in a medium?",
        chineseMeaning = "请问这件夹克有中号的吗？",
        prosodyFocus = "重读 jacket 和 medium，句尾自然上扬。",
        voiceName = "Andrew (US Male)",
        audioFilename = "sr-01.m4a",
        fingerprint = sampleFingerprint,
    )

    private val samplePack = SpeakingPack(
        id = "shopping-returns",
        title = "Shopping & Returns · 购物与退换货",
        subtitle = "尺码询问、试穿、退换货与折扣沟通",
        categoryBadge = "Shopping",
        sentences = listOf(sampleSentence),
    )

    @Test
    fun practiceTabUsesIconOnlySettingsButtonMaleVoiceAndActionControls() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                SpeakingScreen(
                    state = SpeakingUiState(
                        isLoading = false,
                        selectedTab = SpeakingTab.Practice,
                        packs = listOf(samplePack),
                        selectedPackId = samplePack.id,
                        activeSentences = samplePack.sentences,
                        currentIndex = 0,
                        passThreshold = 80,
                    ),
                    onSetSettingsSheetOpen = { actions += "settings:$it" },
                    onToggleLoop = { actions += "toggle" },
                    onPreviewSentence = { actions += "preview" },
                    onSkipNext = { actions += "next" },
                    onSelectTab = { actions += "tab:${it.name}" },
                )
            }
        }

        // Top-right settings button must be icon-only (no ">=80分" text label)
        assertEquals(0, compose.onAllNodesWithText("≥80分").fetchSemanticsNodes().size)
        compose.onNodeWithText("Andrew (US Male)").assertExists()
        compose.onNodeWithText(sampleSentence.text).assertExists()

        compose.onNodeWithTag("speaking_settings_button").performClick()
        compose.onNodeWithTag("speaking_practice_list")
            .performScrollToNode(hasTestTag("speaking_toggle_loop_button"))
        compose.onNodeWithTag("speaking_toggle_loop_button").performClick()
        compose.onNodeWithTag("speaking_practice_list")
            .performScrollToNode(hasTestTag("speaking_preview_button"))
        compose.onNodeWithTag("speaking_preview_button").performClick()
        compose.onNodeWithTag("speaking_next_button").performClick()
        compose.onNodeWithTag("speaking_nav_scenarios").performClick()

        assertEquals(
            listOf("settings:true", "toggle", "preview", "next", "tab:Scenarios"),
            actions,
        )
    }

    @Test
    fun settingsBottomSheetUpdatesPassThresholdAndVoiceHints() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                SpeakingScreen(
                    state = SpeakingUiState(
                        isLoading = false,
                        selectedTab = SpeakingTab.Practice,
                        packs = listOf(samplePack),
                        selectedPackId = samplePack.id,
                        activeSentences = samplePack.sentences,
                        isSettingsSheetOpen = true,
                        passThreshold = 80,
                        voiceHintsEnabled = true,
                    ),
                    onUpdatePassThreshold = { actions += "threshold:$it" },
                    onUpdateVoiceHints = { actions += "hints:$it" },
                )
            }
        }

        compose.onNodeWithTag("speaking_threshold_85").performClick()
        compose.onNodeWithTag("speaking_voice_hints_switch").performClick()
        assertEquals(listOf("threshold:85", "hints:false"), actions)
    }

    @Test
    fun scenariosReviewAndDetailScreensExposeNavigationAndReviewActions() {
        val actions = mutableListOf<String>()
        val reviewItem = ReviewBookmarkedItem(
            sentence = sampleSentence,
            bestScore = 71,
            latestResult = ProsodyEvaluationResult(
                sentenceId = sampleSentence.id,
                overallScore = 71,
                passed = false,
                passThreshold = 80,
                dimensions = ProsodyDimensionScores(78, 64, 72, 74),
                completenessRatio = 1.0,
                recognizedText = sampleSentence.text,
                words = emptyList(),
                targetContour64 = sampleFingerprint.contour64,
                userContour64 = sampleFingerprint.contour64,
                voiceCoachTip = "More word stress.",
                detailedFeedback = listOf("重音不足：关键词 \"medium\" 需要更明显的音高抬升。"),
            ),
            attemptsCount = 3,
        )

        compose.setContent {
            TinkTheme(dynamicColor = false) {
                SpeakingScreen(
                    state = SpeakingUiState(
                        isLoading = false,
                        selectedTab = SpeakingTab.Review,
                        packs = listOf(samplePack),
                        selectedPackId = samplePack.id,
                        activeSentences = samplePack.sentences,
                        reviewItems = listOf(reviewItem),
                    ),
                    onStartReviewLoop = { actions += "start_review" },
                    onRemoveReviewItem = { actions += "remove:$it" },
                )
            }
        }

        compose.onNodeWithTag("speaking_start_review_loop_button").performClick()
        compose.onNodeWithTag("speaking_remove_review_sr-01").performClick()
        assertEquals(listOf("start_review", "remove:sr-01"), actions)
    }

    @Test
    fun scenarioDetailScreenSupportsResumeAndBack() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                SpeakingScenarioDetailScreen(
                    pack = samplePack,
                    bestScores = mapOf("sr-01" to 89),
                    passThreshold = 80,
                    resumeIndex = 0,
                    onBack = { actions += "back" },
                    onStartFromResume = { actions += "resume" },
                    onSelectSentence = { actions += "pick:${it.id}" },
                )
            }
        }

        compose.onNodeWithTag("speaking_scenario_resume_button").performClick()
        compose.onNodeWithTag("top_bar_back_button").performClick()
        assertEquals(listOf("resume", "back"), actions)
    }
}
