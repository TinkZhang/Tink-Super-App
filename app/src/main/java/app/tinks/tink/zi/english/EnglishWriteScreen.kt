package app.tinks.tink.zi.english

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EnglishWriteRoute(viewModel: EnglishWriteViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val audio = remember(context) { EnglishAudioController(context.applicationContext) }
    DisposableEffect(audio) {
        onDispose { audio.close() }
    }

    LaunchedEffect(viewModel, audio) {
        viewModel.speakEvents.collect { (letter, mode) ->
            audio.speakLetter(letter, mode)
        }
    }
    LaunchedEffect(viewModel, audio) {
        viewModel.hitSounds.collect { audio.playFirework() }
    }
    LaunchedEffect(Unit) {
        viewModel.speakCurrent()
    }

    EnglishWriteScreen(
        state = state,
        ttsUnavailable = audio.ttsUnavailable,
        onSelectCaseMode = viewModel::selectCaseMode,
        onReplayAudio = viewModel::speakCurrent,
        onTogglePeek = viewModel::togglePeekHint,
        onStrokeStart = viewModel::beginStroke,
        onStrokeEnd = viewModel::finishStroke,
        onUndo = viewModel::undo,
        onClear = viewModel::clear,
        onRetryModel = viewModel::prepareModel,
        onRetryRecognition = viewModel::recognize,
        onSkipReview = viewModel::skipAndMarkReview,
        onNext = viewModel::nextLetter,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnglishWriteScreen(
    state: EnglishWriteUiState,
    ttsUnavailable: Boolean = false,
    onSelectCaseMode: (EnglishWriteCaseMode) -> Unit = {},
    onReplayAudio: () -> Unit = {},
    onTogglePeek: () -> Unit = {},
    onStrokeStart: () -> Unit = {},
    onStrokeEnd: (List<EnglishInkPoint>) -> Unit = {},
    onUndo: () -> Unit = {},
    onClear: () -> Unit = {},
    onRetryModel: () -> Unit = {},
    onRetryRecognition: () -> Unit = {},
    onSkipReview: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("english_write_screen"),
    ) {
        val boardHeight = (maxHeight - 330.dp).coerceIn(185.dp, 260.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "会写掌握 ${state.masteredCount}/26",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "本次写对 ${state.sessionHitCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EnglishWriteCaseMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.caseMode == mode,
                            onClick = { onSelectCaseMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("english_write_case_${mode.name}"),
                        )
                    }
                }

                // Audio prompt card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("english_write_prompt_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onReplayAudio,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("english_write_replay_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "播放字母发音")
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = state.promptTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (ttsUnavailable) {
                                    "本机英文语音不可用，可点击右侧「提示」查看字母"
                                } else {
                                    "点击喇叭可重复听发音"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        OutlinedButton(
                            onClick = onTogglePeek,
                            modifier = Modifier.testTag("english_write_peek_button"),
                        ) {
                            Text(if (state.showPeekHint) "隐藏" else "提示")
                        }
                    }
                }

                // Four-line English handwriting board (四线三格)
                EnglishFourLineBoard(
                    height = boardHeight,
                    strokes = state.strokes,
                    peekGlyph = if (state.showPeekHint) state.peekGlyph else null,
                    enabled = state.resultState != EnglishWriteResultState.Correct,
                    onStrokeStart = onStrokeStart,
                    onStrokeEnd = onStrokeEnd,
                )

                // Board edit actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val canEdit = state.strokes.isNotEmpty() && !state.isDrawing &&
                        state.resultState != EnglishWriteResultState.Correct
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onUndo,
                            enabled = canEdit,
                            modifier = Modifier.testTag("english_write_undo"),
                        ) {
                            Text("撤销一笔")
                        }
                        OutlinedButton(
                            onClick = onClear,
                            enabled = canEdit,
                            modifier = Modifier.testTag("english_write_clear"),
                        ) {
                            Text("清空")
                        }
                    }
                    TextButton(
                        onClick = onSkipReview,
                        modifier = Modifier.testTag("english_write_skip"),
                    ) {
                        Text("标为待练")
                    }
                }

                // Recognition feedback bar
                val (resBg, resBorder, resColor) = when (state.resultState) {
                    EnglishWriteResultState.Correct -> Triple(
                        Color(0xFFDCFCE7), Color(0xFF4ADE80), Color(0xFF14532D),
                    )
                    EnglishWriteResultState.Wrong, EnglishWriteResultState.NoMatch -> Triple(
                        Color(0xFFFFEDD5), Color(0xFFFB923C), Color(0xFF9A3412),
                    )
                    EnglishWriteResultState.Failed -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.onErrorContainer,
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("english_write_feedback_bar"),
                    shape = RoundedCornerShape(14.dp),
                    color = resBg,
                    border = BorderStroke(1.dp, resBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when {
                            state.modelState == EnglishInkModelState.Loading -> {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("正在准备英文手写识别模型 (EN_US)…", style = MaterialTheme.typography.bodyMedium)
                            }
                            state.modelState == EnglishInkModelState.Failed -> {
                                Text(
                                    "英文手写模型下载失败",
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onRetryModel) { Text("重试下载") }
                            }
                            state.resultState == EnglishWriteResultState.Recognizing -> {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(state.feedbackText, style = MaterialTheme.typography.bodyMedium)
                            }
                            state.resultState == EnglishWriteResultState.Failed -> {
                                Text(state.feedbackText, color = resColor, modifier = Modifier.weight(1f))
                                TextButton(onClick = onRetryRecognition) { Text("重试") }
                            }
                            else -> {
                                if (state.resultState == EnglishWriteResultState.Correct) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = resColor)
                                }
                                Text(
                                    text = state.feedbackText,
                                    color = resColor,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("english_write_next"),
                ) {
                    Text("下一题")
                }
            }
        }
    }
}

