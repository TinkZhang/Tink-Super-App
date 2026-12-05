package app.tinks.tink.plant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PlantIdentifyState {
    data object Idle : PlantIdentifyState
    data object Identifying : PlantIdentifyState
    data class Result(val response: PlantIdentifyResponseDto) : PlantIdentifyState
    data class Error(val message: String) : PlantIdentifyState
}

data class PlantUiState(
    val isLoading: Boolean = false,
    val totalSlots: Int = DEFAULT_PLANT_DEX_SLOTS,
    val unlockedCount: Int = 0,
    val totalPhotos: Int = 0,
    val species: List<PlantSpeciesDto> = emptyList(),
    val filter: PlantDexFilter = PlantDexFilter.ALL,
    val errorMessage: String? = null,
    val selectedDetail: PlantSpeciesDetailDto? = null,
    val isDetailLoading: Boolean = false,
    val detailError: String? = null,
    val isDeletingSighting: Boolean = false,
    val identifyState: PlantIdentifyState = PlantIdentifyState.Idle,
) {
    val slots: List<PlantDexSlot>
        get() = buildPlantDexSlots(species, totalSlots)

    val filteredSlots: List<PlantDexSlot>
        get() = filterPlantDexSlots(slots, filter)

    val recentDiscoveries: List<PlantSpeciesDto>
        get() = species.sortedByDescending { it.lastSeenAt }.take(6)

    val rank: PlantExplorerRank
        get() = plantExplorerRank(unlockedCount)
}

@HiltViewModel
class PlantViewModel @Inject constructor(
    private val repository: PlantRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlantUiState())
    val uiState: StateFlow<PlantUiState> = _uiState.asStateFlow()

    init {
        refreshDex()
    }

    fun refreshDex() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getPlants() }
                .onSuccess { dex ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalSlots = maxOf(DEFAULT_PLANT_DEX_SLOTS, dex.totalSlots),
                            unlockedCount = dex.unlockedCount,
                            totalPhotos = dex.totalPhotos,
                            species = dex.species.sortedBy { s -> s.slotNumber },
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "加载植物图鉴失败，请稍后重试",
                        )
                    }
                }
        }
    }

    fun selectFilter(filter: PlantDexFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun loadDetail(speciesId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDetailLoading = true,
                    detailError = null,
                    selectedDetail = if (it.selectedDetail?.species?.id == speciesId) it.selectedDetail else null,
                )
            }
            runCatching { repository.getPlantDetail(speciesId) }
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            selectedDetail = detail,
                            detailError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            detailError = error.message ?: "无法加载植物详情",
                        )
                    }
                }
        }
    }

    fun identifyPhoto(
        jpegBytes: ByteArray,
        note: String? = null,
        capturedAt: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(identifyState = PlantIdentifyState.Identifying) }
            runCatching {
                repository.identifyPlant(
                    jpegBytes = jpegBytes,
                    note = note,
                    capturedAt = capturedAt,
                    latitude = latitude,
                    longitude = longitude,
                )
            }
                .onSuccess { result ->
                    _uiState.update { it.copy(identifyState = PlantIdentifyState.Result(result)) }
                    if (result.isPlant) {
                        refreshDex()
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            identifyState = PlantIdentifyState.Error(
                                error.message ?: "识别失败，请检查网络后再试一次",
                            )
                        )
                    }
                }
        }
    }

    fun reportCaptureError(message: String) {
        _uiState.update { it.copy(identifyState = PlantIdentifyState.Error(message)) }
    }

    fun resetIdentifyState() {
        _uiState.update { it.copy(identifyState = PlantIdentifyState.Idle) }
    }

    fun deleteSighting(
        speciesId: String,
        sightingId: String,
        onSpeciesRemoved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingSighting = true) }
            runCatching { repository.deleteSighting(sightingId) }
                .onSuccess {
                    val remaining = _uiState.value.selectedDetail?.sightings
                        ?.filterNot { it.id == sightingId }
                        ?: emptyList()
                    _uiState.update { it.copy(isDeletingSighting = false) }
                    refreshDex()
                    if (remaining.isEmpty()) {
                        _uiState.update { it.copy(selectedDetail = null) }
                        onSpeciesRemoved()
                    } else {
                        loadDetail(speciesId)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDeletingSighting = false,
                            detailError = error.message ?: "删除照片失败",
                        )
                    }
                }
        }
    }
}
