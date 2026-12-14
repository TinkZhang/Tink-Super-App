package app.tinks.tink.zi.english

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin

private val SpaceBgDeep = Color(0xFF0B0E23)
private val SpacePanel = Color(0xFF171C3A)
private val SpaceHudBg = Color(0xFF121633)
private val SpaceIndigo = Color(0xFF6366F1)
private val SpaceCyan = Color(0xFF38BDF8)
private val SpaceCyanLight = Color(0xFFBAE6FD)
private val SpaceSlate = Color(0xFF475569)
private val SpaceGold = Color(0xFFFACC15)
private val SpaceGoldLight = Color(0xFFFEF08A)
private val SpaceGreen = Color(0xFF22C55E)
private val SpaceGreenLight = Color(0xFFBBF7D0)
private val SpaceGreenDark = Color(0xFF052E16)
private val SpaceRose = Color(0xFFF43F5E)
private val SpaceRoseLight = Color(0xFFFECDD3)
private val SpaceOrange = Color(0xFFF97316)
private val SpaceRed = Color(0xFFEF4444)
private val SpaceMuted = Color(0xFF94A3B8)
private val SpaceTextLight = Color(0xFFE2E8F0)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun EnglishMissileGameRoute(
    viewModel: EnglishMissileGameViewModel,
    onExit: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val audio = remember(context) { EnglishAudioController(context.applicationContext) }
    DisposableEffect(audio) {
        onDispose { audio.close() }
    }

    LaunchedEffect(viewModel, audio) {
        viewModel.soundEffects.collect { effect ->
            when (effect) {
                EnglishGameSoundEffect.MissileLaunch -> audio.playMissileLaunch()
                EnglishGameSoundEffect.Firework -> audio.playFirework()
                EnglishGameSoundEffect.Miss -> audio.playMiss()
                EnglishGameSoundEffect.StageClear -> audio.playStageClear()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.updateMicPermission(granted)
    }

    LaunchedEffect(context) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.updateMicPermission(granted)
        if (!granted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.requestedOrientation = previousOrientation
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseGame()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            viewModel.returnToLobby()
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase != EnglishGamePhase.Playing) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.tick(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    BackHandler {
        when (state.phase) {
            EnglishGamePhase.Playing -> viewModel.pauseGame()
            EnglishGamePhase.Paused -> viewModel.resumeGame()
            EnglishGamePhase.Result -> viewModel.returnToLobby()
            EnglishGamePhase.Lobby -> onExit()
        }
    }

    EnglishMissileGameScreen(
        state = state,
        onBack = {
            when (state.phase) {
                EnglishGamePhase.Lobby -> onExit()
                EnglishGamePhase.Playing -> viewModel.pauseGame()
                EnglishGamePhase.Paused -> viewModel.returnToLobby()
                EnglishGamePhase.Result -> viewModel.returnToLobby()
            }
        },
        onSelectStage = viewModel::selectStage,
        onSelectSpeed = viewModel::selectSpeed,
        onSelectCaseMode = viewModel::selectCaseMode,
        onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onDownloadModel = { viewModel.checkOrPrepareModel(autoDownload = true) },
        onStartGame = viewModel::startGame,
        onStartNextStage = viewModel::startNextStage,
        onPause = viewModel::pauseGame,
        onResume = viewModel::resumeGame,
        onToggleMic = viewModel::toggleListening,
        onSpeakLetter = { audio.speakLetter(it) },
    )
}

@Composable
internal fun EnglishMissileGameScreen(
    state: EnglishMissileGameUiState,
    onBack: () -> Unit = {},
    onSelectStage: (Int) -> Unit = {},
    onSelectSpeed: (EnglishGameSpeed) -> Unit = {},
    onSelectCaseMode: (EnglishGameCaseMode) -> Unit = {},
    onRequestMicPermission: () -> Unit = {},
    onDownloadModel: () -> Unit = {},
    onStartGame: () -> Unit = {},
    onStartNextStage: () -> Unit = {},
    onPause: () -> Unit = {},
    onResume: () -> Unit = {},
    onToggleMic: () -> Unit = {},
    onSpeakLetter: (Char) -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBgDeep)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("english_game_root"),
    ) {
        when (state.phase) {
            EnglishGamePhase.Lobby -> EnglishGameLobby(
                state = state,
                onBack = onBack,
                onSelectStage = onSelectStage,
                onSelectSpeed = onSelectSpeed,
                onSelectCaseMode = onSelectCaseMode,
                onRequestMicPermission = onRequestMicPermission,
                onDownloadModel = onDownloadModel,
                onStartGame = onStartGame,
            )

            EnglishGamePhase.Playing, EnglishGamePhase.Paused -> {
                EnglishGamePlayfield(
                    state = state,
                    onPause = onPause,
                    onToggleMic = onToggleMic,
                )
                if (state.phase == EnglishGamePhase.Paused) {
                    EnglishGamePauseOverlay(
                        stageTitle = state.selectedStage.displayTitle,
                        onResume = onResume,
                        onRestart = onStartGame,
                        onReturnLobby = onBack,
                    )
                }
            }

            EnglishGamePhase.Result -> EnglishGameResult(
                state = state,
                onNextStage = onStartNextStage,
                onReplay = onStartGame,
                onReturnLobby = onBack,
                onSpeakLetter = onSpeakLetter,
            )
        }
    }
}

@Composable
private fun EnglishGameLobby(
    state: EnglishMissileGameUiState,
    onBack: () -> Unit,
    onSelectStage: (Int) -> Unit,
    onSelectSpeed: (EnglishGameSpeed) -> Unit,
    onSelectCaseMode: (EnglishGameCaseMode) -> Unit,
    onRequestMicPermission: () -> Unit,
    onDownloadModel: () -> Unit,
    onStartGame: () -> Unit,
) {
    val stages = remember(state.highestUnlockedStage) {
        EnglishGameLevels.visibleStages(state.highestUnlockedStage)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("english_game_lobby"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpacePixelButton(
                text = "← 返回",
                background = Color(0xFF1E2448),
                borderColor = SpaceSlate,
                contentColor = SpaceTextLight,
                compact = true,
                onClick = onBack,
                modifier = Modifier.testTag("english_game_back_button"),
            )
            Text(
                text = "A-Z MISSILE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = SpaceCyan,
            )
            Text(
                text = "HI ${state.bestScore.toString().padStart(4, '0')}",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = SpaceGold,
            )
        }

        // Title banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpacePanel)
                .border(2.dp, SpaceCyan)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "字母导弹保卫战",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = SpaceGold,
            )
            Text(
                text = "读出掉落字母 · 导弹自动锁定击落！",
                fontSize = 12.sp,
                color = SpaceTextLight,
            )
            Text(
                text = state.selectedStage.displayTitle,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = SpaceCyan,
            )
        }

        // Mission / stage selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpacePanel)
                .border(2.dp, SpaceIndigo)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "选择防线关卡（纯本地保存）",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = SpaceMuted,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stages, key = { it.number }) { stage ->
                    val unlocked = stage.number <= state.highestUnlockedStage
                    val selected = stage.number == state.selectedStage.number
                    val stars = state.stageStars[stage.number] ?: 0
                    Column(
                        modifier = Modifier
                            .width(86.dp)
                            .background(if (selected) Color(0xFF1E2448) else Color(0xFF10142C))
                            .border(2.dp, if (selected) SpaceGold else if (unlocked) stage.primaryColor else SpaceSlate)
                            .clickable(enabled = unlocked) { onSelectStage(stage.number) }
                            .padding(8.dp)
                            .testTag("english_game_stage_${stage.number}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(if (unlocked) stage.primaryColor else SpaceSlate)
                                .border(2.dp, if (unlocked) stage.accentColor else Color(0xFF334155)),
                        )
                        Text(
                            text = stage.name,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (unlocked) Color.White else SpaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (unlocked) {
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (idx < stars) SpaceGold else Color(0xFF334155),
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "未解锁",
                                tint = SpaceMuted,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Case & speed controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpacePanel)
                .border(2.dp, SpaceIndigo)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("字母形态", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = SpaceMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    EnglishGameCaseMode.entries.forEach { mode ->
                        val active = state.caseMode == mode
                        SpacePixelButton(
                            text = mode.label,
                            background = if (active) SpaceCyan else Color(0xFF1E2448),
                            borderColor = if (active) SpaceCyanLight else SpaceSlate,
                            contentColor = if (active) Color(0xFF082F49) else SpaceTextLight,
                            compact = true,
                            onClick = { onSelectCaseMode(mode) },
                            modifier = Modifier.testTag("english_game_case_${mode.name}"),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("掉落速度", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = SpaceMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    EnglishGameSpeed.entries.forEach { speed ->
                        val active = state.speed == speed
                        SpacePixelButton(
                            text = speed.label,
                            background = if (active) SpaceCyan else Color(0xFF1E2448),
                            borderColor = if (active) SpaceCyanLight else SpaceSlate,
                            contentColor = if (active) Color(0xFF082F49) else SpaceTextLight,
                            compact = true,
                            onClick = { onSelectSpeed(speed) },
                            modifier = Modifier.testTag("english_game_speed_${speed.name}"),
                        )
                    }
                }
            }
        }

        // Offline English voice model status
        EnglishVoiceStatusBox(
            hasMicPermission = state.hasMicPermission,
            modelState = state.modelState,
            onRequestMicPermission = onRequestMicPermission,
            onDownloadModel = onDownloadModel,
        )

        Spacer(Modifier.height(4.dp))

        SpacePixelButton(
            text = "发射开始 ▶",
            background = if (state.canStartGame) SpaceGreen else Color(0xFF334155),
            borderColor = if (state.canStartGame) SpaceGreenLight else SpaceSlate,
            contentColor = if (state.canStartGame) SpaceGreenDark else SpaceMuted,
            enabled = state.canStartGame,
            onClick = onStartGame,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("english_game_start_button"),
        )
    }
}

@Composable
private fun EnglishVoiceStatusBox(
    hasMicPermission: Boolean,
    modelState: EnglishVoiceModelState,
    onRequestMicPermission: () -> Unit,
    onDownloadModel: () -> Unit,
) {
    val (borderColor, bgColor, textColor, msg) = when {
        !hasMicPermission -> Quad4(
            SpaceRose, Color(0xFF2A0F14), SpaceRoseLight,
            "需要麦克风权限才能读字母发射导弹",
        )
        modelState is EnglishVoiceModelState.Downloading -> Quad4(
            SpaceCyan, Color(0xFF0B2239), SpaceCyanLight,
            "正在下载离线英文语音包 ${"%.1f".format(modelState.downloadedMb)}/${"%.1f".format(modelState.totalMb)} MB",
        )
        modelState is EnglishVoiceModelState.NotDownloaded -> Quad4(
            SpaceGold, Color(0xFF271B08), SpaceGoldLight,
            "首次使用需下载离线英文语音包 (~42MB，免Google服务)",
        )
        modelState is EnglishVoiceModelState.Error -> Quad4(
            SpaceRed, Color(0xFF2A0F14), Color(0xFFFCA5A5),
            modelState.message,
        )
        modelState is EnglishVoiceModelState.Checking -> Quad4(
            SpaceSlate, Color(0xFF0F172A), SpaceMuted,
            "正在检查离线英文语音引擎…",
        )
        else -> Quad4(
            SpaceGreen, Color(0xFF0F172A), Color(0xFF86EFAC),
            "离线英文语音已就绪 · 仅识别 A-Z 字母语音",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .border(2.dp, borderColor)
            .padding(10.dp)
            .testTag("english_game_voice_status"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = msg,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = textColor,
                modifier = Modifier.weight(1f),
            )
            if (!hasMicPermission) {
                Spacer(Modifier.width(8.dp))
                SpacePixelButton(
                    text = "去授权",
                    background = SpaceRose,
                    borderColor = SpaceRoseLight,
                    contentColor = Color.White,
                    compact = true,
                    onClick = onRequestMicPermission,
                )
            } else if (modelState is EnglishVoiceModelState.NotDownloaded || modelState is EnglishVoiceModelState.Error) {
                Spacer(Modifier.width(8.dp))
                SpacePixelButton(
                    text = if (modelState is EnglishVoiceModelState.Error) "重试" else "下载",
                    background = SpaceCyan,
                    borderColor = SpaceCyanLight,
                    contentColor = Color(0xFF082F49),
                    compact = true,
                    onClick = onDownloadModel,
                )
            }
        }
        if (modelState is EnglishVoiceModelState.Downloading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(SpaceBgDeep)
                    .border(2.dp, SpaceCyan)
                    .padding(1.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(modelState.progress.coerceIn(0.05f, 1f))
                        .background(SpaceCyan),
                )
            }
        }
    }
}

@Composable
private fun EnglishGamePlayfield(
    state: EnglishMissileGameUiState,
    onPause: () -> Unit,
    onToggleMic: () -> Unit,
) {
    var pulseMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.phase) {
        if (state.phase != EnglishGamePhase.Playing) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (true) {
            withFrameNanos {
                pulseMs = System.currentTimeMillis() - start
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("english_game_playfield"),
    ) {
        // TOP HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpaceHudBg)
                .border(2.dp, Color(0xFF334155))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFF1E2448))
                            .border(2.dp, SpaceSlate)
                            .clickable(onClick = onPause)
                            .testTag("english_game_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "暂停",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1E2448))
                            .border(2.dp, state.selectedStage.primaryColor)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = state.selectedStage.name,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.combo >= 2) {
                        Box(
                            modifier = Modifier
                                .background(SpaceOrange)
                                .border(2.dp, Color(0xFFFED7AA))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "x${state.combo}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = Color.White,
                            )
                        }
                    }
                    Text(
                        text = state.score.toString().padStart(4, '0'),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = SpaceGold,
                        modifier = Modifier.testTag("english_game_score"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val displayIdx = (state.completedCount + if (state.currentTile != null) 1 else 0)
                    .coerceAtMost(state.totalLettersInStage.coerceAtLeast(1))
                Text(
                    text = "$displayIdx/${state.totalLettersInStage}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                    modifier = Modifier.testTag("english_game_progress"),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(SpaceBgDeep)
                        .border(2.dp, SpaceSlate)
                        .padding(1.dp),
                ) {
                    val fraction = if (state.totalLettersInStage > 0) {
                        state.completedCount.toFloat() / state.totalLettersInStage.toFloat()
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .background(SpaceCyan),
                    )
                }
            }
        }

        // MAIN SPACE PLAYFIELD CANVAS
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("english_game_canvas"),
            ) {
                val w = size.width
                val h = size.height
                val shakeOffset = if (state.shakeTime > 0f) {
                    sin(state.shakeTime * 60f) * 5.dp.toPx()
                } else 0f

                drawRect(SpaceBgDeep)

                // Twinkling pixel stars
                for (i in 0 until 32) {
                    val sx = ((i * 73 + 11) % 97) / 100f * w
                    val sy = ((i * 41 + 7) % 82) / 100f * h
                    val twinkle = 0.3f + 0.7f * abs(sin(pulseMs * 0.0022f + i * 0.6f))
                    val px = (2 + (i % 3)).dp.toPx()
                    drawRect(
                        color = Color(0xFFE2E8F0).copy(alpha = twinkle),
                        topLeft = Offset(sx, sy),
                        size = Size(px, px),
                    )
                }

                val wallHeight = 46.dp.toPx()
                val wallTop = h - wallHeight

                // Ground defense wall
                val wallColor = if (state.groundFlashTime > 0f) Color(0xFF7F1D1D) else Color(0xFF1E293B)
                drawRect(wallColor, Offset(0f, wallTop), Size(w, wallHeight))
                val brickW = 20.dp.toPx()
                var bx = 0f
                var brickIdx = 0
                while (bx < w) {
                    drawRect(
                        color = if (brickIdx % 2 == 0) Color(0xFF334155) else Color(0xFF475569),
                        topLeft = Offset(bx, wallTop),
                        size = Size(brickW - 2.dp.toPx(), 8.dp.toPx()),
                    )
                    bx += brickW
                    brickIdx++
                }
                drawRect(
                    color = if (state.groundFlashTime > 0f) SpaceRed else SpaceCyan,
                    topLeft = Offset(0f, wallTop),
                    size = Size(w, 2.5.dp.toPx()),
                )

                // Falling English letter tile
                val tile = state.currentTile
                val turretCenter = Offset(w * EnglishMissileGameViewModel.TURRET_X + shakeOffset, wallTop - 2.dp.toPx())
                var turretAngleDeg = 0f

                if (tile != null) {
                    val wobblePx = if (tile.wobbleTime > 0f) sin(tile.wobbleTime * 55f) * 6.dp.toPx() else 0f
                    val tx = tile.xFraction * w + wobblePx + shakeOffset
                    val ty = tile.yFraction * (wallTop - 44.dp.toPx()) + 12.dp.toPx()
                    val tileSide = 74.dp.toPx()
                    val half = tileSide / 2f

                    turretAngleDeg = (atan2(tx - turretCenter.x, -(ty - turretCenter.y)) * (180.0 / PI)).toFloat()

                    val danger = tile.yFraction > 0.72f && !tile.locked
                    val borderCol = when {
                        tile.locked -> SpaceRose
                        danger -> SpaceRed
                        else -> SpaceCyan
                    }
                    val fillCol = if (tile.locked) Color(0xFF31102F) else SpacePanel

                    // Tile box
                    drawRect(fillCol, Offset(tx - half, ty - half), Size(tileSide, tileSide))
                    drawRect(
                        color = borderCol,
                        topLeft = Offset(tx - half, ty - half),
                        size = Size(tileSide, tileSide),
                        style = Stroke(width = 3.dp.toPx()),
                    )

                    // Target lock reticle when missile is incoming
                    if (tile.locked) {
                        val lockPad = 8.dp.toPx()
                        val lockSize = tileSide + lockPad * 2
                        drawRect(
                            color = SpaceGold,
                            topLeft = Offset(tx - half - lockPad, ty - half - lockPad),
                            size = Size(lockSize, lockSize),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }

                    // Crisp centered English letter glyph
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 42.sp.toPx()
                            isAntiAlias = true
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                        val fm = paint.fontMetrics
                        val baseline = ty - (fm.ascent + fm.descent) / 2f
                        drawText(tile.displayText, tx, baseline, paint)

                        if (tile.locked) {
                            val tagPaint = android.graphics.Paint().apply {
                                color = android.graphics.Color.parseColor("#F43F5E")
                                textSize = 11.sp.toPx()
                                isAntiAlias = true
                                typeface = android.graphics.Typeface.MONOSPACE
                                isFakeBoldText = true
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            drawText("LOCKED", tx, ty - half - 12.dp.toPx(), tagPaint)
                        }
                    }
                }

                // Pixel Missile Defense Turret on the bottom wall
                drawMissileTurret(
                    center = turretCenter,
                    angleDeg = turretAngleDeg,
                    recoiling = state.turretRecoilTime > 0f,
                )

                // Active homing pixel missile & glowing exhaust trail
                val missile = state.activeMissile
                if (missile != null) {
                    val mapY = { normY: Float -> normY * (wallTop - 44.dp.toPx()) + 12.dp.toPx() }
                    missile.trail.forEachIndexed { idx, dot ->
                        val alpha = (dot.life / dot.maxLife).coerceIn(0f, 1f)
                        val dotSize = (4f + (idx % 3) * 2f).dp.toPx()
                        drawRect(
                            color = (if (idx % 2 == 0) SpaceOrange else SpaceGold).copy(alpha = alpha),
                            topLeft = Offset(dot.x * w - dotSize / 2f + shakeOffset, mapY(dot.y) - dotSize / 2f),
                            size = Size(dotSize, dotSize),
                        )
                    }

                    val mx = missile.currentX * w + shakeOffset
                    val my = mapY(missile.currentY)
                    val dx = (missile.targetX - missile.startX) * w
                    val dy = mapY(missile.targetY) - mapY(missile.startY)
                    val missileAngleDeg = (atan2(dx, -dy) * (180.0 / PI)).toFloat()

                    drawPixelMissile(center = Offset(mx, my), angleDeg = missileAngleDeg)
                }

                // Explosion firework particles
                state.particles.forEach { p ->
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    val sz = p.sizeDp.dp.toPx()
                    val px = p.x * w + shakeOffset
                    val py = p.y * (wallTop - 44.dp.toPx()) + 12.dp.toPx()
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - sz / 2f, py - sz / 2f),
                        size = Size(sz, sz),
                    )
                }

                // Floating score text
                state.floatingTexts.forEach { f ->
                    val alpha = ((f.life / f.maxLife) * 255).toInt().coerceIn(0, 255)
                    val fx = f.x * w + shakeOffset
                    val fy = f.y * (wallTop - 44.dp.toPx()) + 12.dp.toPx()
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.argb(
                                alpha,
                                (f.color.red * 255).toInt(),
                                (f.color.green * 255).toInt(),
                                (f.color.blue * 255).toInt(),
                            )
                            textSize = 15.sp.toPx()
                            isAntiAlias = true
                            typeface = android.graphics.Typeface.MONOSPACE
                            isFakeBoldText = true
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                        drawText(f.text, fx, fy, paint)
                    }
                }
            }
        }

        // BOTTOM VOICE & FILTER HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101531))
                .border(2.dp, Color(0xFF334155))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(if (state.isListening) SpaceGreen else SpaceSlate)
                        .border(2.dp, if (state.isListening) SpaceGreenLight else Color(0xFF64748B))
                        .clickable(onClick = onToggleMic)
                        .testTag("english_game_mic_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isListening) Icons.Filled.Mic else Icons.Filled.MicOff,
                        contentDescription = if (state.isListening) "静音" else "开启麦克风",
                        tint = if (state.isListening) SpaceGreenDark else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(SpaceBgDeep)
                        .border(1.5.dp, SpaceSlate)
                        .padding(1.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (state.isListening) state.micLevel.coerceIn(0.04f, 1f) else 0f)
                            .background(SpaceCyan),
                    )
                }
                Box(
                    modifier = Modifier
                        .background(Color(0xFF082F49))
                        .border(1.dp, SpaceCyan)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "仅字母语音",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = SpaceCyanLight,
                    )
                }
            }
            val bannerColor = when (state.feedbackKind) {
                EnglishGameFeedbackKind.MissileFired -> SpaceGold
                EnglishGameFeedbackKind.Hit -> Color(0xFF86EFAC)
                EnglishGameFeedbackKind.Wrong -> Color(0xFFFDBA74)
                EnglishGameFeedbackKind.Missed -> SpaceRoseLight
                EnglishGameFeedbackKind.Ignored -> SpaceCyanLight
                EnglishGameFeedbackKind.Muted -> SpaceMuted
                EnglishGameFeedbackKind.Listening -> SpaceTextLight
            }
            Text(
                text = state.feedbackBanner,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = bannerColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("english_game_feedback"),
            )
        }
    }
}

