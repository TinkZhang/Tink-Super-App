package app.tinks.tink.health

import app.tinks.tink.network.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

private class FakeHealthApi : HealthApi {
    override suspend fun getSummary(year: Int?): HealthSummaryDto = HealthSummaryDto()
    override suspend fun updateExerciseSettings(payload: HealthExerciseSettingsUpdateRequest): HealthExerciseSettingsDto =
        HealthExerciseSettingsDto(payload.weekdays, payload.phase)
    override suspend fun upsertExerciseLog(logDate: String, payload: HealthExerciseLogUpsertRequest): HealthExerciseLogDto =
        HealthExerciseLogDto(logDate, payload.phase, payload.rounds)
    override suspend fun deleteExerciseLog(logDate: String) = Unit
    override suspend fun upsertDietLog(logDate: String, payload: HealthDietLogUpsertRequest): HealthDietLogDto =
        HealthDietLogDto(logDate, "failed", payload.tags)
    override suspend fun deleteDietLog(logDate: String) = Unit
}

private class FakeHealthRepository(
    var summaryResult: ApiResult<HealthSummary> = ApiResult.Success(HealthSummary()),
    var failNextMutation: Boolean = false,
) : HealthRepository(FakeHealthApi()) {
    override fun getSummary(year: Int?): Flow<ApiResult<HealthSummary>> = flowOf(summaryResult)

    override fun updateExerciseSettings(
        weekdays: Set<Int>,
        phase: ExercisePhase,
    ): Flow<ApiResult<HealthExerciseSettings>> = if (failNextMutation) {
        failNextMutation = false
        flowOf(ApiResult.Error(RuntimeException("boom")))
    } else {
        flowOf(ApiResult.Success(HealthExerciseSettings(weekdays, phase)))
    }

    override fun upsertExerciseLog(
        date: LocalDate,
        phase: ExercisePhase,
        rounds: Int,
    ): Flow<ApiResult<HealthExerciseLog>> = if (failNextMutation) {
        failNextMutation = false
        flowOf(ApiResult.Error(RuntimeException("boom")))
    } else {
        flowOf(ApiResult.Success(HealthExerciseLog(date, phase, rounds)))
    }

    override fun deleteExerciseLog(date: LocalDate): Flow<ApiResult<Unit>> = flowOf(ApiResult.Success(Unit))

    override fun upsertDietLog(
        date: LocalDate,
        tags: List<String>,
    ): Flow<ApiResult<HealthDietLog>> = flowOf(ApiResult.Success(HealthDietLog(date, tags)))

    override fun deleteDietLog(date: LocalDate): Flow<ApiResult<Unit>> = flowOf(ApiResult.Success(Unit))
}

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun togglesWeekdaysPhaseExerciseAndDietFailure() = runTest {
        val repo = FakeHealthRepository(
            summaryResult = ApiResult.Success(
                HealthSummary(
                    settings = HealthExerciseSettings(setOf(1, 3, 5), ExercisePhase.Progression),
                ),
            ),
        )
        val vm = HealthViewModel(repo)
        advanceUntilIdle()

        assertEquals(setOf(1, 3, 5), vm.uiState.value.settings.weekdays)
        assertEquals(ExercisePhase.Progression, vm.uiState.value.settings.phase)

        // Toggle weekday 6 on
        vm.toggleWeekday(6)
        advanceUntilIdle()
        assertEquals(setOf(1, 3, 5, 6), vm.uiState.value.settings.weekdays)

        // Mark today exercise done
        assertFalse(vm.uiState.value.isTodayExerciseDone)
        vm.toggleTodayExerciseDone()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isTodayExerciseDone)
        assertEquals(4, vm.uiState.value.todayExerciseLog?.rounds)

        // Undo exercise done
        vm.toggleTodayExerciseDone()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isTodayExerciseDone)

        // Mark diet failed with a quick tag
        assertFalse(vm.uiState.value.isTodayDietFailed)
        vm.toggleDietTag("饮料")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isTodayDietFailed)
        assertEquals(setOf("饮料"), vm.uiState.value.todayDietTags)

        // Undo diet failure
        vm.toggleTodayDietFailed()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isTodayDietFailed)
    }

    @Test
    fun rollsBackOptimisticExerciseLogWhenApiFails() = runTest {
        val repo = FakeHealthRepository()
        val vm = HealthViewModel(repo)
        advanceUntilIdle()

        repo.failNextMutation = true
        vm.toggleTodayExerciseDone()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isTodayExerciseDone)
    }
}
