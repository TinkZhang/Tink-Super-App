package app.tinks.tink.health

import java.time.LocalDate

enum class HealthTab(val label: String, val testTag: String) {
    Overview("总览", "health_nav_overview"),
    Exercise("运动", "health_nav_exercise"),
    Diet("饮食", "health_nav_diet"),
    Weight("体重", "health_nav_weight"),
}

enum class ExercisePhase(
    val apiValue: String,
    val shortLabel: String,
    val weeksLabel: String,
    val maxRounds: Int,
    val squatReps: String,
    val pushupReps: String,
    val plankDuration: String,
    val moveRest: String,
    val roundRest: String,
) {
    Adaptation(
        apiValue = "adaptation",
        shortLabel = "适应期",
        weeksLabel = "1–4周",
        maxRounds = 3,
        squatReps = "12–15",
        pushupReps = "8–10",
        plankDuration = "20–30s",
        moveRest = "30s",
        roundRest = "90s",
    ),
    Progression(
        apiValue = "progression",
        shortLabel = "进阶期",
        weeksLabel = "5–12周",
        maxRounds = 4,
        squatReps = "15–20",
        pushupReps = "10–15",
        plankDuration = "40–45s",
        moveRest = "20s",
        roundRest = "60–90s",
    ),
    Intensification(
        apiValue = "intensification",
        shortLabel = "强化期",
        weeksLabel = "3月+",
        maxRounds = 4,
        squatReps = "20–25",
        pushupReps = "15–20",
        plankDuration = "60s",
        moveRest = "15–20s",
        roundRest = "60s",
    );

    companion object {
        fun fromApiValue(raw: String?): ExercisePhase =
            entries.firstOrNull { it.apiValue.equals(raw, ignoreCase = true) } ?: Adaptation
    }
}

data class HealthExerciseSettings(
    val weekdays: Set<Int> = setOf(1, 3, 5),
    val phase: ExercisePhase = ExercisePhase.Adaptation,
)

data class HealthExerciseLog(
    val date: LocalDate,
    val phase: ExercisePhase,
    val rounds: Int,
)

data class HealthDietLog(
    val date: LocalDate,
    val tags: List<String> = emptyList(),
)

data class HealthSummary(
    val settings: HealthExerciseSettings = HealthExerciseSettings(),
    val exerciseLogs: List<HealthExerciseLog> = emptyList(),
    val dietLogs: List<HealthDietLog> = emptyList(),
)

val HEALTH_WEEKDAY_LABELS: List<Pair<Int, String>> = listOf(
    1 to "一",
    2 to "二",
    3 to "三",
    4 to "四",
    5 to "五",
    6 to "六",
    7 to "日",
)

val HEALTH_DIET_QUICK_TAGS: List<String> = listOf("饮料", "油炸", "甜品", "夜宵")

fun calculateCleanDietStreak(
    failedDates: Set<LocalDate>,
    today: LocalDate,
    windowStart: LocalDate = LocalDate.of(today.year, 1, 1),
): Int {
    if (today in failedDates) return 0
    var cursor = today
    var streak = 0
    while (!cursor.isBefore(windowStart)) {
        if (cursor in failedDates) break
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

fun countDietFailsInRecentDays(
    failedDates: Set<LocalDate>,
    today: LocalDate,
    days: Int = 30,
): Int {
    val start = today.minusDays((days - 1).coerceAtLeast(0).toLong())
    return failedDates.count { !it.isBefore(start) && !it.isAfter(today) }
}

fun calculateDietPassRatePercent(
    failedDates: Set<LocalDate>,
    today: LocalDate,
    days: Int = 30,
): Int {
    if (days <= 0) return 100
    val fails = countDietFailsInRecentDays(failedDates, today, days)
    return (((days - fails).coerceAtLeast(0) * 100f) / days).toInt()
}
