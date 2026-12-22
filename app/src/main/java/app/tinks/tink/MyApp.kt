package app.tinks.tink

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tinks.tink.navigation.ScreenRandom
import app.tinks.tink.navigation.ScreenRandomPlay
import app.tinks.tink.navigation.ScreenRandomWheelEditor
import app.tinks.tink.random.RandomAudio
import app.tinks.tink.random.RandomSettingsScreen
import app.tinks.tink.random.RandomPlayRoute
import app.tinks.tink.random.RandomWheelEditor
import app.tinks.tink.random.RandomViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.tinks.tink.book.BookScreen
import app.tinks.tink.diary.DiaryScreen
import app.tinks.tink.haircut.HaircutScreen
import app.tinks.tink.health.HealthRoute
import app.tinks.tink.home.HomeScreen
import app.tinks.tink.leetkeeper.LeetKeeperScreen
import app.tinks.tink.lottery.LotteryHistoryStatsScreen
import app.tinks.tink.lottery.LotteryScreen
import app.tinks.tink.merriam.MerriamScreen
import app.tinks.tink.navigation.MyNavKey
import app.tinks.tink.navigation.ScreenA
import app.tinks.tink.connect.ConnectScreen
import app.tinks.tink.navigation.ScreenConnect
import app.tinks.tink.navigation.ScreenBooks
import app.tinks.tink.navigation.ScreenDiaryLoom
import app.tinks.tink.navigation.ScreenHair
import app.tinks.tink.navigation.ScreenLearntZi
import app.tinks.tink.navigation.ScreenLeeter
import app.tinks.tink.navigation.ScreenLottery
import app.tinks.tink.navigation.ScreenLotteryHistoryStats
import app.tinks.tink.navigation.ScreenMerriam
import app.tinks.tink.navigation.ScreenPlant
import app.tinks.tink.navigation.ScreenPlantCamera
import app.tinks.tink.navigation.ScreenPlantDetail
import app.tinks.tink.navigation.ScreenPlantDex
import app.tinks.tink.navigation.ScreenSalesforce
import app.tinks.tink.navigation.ScreenSecureWeb
import app.tinks.tink.navigation.ScreenSettings
import app.tinks.tink.navigation.ScreenSpeaking
import app.tinks.tink.navigation.ScreenSpeakingScenario
import app.tinks.tink.navigation.ScreenStoryDetail
import app.tinks.tink.navigation.ScreenStoryList
import app.tinks.tink.navigation.ScreenTime
import app.tinks.tink.navigation.ScreenWeight
import app.tinks.tink.navigation.ScreenWeightHistory
import app.tinks.tink.navigation.ScreenWrittenZi
import app.tinks.tink.navigation.ScreenZi
import app.tinks.tink.navigation.ScreenZiGame
import app.tinks.tink.navigation.ScreenZiHandwriting
import app.tinks.tink.navigation.ScreenEnglishLetters
import app.tinks.tink.navigation.ScreenEnglishRead
import app.tinks.tink.navigation.ScreenEnglishWrite
import app.tinks.tink.navigation.ScreenEnglishGame
import app.tinks.tink.navigation.ScreenYt
import app.tinks.tink.yt.YtScreen
import app.tinks.tink.navigation.allTopDestinations
import app.tinks.tink.navigation.topDestination
import app.tinks.tink.plant.PlantCameraScreen
import app.tinks.tink.plant.PlantDetailScreen
import app.tinks.tink.plant.PlantDexScreen
import app.tinks.tink.plant.PlantHomeScreen
import app.tinks.tink.salesforce.SalesforceScreen
import app.tinks.tink.secureweb.SecureWebScreen
import app.tinks.tink.settings.SettingsScreen
import app.tinks.tink.speaking.SpeakingRoute
import app.tinks.tink.speaking.SpeakingScenarioDetailRoute
import app.tinks.tink.story.StoryDetailScreen
import app.tinks.tink.story.StoryListScreen
import app.tinks.tink.time.TimeEvent
import app.tinks.tink.time.TimeScreen
import app.tinks.tink.time.TimeViewModel
import app.tinks.tink.ui.components.AppSnackbarBus
import app.tinks.tink.weight.WeightHistoryScreen
import app.tinks.tink.weight.WeightScreen
import app.tinks.tink.zi.ZiHandwritingRoute
import app.tinks.tink.zi.ZiScreen
import app.tinks.tink.zi.ZiViewModel
import app.tinks.tink.zi.english.EnglishLettersHubRoute
import app.tinks.tink.zi.english.EnglishLettersHubViewModel
import app.tinks.tink.zi.english.EnglishMissileGameRoute
import app.tinks.tink.zi.english.EnglishReadRoute
import app.tinks.tink.zi.english.EnglishWriteRoute
import app.tinks.tink.zi.game.ZiGameRoute
import app.tinks.tink.zi.zilist.LearntZiListScreen
import app.tinks.tink.zi.zilist.WrittenZiListScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyApp(
    modifier: Modifier = Modifier,
    quickAddRequestId: Int = 0,
    openAddFromQuickSettings: Boolean = false,
    onQuickSettingsRequestConsumed: () -> Unit = {},
    sharedYtUrl: String? = null,
    ytShareRequestId: String? = null,
    onYtShareConsumed: () -> Unit = {},
) {
    var savedRandomPage by rememberSaveable { mutableStateOf<String?>(null) }
    val backStack = remember {
        mutableStateListOf<MyNavKey>().apply {
            if (savedRandomPage == null) add(ScreenA) else {
                add(ScreenRandom)
                if (savedRandomPage == "play") add(ScreenRandomPlay)
                if (savedRandomPage == "editor") add(ScreenRandomWheelEditor)
            }
        }
    }
    val currentKey = backStack.lastOrNull()
    val currentTopDestination = currentKey?.topDestination()
    SideEffect {
        savedRandomPage = when (currentKey) {
            ScreenRandom -> "settings"
            ScreenRandomPlay -> "play"
            ScreenRandomWheelEditor -> "editor"
            else -> null
        }
    }
    val randomViewModel = hiltViewModel<RandomViewModel>()
    val randomSettings by randomViewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val randomAudio = if (currentTopDestination == ScreenRandom) {
        val audio = remember { RandomAudio(context.applicationContext) }
        DisposableEffect(audio) { onDispose { audio.close() } }
        audio
    } else null
    var pendingQuickAddRequestId by remember { mutableStateOf<Int?>(null) }
    var handledQuickAddRequestId by remember { mutableStateOf<Int?>(null) }
    var homeQuickAddRequestCounter by remember { mutableStateOf(0) }
    var pendingDiaryComposeRequestId by remember { mutableStateOf<Int?>(null) }
    var homeDiaryComposeRequestCounter by remember { mutableStateOf(0) }

    val onNavigate: (MyNavKey) -> Unit = { destination ->
        if (currentKey != destination) {
            if (backStack.isNotEmpty()) {
                backStack.removeLast()
            }
            backStack.add(destination)
        }
    }

    val openTimeAddFromHome = {
        homeQuickAddRequestCounter += 1
        pendingQuickAddRequestId = -homeQuickAddRequestCounter
        onNavigate(ScreenTime)
    }

    val openNewDiaryFromHome = {
        homeDiaryComposeRequestCounter += 1
        pendingDiaryComposeRequestId = homeDiaryComposeRequestCounter
        onNavigate(ScreenDiaryLoom)
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeLast()
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    var menuExpanded by remember { mutableStateOf(false) }
    val timeViewModel = hiltViewModel<TimeViewModel>()

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        AppSnackbarBus.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction()
            }
        }
    }

    LaunchedEffect(ytShareRequestId) {
        if (ytShareRequestId != null && sharedYtUrl != null) onNavigate(ScreenYt)
    }

    LaunchedEffect(openAddFromQuickSettings, quickAddRequestId) {
        if (openAddFromQuickSettings) {
            onNavigate(ScreenTime)
            pendingQuickAddRequestId = quickAddRequestId
            onQuickSettingsRequestConsumed()
        }
    }

    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                Modifier
                    .width(280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "Tink's 2026",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(24.dp)
                )
                HorizontalDivider()
                allTopDestinations.forEach { dest ->
                    NavigationDrawerItem(
                        label = { Text(dest.label) },
                        icon = {
                            when (dest) {
                                is ScreenBooks -> {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_readkeeperlogo),
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(24.dp),
                                        tint = Color.Unspecified,
                                    )
                                }
                                is ScreenDiaryLoom -> {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_diaryloom_logo),
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(24.dp),
                                        tint = Color.Unspecified,
                                    )
                                }
                                is ScreenLeeter -> {
                                    Icon(
                                        painter = painterResource(R.drawable.leeter),
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(24.dp),
                                        tint = Color.Unspecified,
                                    )
                                }
                                else -> {
                                    Icon(dest.icon, dest.label)
                                }
                            }
                        },
                        selected = currentTopDestination == dest,
                        onClick = {
                            onNavigate(dest)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag(dest.drawerTestTag())
                    )
                }
            }
        },
        drawerState = drawerState,
        gesturesEnabled = currentKey !is ScreenSecureWeb && currentKey != ScreenRandomPlay && currentKey != ScreenZiGame && currentKey != ScreenEnglishGame && currentKey != ScreenPlantCamera
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = if (currentKey == ScreenRandomPlay || currentKey == ScreenRandomWheelEditor || currentKey == ScreenZiGame || currentKey == ScreenEnglishGame || currentKey == ScreenPlantCamera) WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
            snackbarHost = {
                if (currentKey != ScreenRandomPlay && currentKey != ScreenZiGame && currentKey != ScreenEnglishGame && currentKey != ScreenPlantCamera) SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                if (currentKey !is ScreenBooks && currentKey !is ScreenDiaryLoom && currentKey != ScreenConnect && currentKey != ScreenWeight && currentKey != ScreenSpeaking && currentKey !is ScreenSpeakingScenario && currentKey != ScreenRandomPlay && currentKey != ScreenRandomWheelEditor && currentKey != ScreenZiGame && currentKey != ScreenEnglishGame && currentKey != ScreenPlantCamera) {
                    TopAppBar(
                    title = {
                        if (currentKey is ScreenLeeter) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.leeter),
                                    contentDescription = "LeetKeeper",
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(currentKey.label)
                            }
                        } else {
                            Text(if (currentKey == ScreenA) "Tink" else currentKey?.label ?: "响应式应用")
                        }
                    },
                    // 左上角添加菜单按钮，点击打开抽屉
                    navigationIcon = {
                        if (currentKey in allTopDestinations) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("top_bar_menu_button")
                            ) {
                                Icon(
                                    Icons.Filled.Menu,
                                    contentDescription = "打开抽屉"
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { navigateBack() },
                                modifier = Modifier.testTag("top_bar_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回上级"
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentKey == ScreenTime) {
                            IconButton(
                                onClick = { timeViewModel.onEvent(TimeEvent.OpenLabelManager) },
                                modifier = Modifier.testTag("top_bar_time_labels_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Label, contentDescription = "Time labels")
                            }
                        }
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("设置") },
                                onClick = {
                                    menuExpanded = false
                                    backStack.add(ScreenSettings)
                                }
                            )
                        }
                    }
                    )
                }
            }
        ) { paddingValues ->
            NavDisplay(
                backStack = backStack,
                modifier = Modifier
                    .padding(paddingValues)
                    .then(if (currentTopDestination == ScreenRandom) Modifier.consumeWindowInsets(paddingValues) else Modifier)
                    .fillMaxSize(),
                onBack = { navigateBack() },
            ) { key ->
                NavEntry(key) {
                    when (key) {
                        ScreenRandom -> RandomSettingsScreen(
                            settings = randomSettings,
                            onChange = randomViewModel::update,
                            onEditWheel = { backStack.add(ScreenRandomWheelEditor) },
                            onPlay = { randomViewModel.preparePlay(); backStack.add(ScreenRandomPlay) },
                            speechUnavailable = randomAudio?.speechUnavailable == true,
                        )
                        ScreenRandomPlay -> RandomPlayRoute(randomViewModel, randomAudio, currentKey == ScreenRandomPlay)
                        ScreenRandomWheelEditor -> RandomWheelEditor(
                            settings = randomSettings,
                            onSave = { randomViewModel.update(it); navigateBack() },
                            onCancel = { navigateBack() },
                        )
                        is ScreenA -> HomeScreen(
                            hiltViewModel(),
                            onAddTime = openTimeAddFromHome,
                            onNewDiary = openNewDiaryFromHome,
                        )
                        is ScreenWeight -> HealthRoute(
                            healthViewModel = hiltViewModel(),
                            weightViewModel = hiltViewModel(),
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenWeightHistory = { backStack.add(ScreenWeightHistory) },
                        )
                        is ScreenWeightHistory -> WeightHistoryScreen(hiltViewModel())
                        is ScreenHair -> HaircutScreen(hiltViewModel())
                        is ScreenLeeter -> LeetKeeperScreen(hiltViewModel())
                        is ScreenZi -> {
                            val englishHubVm = hiltViewModel<EnglishLettersHubViewModel>()
                            val englishSnap by englishHubVm.snapshot.collectAsStateWithLifecycle()
                            ZiScreen(
                                viewModel = hiltViewModel(),
                                englishReadCount = englishSnap.readMasteredCount,
                                englishWriteCount = englishSnap.writeMasteredCount,
                                onReadList = { backStack.add(ScreenLearntZi) },
                                onWrittenList = { backStack.add(ScreenWrittenZi) },
                                onAddWritten = { backStack.add(ScreenZiHandwriting()) },
                                onOpenTestGame = { backStack.add(ScreenZiGame) },
                                onOpenEnglishLetters = { backStack.add(ScreenEnglishLetters) },
                                onStoryListNavigation = { backStack.add(ScreenStoryList) }
                            )
                        }
                        is ScreenZiGame -> {
                            val ziViewModel = hiltViewModel<ZiViewModel>()
                            ZiGameRoute(
                                viewModel = hiltViewModel(),
                                onExit = { syncedMissed ->
                                    if (syncedMissed) ziViewModel.refreshAllData()
                                    if (backStack.lastOrNull() == ScreenZiGame) navigateBack()
                                },
                            )
                        }
                        is ScreenEnglishLetters -> EnglishLettersHubRoute(
                            viewModel = hiltViewModel(),
                            onOpenRead = { backStack.add(ScreenEnglishRead) },
                            onOpenWrite = { backStack.add(ScreenEnglishWrite) },
                            onOpenGame = { backStack.add(ScreenEnglishGame) },
                        )
                        is ScreenEnglishRead -> EnglishReadRoute(
                            viewModel = hiltViewModel(),
                        )
                        is ScreenEnglishWrite -> EnglishWriteRoute(
                            viewModel = hiltViewModel(),
                        )
                        is ScreenEnglishGame -> EnglishMissileGameRoute(
                            viewModel = hiltViewModel(),
                            onExit = {
                                if (backStack.lastOrNull() == ScreenEnglishGame) navigateBack()
                            },
                        )
                        is ScreenLearntZi -> LearntZiListScreen(hiltViewModel())
                        ScreenWrittenZi -> WrittenZiListScreen(hiltViewModel())
                        is ScreenZiHandwriting -> ZiHandwritingRoute(
                            boardId = key.boardId,
                            viewModel = hiltViewModel(),
                            onSaved = { if (backStack.lastOrNull() == key) navigateBack() },
                        )
                        is ScreenMerriam -> MerriamScreen(hiltViewModel())
                        is ScreenTime -> {
                            LaunchedEffect(pendingQuickAddRequestId) {
                                val requestId = pendingQuickAddRequestId
                                if (requestId != null && requestId != handledQuickAddRequestId) {
                                    timeViewModel.onEvent(TimeEvent.OpenAddDialog)
                                    handledQuickAddRequestId = requestId
                                }
                            }
                            TimeScreen(timeViewModel)
                        }
                        is ScreenSettings -> SettingsScreen(hiltViewModel())
                        ScreenConnect -> ConnectScreen(
                            viewModel = hiltViewModel(),
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                        )
                        ScreenSpeaking -> SpeakingRoute(
                            viewModel = hiltViewModel(),
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenScenarioDetail = { packId ->
                                backStack.add(ScreenSpeakingScenario(packId))
                            },
                        )
                        is ScreenSpeakingScenario -> SpeakingScenarioDetailRoute(
                            packId = key.packId,
                            viewModel = hiltViewModel(),
                            onBack = { navigateBack() },
                        )
                        is ScreenBooks -> BookScreen(
                            hiltViewModel(),
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                        )
                        is ScreenDiaryLoom -> DiaryScreen(
                            hiltViewModel(),
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            newDiaryRequestId = pendingDiaryComposeRequestId ?: 0,
                            onNewDiaryRequestConsumed = {
                                pendingDiaryComposeRequestId = null
                            },
                        )
                        is ScreenLottery -> LotteryScreen(
                            hiltViewModel(),
                            onOpenHistoryStats = { backStack.add(ScreenLotteryHistoryStats) },
                        )
                        is ScreenLotteryHistoryStats -> LotteryHistoryStatsScreen(hiltViewModel())
                        is ScreenSalesforce -> SalesforceScreen(hiltViewModel())
                        is ScreenSecureWeb -> SecureWebScreen()
                        is ScreenYt -> YtScreen(hiltViewModel(), sharedYtUrl, ytShareRequestId, onYtShareConsumed)
                        is ScreenStoryList -> StoryListScreen(
                            hiltViewModel(),
                            onStoryClick = { story ->
                                backStack.add(ScreenStoryDetail(story.id))
                            }
                        )
                        is ScreenStoryDetail -> StoryDetailScreen(
                            hiltViewModel(),
                            storyId = key.storyId
                        )
                        ScreenPlant -> PlantHomeScreen(
                            viewModel = hiltViewModel(),
                            onOpenCamera = { backStack.add(ScreenPlantCamera) },
                            onOpenDex = { backStack.add(ScreenPlantDex) },
                            onOpenSpecies = { speciesId -> backStack.add(ScreenPlantDetail(speciesId)) },
                        )
                        ScreenPlantDex -> PlantDexScreen(
                            viewModel = hiltViewModel(),
                            onOpenSpecies = { speciesId -> backStack.add(ScreenPlantDetail(speciesId)) },
                            onOpenCamera = { backStack.add(ScreenPlantCamera) },
                        )
                        ScreenPlantCamera -> PlantCameraScreen(
                            viewModel = hiltViewModel(),
                            onClose = { navigateBack() },
                            onOpenSpeciesDetail = { speciesId ->
                                if (backStack.lastOrNull() == ScreenPlantCamera) {
                                    backStack.removeLast()
                                }
                                backStack.add(ScreenPlantDetail(speciesId))
                            },
                        )
                        is ScreenPlantDetail -> PlantDetailScreen(
                            speciesId = key.speciesId,
                            viewModel = hiltViewModel(),
                            onSpeciesRemoved = {
                                if (backStack.lastOrNull() == key) {
                                    navigateBack()
                                }
                            },
                            onOpenCamera = { backStack.add(ScreenPlantCamera) },
                        )
                    }
                }
            }
        }
    }
}

