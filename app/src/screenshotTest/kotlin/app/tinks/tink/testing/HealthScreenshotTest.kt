package app.tinks.tink.testing

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.tinks.tink.health.ExercisePhase
import app.tinks.tink.health.HealthDietLog
import app.tinks.tink.health.HealthExerciseLog
import app.tinks.tink.health.HealthExerciseSettings
import app.tinks.tink.health.HealthScreen
import app.tinks.tink.health.HealthTab
import app.tinks.tink.health.HealthUiState
import app.tinks.tink.ui.theme.TinkTheme
import app.tinks.tink.weight.TrendChartCardUiState
import app.tinks.tink.weight.WeightControlCardUiState
import app.tinks.tink.weight.WeightUiState
import com.android.tools.screenshot.PreviewTest
import java.time.LocalDate

private fun sampleHealthWeightState(): WeightUiState = WeightUiState(
    isLoading = false,
    weightControlCardUiState = WeightControlCardUiState(
        isTodayRecorded = true,
        lastDateText = "2026-12-14",
        showConfirm = false,
        newWeight = 141.2,
    ),
    trendChartCardUiState = TrendChartCardUiState(0, emptyList()),
    allWeights = emptyList(),
)

private fun sampleHealthUiState(tab: HealthTab): HealthUiState {
    val today = LocalDate.of(2026, 12, 14)
    return HealthUiState(
        selectedTab = tab,
        today = today,
        settings = HealthExerciseSettings(setOf(1, 3, 5), ExercisePhase.Progression),
        exerciseLogsByDate = mapOf(
            today.minusDays(3) to HealthExerciseLog(today.minusDays(3), ExercisePhase.Progression, 4),
            today.minusDays(5) to HealthExerciseLog(today.minusDays(5), ExercisePhase.Progression, 3),
            today.minusDays(7) to HealthExerciseLog(today.minusDays(7), ExercisePhase.Progression, 4),
        ),
        dietLogsByDate = mapOf(
            today.minusDays(6) to HealthDietLog(today.minusDays(6), listOf("饮料")),
        ),
        selectedRounds = 3,
    )
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun HealthOverviewScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        HealthScreen(
            healthState = sampleHealthUiState(HealthTab.Overview),
            weightState = sampleHealthWeightState(),
        )
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun HealthExerciseScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        HealthScreen(
            healthState = sampleHealthUiState(HealthTab.Exercise),
            weightState = sampleHealthWeightState(),
        )
    }
}

@PreviewTest
@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
fun HealthDietScreenshotPreview() {
    TinkTheme(dynamicColor = false) {
        HealthScreen(
            healthState = sampleHealthUiState(HealthTab.Diet),
            weightState = sampleHealthWeightState(),
        )
    }
}
