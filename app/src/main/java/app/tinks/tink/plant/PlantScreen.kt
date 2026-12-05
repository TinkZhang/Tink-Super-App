package app.tinks.tink.plant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage

@Composable
fun PlantHomeScreen(
    viewModel: PlantViewModel,
    onOpenCamera: () -> Unit,
    onOpenDex: () -> Unit,
    onOpenSpecies: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlantHomeContent(
        state = state,
        onRefresh = viewModel::refreshDex,
        onOpenCamera = onOpenCamera,
        onOpenDex = onOpenDex,
        onOpenSpecies = onOpenSpecies,
    )
}

@Composable
fun PlantHomeContent(
    state: PlantUiState,
    onRefresh: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenDex: () -> Unit,
    onOpenSpecies: (String) -> Unit,
) {
    val progress = if (state.totalSlots > 0) {
        (state.unlockedCount.toFloat() / state.totalSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PlantColors.Background)
            .testTag("plant_home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    PlantColors.PrimaryGreen,
                                    Color(0xFF45A76B),
                                )
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.20f),
                            ) {
                                Text(
                                    text = "${state.rank.emoji} ${state.rank.title}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "刷新图鉴",
                                    tint = Color.White,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${state.unlockedCount}",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                lineHeight = 40.sp,
                            )
                            Text(
                                text = "/ ${state.totalSlots} 种植物已点亮",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFFFFE082),
                            trackColor = Color.White.copy(alpha = 0.25f),
                        )

                        Text(
                            text = "已收集 ${state.totalPhotos} 张实拍照片 · 去大自然里发现新朋友吧！",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onOpenCamera,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlantColors.PrimaryGreenDark,
                    contentColor = Color.White,
                ),
                contentPadding = PaddingValues(vertical = 18.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plant_home_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "拍照识植物",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item {
            Card(
                onClick = onOpenDex,
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                border = BorderStroke(1.dp, PlantColors.CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plant_home_open_dex_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PlantColors.PrimaryGreenSoft,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = PlantColors.PrimaryGreen,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "打开植物图鉴",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PlantColors.TextPrimary,
                                )
                                Text(
                                    text = "200 个收集格 · 点亮 ${state.unlockedCount} / ${state.totalSlots}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PlantColors.TextSecondary,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "进入图鉴",
                            tint = PlantColors.PrimaryGreen,
                        )
                    }

                    // Mini preview strip: up to 5 slots (unlocked standard art + locked silhouettes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val previewSlots = state.slots.take(5)
                        previewSlots.forEach { slot ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (slot.isUnlocked) PlantColors.PrimaryGreenSoft else PlantColors.SlotLockedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (slot.isUnlocked) PlantColors.CardBorder else PlantColors.SlotLockedBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            ) {
                                if (slot.species != null) {
                                    AsyncImage(
                                        model = slot.species.standardImageUrl,
                                        contentDescription = slot.species.commonName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                    ) {
                                        LockedPlantSilhouette(
                                            variant = slot.silhouetteVariant,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.errorMessage != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EE)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = Color(0xFF9C2B23),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRefresh) {
                            Text("重试")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "🌱 最近发现",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PlantColors.TextPrimary,
                )
                if (state.species.isNotEmpty()) {
                    TextButton(onClick = onOpenDex) {
                        Text("查看全部", color = PlantColors.PrimaryGreen)
                    }
                }
            }
        }

        if (state.isLoading && state.species.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = PlantColors.PrimaryGreen)
                }
            }
        } else if (state.recentDiscoveries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                    border = BorderStroke(1.dp, PlantColors.CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Eco,
                            contentDescription = null,
                            tint = PlantColors.PrimaryGreen,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "还没有点亮植物图鉴哦",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PlantColors.TextPrimary,
                        )
                        Text(
                            text = "点击上方绿色按钮，去拍下第一朵花或一片树叶吧！",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PlantColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.recentDiscoveries, key = { it.id }) { item ->
                        RecentPlantCard(
                            species = item,
                            onClick = { onOpenSpecies(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentPlantCard(
    species: PlantSpeciesDto,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
        border = BorderStroke(1.dp, PlantColors.CardBorder),
        modifier = Modifier.width(144.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(PlantColors.PrimaryGreenSoft),
            ) {
                AsyncImage(
                    model = species.standardImageUrl,
                    contentDescription = species.commonName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "#%03d".format(species.slotNumber),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (species.sightingCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PlantColors.PrimaryGreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = "×${species.sightingCount}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                if (species.pinyin.isNotBlank()) {
                    Text(
                        text = species.pinyin,
                        fontSize = 11.sp,
                        color = PlantColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = species.commonName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PlantColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun PlantDexScreen(
    viewModel: PlantViewModel,
    onOpenSpecies: (String) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlantDexContent(
        state = state,
        onSelectFilter = viewModel::selectFilter,
        onOpenSpecies = onOpenSpecies,
        onOpenCamera = onOpenCamera,
    )
}

@Composable
fun PlantDexContent(
    state: PlantUiState,
    onSelectFilter: (PlantDexFilter) -> Unit,
    onOpenSpecies: (String) -> Unit,
    onOpenCamera: () -> Unit,
) {
    var lockedSlotPrompt by remember { mutableStateOf<PlantDexSlot?>(null) }
    val lockedCount = (state.totalSlots - state.unlockedCount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlantColors.Background)
            .testTag("plant_dex_screen"),
    ) {
        // Header summary & filter chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PlantColors.CardSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "已点亮 ${state.unlockedCount} / ${state.totalSlots} 种",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PlantColors.TextPrimary,
                    )
                    Text(
                        text = "灰色剪影等你去户外拍照点亮！",
                        style = MaterialTheme.typography.bodySmall,
                        color = PlantColors.TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onOpenCamera,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, PlantColors.PrimaryGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = PlantColors.PrimaryGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("去拍照", color = PlantColors.PrimaryGreen, fontSize = 13.sp)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlantDexFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        PlantDexFilter.ALL -> state.totalSlots
                        PlantDexFilter.UNLOCKED -> state.unlockedCount
                        PlantDexFilter.LOCKED -> lockedCount
                    }
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text("${filter.label} ($count)", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PlantColors.PrimaryGreen,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("plant_dex_filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Compact 4-column Pokédex grid with 200+ slots
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("plant_dex_grid"),
        ) {
            items(state.filteredSlots, key = { it.slotNumber }) { slot ->
                PlantDexSlotTile(
                    slot = slot,
                    onClick = {
                        val species = slot.species
                        if (species != null) {
                            onOpenSpecies(species.id)
                        } else {
                            lockedSlotPrompt = slot
                        }
                    },
                )
            }
        }
    }

    lockedSlotPrompt?.let { slot ->
        AlertDialog(
            onDismissRequest = { lockedSlotPrompt = null },
            title = { Text("图鉴 ${slot.formattedSlotNumber} 还未解锁") },
            text = { Text("这格里藏着一种未知植物！去公园、校园或路边拍一拍，把它点亮吧！") },
            confirmButton = {
                Button(
                    onClick = {
                        lockedSlotPrompt = null
                        onOpenCamera()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                ) {
                    Text("去拍照发现")
                }
            },
            dismissButton = {
                TextButton(onClick = { lockedSlotPrompt = null }) {
                    Text("知道了")
                }
            },
        )
    }
}

@Composable
private fun PlantDexSlotTile(
    slot: PlantDexSlot,
    onClick: () -> Unit,
) {
    val unlocked = slot.species != null
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (unlocked) PlantColors.CardSurface else PlantColors.SlotLockedBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) PlantColors.CardBorder else PlantColors.SlotLockedBorder,
        ),
        shadowElevation = if (unlocked) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plant_slot_${slot.slotNumber}"),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (unlocked) PlantColors.PrimaryGreenSoft else Color(0xFFE3EAE2)),
            ) {
                if (slot.species != null) {
                    AsyncImage(
                        model = slot.species.standardImageUrl,
                        contentDescription = slot.species.commonName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (slot.species.sightingCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PlantColors.PrimaryGreen.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp),
                        ) {
                            Text(
                                text = "×${slot.species.sightingCount}",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LockedPlantSilhouette(
                            variant = slot.silhouetteVariant,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Slot number pill at bottom-left
                Text(
                    text = slot.formattedSlotNumber,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (unlocked) Color.White else PlantColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .background(
                            color = if (unlocked) Color.Black.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }

            Text(
                text = slot.species?.commonName ?: "???",
                fontSize = 11.sp,
                fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                color = if (unlocked) PlantColors.TextPrimary else PlantColors.SilhouetteGreyDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun PlantDetailScreen(
    speciesId: String,
    viewModel: PlantViewModel,
    onSpeciesRemoved: () -> Unit,
    onOpenCamera: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tts = remember { PlantTtsSpeaker(context) }

    DisposableEffect(tts) {
        onDispose { tts.release() }
    }

    LaunchedEffect(speciesId) {
        viewModel.loadDetail(speciesId)
    }

    PlantDetailContent(
        detail = state.selectedDetail,
        isLoading = state.isDetailLoading,
        errorMessage = state.detailError,
        isDeleting = state.isDeletingSighting,
        onSpeak = { species -> tts.speak(buildPlantSpeechText(species)) },
        onRetry = { viewModel.loadDetail(speciesId) },
        onOpenCamera = onOpenCamera,
        onDeleteSighting = { sightingId ->
            viewModel.deleteSighting(
                speciesId = speciesId,
                sightingId = sightingId,
                onSpeciesRemoved = onSpeciesRemoved,
            )
        },
    )
}

@Composable
fun PlantDetailContent(
    detail: PlantSpeciesDetailDto?,
    isLoading: Boolean,
    errorMessage: String?,
    isDeleting: Boolean,
    onSpeak: (PlantSpeciesDto) -> Unit,
    onRetry: () -> Unit,
    onOpenCamera: () -> Unit,
    onDeleteSighting: (String) -> Unit,
) {
    var previewSighting by remember { mutableStateOf<PlantSightingDto?>(null) }
    var pendingDeleteSighting by remember { mutableStateOf<PlantSightingDto?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlantColors.Background)
            .testTag("plant_detail_screen"),
    ) {
        when {
            isLoading && detail == null -> {
                CircularProgressIndicator(
                    color = PlantColors.PrimaryGreen,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            detail == null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = errorMessage ?: "找不到这株植物的档案",
                        color = PlantColors.TextSecondary,
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                    ) {
                        Text("重新加载")
                    }
                }
            }
            else -> {
                val species = detail.species
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Hero standardized illustration card
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                        border = BorderStroke(1.dp, PlantColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PlantColors.PrimaryGreenSoft),
                            ) {
                                AsyncImage(
                                    model = species.standardImageUrl,
                                    contentDescription = species.commonName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = PlantColors.PrimaryGreen,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = "#%03d".format(species.slotNumber),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                if (!species.familyName.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            text = species.familyName,
                                            color = PlantColors.PrimaryGreenDark,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            if (species.pinyin.isNotBlank()) {
                                Text(
                                    text = species.pinyin,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PlantColors.TextSecondary,
                                    letterSpacing = 1.sp,
                                )
                            }
                            Text(
                                text = species.commonName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PlantColors.TextPrimary,
                            )
                            Text(
                                text = species.scientificName,
                                style = MaterialTheme.typography.bodySmall,
                                color = PlantColors.TextSecondary,
                            )

                            Button(
                                onClick = { onSpeak(species) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PlantColors.PrimaryGreenSoft,
                                    contentColor = PlantColors.PrimaryGreenDark,
                                ),
                                modifier = Modifier.testTag("plant_detail_tts_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("听一听科普", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Kid-friendly description card
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                        border = BorderStroke(1.dp, PlantColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "🌿 认识它",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PlantColors.PrimaryGreenDark,
                            )
                            Text(
                                text = species.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = PlantColors.TextPrimary,
                                lineHeight = 26.sp,
                            )
                        }
                    }

                    // Fun fact card
                    if (!species.funFact.isNullOrBlank()) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = PlantColors.AccentAmberSoft),
                            border = BorderStroke(1.dp, PlantColors.AccentAmberBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "小秘密",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E),
                                    )
                                }
                                Text(
                                    text = species.funFact,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF78350F),
                                    lineHeight = 25.sp,
                                )
                            }
                        }
                    }

                    // User-captured sightings album (retains every photo!)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                        border = BorderStroke(1.dp, PlantColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        tint = PlantColors.PrimaryGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "我的实拍相册 (${detail.sightings.size} 张)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PlantColors.TextPrimary,
                                    )
                                }
                                TextButton(onClick = onOpenCamera) {
                                    Text("再拍一张", color = PlantColors.PrimaryGreen)
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("plant_detail_sightings_row"),
                            ) {
                                items(detail.sightings, key = { it.id }) { sighting ->
                                    Column(
                                        modifier = Modifier.width(124.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(PlantColors.SlotLockedBg)
                                                .clickable { previewSighting = sighting },
                                        ) {
                                            AsyncImage(
                                                model = sighting.imageUrl,
                                                contentDescription = "实拍照片",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            IconButton(
                                                onClick = { pendingDeleteSighting = sighting },
                                                enabled = !isDeleting,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(28.dp)
                                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "删除照片",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatPlantDate(sighting.capturedAt),
                                            fontSize = 11.sp,
                                            color = PlantColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // Full-screen photo preview lightbox
    previewSighting?.let { sighting ->
        Dialog(
            onDismissRequest = { previewSighting = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewSighting = null },
            ) {
                AsyncImage(
                    model = sighting.imageUrl,
                    contentDescription = "实拍大图",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
                IconButton(
                    onClick = { previewSighting = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Color.White)
                }
                Text(
                    text = formatPlantDate(sighting.capturedAt),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp),
                )
            }
        }
    }

    // Delete sighting confirmation
    pendingDeleteSighting?.let { sighting ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSighting = null },
            title = { Text("删除这张照片？") },
            text = {
                val isLast = (detail?.sightings?.size ?: 0) <= 1
                Text(
                    if (isLast) {
                        "这是这株植物的最后一张照片，删除后它在图鉴中的位置也会重新变回未解锁哦。"
                    } else {
                        "删除后这张实拍照片将从云端移除，其他照片仍会保留。"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteSighting = null
                        onDeleteSighting(sighting.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSighting = null }) {
                    Text("取消")
                }
            },
        )
    }
}
