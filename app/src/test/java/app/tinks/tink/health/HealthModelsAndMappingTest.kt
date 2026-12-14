package app.tinks.tink.health

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HealthModelsAndMappingTest {

    @Test
    fun summaryDtoMapsToDomainSortedAndNormalized() {
        val dto = HealthSummaryDto(
            settings = HealthExerciseSettingsDto(weekdays = listOf(5, 1, 3, 99), phase = "progression"),
            exerciseLogs = listOf(
                HealthExerciseLogDto(date = "2026-12-10", phase = "adaptation", rounds = 3),
                HealthExerciseLogDto(date = "2026-12-14", phase = "progression", rounds = 4),
                HealthExerciseLogDto(date = "invalid-date", phase = "progression", rounds = 3),
            ),
            dietLogs = listOf(
                HealthDietLogDto(date = "2026-12-12", status = "failed", tags = listOf(" 饮料 ", "", "饮料", "夜宵")),
            ),
        )

        val domain = dto.toDomain()
        assertEquals(setOf(1, 3, 5), domain.settings.weekdays)
        assertEquals(ExercisePhase.Progression, domain.settings.phase)
        assertEquals(2, domain.exerciseLogs.size)
        assertEquals(LocalDate.of(2026, 12, 14), domain.exerciseLogs.first().date)
        assertEquals(listOf("饮料", "夜宵"), domain.dietLogs.single().tags)
    }

    @Test
    fun dietStreakAndPassRateCalculateAccurately() {
        val today = LocalDate.of(2026, 12, 14)
        val failed = setOf(
            today.minusDays(6),
            today.minusDays(15),
            today.minusDays(25),
        )
        assertEquals(6, calculateCleanDietStreak(failed, today))
        assertEquals(3, countDietFailsInRecentDays(failed, today, days = 30))
        assertEquals(90, calculateDietPassRatePercent(failed, today, days = 30))

        // Failing today resets clean streak to 0
        assertEquals(0, calculateCleanDietStreak(failed + today, today))
    }

    @Test
    fun exercisePhaseSpecsMatchTrainingPlan() {
        assertEquals(3, ExercisePhase.Adaptation.maxRounds)
        assertEquals("12–15", ExercisePhase.Adaptation.squatReps)
        assertEquals("10–15", ExercisePhase.Progression.pushupReps)
        assertEquals("40–45s", ExercisePhase.Progression.plankDuration)
        assertEquals(4, ExercisePhase.Intensification.maxRounds)
        assertEquals("60s", ExercisePhase.Intensification.plankDuration)
    }
}
