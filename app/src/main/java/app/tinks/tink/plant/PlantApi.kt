package app.tinks.tink.plant

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

@Serializable
data class PlantSpeciesDto(
    val id: String,
    @SerialName("slot_number") val slotNumber: Int,
    @SerialName("scientific_name") val scientificName: String,
    @SerialName("common_name") val commonName: String,
    val pinyin: String = "",
    @SerialName("family_name") val familyName: String? = null,
    val description: String,
    @SerialName("fun_fact") val funFact: String? = null,
    @SerialName("standard_image_url") val standardImageUrl: String? = null,
    @SerialName("sighting_count") val sightingCount: Int = 0,
    @SerialName("first_seen_at") val firstSeenAt: String,
    @SerialName("last_seen_at") val lastSeenAt: String,
)

@Serializable
data class PlantSightingDto(
    val id: String,
    @SerialName("species_id") val speciesId: String,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("image_path") val imagePath: String,
    val confidence: Float? = null,
    val note: String? = null,
    @SerialName("captured_at") val capturedAt: String,
)

@Serializable
data class PlantDexResponseDto(
    @SerialName("total_slots") val totalSlots: Int = 200,
    @SerialName("unlocked_count") val unlockedCount: Int = 0,
    @SerialName("total_photos") val totalPhotos: Int = 0,
    val species: List<PlantSpeciesDto> = emptyList(),
)

@Serializable
data class PlantSpeciesDetailDto(
    val species: PlantSpeciesDto,
    val sightings: List<PlantSightingDto> = emptyList(),
)

@Serializable
data class PlantIdentifyResponseDto(
    @SerialName("is_plant") val isPlant: Boolean,
    @SerialName("is_new_species") val isNewSpecies: Boolean = false,
    val message: String? = null,
    val species: PlantSpeciesDto? = null,
    val sighting: PlantSightingDto? = null,
)

@Serializable
data class PlantSpeciesUpdateRequestDto(
    @SerialName("common_name") val commonName: String? = null,
    val pinyin: String? = null,
    val description: String? = null,
    @SerialName("fun_fact") val funFact: String? = null,
)

interface PlantApi {
    @GET("plants")
    suspend fun getPlants(): PlantDexResponseDto

    @Multipart
    @POST("plants/identify")
    suspend fun identifyPlant(
        @Part file: MultipartBody.Part,
        @Part("note") note: RequestBody? = null,
        @Part("captured_at") capturedAt: RequestBody? = null,
        @Part("latitude") latitude: RequestBody? = null,
        @Part("longitude") longitude: RequestBody? = null,
    ): PlantIdentifyResponseDto

    @GET("plants/{species_id}")
    suspend fun getPlantDetail(
        @Path("species_id") speciesId: String,
    ): PlantSpeciesDetailDto

    @PATCH("plants/{species_id}")
    suspend fun updatePlantSpecies(
        @Path("species_id") speciesId: String,
        @Body request: PlantSpeciesUpdateRequestDto,
    ): PlantSpeciesDto

    @DELETE("plants/sightings/{sighting_id}")
    suspend fun deletePlantSighting(
        @Path("sighting_id") sightingId: String,
    ): Response<Unit>
}
