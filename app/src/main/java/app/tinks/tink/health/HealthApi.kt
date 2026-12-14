package app.tinks.tink.health

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.time.LocalDate

interface HealthApi {
    @GET("health/summary")
    suspend fun getSummary(
        @Query("year") year: Int? = null,
    ): HealthSummaryDto

    @PUT("health/exercise/settings")
    suspend fun updateExerciseSettings(
        @Body payload: HealthExerciseSettingsUpdateRequest,
    ): HealthExerciseSettingsDto

    @PUT("health/exercise/logs/{logDate}")
    suspend fun upsertExerciseLog(
        @Path("logDate") logDate: String,
        @Body payload: HealthExerciseLogUpsertRequest,
    ): HealthExerciseLogDto

    @DELETE("health/exercise/logs/{logDate}")
    suspend fun deleteExerciseLog(
        @Path("logDate") logDate: String,
    )

    @PUT("health/diet/logs/{logDate}")
    suspend fun upsertDietLog(
        @Path("logDate") logDate: String,
        @Body payload: HealthDietLogUpsertRequest,
    ): HealthDietLogDto

    @DELETE("health/diet/logs/{logDate}")
    suspend fun deleteDietLog(
        @Path("logDate") logDate: String,
    )
}

@Serializable
data class HealthExerciseSettingsDto(
    val weekdays: List<Int> = listOf(1, 3, 5),
    val phase: String = "adaptation",
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class HealthExerciseSettingsUpdateRequest(
    val weekdays: List<Int>,
    val phase: String,
)

@Serializable
data class HealthExerciseLogDto(
    val date: String,
    val phase: String = "adaptation",
    val rounds: Int = 3,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class HealthExerciseLogUpsertRequest(
    val phase: String,
    val rounds: Int,
)

@Serializable
data class HealthDietLogDto(
    val date: String,
    val status: String = "failed",
    val tags: List<String> = emptyList(),
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class HealthDietLogUpsertRequest(
    val tags: List<String>,
)

@Serializable
data class HealthSummaryDto(
    val settings: HealthExerciseSettingsDto = HealthExerciseSettingsDto(),
    @SerialName("exercise_logs")
    val exerciseLogs: List<HealthExerciseLogDto> = emptyList(),
    @SerialName("diet_logs")
    val dietLogs: List<HealthDietLogDto> = emptyList(),
)

fun HealthExerciseSettingsDto.toDomain(): HealthExerciseSettings = HealthExerciseSettings(
    weekdays = weekdays.filter { it in 1..7 }.toSet().ifEmpty { setOf(1, 3, 5) },
    phase = ExercisePhase.fromApiValue(phase),
)

fun HealthExerciseLogDto.toDomain(): HealthExerciseLog? =
    runCatching { LocalDate.parse(date) }.getOrNull()?.let { parsedDate ->
        HealthExerciseLog(
            date = parsedDate,
            phase = ExercisePhase.fromApiValue(phase),
            rounds = rounds.coerceIn(1, 10),
        )
    }

fun HealthDietLogDto.toDomain(): HealthDietLog? =
    runCatching { LocalDate.parse(date) }.getOrNull()?.let { parsedDate ->
        HealthDietLog(
            date = parsedDate,
            tags = tags.map(String::trim).filter(String::isNotEmpty).distinct(),
        )
    }

fun HealthSummaryDto.toDomain(): HealthSummary = HealthSummary(
    settings = settings.toDomain(),
    exerciseLogs = exerciseLogs.mapNotNull { it.toDomain() }.sortedByDescending { it.date },
    dietLogs = dietLogs.mapNotNull { it.toDomain() }.sortedByDescending { it.date },
)
