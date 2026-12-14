package app.tinks.tink.health

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.tinks.tink.ui.theme.TinkTheme
import app.tinks.tink.weight.TrendChartCardUiState
import app.tinks.tink.weight.WeightControlCardUiState
import app.tinks.tink.weight.WeightUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class HealthScreenTest {
    @get:Rule val compose = createComposeRule()

    private val emptyWeightState = WeightUiState(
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

    @Test
    fun overviewTabExposesQuickCheckInAndNavigation() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                HealthScreen(
                    healthState = HealthUiState(
                        selectedTab = HealthTab.Overview,
                        today = LocalDate.of(2026, 12, 14),
                        settings = HealthExerciseSettings(setOf(1, 3, 5), ExercisePhase.Progression),
                    ),
                    weightState = emptyWeightState,
                    onSelectTab = { actions += "tab:${it.name}" },
                    onToggleExerciseDone = { actions += "ex_done" },
                    onToggleDietFailed = { actions += "diet_fail" },
                )
            }
        }
        compose.onNodeWithTag("health_overview_exercise_done").performClick()
        compose.onNodeWithTag("health_overview_diet_toggle").performClick()
        compose.onNodeWithTag("health_nav_exercise").performClick()
        assertEquals(listOf("ex_done", "diet_fail", "tab:Exercise"), actions)
    }

    @Test
    fun exerciseTabControlsWeekdaysPhasesRoundsAndInfoSheet() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                HealthScreen(
                    healthState = HealthUiState(
                        selectedTab = HealthTab.Exercise,
                        today = LocalDate.of(2026, 12, 14),
                        settings = HealthExerciseSettings(setOf(1, 3, 5), ExercisePhase.Progression),
                        selectedRounds = 3,
                    ),
                    weightState = emptyWeightState,
                    onToggleWeekday = { actions += "day:$it" },
                    onSelectPhase = { actions += "phase:${it.apiValue}" },
                    onSelectRounds = { actions += "round:$it" },
                    onToggleExerciseDone = { actions += "done" },
                    onSetPhaseInfoSheet = { actions += "info:$it" },
                )
            }
        }
        compose.onNodeWithTag("health_weekday_2").performClick()
        compose.onNodeWithTag("health_phase_intensification").performClick()
        compose.onNodeWithTag("health_round_4").performClick()
        compose.onNodeWithTag("health_exercise_done_button").performClick()
        compose.onNodeWithTag("health_phase_info_button").performClick()
        assertEquals(listOf("day:2", "phase:intensification", "round:4", "done", "info:true"), actions)
    }

    @Test
    fun dietTabMarksFailureAndQuickTags() {
        val actions = mutableListOf<String>()
        compose.setContent {
            TinkTheme(dynamicColor = false) {
                HealthScreen(
                    healthState = HealthUiState(
                        selectedTab = HealthTab.Diet,
                        today = LocalDate.of(2026, 12, 14),
                    ),
                    weightState = emptyWeightState,
                    onToggleDietFailed = { actions += "fail" },
                    onToggleDietTag = { actions += "tag:$it" },
                )
            }
        }
        compose.onNodeWithText("今日破戒").assertExists()
        compose.onNodeWithTag("health_diet_fail_button").performClick()
        compose.onNodeWithTag("health_diet_tag_饮料").performClick()
        assertEquals(listOf("fail", "tag:饮料"), actions)
    }
}
