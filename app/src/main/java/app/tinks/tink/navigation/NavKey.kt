package app.tinks.tink.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Looks
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import java.util.UUID

sealed interface MyNavKey : NavKey {
    val label: String
    val icon: ImageVector
}

// 使用 data object 定义静态目的地
data object ScreenA : MyNavKey {
    override val label = "Home"
    override val icon = Icons.Filled.Home
}

data object ScreenWeight : MyNavKey {
    override val label = "健康"
    override val icon = Icons.Filled.Favorite
}

data object ScreenWeightHistory : MyNavKey {
    override val label = "体重历史"
    override val icon = Icons.Filled.Build
}

data object ScreenHair : MyNavKey {
    override val label = "理发"
    override val icon = Icons.Filled.Looks
}

data object ScreenLeeter : MyNavKey {
    override val label = "LeetKeeper"
    override val icon = Icons.Filled.Code
}

data object ScreenZi : MyNavKey {
    override val label = "识字"
    override val icon = Icons.Filled.Translate
}

data object ScreenLearntZi : MyNavKey {
    override val label = "会读汉字"
    override val icon = Icons.Filled.Translate
}

data object ScreenWrittenZi : MyNavKey {
    override val label = "会写汉字"
    override val icon = Icons.Filled.Translate
}

data class ScreenZiHandwriting(val boardId: String = UUID.randomUUID().toString()) : MyNavKey {
    override val label = "添加会写的字"
    override val icon = Icons.Filled.Edit
}

data object ScreenZiGame : MyNavKey {
    override val label = "汉字掉落测试"
    override val icon = Icons.Filled.Translate
}

data object ScreenEnglishLetters : MyNavKey {
    override val label = "英语字母 A-Z"
    override val icon = Icons.Filled.Translate
}

data object ScreenEnglishRead : MyNavKey {
    override val label = "读字母"
    override val icon = Icons.Filled.Translate
}

data object ScreenEnglishWrite : MyNavKey {
    override val label = "写字母"
    override val icon = Icons.Filled.Edit
}

data object ScreenEnglishGame : MyNavKey {
    override val label = "字母导弹游戏"
    override val icon = Icons.Filled.Translate
}

data object ScreenMerriam: MyNavKey {
    override val label = "M-W Builder"
    override val icon = Icons.Filled.Bookmark
}

data object ScreenTime: MyNavKey {
    override val label = "Time"
    override val icon = Icons.Filled.Schedule
}

data object ScreenBooks : MyNavKey {
    override val label = "ReadKeeper"
    override val icon = Icons.Filled.LibraryBooks
}

data object ScreenDiaryLoom : MyNavKey {
    override val label = "DiaryLoom"
    override val icon = Icons.Filled.Bookmark
}

data object ScreenLottery : MyNavKey {
    override val label = "Lottery"
    override val icon = Icons.Filled.LocalActivity
}

data object ScreenSalesforce : MyNavKey {
    override val label = "Salesforce"
    override val icon = Icons.Filled.Bookmark
}

data object ScreenSecureWeb : MyNavKey {
    override val label = "Baidu"
    override val icon = Icons.Filled.Lock
}

data object ScreenLotteryHistoryStats : MyNavKey {
    override val label = "History & stats"
    override val icon = Icons.Filled.LocalActivity
}

data object ScreenSettings : MyNavKey {
    override val label = "设置"
    override val icon = Icons.Filled.Settings
}

data object ScreenStoryList : MyNavKey {
    override val label = "故事列表"
    override val icon = Icons.Filled.Bookmark
}

data class ScreenStoryDetail(val storyId: String) : MyNavKey {
    override val label = "故事详情"
    override val icon = Icons.Filled.Bookmark
}

data object ScreenYt : MyNavKey {
    override val label = "YT"
    override val icon = Icons.Filled.Download
}

data object ScreenConnect : MyNavKey {
    override val label = "Connect"
    override val icon = Icons.Filled.Folder
}

val allTopDestinations = listOf(
    ScreenA,
    ScreenWeight,
    ScreenBooks,
    ScreenYt,
    ScreenLottery,
    ScreenDiaryLoom,
    ScreenTime,
    ScreenMerriam,
    ScreenZi,
    // Remaining modules are ordered by name, using pinyin for Chinese names.
    ScreenSecureWeb,
    ScreenConnect,
    ScreenSpeaking,
    ScreenLeeter,
    ScreenHair,
    ScreenSalesforce,
    ScreenRandom,
    ScreenPlant,
)

data object ScreenSpeaking : MyNavKey {
    override val label = "口语跟读"
    override val icon = Icons.Filled.RecordVoiceOver
}

data class ScreenSpeakingScenario(val packId: String) : MyNavKey {
    override val label = "场景详情"
    override val icon = Icons.Filled.RecordVoiceOver
}

data object ScreenPlant : MyNavKey {
    override val label = "植物探险"
    override val icon = Icons.Filled.Eco
}

data object ScreenPlantDex : MyNavKey {
    override val label = "植物图鉴"
    override val icon = Icons.Filled.MenuBook
}

data object ScreenPlantCamera : MyNavKey {
    override val label = "拍照识植物"
    override val icon = Icons.Filled.CameraAlt
}

data class ScreenPlantDetail(val speciesId: String) : MyNavKey {
    override val label = "植物档案"
    override val icon = Icons.Filled.Eco
}

data object ScreenRandom : MyNavKey {
    override val label = "随机"
    override val icon = Icons.Filled.Casino
}

data object ScreenRandomPlay : MyNavKey {
    override val label = "随机"
    override val icon = Icons.Filled.Casino
}

data object ScreenRandomWheelEditor : MyNavKey {
    override val label = "编辑转盘"
    override val icon = Icons.Filled.Casino
}
