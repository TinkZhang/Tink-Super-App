package app.tinks.tink.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tinks.tink.network.ApiResult
import app.tinks.tink.ui.components.AppSnackbarBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class HealthUiState(
    val isLoading: Boolean = false,
    val selectedTab: HealthTab = HealthTab.Overview,
    val today: LocalDate = LocalDate.now(),
    val settings: HealthExerciseSettings = HealthExerciseSettings(),
    val exerciseLogsByDate: Map<LocalDate, HealthExerciseLog> = emptyMap(),
    val dietLogsByDate: Map<LocalDate, HealthDietLog> = emptyMap(),
    val selectedRounds: Int = ExercisePhase.Adaptation.maxRounds,
    val showPhaseInfoSheet: Boolean = false,
    val pickedExerciseDate: LocalDate? = null,
    val pickedDietDate: LocalDate? = null,
) {
    val isTodayExerciseDone: Boolean
        get() = today in exerciseLogsByDate

    val todayExerciseLog: HealthExerciseLog?
        get() = exerciseLogsByDate[today]

    val isTodayDietFailed: Boolean
        get() = today in dietLogsByDate

    val todayDietTags: Set<String>
        get() = dietLogsByDate[today]?.tags?.toSet().orEmpty()

    val yearExerciseCount: Int
        get() = exerciseLogsByDate.keys.count { it.year == today.year }

    val cleanDietStreak: Int
        get() = calculateCleanDietStreak(dietLogsByDate.keys, today)

    val recentDietFails30d: Int
        get() = countDietFailsInRecentDays(dietLogsByDate.keys, today, days = 30)

    val dietPassRate30d: Int
        get() = calculateDietPassRatePercent(dietLogsByDate.keys, today, days = 30)
}

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val repository: HealthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HealthUiState())
    val uiState = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var settingsJob: Job? = null
    private var exerciseLogJob: Job? = null
    private var dietLogJob: Job? = null

    init {
        refresh()
    }

    fun selectTab(tab: HealthTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setPhaseInfoSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showPhaseInfoSheet = visible) }
    }

    fun pickExerciseDate(date: LocalDate?) {
        _uiState.update { it.copy(pickedExerciseDate = date) }
    }

    fun pickDietDate(date: LocalDate?) {
        _uiState.update { it.copy(pickedDietDate = date) }
    }

    fun selectRounds(rounds: Int) {
        val current = _uiState.value
        val clamped = rounds.coerceIn(1, current.settings.phase.maxRounds)
        _uiState.update { it.copy(selectedRounds = clamped) }
        if (current.isTodayExerciseDone) {
            upsertTodayExercise(phase = current.settings.phase, rounds = clamped, showSnackbar = false)
        }
    }

    fun refresh() {
        refreshJob?.cancel()
        val year = _uiState.value.today.year
        refreshJob = repository.getSummary(year = year).onEach { result ->
            when (result) {
                is ApiResult.Loading -> _uiState.update { it.copy(isLoading = true) }
                is ApiResult.Success -> {
                    val summary = result.data
                    val exMap = summary.exerciseLogs.associateBy { it.date }
                    val dietMap = summary.dietLogs.associateBy { it.date }
                    val today = _uiState.value.today
                    val todayRounds = exMap[today]?.rounds ?: summary.settings.phase.maxRounds
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            settings = summary.settings,
                            exerciseLogsByDate = exMap,
                            dietLogsByDate = dietMap,
                            selectedRounds = todayRounds.coerceIn(1, summary.settings.phase.maxRounds),
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    AppSnackbarBus.showApiFailure(onRetry = ::refresh)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun toggleWeekday(weekday: Int) {
        if (weekday !in 1..7) return
        val current = _uiState.value.settings
        val nextDays = if (weekday in current.weekdays) {
            if (current.weekdays.size <= 1) return
            current.weekdays - weekday
        } else {
            current.weekdays + weekday
        }
        saveSettings(nextDays, current.phase)
    }

    fun selectPhase(phase: ExercisePhase) {
        val current = _uiState.value.settings
        if (current.phase == phase) return
        _uiState.update {
            it.copy(selectedRounds = it.selectedRounds.coerceIn(1, phase.maxRounds))
        }
        saveSettings(current.weekdays, phase)
    }

    private fun saveSettings(weekdays: Set<Int>, phase: ExercisePhase) {
        val previous = _uiState.value.settings
        _uiState.update { it.copy(settings = HealthExerciseSettings(weekdays, phase)) }
        settingsJob?.cancel()
        settingsJob = repository.updateExerciseSettings(weekdays, phase).onEach { result ->
            when (result) {
                is ApiResult.Loading -> Unit
                is ApiResult.Success -> _uiState.update { it.copy(settings = result.data) }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(settings = previous) }
                    AppSnackbarBus.showApiFailure(onRetry = { saveSettings(weekdays, phase) })
                }
            }
        }.launchIn(viewModelScope)
    }

    fun toggleTodayExerciseDone() {
        val current = _uiState.value
        if (current.isTodayExerciseDone) {
            deleteTodayExercise()
        } else {
            val rounds = current.selectedRounds.coerceIn(1, current.settings.phase.maxRounds)
            upsertTodayExercise(phase = current.settings.phase, rounds = rounds, showSnackbar = true)
        }
    }

    private fun upsertTodayExercise(phase: ExercisePhase, rounds: Int, showSnackbar: Boolean) {
        val today = _uiState.value.today
        val previousMap = _uiState.value.exerciseLogsByDate
        val optimistic = HealthExerciseLog(date = today, phase = phase, rounds = rounds)
        _uiState.update { it.copy(exerciseLogsByDate = previousMap + (today to optimistic)) }

        exerciseLogJob?.cancel()
        exerciseLogJob = repository.upsertExerciseLog(today, phase, rounds).onEach { result ->
            when (result) {
                is ApiResult.Loading -> Unit
                is ApiResult.Success -> {
                    _uiState.update { it.copy(exerciseLogsByDate = it.exerciseLogsByDate + (today to result.data)) }
                    if (showSnackbar) {
                        AppSnackbarBus.showMessage(
                            message = "已完成今日训练",
                            actionLabel = "撤销",
                            onAction = ::deleteTodayExercise,
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(exerciseLogsByDate = previousMap) }
                    AppSnackbarBus.showApiFailure(onRetry = { upsertTodayExercise(phase, rounds, showSnackbar) })
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun deleteTodayExercise() {
        val today = _uiState.value.today
        val previousMap = _uiState.value.exerciseLogsByDate
        _uiState.update { it.copy(exerciseLogsByDate = previousMap - today) }

        exerciseLogJob?.cancel()
        exerciseLogJob = repository.deleteExerciseLog(today).onEach { result ->
            when (result) {
                is ApiResult.Loading -> Unit
                is ApiResult.Success -> Unit
                is ApiResult.Error -> {
                    _uiState.update { it.copy(exerciseLogsByDate = previousMap) }
                    AppSnackbarBus.showApiFailure(onRetry = ::deleteTodayExercise)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun toggleTodayDietFailed() {
        val current = _uiState.value
        if (current.isTodayDietFailed) {
            deleteTodayDietFailure()
        } else {
            upsertTodayDietFailure(tags = emptyList(), showSnackbar = true)
        }
    }

    fun toggleDietTag(tag: String) {
        val current = _uiState.value
        val existingTags = current.todayDietTags
        val nextTags = if (tag in existingTags) {
            (existingTags - tag).toList()
        } else {
            (existingTags + tag).toList()
        }
        upsertTodayDietFailure(tags = nextTags, showSnackbar = !current.isTodayDietFailed)
    }

    private fun upsertTodayDietFailure(tags: List<String>, showSnackbar: Boolean) {
        val today = _uiState.value.today
        val previousMap = _uiState.value.dietLogsByDate
        val optimistic = HealthDietLog(date = today, tags = tags)
        _uiState.update { it.copy(dietLogsByDate = previousMap + (today to optimistic)) }

        dietLogJob?.cancel()
        dietLogJob = repository.upsertDietLog(today, tags).onEach { result ->
            when (result) {
                is ApiResult.Loading -> Unit
                is ApiResult.Success -> {
                    _uiState.update { it.copy(dietLogsByDate = it.dietLogsByDate + (today to result.data)) }
                    if (showSnackbar) {
                        AppSnackbarBus.showMessage(
                            message = "已标记今日破戒",
                            actionLabel = "撤销",
                            onAction = ::deleteTodayDietFailure,
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(dietLogsByDate = previousMap) }
                    AppSnackbarBus.showApiFailure(onRetry = { upsertTodayDietFailure(tags, showSnackbar) })
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun deleteTodayDietFailure() {
        val today = _uiState.value.today
        val previousMap = _uiState.value.dietLogsByDate
        _uiState.update { it.copy(dietLogsByDate = previousMap - today) }

        dietLogJob?.cancel()
        dietLogJob = repository.deleteDietLog(today).onEach { result ->
            when (result) {
                is ApiResult.Loading -> Unit
                is ApiResult.Success -> Unit
                is ApiResult.Error -> {
                    _uiState.update { it.copy(dietLogsByDate = previousMap) }
                    AppSnackbarBus.showApiFailure(onRetry = ::deleteTodayDietFailure)
                }
            }
        }.launchIn(viewModelScope)
    }
}
