package app.tinks.tink.zi.english

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EnglishReadRoute(viewModel: EnglishReadViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val audio = remember(context) { EnglishAudioController(context.applicationContext) }
    DisposableEffect(audio) {
        onDispose { audio.close() }
    }

    LaunchedEffect(viewModel, audio) {
        viewModel.hitSounds.collect { audio.playFirework() }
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

    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onHostResumed()
                Lifecycle.Event.ON_PAUSE -> viewModel.onHostPaused()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            viewModel.onHostPaused()
        }
    }

    EnglishReadScreen(
        state = state,
        onSelectCaseMode = viewModel::selectCaseMode,
        onSpeakSample = { audio.speakLetter(state.currentLetter) },
        onToggleMic = viewModel::toggleListening,
        onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onDownloadModel = { viewModel.checkOrPrepareModel(autoDownload = true) },
        onSkipReview = viewModel::skipAndMarkReview,
        onNext = viewModel::nextLetter,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnglishReadScreen(
    state: EnglishReadUiState,
    onSelectCaseMode: (EnglishReadCaseMode) -> Unit = {},
    onSpeakSample: () -> Unit = {},
    onToggleMic: () -> Unit = {},
    onRequestMicPermission: () -> Unit = {},
    onDownloadModel: () -> Unit = {},
    onSkipReview: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("english_read_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已掌握 ${state.masteredCount}/26",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "本次读对 ${state.sessionHitCount}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EnglishReadCaseMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.caseMode == mode,
                    onClick = { onSelectCaseMode(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("english_read_case_${mode.name}"),
                )
            }
        }

        // Flashcard
        val (cardBg, cardBorder) = when (state.feedbackKind) {
            EnglishReadFeedbackKind.Hit -> Color(0xFFF0FDF4) to Color(0xFF22C55E)
            EnglishReadFeedbackKind.Wrong -> Color(0xFFFFF7ED) to Color(0xFFF97316)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest to MaterialTheme.colorScheme.outlineVariant
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("english_read_card"),
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(2.dp, cardBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
                IconButton(
                    onClick = onSpeakSample,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("english_read_speak_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "听示范发音",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "请大声读出这个字母",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = state.displayText,
                        fontSize = if (state.caseMode == EnglishReadCaseMode.Pair) 74.sp else 92.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("english_read_letter_text"),
                    )
                    Text(
                        text = "${state.ipa} · ${if (state.isCurrentMastered) "已掌握" else "学习中"}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Offline voice engine status & live meter
        EnglishVoicePanel(
            hasMicPermission = state.hasMicPermission,
            modelState = state.modelState,
            isListening = state.isListening,
            micLevel = state.micLevel,
            feedbackKind = state.feedbackKind,
            feedbackMessage = state.feedbackMessage,
            onToggleMic = onToggleMic,
            onRequestMicPermission = onRequestMicPermission,
            onDownloadModel = onDownloadModel,
        )

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onSkipReview,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("english_read_skip_button"),
            ) {
                Text("标为待练")
            }
            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("english_read_next_button"),
            ) {
                Text("换一个字母")
            }
        }
    }
}

@Composable
private fun EnglishVoicePanel(
    hasMicPermission: Boolean,
    modelState: EnglishVoiceModelState,
    isListening: Boolean,
    micLevel: Float,
    feedbackKind: EnglishReadFeedbackKind,
    feedbackMessage: String,
    onToggleMic: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onDownloadModel: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("english_read_voice_panel"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F172A),
        contentColor = Color(0xFFE2E8F0),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "离线英文语音 · 仅字母模式",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF7DD3FC),
                )
                Text(
                    text = if (isListening) "聆听中" else "未聆听",
                    fontSize = 11.sp,
                    color = if (isListening) Color(0xFF86EFAC) else Color(0xFF94A3B8),
                )
            }

            when {
                !hasMicPermission -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "需要麦克风权限才能语音读字母",
                            fontSize = 12.sp,
                            color = Color(0xFFFDA4AF),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRequestMicPermission) {
                            Text("去授权", color = Color(0xFF38BDF8))
                        }
                    }
                }

                modelState is EnglishVoiceModelState.NotDownloaded || modelState is EnglishVoiceModelState.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (modelState is EnglishVoiceModelState.Error) {
                                modelState.message
                            } else {
                                "首次使用需下载离线英文语音包 (~42MB)"
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFFEF08A),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDownloadModel,
                            modifier = Modifier.testTag("english_read_download_model"),
                        ) {
                            Text(
                                text = if (modelState is EnglishVoiceModelState.Error) "重试" else "下载",
                                color = Color(0xFF38BDF8),
                            )
                        }
                    }
                }

                modelState is EnglishVoiceModelState.Downloading -> {
                    Text(
                        text = "正在下载离线英文语音包 ${"%.1f".format(modelState.downloadedMb)}/${"%.1f".format(modelState.totalMb)} MB",
                        fontSize = 12.sp,
                        color = Color(0xFF7DD3FC),
                    )
                    LinearProgressIndicator(
                        progress = { modelState.progress.coerceIn(0.03f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF38BDF8),
                        trackColor = Color(0xFF1E293B),
                    )
                }

                modelState is EnglishVoiceModelState.Checking -> {
                    Text("正在检查离线英文语音模型…", fontSize = 12.sp, color = Color(0xFF94A3B8))
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onToggleMic,
                            shape = CircleShape,
                            color = if (isListening) Color(0xFF22C55E) else Color(0xFF475569),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("english_read_mic_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isListening) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    contentDescription = if (isListening) "暂停麦克风" else "开启麦克风",
                                    tint = if (isListening) Color(0xFF052E16) else Color.White,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF1E293B)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(if (isListening) micLevel.coerceIn(0.04f, 1f) else 0f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF38BDF8)),
                            )
                        }
                    }
                    val msgColor = when (feedbackKind) {
                        EnglishReadFeedbackKind.Hit -> Color(0xFF86EFAC)
                        EnglishReadFeedbackKind.Wrong -> Color(0xFFFDBA74)
                        EnglishReadFeedbackKind.Ignored -> Color(0xFF93C5FD)
                        EnglishReadFeedbackKind.Muted -> Color(0xFF94A3B8)
                        EnglishReadFeedbackKind.Listening -> Color(0xFFBAE6FD)
                    }
                    Text(
                        text = feedbackMessage,
                        fontSize = 12.sp,
                        color = msgColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("english_read_feedback"),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishReadScreenPreview() {
    EnglishReadScreen(
        state = EnglishReadUiState(
            currentLetter = 'B',
            showLowercase = true,
            caseMode = EnglishReadCaseMode.MixedSingle,
            sessionHitCount = 4,
            masteredCount = 15,
            hasMicPermission = true,
            modelState = EnglishVoiceModelState.Ready,
            isListening = true,
            micLevel = 0.45f,
        ),
    )
}
