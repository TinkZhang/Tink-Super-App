package app.tinks.tink.testing

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.tinks.tink.plant.PlantDetailContent
import app.tinks.tink.plant.PlantDexContent
import app.tinks.tink.plant.PlantHomeContent
import app.tinks.tink.plant.PlantSightingDto
import app.tinks.tink.plant.PlantSpeciesDetailDto
import app.tinks.tink.plant.PlantSpeciesDto
import app.tinks.tink.plant.PlantUiState
import app.tinks.tink.ui.theme.TinkTheme
import com.android.tools.screenshot.PreviewTest

private val samplePlantSpecies = listOf(
    PlantSpeciesDto(
        id = "sp-1",
        slotNumber = 1,
        scientificName = "taraxacum officinale",
        commonName = "蒲公英",
        pinyin = "pú gōng yīng",
        familyName = "菊科",
        description = "蒲公英先开金黄色的小花，长大后会变成毛茸茸的小白伞。",
        funFact = "风轻轻一吹，它的种子就会撑着小降落伞去旅行！",
        standardImageUrl = null,
        sightingCount = 3,
        firstSeenAt = "2026-12-01T10:00:00Z",
        lastSeenAt = "2026-12-03T10:00:00Z",
    ),
    PlantSpeciesDto(
        id = "sp-2",
        slotNumber = 2,
        scientificName = "ginkgo biloba",
        commonName = "银杏",
        pinyin = "yín xìng",
        familyName = "银杏科",
        description = "银杏叶长得像一把小小的绿扇子，到了秋天会变成闪亮的金黄色。",
        funFact = "银杏在恐龙时代就已经住在地球上啦！",
        standardImageUrl = null,
        sightingCount = 1,
        firstSeenAt = "2026-12-02T10:00:00Z",
        lastSeenAt = "2026-12-02T10:00:00Z",
    ),
)

@PreviewTest
@Preview(widthDp = 400, heightDp = 780)
@Composable
fun PlantHomeScreenshot() {
    TinkTheme(dynamicColor = false) {
        Surface {
            PlantHomeContent(
                state = PlantUiState(
                    totalSlots = 200,
                    unlockedCount = 2,
                    totalPhotos = 4,
                    species = samplePlantSpecies,
                ),
                onRefresh = {},
                onOpenCamera = {},
                onOpenDex = {},
                onOpenSpecies = {},
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 400, heightDp = 780)
@Composable
fun PlantDexScreenshot() {
    TinkTheme(dynamicColor = false) {
        Surface {
            PlantDexContent(
                state = PlantUiState(
                    totalSlots = 200,
                    unlockedCount = 2,
                    totalPhotos = 4,
                    species = samplePlantSpecies,
                ),
                onSelectFilter = {},
                onOpenSpecies = {},
                onOpenCamera = {},
            )
        }
    }
}

@PreviewTest
@Preview(widthDp = 400, heightDp = 820)
@Composable
fun PlantDetailScreenshot() {
    TinkTheme(dynamicColor = false) {
        Surface {
            PlantDetailContent(
                detail = PlantSpeciesDetailDto(
                    species = samplePlantSpecies.first(),
                    sightings = listOf(
                        PlantSightingDto(
                            id = "s-1",
                            speciesId = "sp-1",
                            imageUrl = "",
                            imagePath = "sightings/sp-1/s-1.jpg",
                            confidence = 0.96f,
                            note = "公园草地",
                            capturedAt = "2026-12-03T10:00:00Z",
                        ),
                    ),
                ),
                isLoading = false,
                errorMessage = null,
                isDeleting = false,
                onSpeak = {},
                onRetry = {},
                onOpenCamera = {},
                onDeleteSighting = {},
            )
        }
    }
}
