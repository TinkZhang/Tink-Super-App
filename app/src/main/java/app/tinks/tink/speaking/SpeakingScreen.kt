package app.tinks.tink.speaking

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kotlin.math.max

@Composable
fun SpeakingRoute(
    viewModel: SpeakingViewModel,
    onOpenDrawer: () -> Unit,
    onOpenScenarioDetail: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    LaunchedEffect(state.needsMicPermissionPrompt) {
        if (state.needsMicPermissionPrompt) {
            viewModel.dismissPermissionPrompt()
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    SpeakingScreen(
        state = state,
        onOpenDrawer = onOpenDrawer,
        onSelectTab = viewModel::selectTab,
        onSelectPack = { packId -> viewModel.selectPack(packId) },
        onOpenScenarioDetail = onOpenScenarioDetail,
        onJumpToSentence = { sentence -> viewModel.jumpToSentence(sentence, autoStart = false) },
        onToggleLoop = {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.requestStartOrToggleHandsFree(hasMic)
        },
        onPreviewSentence = viewModel::replayCurrentTargetOnly,
        onSkipNext = viewModel::skipNext,
        onStopLoop = viewModel::stopSession,
        onSearchQueryChange = viewModel::setSearchQuery,
        onSetSettingsSheetOpen = viewModel::setSettingsSheetOpen,
        onUpdatePassThreshold = viewModel::updatePassThreshold,
        onUpdateVoiceHints = viewModel::updateVoiceHintsEnabled,
        onStartReviewLoop = viewModel::startReviewQueueSession,
        onRemoveReviewItem = viewModel::removeReviewBookmark,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakingScreen(
    state: SpeakingUiState,
    onOpenDrawer: () -> Unit = {},
    onSelectTab: (SpeakingTab) -> Unit = {},
    onSelectPack: (String) -> Unit = {},
    onOpenScenarioDetail: (String) -> Unit = {},
    onJumpToSentence: (SpeakingSentenceItem) -> Unit = {},
    onToggleLoop: () -> Unit = {},
    onPreviewSentence: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onStopLoop: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSetSettingsSheetOpen: (Boolean) -> Unit = {},
    onUpdatePassThreshold: (Int) -> Unit = {},
    onUpdateVoiceHints: (Boolean) -> Unit = {},
    onStartReviewLoop: () -> Unit = {},
    onRemoveReviewItem: (String) -> Unit = {},
) {
    val topTitle = when (state.selectedTab) {
        SpeakingTab.Practice -> if (state.isReviewPracticeMode) "错题重练" else "口语跟读"
        SpeakingTab.Scenarios -> "场景语料库"
        SpeakingTab.Review -> "待复习本"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(topTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("top_bar_menu_button"),
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = "打开抽屉")
                    }
                },
                actions = {
                    // Icon-only Material settings button (no text label)
                    IconButton(
                        onClick = { onSetSettingsSheetOpen(true) },
                        modifier = Modifier.testTag("speaking_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "跟读过关设置",
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.selectedTab == SpeakingTab.Practice,
                    onClick = { onSelectTab(SpeakingTab.Practice) },
                    icon = { Icon(Icons.Filled.GraphicEq, contentDescription = "跟读训练") },
                    label = { Text("跟读训练") },
                    modifier = Modifier.testTag("speaking_nav_practice"),
                )
                NavigationBarItem(
                    selected = state.selectedTab == SpeakingTab.Scenarios,
                    onClick = { onSelectTab(SpeakingTab.Scenarios) },
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "场景语料") },
                    label = { Text("场景语料") },
                    modifier = Modifier.testTag("speaking_nav_scenarios"),
                )
                NavigationBarItem(
                    selected = state.selectedTab == SpeakingTab.Review,
                    onClick = { onSelectTab(SpeakingTab.Review) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (state.reviewItems.isNotEmpty()) {
                                    Badge { Text("${state.reviewItems.size}") }
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = "待复习本")
                        }
                    },
                    label = { Text("待复习本") },
                    modifier = Modifier.testTag("speaking_nav_review"),
                )
            }
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            when (state.selectedTab) {
                SpeakingTab.Practice -> PracticeTabContent(
                    state = state,
                    modifier = Modifier.padding(innerPadding),
                    onSelectPack = onSelectPack,
                    onToggleLoop = onToggleLoop,
                    onPreviewSentence = onPreviewSentence,
                    onSkipNext = onSkipNext,
                    onStopLoop = onStopLoop,
                )
                SpeakingTab.Scenarios -> ScenariosTabContent(
                    state = state,
                    modifier = Modifier.padding(innerPadding),
                    onSearchQueryChange = onSearchQueryChange,
                    onOpenScenarioDetail = onOpenScenarioDetail,
                    onJumpToSentence = onJumpToSentence,
                )
                SpeakingTab.Review -> ReviewTabContent(
                    state = state,
                    modifier = Modifier.padding(innerPadding),
                    onStartReviewLoop = onStartReviewLoop,
                    onRemoveReviewItem = onRemoveReviewItem,
                    onJumpToSentence = onJumpToSentence,
                )
            }
        }

        if (state.isSettingsSheetOpen) {
            SpeakingSettingsBottomSheet(
                passThreshold = state.passThreshold,
                voiceHintsEnabled = state.voiceHintsEnabled,
                onUpdatePassThreshold = onUpdatePassThreshold,
                onUpdateVoiceHints = onUpdateVoiceHints,
                onDismiss = { onSetSettingsSheetOpen(false) },
            )
        }
    }
}