@Composable
private fun EnglishFourLineBoard(
    height: Dp,
    strokes: List<List<EnglishInkPoint>>,
    peekGlyph: String?,
    enabled: Boolean,
    onStrokeStart: () -> Unit,
    onStrokeEnd: (List<EnglishInkPoint>) -> Unit,
) {
    val activeStroke = remember { mutableStateListOf<EnglishInkPoint>() }
    val start by rememberUpdatedState(onStrokeStart)
    val finish by rememberUpdatedState(onStrokeEnd)
    val shape = RoundedCornerShape(20.dp)
    val inkColor = MaterialTheme.colorScheme.onSurface
    val guideLineColor = Color(0xFF94A3B8)
    val baselineColor = Color(0xFFF87171)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (peekGlyph != null) {
            Text(
                text = peekGlyph,
                fontSize = 112.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                modifier = Modifier.testTag("english_write_peek_glyph"),
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "用于手写英文字母的四线三格书写板" }
                .testTag("english_write_board")
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        start()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        fun point(position: Offset, time: Long) = EnglishInkPoint(
                            (position.x / w).coerceIn(0f, 1f),
                            (position.y / h).coerceIn(0f, 1f),
                            time,
                        )
                        activeStroke.add(point(down.position, down.uptimeMillis))
                        var completed = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                change.historical.forEach { activeStroke.add(point(it.position, it.uptimeMillis)) }
                                if (change.position != change.previousPosition) {
                                    activeStroke.add(point(change.position, change.uptimeMillis))
                                }
                                change.consume()
                                if (!change.pressed) {
                                    completed = true
                                    break
                                }
                            }
                        } finally {
                            val points = if (completed) activeStroke.toList() else emptyList()
                            activeStroke.clear()
                            finish(points)
                        }
                    }
                },
        ) {
            // Classic English 4-line 3-space notebook rules (四线三格)
            val padX = 16.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
            val fractions = floatArrayOf(0.16f, 0.41f, 0.66f, 0.90f)
            fractions.forEachIndexed { idx, frac ->
                val y = size.height * frac
                drawLine(
                    color = if (idx == 2) baselineColor else guideLineColor,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = if (idx == 2) 1.8.dp.toPx() else 1.2.dp.toPx(),
                    pathEffect = if (idx == 1) dash else null,
                )
            }

            fun DrawScope.drawStroke(points: List<EnglishInkPoint>) {
                val first = points.firstOrNull() ?: return
                val strokeWidth = 5.5.dp.toPx()
                if (points.size == 1) {
                    drawCircle(inkColor, strokeWidth / 2f, Offset(first.x * size.width, first.y * size.height))
                } else {
                    val path = Path().apply {
                        moveTo(first.x * size.width, first.y * size.height)
                        points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                    }
                    drawPath(path, inkColor, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            strokes.forEach { drawStroke(it) }
            drawStroke(activeStroke)
        }
    }
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishWriteScreenPreview() {
    EnglishWriteScreen(
        state = EnglishWriteUiState(
            targetLetter = 'G',
            caseMode = EnglishWriteCaseMode.AnyCase,
            showPeekHint = true,
            modelState = EnglishInkModelState.Ready,
            sessionHitCount = 3,
            masteredCount = 12,
        ),
    )
}
