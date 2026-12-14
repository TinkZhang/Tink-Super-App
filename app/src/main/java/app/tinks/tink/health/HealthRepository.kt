package app.tinks.tink.health

import app.tinks.tink.network.ApiResult
import app.tinks.tink.network.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class HealthRepository @Inject constructor(
    private val api: HealthApi,
) {
    open fun getSummary(year: Int? = null): Flow<ApiResult<HealthSummary>> = flow {
        emit(ApiResult.Loading)
        emit(safeApiCall { api.getSummary(year = year).toDomain() })
    }.flowOn(Dispatchers.IO)

    open fun updateExerciseSettings(
        weekdays: Set<Int>,
        phase: ExercisePhase,
    ): Flow<ApiResult<HealthExerciseSettings>> = flow {
        emit(ApiResult.Loading)
        val sortedDays = weekdays.filter { it in 1..7 }.sorted().ifEmpty { listOf(1, 3, 5) }
        emit(
            safeApiCall {
                api.updateExerciseSettings(
                    HealthExerciseSettingsUpdateRequest(
                        weekdays = sortedDays,
                        phase = phase.apiValue,
                    ),
                ).toDomain()
            },
        )
    }.flowOn(Dispatchers.IO)

    open fun upsertExerciseLog(
        date: LocalDate,
        phase: ExercisePhase,
        rounds: Int,
    ): Flow<ApiResult<HealthExerciseLog>> = flow {
        emit(ApiResult.Loading)
        emit(
            safeApiCall {
                val dto = api.upsertExerciseLog(
                    logDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    payload = HealthExerciseLogUpsertRequest(
                        phase = phase.apiValue,
                        rounds = rounds.coerceIn(1, 10),
                    ),
                )
                dto.toDomain() ?: HealthExerciseLog(date = date, phase = phase, rounds = rounds)
            },
        )
    }.flowOn(Dispatchers.IO)

    open fun deleteExerciseLog(date: LocalDate): Flow<ApiResult<Unit>> = flow {
        emit(ApiResult.Loading)
        emit(
            safeApiCall {
                api.deleteExerciseLog(logDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE))
            },
        )
    }.flowOn(Dispatchers.IO)

    open fun upsertDietLog(
        date: LocalDate,
        tags: List<String>,
    ): Flow<ApiResult<HealthDietLog>> = flow {
        emit(ApiResult.Loading)
        emit(
            safeApiCall {
                val dto = api.upsertDietLog(
                    logDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    payload = HealthDietLogUpsertRequest(tags = tags),
                )
                dto.toDomain() ?: HealthDietLog(date = date, tags = tags)
            },
        )
    }.flowOn(Dispatchers.IO)

    open fun deleteDietLog(date: LocalDate): Flow<ApiResult<Unit>> = flow {
        emit(ApiResult.Loading)
        emit(
            safeApiCall {
                api.deleteDietLog(logDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE))
            },
        )
    }.flowOn(Dispatchers.IO)
}