private fun DrawScope.drawMissileTurret(
    center: Offset,
    angleDeg: Float,
    recoiling: Boolean,
) {
    val barrelW = 12.dp.toPx()
    val barrelH = (if (recoiling) 19 else 24).dp.toPx()
    rotate(degrees = angleDeg, pivot = center) {
        drawRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(center.x - barrelW / 2f, center.y - barrelH),
            size = Size(barrelW, barrelH),
        )
        drawRect(
            color = if (recoiling) SpaceGold else SpaceCyan,
            topLeft = Offset(center.x - 3.dp.toPx(), center.y - barrelH - 4.dp.toPx()),
            size = Size(6.dp.toPx(), 6.dp.toPx()),
        )
    }
    // Base chassis
    val baseW = 46.dp.toPx()
    val baseH = 16.dp.toPx()
    drawRect(
        color = Color(0xFF475569),
        topLeft = Offset(center.x - baseW / 2f, center.y - 8.dp.toPx()),
        size = Size(baseW, baseH),
    )
    drawRect(
        color = if (recoiling) SpaceOrange else SpaceGreen,
        topLeft = Offset(center.x - 10.dp.toPx(), center.y - 4.dp.toPx()),
        size = Size(20.dp.toPx(), 6.dp.toPx()),
    )
}

