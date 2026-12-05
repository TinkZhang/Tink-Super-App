package app.tinks.tink.plant

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

interface PlantRepository {
    suspend fun getPlants(): PlantDexResponseDto
    suspend fun identifyPlant(
        jpegBytes: ByteArray,
        note: String? = null,
        capturedAt: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ): PlantIdentifyResponseDto
    suspend fun getPlantDetail(speciesId: String): PlantSpeciesDetailDto
    suspend fun deleteSighting(sightingId: String)
}

@Singleton
class NetworkPlantRepository @Inject constructor(
    private val api: PlantApi,
) : PlantRepository {

    override suspend fun getPlants(): PlantDexResponseDto = api.getPlants()

    override suspend fun identifyPlant(
        jpegBytes: ByteArray,
        note: String?,
        capturedAt: String?,
        latitude: Double?,
        longitude: Double?,
    ): PlantIdentifyResponseDto {
        val imageBody = jpegBytes.toRequestBody("image/jpeg".toMediaType())
        val filePart = MultipartBody.Part.createFormData("file", "plant.jpg", imageBody)
        val noteBody = note?.takeIf { it.isNotBlank() }?.toRequestBody("text/plain".toMediaType())
        val capturedBody = capturedAt?.takeIf { it.isNotBlank() }?.toRequestBody("text/plain".toMediaType())
        val latBody = latitude?.toString()?.toRequestBody("text/plain".toMediaType())
        val lonBody = longitude?.toString()?.toRequestBody("text/plain".toMediaType())
        return api.identifyPlant(
            file = filePart,
            note = noteBody,
            capturedAt = capturedBody,
            latitude = latBody,
            longitude = lonBody,
        )
    }

    override suspend fun getPlantDetail(speciesId: String): PlantSpeciesDetailDto =
        api.getPlantDetail(speciesId)

    override suspend fun deleteSighting(sightingId: String) {
        val response = api.deletePlantSighting(sightingId)
        if (!response.isSuccessful) {
            error("删除照片失败 (HTTP ${response.code()})")
        }
    }
}