@Composable
private fun PracticeTabContent(
    state: SpeakingUiState,
    modifier: Modifier = Modifier,
    onSelectPack: (String) -> Unit,
    onToggleLoop: () -> Unit,
    onPreviewSentence: () -> Unit,
    onSkipNext: () -> Unit,
    onStopLoop: () -> Unit,
) {
    var packMenuExpanded by remember { mutableStateOf(false) }
    val currentSentence = state.currentSentence
    val matchedResult = state.latestResult?.takeIf { it.sentenceId == currentSentence?.id }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("speaking_practice_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { packMenuExpanded = true }
                            .testTag("speaking_pack_selector"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = scenarioMaterialIcon(state.selectedPack?.id.orEmpty()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = if (state.isReviewPracticeMode) {
                                    "错题复习"
                                } else {
                                    state.selectedPack?.title ?: "选择场景"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = packMenuExpanded,
                        onDismissRequest = { packMenuExpanded = false },
                    ) {
                        state.packs.forEach { pack ->
                            DropdownMenuItem(
                                text = { Text("${pack.title} (${pack.sentences.size})") },
                                leadingIcon = {
                                    Icon(scenarioMaterialIcon(pack.id), contentDescription = null)
                                },
                                onClick = {
                                    packMenuExpanded = false
                                    onSelectPack(pack.id)
                                },
                            )
                        }
                    }
                }

                Text(
                    text = "${minOf(state.activeSentences.size, state.currentIndex + 1)} / ${maxOf(1, state.activeSentences.size)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (currentSentence != null) {
            item {
                SentenceHeroCard(
                    sentence = currentSentence,
                    result = matchedResult,
                    bestScore = state.bestScores[currentSentence.id],
                    passThreshold = state.passThreshold,
                )
            }

            item {
                PitchContourCard(
                    targetContour = matchedResult?.targetContour64 ?: currentSentence.fingerprint.contour64,
                    userContour = matchedResult?.userContour64,
                )
            }
        }

        item {
            if (matchedResult != null) {
                ScoreBreakdownCard(result = matchedResult)
            } else {
                EyesFreeGuideCard(passThreshold = state.passThreshold)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.phase is LoopPhase.Listening) {
                        LinearProgressIndicator(
                            progress = { state.liveMicLevel.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(52.dp)
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                    Text(
                        text = state.statusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onToggleLoop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("speaking_toggle_loop_button"),
                    colors = if (state.isRunningHandsFree) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) {
                    Icon(
                        imageVector = if (state.isRunningHandsFree) Icons.Filled.Pause else Icons.Filled.Headphones,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            state.isRunningHandsFree -> "正在后台循环（可按电源键熄屏 · 点击暂停）"
                            state.isPaused -> "继续熄屏跟读循环"
                            else -> "开始熄屏自动跟读"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onPreviewSentence,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaking_preview_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("试听本句")
                    }

                    FilledTonalButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaking_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("下一句")
                    }

                    if (state.isRunningHandsFree || state.isPaused) {
                        FilledTonalButton(
                            onClick = onStopLoop,
                            modifier = Modifier.testTag("speaking_stop_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "停止循环",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceHeroCard(
    sentence: SpeakingSentenceItem,
    result: ProsodyEvaluationResult?,
    bestScore: Int?,
    passThreshold: Int,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = sentence.voiceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (bestScore != null) {
                    val passed = bestScore >= passThreshold
                    val tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = tint,
                        )
                        Text(
                            text = "最佳 $bestScore",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tint,
                        )
                    }
                }
            }

            if (result != null && result.words.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    result.words.forEach { w ->
                        val isGood = w.issue == WordDiagnosticIssue.GOOD
                        val isMissed = w.issue == WordDiagnosticIssue.MISSED_WORD
                        val bg = when {
                            isGood -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            isMissed -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.tertiaryContainer
                        }
                        val fg = when {
                            isGood -> MaterialTheme.colorScheme.onSurface
                            isMissed -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onTertiaryContainer
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                            Text(
                                text = w.word,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                textDecoration = if (isGood) TextDecoration.None else TextDecoration.Underline,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = sentence.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = sentence.chineseMeaning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier
                        .size(15.dp)
                        .padding(top = 1.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = sentence.prosodyFocus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PitchContourCard(
    targetContour: List<Double>,
    userContour: List<Double>?,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val userColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Semitone 相对语调曲线",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendLine(color = primaryColor, label = "示范")
                    if (userContour != null) {
                        LegendLine(color = userColor, label = "跟读")
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
            ) {
                val midY = size.height * 0.52f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )

                val allValues = targetContour + (userContour ?: emptyList())
                val maxAbs = max(4.5, (allValues.maxOfOrNull { abs(it) } ?: 4.5) * 1.12)

                fun point(idx: Int, count: Int, semitone: Double): Offset {
                    val x = idx.toFloat() / max(1, count - 1).toFloat() * size.width
                    val y = (midY - (semitone / maxAbs).toFloat() * (size.height * 0.42f))
                        .coerceIn(4f, size.height - 4f)
                    return Offset(x, y)
                }

                if (targetContour.size > 1) {
                    val path = Path().apply {
                        val p0 = point(0, targetContour.size, targetContour[0])
                        moveTo(p0.x, p0.y)
                        for (i in 1 until targetContour.size) {
                            val pt = point(i, targetContour.size, targetContour[i])
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                if (userContour != null && userContour.size > 1) {
                    val uPath = Path().apply {
                        val p0 = point(0, userContour.size, userContour[0])
                        moveTo(p0.x, p0.y)
                        for (i in 1 until userContour.size) {
                            val pt = point(i, userContour.size, userContour[i])
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = uPath,
                        color = userColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendLine(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(3.dp)
                .background(color, CircleShape),
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ScoreBreakdownCard(result: ProsodyEvaluationResult) {
    val accent = if (result.passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    CircularProgressIndicator(
                        progress = { (result.overallScore / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.18f),
                        strokeWidth = 5.dp,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${result.overallScore}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                        )
                        Text(
                            text = if (result.passed) "PASS" else "RETRY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DimensionMiniBar("Intonation", result.dimensions.intonation, Modifier.weight(1f))
                        DimensionMiniBar("Stress", result.dimensions.stress, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DimensionMiniBar("Rhythm", result.dimensions.rhythm, Modifier.weight(1f))
                        DimensionMiniBar("Timing", result.dimensions.timing, Modifier.weight(1f))
                    }
                }
            }

            if (result.detailedFeedback.isNotEmpty()) {
                HorizontalDivider()
                result.detailedFeedback.forEach { tip ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (result.passed) Icons.Filled.CheckCircle else Icons.Filled.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier
                                .size(15.dp)
                                .padding(top = 1.dp),
                            tint = accent,
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionMiniBar(label: String, score: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = "$score", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
        )
    }
}

@Composable
private fun EyesFreeGuideCard(passThreshold: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.HeadsetMic,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "支持锁屏熄屏 · 免手自动推进",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "开启后启动前台音频服务：播美式男声示范 → 提示音后跟读 → 满 $passThreshold 分自动朗读下一句（支持耳机按键跳句）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScenariosTabContent(
    state: SpeakingUiState,
    modifier: Modifier = Modifier,
    onSearchQueryChange: (String) -> Unit,
    onOpenScenarioDetail: (String) -> Unit,
    onJumpToSentence: (SpeakingSentenceItem) -> Unit,
) {
    val trimmedQuery = state.searchQuery.trim().lowercase()
    val searchResults = remember(trimmedQuery, state.packs) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            buildList {
                for (pack in state.packs) {
                    for (sentence in pack.sentences) {
                        if (sentence.text.lowercase().contains(trimmedQuery) ||
                            sentence.chineseMeaning.lowercase().contains(trimmedQuery) ||
                            pack.title.lowercase().contains(trimmedQuery) ||
                            pack.categoryBadge.lowercase().contains(trimmedQuery)
                        ) {
                            add(pack to sentence)
                            if (size >= 80) return@buildList
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("speaking_scenarios_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.packs.size} 大场景 · ${state.totalSentenceCount} 句地道美语",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "已通关 ${state.completedSentenceIds.size} / ${state.totalSentenceCount} 句 · 全量内置零流量",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            (state.completedSentenceIds.size.toFloat() / maxOf(1, state.totalSentenceCount).toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .width(58.dp)
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speaking_search_input"),
                singleLine = true,
                shape = CircleShape,
                placeholder = { Text("搜索英文短句、中文含义或场景") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "清除搜索")
                        }
                    }
                },
            )
        }

        if (trimmedQuery.isEmpty()) {
            items(state.packs, key = { it.id }) { pack ->
                val done = state.completedCountInPack(pack)
                val total = maxOf(1, pack.sentences.size)
                val resumeIdx = state.savedSentenceIndexForPack(pack.id)

                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScenarioDetail(pack.id) }
                        .testTag("speaking_scenario_${pack.id}"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = scenarioMaterialIcon(pack.id),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = pack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = pack.categoryBadge,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Text(
                                text = pack.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LinearProgressIndicator(
                                    progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(5.dp)
                                        .clip(CircleShape),
                                )
                                Text(
                                    text = "$done/$total 通关" + if (resumeIdx > 0) " · 上次 #${resumeIdx + 1}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(searchResults, key = { it.second.id }) { (pack, sentence) ->
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToSentence(sentence) },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = pack.categoryBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            state.bestScores[sentence.id]?.let { best ->
                                Text(
                                    text = "${best}分",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (best >= state.passThreshold) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                )
                            }
                        }
                        Text(
                            text = sentence.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = sentence.chineseMeaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewTabContent(
    state: SpeakingUiState,
    modifier: Modifier = Modifier,
    onStartReviewLoop: () -> Unit,
    onRemoveReviewItem: (String) -> Unit,
    onJumpToSentence: (SpeakingSentenceItem) -> Unit,
) {
    if (state.reviewItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("speaking_review_empty"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "暂无待复习短句",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "在熄屏自动循环中若某句连续 3 次未达 ${state.passThreshold} 分，会自动收纳至此处供集中突破。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("speaking_review_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Button(
                    onClick = onStartReviewLoop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speaking_start_review_loop_button"),
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("一键开启错题熄屏循环 (${state.reviewItems.size} 句)", fontWeight = FontWeight.Bold)
                }
            }

            items(state.reviewItems, key = { it.sentence.id }) { item ->
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToSentence(item.sentence) },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.sentence.text,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = { onRemoveReviewItem(item.sentence.id) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("speaking_remove_review_${item.sentence.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "移除错题",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Text(
                            text = item.latestResult.detailedFeedback.firstOrNull() ?: item.sentence.prosodyFocus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            text = "最佳 ${item.bestScore}分 · Intonation ${item.latestResult.dimensions.intonation} · Stress ${item.latestResult.dimensions.stress} · Rhythm ${item.latestResult.dimensions.rhythm} · Timing ${item.latestResult.dimensions.timing}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakingScenarioDetailRoute(
    packId: String,
    viewModel: SpeakingViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pack = state.packs.firstOrNull { it.id == packId }

    SpeakingScenarioDetailScreen(
        pack = pack,
        bestScores = state.bestScores,
        passThreshold = state.passThreshold,
        resumeIndex = state.savedSentenceIndexForPack(packId),
        onBack = onBack,
        onStartFromResume = {
            viewModel.selectPack(packId, autoStart = true)
            onBack()
        },
        onSelectSentence = { sentence ->
            viewModel.jumpToSentence(sentence, autoStart = false)
            onBack()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakingScenarioDetailScreen(
    pack: SpeakingPack?,
    bestScores: Map<String, Int>,
    passThreshold: Int,
    resumeIndex: Int,
    onBack: () -> Unit,
    onStartFromResume: () -> Unit,
    onSelectSentence: (SpeakingSentenceItem) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(pack?.title ?: "场景详情") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_bar_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回上级")
                    }
                },
            )
        },
    ) { innerPadding ->
        if (pack == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("未找到该场景语料")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("speaking_scenario_detail_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Button(
                        onClick = onStartFromResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speaking_scenario_resume_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "从上次进度开始熄屏跟读（第 ${resumeIndex + 1} 句）",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                items(pack.sentences, key = { it.id }) { sentence ->
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSentence(sentence) },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(26.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${sentence.order}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = sentence.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = sentence.chineseMeaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = sentence.prosodyFocus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            bestScores[sentence.id]?.let { best ->
                                Text(
                                    text = "$best",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (best >= passThreshold) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeakingSettingsBottomSheet(
    passThreshold: Int,
    voiceHintsEnabled: Boolean,
    onUpdatePassThreshold: (Int) -> Unit,
    onUpdateVoiceHints: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("speaking_settings_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "跟读过关设置",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = "过关分数线（达标自动播放通关提示并朗读下一句）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(75, 80, 85, 90).forEach { value ->
                    FilterChip(
                        selected = passThreshold == value,
                        onClick = { onUpdatePassThreshold(value) },
                        label = { Text("${value}分") },
                        modifier = Modifier.testTag("speaking_threshold_$value"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "未达标短语音点拨",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "自动用简短美式男声点拨最弱维度（如 More word stress）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = voiceHintsEnabled,
                    onCheckedChange = onUpdateVoiceHints,
                    modifier = Modifier.testTag("speaking_voice_hints_switch"),
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

internal fun scenarioMaterialIcon(packId: String): ImageVector = when {
    packId.contains("shopping") -> Icons.Filled.ShoppingBag
    packId.contains("grocery") -> Icons.Filled.ShoppingCart
    packId.contains("coffee") -> Icons.Filled.LocalCafe
    packId.contains("restaurant") -> Icons.Filled.Restaurant
    packId.contains("money") -> Icons.Filled.CreditCard
    packId.contains("work") -> Icons.Filled.Groups
    packId.contains("tech") -> Icons.Filled.LaptopMac
    packId.contains("office") -> Icons.Filled.LocalCafe
    packId.contains("career") -> Icons.Filled.Work
    packId.contains("phone") -> Icons.Filled.Videocam
    packId.contains("sports") -> Icons.Filled.DirectionsRun
    packId.contains("travel") -> Icons.Filled.Flight
    packId.contains("hotel") -> Icons.Filled.Hotel
    packId.contains("commuting") -> Icons.Filled.DirectionsCar
    packId.contains("health") -> Icons.Filled.MedicalServices
    packId.contains("morning") -> Icons.Filled.Home
    packId.contains("apartment") -> Icons.Filled.Build
    packId.contains("social") -> Icons.Filled.Celebration
    packId.contains("movies") -> Icons.Filled.Movie
    else -> Icons.Filled.Forum
}