private fun DrawScope.drawPixelMissile(
    center: Offset,
    angleDeg: Float,
) {
    val bodyW = 8.dp.toPx()
    val bodyH = 16.dp.toPx()
    rotate(degrees = angleDeg, pivot = center) {
        // Fuselage
        drawRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(center.x - bodyW / 2f, center.y - 10.dp.toPx()),
            size = Size(bodyW, bodyH),
        )
        // Red warhead nose
        drawRect(
            color = SpaceRed,
            topLeft = Offset(center.x - bodyW / 2f, center.y - 15.dp.toPx()),
            size = Size(bodyW, 6.dp.toPx()),
        )
        // Cyan fins
        drawRect(
            color = SpaceCyan,
            topLeft = Offset(center.x - bodyW, center.y + 1.dp.toPx()),
            size = Size(4.dp.toPx(), 6.dp.toPx()),
        )
        drawRect(
            color = SpaceCyan,
            topLeft = Offset(center.x + bodyW / 2f, center.y + 1.dp.toPx()),
            size = Size(4.dp.toPx(), 6.dp.toPx()),
        )
        // Thruster flame
        drawRect(
            color = SpaceGold,
            topLeft = Offset(center.x - 3.dp.toPx(), center.y + 6.dp.toPx()),
            size = Size(6.dp.toPx(), 7.dp.toPx()),
        )
    }
}