private fun MyNavKey.drawerTestTag(): String = when (this) {
    ScreenRandom -> "drawer_destination_random"
    ScreenRandomPlay -> "random_play_destination"
    ScreenRandomWheelEditor -> "random_wheel_editor_destination"
    ScreenA -> "drawer_destination_home"
    ScreenWeight -> "drawer_destination_weight"
    ScreenHair -> "drawer_destination_hair"
    ScreenLeeter -> "drawer_destination_leeter"
    ScreenZi -> "drawer_destination_zi"
    ScreenMerriam -> "drawer_destination_merriam"
    ScreenTime -> "drawer_destination_time"
    ScreenBooks -> "drawer_destination_books"
    ScreenDiaryLoom -> "drawer_destination_diaryloom"
    ScreenConnect -> "drawer_destination_connect"
    ScreenSpeaking -> "drawer_destination_speaking"
    is ScreenSpeakingScenario -> "drawer_destination_speaking_scenario"
    ScreenLottery -> "drawer_destination_lottery"
    ScreenSalesforce -> "drawer_destination_salesforce"
    ScreenLotteryHistoryStats -> "drawer_destination_lottery_history_stats"
    ScreenSettings -> "drawer_destination_settings"
    ScreenSecureWeb -> "drawer_destination_secure_web"
    ScreenYt -> "drawer_destination_yt"
    ScreenLearntZi -> "drawer_destination_learnt_zi"
    ScreenWrittenZi -> "drawer_destination_written_zi"
    is ScreenZiHandwriting -> "drawer_destination_zi_handwriting"
    ScreenZiGame -> "drawer_destination_zi_game"
    ScreenEnglishLetters -> "drawer_destination_english_letters"
    ScreenEnglishRead -> "drawer_destination_english_read"
    ScreenEnglishWrite -> "drawer_destination_english_write"
    ScreenEnglishGame -> "drawer_destination_english_game"
    ScreenStoryList -> "drawer_destination_story_list"
    is ScreenStoryDetail -> "drawer_destination_story_detail"
    ScreenWeightHistory -> "drawer_destination_weight_history"
    ScreenPlant -> "drawer_destination_plant"
    ScreenPlantDex -> "drawer_destination_plant_dex"
    ScreenPlantCamera -> "drawer_destination_plant_camera"
    is ScreenPlantDetail -> "drawer_destination_plant_detail"
}
