package app.tinks.tink.plant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantModelsTest {

    private fun sampleSpecies(
        slot: Int = 1,
        name: String = "蒲公英",
        count: Int = 2,
    ) = PlantSpeciesDto(
        id = "sp-$slot",
        slotNumber = slot,
        scientificName = "taraxacum officinale",
        commonName = name,
        pinyin = "pú gōng yīng",
        familyName = "菊科",
        description = "黄花变小白伞。",
        funFact = "风一吹种子就会飞！",
        standardImageUrl = "https://example.com/std-$slot.jpg",
        sightingCount = count,
        firstSeenAt = "2026-12-01T10:00:00Z",
        lastSeenAt = "2026-12-02T10:00:00Z",
    )

    @Test
    fun buildPlantDexSlots_creates200SlotsWithUnlockedAndLockedPlaceholders() {
        val slots = buildPlantDexSlots(listOf(sampleSpecies(slot = 1), sampleSpecies(slot = 5)))
        assertEquals(200, slots.size)
        assertTrue(slots[0].isUnlocked)
        assertEquals("#001", slots[0].formattedSlotNumber)
        assertFalse(slots[1].isUnlocked)
        assertNull(slots[1].species)
        assertTrue(slots[4].isUnlocked)
        assertEquals("#200", slots[199].formattedSlotNumber)
    }

    @Test
    fun buildPlantDexSlots_expandsBeyond200WhenNeeded() {
        val slots = buildPlantDexSlots(listOf(sampleSpecies(slot = 205)), totalSlots = 205)
        assertEquals(205, slots.size)
        assertTrue(slots[204].isUnlocked)
    }

    @Test
    fun filterPlantDexSlots_filtersAllUnlockedAndLocked() {
        val slots = buildPlantDexSlots(listOf(sampleSpecies(slot = 1), sampleSpecies(slot = 2)))
        assertEquals(200, filterPlantDexSlots(slots, PlantDexFilter.ALL).size)
        assertEquals(2, filterPlantDexSlots(slots, PlantDexFilter.UNLOCKED).size)
        assertEquals(198, filterPlantDexSlots(slots, PlantDexFilter.LOCKED).size)
    }

    @Test
    fun plantExplorerRank_scalesWithUnlockedCount() {
        assertEquals("萌芽小探险家", plantExplorerRank(0).title)
        assertEquals("草地小达人", plantExplorerRank(5).title)
        assertEquals("花园小博士", plantExplorerRank(20).title)
        assertEquals("森林守护者", plantExplorerRank(50).title)
        assertEquals("自然博物官", plantExplorerRank(120).title)
        assertEquals("植物大百科冠军", plantExplorerRank(200).title)
    }

    @Test
    fun buildPlantSpeechText_combinesNameFamilyDescriptionAndFunFact() {
        val text = buildPlantSpeechText(sampleSpecies())
        assertTrue(text.contains("蒲公英"))
        assertTrue(text.contains("菊科"))
        assertTrue(text.contains("黄花变小白伞"))
        assertTrue(text.contains("小秘密"))
    }

    @Test
    fun calculateInSampleSize_scalesLargePhotosDownSafely() {
        assertEquals(1, PlantImageCompressor.calculateInSampleSize(1200, 900, 1280))
        assertEquals(2, PlantImageCompressor.calculateInSampleSize(4000, 3000, 1280))
        assertEquals(4, PlantImageCompressor.calculateInSampleSize(6000, 4000, 1280))
    }
}