@Composable
private fun EnglishGamePauseOverlay(
    stageTitle: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnLobby: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0B0E23))
            .testTag("english_game_pause_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .background(SpacePanel)
                .border(2.dp, SpaceCyan)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "已暂停",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = SpaceGold,
            )
            Text(text = stageTitle, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = SpaceTextLight)
            SpacePixelButton(
                text = "继续战斗 ▶",
                background = SpaceGreen,
                borderColor = SpaceGreenLight,
                contentColor = SpaceGreenDark,
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
            )
            SpacePixelButton(
                text = "重新开始",
                background = SpaceCyan,
                borderColor = SpaceCyanLight,
                contentColor = Color(0xFF082F49),
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth(),
            )
            SpacePixelButton(
                text = "返回大厅",
                background = Color(0xFF1E2448),
                borderColor = SpaceSlate,
                contentColor = SpaceTextLight,
                onClick = onReturnLobby,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnglishGameResult(
    state: EnglishMissileGameUiState,
    onNextStage: () -> Unit,
    onReplay: () -> Unit,
    onReturnLobby: () -> Unit,
    onSpeakLetter: (Char) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("english_game_result"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpacePanel)
                .border(2.dp, SpaceGold)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${state.selectedStage.name} 防守完成！",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = SpaceCyan,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { idx ->
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (idx < state.earnedStars) SpaceGold else Color(0xFF334155),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Text(
                text = "${state.score} 分",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = Color.White,
            )
            Text(
                text = "击落 ${state.hitCount}/${state.totalLettersInStage} (${state.accuracyPercent}%) · 最高连击 x${state.maxCombo}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = SpaceMuted,
            )
            state.newlyUnlockedStage?.let { unlocked ->
                Text(
                    text = "解锁新防线：${unlocked.displayTitle}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFF86EFAC),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (state.missedLetters.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SpacePanel)
                    .border(2.dp, SpaceRose)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "漏掉的字母（已自动存入本地待巩固，点击听发音）",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = SpaceRoseLight,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.missedLetters.forEach { letter ->
                        Column(
                            modifier = Modifier
                                .background(Color(0xFF2A1220))
                                .border(2.dp, SpaceRose)
                                .clickable { onSpeakLetter(letter) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("english_game_missed_$letter"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "$letter ${letter.lowercaseChar()}",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = Color.White,
                            )
                            Text(
                                text = EnglishAlphabetCatalog.ipaFor(letter),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = SpaceRoseLight,
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F291E))
                    .border(2.dp, SpaceGreen)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "全中通关！26 个英文字母全部精准击落！",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF86EFAC),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        SpacePixelButton(
            text = "下一关 ▶",
            background = SpaceGreen,
            borderColor = SpaceGreenLight,
            contentColor = SpaceGreenDark,
            onClick = onNextStage,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("english_game_next_stage_button"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpacePixelButton(
                text = "再玩一次",
                background = SpaceCyan,
                borderColor = SpaceCyanLight,
                contentColor = Color(0xFF082F49),
                onClick = onReplay,
                modifier = Modifier.weight(1f),
            )
            SpacePixelButton(
                text = "返回大厅",
                background = Color(0xFF1E2448),
                borderColor = SpaceSlate,
                contentColor = SpaceTextLight,
                onClick = onReturnLobby,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SpacePixelButton(
    text: String,
    background: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .background(if (enabled) background else background.copy(alpha = 0.55f))
            .border(2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = if (compact) 8.dp else 14.dp,
                vertical = if (compact) 5.dp else 11.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 11.sp else 14.sp,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
        )
    }
}

private data class Quad4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishMissileGameLobbyPreview() {
    EnglishMissileGameScreen(
        state = EnglishMissileGameUiState(
            phase = EnglishGamePhase.Lobby,
            selectedStage = EnglishGameLevels.stageForNumber(2),
            highestUnlockedStage = 4,
            stageStars = mapOf(1 to 3, 2 to 2),
            bestScore = 2480,
            hasMicPermission = true,
            modelState = EnglishVoiceModelState.Ready,
        ),
    )
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishMissileGamePlayingPreview() {
    EnglishMissileGameScreen(
        state = EnglishMissileGameUiState(
            phase = EnglishGamePhase.Playing,
            selectedStage = EnglishGameLevels.stageForNumber(4),
            totalLettersInStage = 26,
            completedCount = 6,
            hitCount = 6,
            score = 740,
            combo = 4,
            isListening = true,
            micLevel = 0.6f,
            currentTile = EnglishFallingTile(
                letter = 'M',
                displayText = "M",
                xFraction = 0.58f,
                yFraction = 0.28f,
                locked = true,
            ),
            activeMissile = EnglishMissile(
                startX = 0.5f,
                startY = 0.90f,
                targetX = 0.58f,
                targetY = 0.28f,
                progress = 0.55f,
                targetLetter = 'M',
                trail = listOf(
                    EnglishMissileTrailDot(0.51f, 0.78f, 0.14f),
                    EnglishMissileTrailDot(0.53f, 0.66f, 0.18f),
                    EnglishMissileTrailDot(0.55f, 0.54f, 0.22f),
                ),
            ),
            feedbackBanner = "锁定字母 M！导弹发射！",
            feedbackKind = EnglishGameFeedbackKind.MissileFired,
        ),
    )
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishMissileGameResultPreview() {
    EnglishMissileGameScreen(
        state = EnglishMissileGameUiState(
            phase = EnglishGamePhase.Result,
            selectedStage = EnglishGameLevels.stageForNumber(4),
            highestUnlockedStage = 5,
            newlyUnlockedStage = EnglishGameLevels.stageForNumber(5),
            totalLettersInStage = 26,
            completedCount = 26,
            hitCount = 24,
            score = 2640,
            maxCombo = 11,
            missedLetters = listOf('G', 'Q'),
        ),
    )
}
