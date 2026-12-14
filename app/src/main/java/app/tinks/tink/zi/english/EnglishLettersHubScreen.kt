package app.tinks.tink.zi.english

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class EnglishLettersHubViewModel @Inject constructor(
    repository: EnglishLettersRepository,
) : ViewModel() {
    val snapshot = repository.snapshot
}

/** Compact local-progress entry card placed on the 识字 dashboard. */
@Composable
internal fun ZiEnglishEntryCard(
    readMasteredCount: Int,
    writeMasteredCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("zi_english_letters_button"),
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surface,
                contentColor = colors.secondary,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "英语字母 A-Z",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "会读 $readMasteredCount/26 · 会写 $writeMasteredCount/26 · 读/写/导弹游戏",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "进入英语字母学习",
            )
        }
    }
}

@Composable
fun EnglishLettersHubRoute(
    viewModel: EnglishLettersHubViewModel,
    onOpenRead: () -> Unit,
    onOpenWrite: () -> Unit,
    onOpenGame: () -> Unit,
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audio = remember(context) { EnglishAudioController(context.applicationContext) }
    DisposableEffect(audio) {
        onDispose { audio.close() }
    }

    EnglishLettersHubScreen(
        snapshot = snapshot,
        onOpenRead = onOpenRead,
        onOpenWrite = onOpenWrite,
        onOpenGame = onOpenGame,
        onSpeakLetter = { audio.speakLetter(it) },
    )
}

@Composable
internal fun EnglishLettersHubScreen(
    snapshot: EnglishLettersSnapshot,
    onOpenRead: () -> Unit = {},
    onOpenWrite: () -> Unit = {},
    onOpenGame: () -> Unit = {},
    onSpeakLetter: (Char) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("english_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Local mastery summary banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F766E), Color(0xFF0D9488)),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("english_hub_summary"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SummaryStatItem(value = "${snapshot.readMasteredCount}/26", label = "会读字母")
                SummaryStatItem(value = "${snapshot.writeMasteredCount}/26", label = "会写字母")
                SummaryStatItem(value = "${snapshot.weakLetters.size}", label = "待巩固")
            }
        }

        // Three learning modes
        HubModeCard(
            title = "读字母 · Read",
            subtitle = "随机大小写单字母 · 离线语音识别",
            actionText = "开始",
            icon = Icons.Filled.Mic,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            accentColor = MaterialTheme.colorScheme.primary,
            tag = "english_mode_read",
            onClick = onOpenRead,
        )

        HubModeCard(
            title = "写字母 · Write",
            subtitle = "听语音写字母 · 四线三格离线手写识别",
            actionText = "练习",
            icon = Icons.Filled.Edit,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            accentColor = MaterialTheme.colorScheme.tertiary,
            tag = "english_mode_write",
            onClick = onOpenWrite,
        )

        // Pixel-accented Missile Game entry
        Surface(
            onClick = onOpenGame,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("english_mode_game"),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF141936),
            border = BorderStroke(2.dp, Color(0xFF38BDF8)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFF97316))
                        .border(2.dp, Color(0xFFFED7AA)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "字母导弹游戏 · Missile",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                    Text(
                        text = "仅识别字母语音 · 发射导弹击落目标",
                        fontSize = 11.sp,
                        color = Color(0xFFBAE6FD),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF22C55E))
                        .border(2.dp, Color(0xFFBBF7D0), RoundedCornerShape(4.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "开战 ▶",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = Color(0xFF052E16),
                    )
                }
            }
        }

        // Local 26-letter A-Z progress grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "本地字母进度（点击听读音）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "绿掌握 · 黄半掌握 · 红待练",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("english_hub_grid"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (row in ENGLISH_ALPHABET.chunked(6)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (letter in row) {
                        val item = snapshot.progressFor(letter)
                        LetterProgressCell(
                            progress = item,
                            onClick = { onSpeakLetter(letter) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(6 - row.size) {
                        Box(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}

@Composable
private fun HubModeCard(
    title: String,
    subtitle: String,
    actionText: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = accentColor,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                contentColor = accentColor,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun LetterProgressCell(
    progress: EnglishLetterProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (bgColor, borderColor, textColor) = when {
        progress.needsReview -> Triple(Color(0xFFFEE2E2), Color(0xFFF87171), Color(0xFF7F1D1D))
        progress.fullyMastered -> Triple(Color(0xFFDCFCE7), Color(0xFF4ADE80), Color(0xFF14532D))
        progress.readMastered || progress.writeMastered -> Triple(Color(0xFFFEF9C3), Color(0xFFFACC15), Color(0xFF713F12))
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerLowest,
            MaterialTheme.colorScheme.outlineVariant,
            MaterialTheme.colorScheme.onSurface,
        )
    }

    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag("english_grid_${progress.letter}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${progress.letter}${progress.letter.lowercaseChar()}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${if (progress.readMastered) "读" else "·"}${if (progress.writeMastered) "写" else "·"}",
            fontSize = 9.sp,
            color = textColor.copy(alpha = 0.8f),
        )
    }
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun EnglishLettersHubPreview() {
    val sample = ENGLISH_ALPHABET.associateWith { ch ->
        when {
            ch in setOf('G', 'Q', 'W') -> EnglishLetterProgress(ch, readCount = 0, writeCount = 0, needsReview = true)
            ch <= 'K' -> EnglishLetterProgress(ch, readCount = 3, writeCount = 2, needsReview = false)
            ch <= 'P' -> EnglishLetterProgress(ch, readCount = 1, writeCount = 0, needsReview = false)
            else -> EnglishLetterProgress(ch)
        }
    }
    EnglishLettersHubScreen(
        snapshot = EnglishLettersSnapshot(progress = sample),
    )
}
