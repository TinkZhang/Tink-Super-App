package app.tinks.tink.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationHierarchyTest {
    @Test
    fun drawerListsPriorityModulesFirstAndRemainingModulesAlphabetically() {
        assertEquals(
            listOf(
                "Home", "健康", "ReadKeeper", "YT", "Lottery", "DiaryLoom", "Time", "M-W Builder", "识字",
                "Baidu", "Connect", "口语跟读", "LeetKeeper", "理发", "Salesforce", "随机", "植物探险",
            ),
            allTopDestinations.map(MyNavKey::label),
        )
    }

    @Test
    fun randomChildrenBelongToRandom_andOnlySettingsAppearInDrawer() {
        assertEquals(ScreenRandom, ScreenRandomPlay.topDestination())
        assertEquals(ScreenRandom, ScreenRandomWheelEditor.topDestination())
        assertEquals(listOf(ScreenRandom), allTopDestinations.filter { it.topDestination() == ScreenRandom })
    }

    @Test
    fun topDestination_returnsSelf_forTopLevelDestinations() {
        assertEquals(ScreenWeight, ScreenWeight.topDestination())
        assertEquals(ScreenTime, ScreenTime.topDestination())
        assertEquals(ScreenDiaryLoom, ScreenDiaryLoom.topDestination())
        assertEquals(ScreenLeeter, ScreenLeeter.topDestination())
        assertEquals(ScreenSecureWeb, ScreenSecureWeb.topDestination())
        assertEquals(ScreenYt, ScreenYt.topDestination())
        org.junit.Assert.assertTrue(allTopDestinations.contains(ScreenYt))
    }

    @Test
    fun topDestination_mapsWeightHistoryToWeight() {
        assertEquals(ScreenWeight, ScreenWeightHistory.topDestination())
    }

    @Test
    fun topDestination_mapsLotteryHistoryStatsToLottery() {
        assertEquals(ScreenLottery, ScreenLotteryHistoryStats.topDestination())
    }

    @Test
    fun topDestination_mapsStoryFlowToZi() {
        assertEquals(ScreenZi, ScreenStoryList.topDestination())
        assertEquals(ScreenZi, ScreenStoryDetail("story-id").topDestination())
    }

    @Test
    fun topDestination_mapsAllCharacterScreensToZi() {
        assertEquals(ScreenZi, ScreenLearntZi.topDestination())
        assertEquals(ScreenZi, ScreenWrittenZi.topDestination())
        assertEquals(ScreenZi, ScreenZiHandwriting("test-board").topDestination())
        assertEquals(ScreenZi, ScreenZiGame.topDestination())
        assertEquals(ScreenZi, ScreenEnglishLetters.topDestination())
        assertEquals(ScreenZi, ScreenEnglishRead.topDestination())
        assertEquals(ScreenZi, ScreenEnglishWrite.topDestination())
        assertEquals(ScreenZi, ScreenEnglishGame.topDestination())
    }

    @Test
    fun topDestination_mapsAllPlantScreensToPlant() {
        assertEquals(ScreenPlant, ScreenPlant.topDestination())
        assertEquals(ScreenPlant, ScreenPlantDex.topDestination())
        assertEquals(ScreenPlant, ScreenPlantCamera.topDestination())
        assertEquals(ScreenPlant, ScreenPlantDetail("species-1").topDestination())
    }

    @Test
    fun topDestination_mapsSpeakingScenarioToSpeaking() {
        assertEquals(ScreenSpeaking, ScreenSpeaking.topDestination())
        assertEquals(ScreenSpeaking, ScreenSpeakingScenario("shopping-returns").topDestination())
        org.junit.Assert.assertTrue(allTopDestinations.contains(ScreenSpeaking))
    }
}
