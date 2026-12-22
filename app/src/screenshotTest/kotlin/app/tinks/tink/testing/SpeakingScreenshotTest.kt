package app.tinks.tink.testing

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.tinks.tink.speaking.PitchMovement
import app.tinks.tink.speaking.ProsodyDimensionScores
import app.tinks.tink.speaking.ProsodyEvaluationResult
import app.tinks.tink.speaking.ReviewBookmarkedItem
import app.tinks.tink.speaking.SpeakingPack
import app.tinks.tink.speaking.SpeakingScreen
import app.tinks.tink.speaking.SpeakingSentenceItem
import app.tinks.tink.speaking.SpeakingTab
import app.tinks.tink.speaking.SpeakingUiState
import app.tinks.tink.speaking.TargetProsodyFingerprint
import app.tinks.tink.speaking.WordDiagnosticIssue
import app.tinks.tink.speaking.WordEvaluationResult
import app.tinks.tink.ui.theme.TinkTheme
import com.android.tools.screenshot.PreviewTest
import kotlin.math.sin

private fun sampleSpeakingState(tab: SpeakingTab): SpeakingUiState {
    val targetContour = List(64) { i -> sin(i / 7.5) * 3.1 }
    val userContour = List(64) { i -> sin((i - 1.5) / 7.5) * 2.8 }
    val fp = TargetProsodyFingerprint(contour64 = targetContour, energyContour64 = List(64) { 0.0 })
    val s1 = SpeakingSentenceItem(
        id = "sr-01",
        packId = "shopping-returns",
        order = 1,
        text = "Do you happen to have this jacket in a medium?",
        chineseMeaning = "请问这件夹克有中号的吗？",
        prosodyFocus = "重读 jacket 和 medium，句尾自然升调询问。",
        voiceName = "Andrew (US Male)",
        audioFilename = "sr-01.m4a",
        fingerprint = fp,
    )
    val pack1 = SpeakingPack(
        id = "shopping-returns",
        title = "Shopping & Returns · 购物与退换货",
        subtitle = "尺码询问、试穿、退换货与折扣沟通",
        categoryBadge = "Shopping",
        sentences = List(50) { idx -> s1.copy(id = "sr-${idx + 1}", order = idx + 1) },
    )
    val pack2 = SpeakingPack(
        id = "work-standups",
        title = "Work Standups · 职场站会与项目同步",
        subtitle = "敏捷站会、进度对齐、排期与跨组协作",
        categoryBadge = "Work",
        sentences = List(50) { idx -> s1.copy(id = "ws-${idx + 1}", packId = "work-standups", order = idx + 1, voiceName = "Brian (US Male)") },
    )
    val evalResult = ProsodyEvaluationResult(
        sentenceId = "sr-01",
        overallScore = 86,
        passed = true,
        passThreshold = 80,
        dimensions = ProsodyDimensionScores(intonation = 89, stress = 84, rhythm = 87, timing = 83),
        completenessRatio = 1.0,
        recognizedText = s1.text,
        words = listOf(
            WordEvaluationResult(0, "Do", 0.3, 0.3, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(1, "you", 0.25, 0.25, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(2, "happen", 0.65, 0.62, 1.0, 0.0, 0.0, PitchMovement.PEAK, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(3, "to", 0.2, 0.2, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(4, "have", 0.5, 0.5, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(5, "this", 0.35, 0.35, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(6, "jacket", 0.92, 0.88, 1.0, 0.0, 0.0, PitchMovement.PEAK, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(7, "in", 0.2, 0.2, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(8, "a", 0.18, 0.18, 1.0, 0.0, 0.0, PitchMovement.FLAT, WordDiagnosticIssue.GOOD),
            WordEvaluationResult(9, "medium?", 0.95, 0.91, 1.0, 0.0, 0.0, PitchMovement.RISING, WordDiagnosticIssue.GOOD),
        ),
        targetContour64 = targetContour,
        userContour64 = userContour,
        voiceCoachTip = "Nice!",
        detailedFeedback = listOf("语调走势（89）与重音节奏（84）已贴近示范音。"),
        evaluatedAtEpochMs = 0L,
    )
    val reviewItem = ReviewBookmarkedItem(
        sentence = s1.copy(
            id = "ws-03",
            packId = "work-standups",
            text = "I'm still waiting on the API spec from the platform team.",
            chineseMeaning = "我还在等平台组那边的接口文档。",
            voiceName = "Brian (US Male)",
        ),
        bestScore = 72,
        latestResult = evalResult.copy(
            sentenceId = "ws-03",
            overallScore = 72,
            passed = false,
            dimensions = ProsodyDimensionScores(79, 64, 71, 75),
            detailedFeedback = listOf("重音不足：关键词 \"API\" 与 \"platform\" 需要更明显的音高抬升。"),
        ),
        attemptsCount = 3,
    )

    return SpeakingUiState(
        isLoading = false,
        selectedTab = tab,
        packs = listOf(pack1, pack2),
        selectedPackId = "shopping-returns",
        activeSentences = pack1.sentences,
        currentIndex = 11,
        passThreshold = 80,
        latestResult = evalResult.copy(sentenceId = "sr-12"),
        bestScores = mapOf("sr-12" to 86),
        completedSentenceIds = (1..12).map { "sr-$it" }.toSet(),
        lastIndexByPackId = mapOf("shopping-returns" to 11, "work-standups" to 2),
        reviewItems = listOf(reviewItem),
    )
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun SpeakingPracticeScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        SpeakingScreen(state = sampleSpeakingState(SpeakingTab.Practice))
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun SpeakingScenariosScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        SpeakingScreen(state = sampleSpeakingState(SpeakingTab.Scenarios))
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun SpeakingReviewScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        SpeakingScreen(state = sampleSpeakingState(SpeakingTab.Review))
    }
}
