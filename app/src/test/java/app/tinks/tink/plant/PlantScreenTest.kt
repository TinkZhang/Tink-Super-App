package app.tinks.tink.plant

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.tinks.tink.ui.theme.TinkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlantScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleSpecies = PlantSpeciesDto(
        id = "sp-1",
        slotNumber = 1,
        scientificName = "taraxacum officinale",
        commonName = "蒲公英",
        pinyin = "pú gōng yīng",
        familyName = "菊科",
        description = "蒲公英会变成毛茸茸的小白伞。",
        funFact = "风一吹种子就去旅行啦！",
        standardImageUrl = null,
        sightingCount = 3,
        firstSeenAt = "2026-12-01T10:00:00Z",
        lastSeenAt = "2026-12-02T10:00:00Z",
    )

    @Test
    fun homeScreen_showsProgressCameraButtonAndDexEntry() {
        var openedCamera = false
        var openedDex = false

        composeRule.setContent {
            TinkTheme(dynamicColor = false) {
                PlantHomeContent(
                    state = PlantUiState(
                        totalSlots = 200,
                        unlockedCount = 1,
                        totalPhotos = 3,
                        species = listOf(sampleSpecies),
                    ),
                    onRefresh = {},
                    onOpenCamera = { openedCamera = true },
                    onOpenDex = { openedDex = true },
                    onOpenSpecies = {},
                )
            }
        }

        composeRule.onNodeWithText("拍照识植物").assertIsDisplayed().performClick()
        assertTrue(openedCamera)

        composeRule.onNodeWithTag("plant_home_open_dex_card").assertIsDisplayed().performClick()
        assertTrue(openedDex)
    }

    @Test
    fun dexScreen_shows200SlotsAndFilterChips() {
        var selectedFilter = PlantDexFilter.ALL

        composeRule.setContent {
            TinkTheme(dynamicColor = false) {
                PlantDexContent(
                    state = PlantUiState(
                        totalSlots = 200,
                        unlockedCount = 1,
                        totalPhotos = 3,
                        species = listOf(sampleSpecies),
                    ),
                    onSelectFilter = { selectedFilter = it },
                    onOpenSpecies = {},
                    onOpenCamera = {},
                )
            }
        }

        composeRule.onNodeWithText("全部 (200)").assertIsDisplayed()
        composeRule.onNodeWithText("已点亮 (1)").assertIsDisplayed().performClick()
        assertEquals(PlantDexFilter.UNLOCKED, selectedFilter)
        composeRule.onNodeWithText("蒲公英").assertIsDisplayed()
    }
}
