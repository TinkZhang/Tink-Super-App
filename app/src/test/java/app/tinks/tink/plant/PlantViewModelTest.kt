package app.tinks.tink.plant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlantViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun dandelion(count: Int = 1) = PlantSpeciesDto(
        id = "sp-1",
        slotNumber = 1,
        scientificName = "taraxacum officinale",
        commonName = "蒲公英",
        pinyin = "pú gōng yīng",
        familyName = "菊科",
        description = "风一吹就飞的小白伞。",
        funFact = "种子可以飞很远！",
        standardImageUrl = "https://example.com/std.jpg",
        sightingCount = count,
        firstSeenAt = "2026-12-01T10:00:00Z",
        lastSeenAt = "2026-12-02T10:00:00Z",
    )

    private fun sighting(id: String) = PlantSightingDto(
        id = id,
        speciesId = "sp-1",
        imageUrl = "https://example.com/$id.jpg",
        imagePath = "sightings/sp-1/$id.jpg",
        confidence = 0.95f,
        note = null,
        capturedAt = "2026-12-02T10:00:00Z",
    )

    @Test
    fun init_loadsDexWith200Slots() = runTest {
        val repo = FakePlantRepository(
            dex = PlantDexResponseDto(
                totalSlots = 200,
                unlockedCount = 1,
                totalPhotos = 2,
                species = listOf(dandelion(count = 2)),
            ),
        )
        val viewModel = PlantViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(200, state.totalSlots)
        assertEquals(1, state.unlockedCount)
        assertEquals(2, state.totalPhotos)
        assertEquals(200, state.slots.size)
        assertEquals("蒲公英", state.species.first().commonName)
    }

    @Test
    fun selectFilter_updatesFilteredSlots() = runTest {
        val repo = FakePlantRepository(
            dex = PlantDexResponseDto(
                totalSlots = 200,
                unlockedCount = 1,
                totalPhotos = 1,
                species = listOf(dandelion()),
            ),
        )
        val viewModel = PlantViewModel(repo)
        advanceUntilIdle()

        viewModel.selectFilter(PlantDexFilter.UNLOCKED)
        assertEquals(1, viewModel.uiState.value.filteredSlots.size)

        viewModel.selectFilter(PlantDexFilter.LOCKED)
        assertEquals(199, viewModel.uiState.value.filteredSlots.size)
    }

    @Test
    fun identifyPhoto_updatesResultAndRefreshesDex() = runTest {
        val repo = FakePlantRepository(
            dex = PlantDexResponseDto(totalSlots = 200, unlockedCount = 0, totalPhotos = 0),
            identifyResponse = PlantIdentifyResponseDto(
                isPlant = true,
                isNewSpecies = true,
                message = "点亮 #001 蒲公英",
                species = dandelion(),
                sighting = sighting("s1"),
            ),
        )
        val viewModel = PlantViewModel(repo)
        advanceUntilIdle()

        repo.dex = PlantDexResponseDto(
            totalSlots = 200,
            unlockedCount = 1,
            totalPhotos = 1,
            species = listOf(dandelion()),
        )
        viewModel.identifyPhoto(
            jpegBytes = byteArrayOf(1, 2, 3),
            capturedAt = "2026-12-05T15:30:00+08:00",
            latitude = 31.2304,
            longitude = 121.4737,
        )
        advanceUntilIdle()

        val idState = viewModel.uiState.value.identifyState
        assertTrue(idState is PlantIdentifyState.Result)
        assertTrue((idState as PlantIdentifyState.Result).response.isNewSpecies)
        assertEquals(1, viewModel.uiState.value.unlockedCount)
        assertEquals("2026-12-05T15:30:00+08:00", repo.lastCapturedAt)
        assertEquals(31.2304, repo.lastLatitude)
        assertEquals(121.4737, repo.lastLongitude)
    }

    @Test
    fun deleteLastSighting_invokesOnSpeciesRemoved() = runTest {
        val repo = FakePlantRepository(
            dex = PlantDexResponseDto(
                totalSlots = 200,
                unlockedCount = 1,
                totalPhotos = 1,
                species = listOf(dandelion()),
            ),
            detail = PlantSpeciesDetailDto(
                species = dandelion(),
                sightings = listOf(sighting("s1")),
            ),
        )
        val viewModel = PlantViewModel(repo)
        advanceUntilIdle()
        viewModel.loadDetail("sp-1")
        advanceUntilIdle()

        var removed = false
        viewModel.deleteSighting("sp-1", "s1") { removed = true }
        advanceUntilIdle()

        assertTrue(removed)
        assertNull(viewModel.uiState.value.selectedDetail)
    }

    private class FakePlantRepository(
        var dex: PlantDexResponseDto,
        var detail: PlantSpeciesDetailDto? = null,
        var identifyResponse: PlantIdentifyResponseDto = PlantIdentifyResponseDto(isPlant = false),
    ) : PlantRepository {
        var lastCapturedAt: String? = null
        var lastLatitude: Double? = null
        var lastLongitude: Double? = null

        override suspend fun getPlants(): PlantDexResponseDto = dex
        override suspend fun identifyPlant(
            jpegBytes: ByteArray,
            note: String?,
            capturedAt: String?,
            latitude: Double?,
            longitude: Double?,
        ): PlantIdentifyResponseDto {
            lastCapturedAt = capturedAt
            lastLatitude = latitude
            lastLongitude = longitude
            return identifyResponse
        }
        override suspend fun getPlantDetail(speciesId: String): PlantSpeciesDetailDto =
            detail ?: error("not found")
        override suspend fun deleteSighting(sightingId: String) = Unit
    }
}
