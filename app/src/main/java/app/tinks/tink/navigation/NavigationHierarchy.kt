package app.tinks.tink.navigation

fun MyNavKey.topDestination(): MyNavKey = when (this) {
    ScreenRandomPlay, ScreenRandomWheelEditor -> ScreenRandom
    ScreenWeightHistory -> ScreenWeight
    ScreenLotteryHistoryStats -> ScreenLottery
    ScreenLearntZi,
    ScreenWrittenZi,
    is ScreenZiHandwriting,
    ScreenZiGame,
    ScreenEnglishLetters,
    ScreenEnglishRead,
    ScreenEnglishWrite,
    ScreenEnglishGame,
    ScreenStoryList,
    is ScreenStoryDetail -> ScreenZi
    ScreenPlantDex,
    ScreenPlantCamera,
    is ScreenPlantDetail -> ScreenPlant
    is ScreenSpeakingScenario -> ScreenSpeaking
    ScreenSettings -> ScreenSettings
    else -> this
}
