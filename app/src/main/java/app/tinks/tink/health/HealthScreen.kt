package app.tinks.tink.health

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tinks.tink.weight.WeightEvent
import app.tinks.tink.weight.WeightScreen
import app.tinks.tink.weight.WeightUiState
import app.tinks.tink.weight.WeightViewModel
import java.time.LocalDate
import java.util.Locale

@Composable
fun HealthRoute(
    healthViewModel: HealthViewModel,
    weightViewModel: WeightViewModel,
    onOpenDrawer: () -> Unit,
    onOpenWeightHistory: () -> Unit,
) {
    val healthState by healthViewModel.uiState.collectAsStateWithLifecycle()
    val weightState by weightViewModel.uiState.collectAsStateWithLifecycle()

    HealthScreen(
        healthState = healthState,
        weightState = weightState,
        onOpenDrawer = onOpenDrawer,
        onSelectTab = healthViewModel::selectTab,
        onRefreshHealth = healthViewModel::refresh,
        onToggleWeekday = healthViewModel::toggleWeekday,
        onSelectPhase = healthViewModel::selectPhase,
        onSelectRounds = healthViewModel::selectRounds,
        onToggleExerciseDone = healthViewModel::toggleTodayExerciseDone,
        onToggleDietFailed = healthViewModel::toggleTodayDietFailed,
        onToggleDietTag = healthViewModel::toggleDietTag,
        onPickExerciseDate = healthViewModel::pickExerciseDate,
        onPickDietDate = healthViewModel::pickDietDate,
        onSetPhaseInfoSheet = healthViewModel::setPhaseInfoSheetVisible,
        onWeightEvent = weightViewModel::onEvent,
        onOpenWeightHistory = onOpenWeightHistory,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthScreen(
    healthState: HealthUiState,
    weightState: WeightUiState,
    onOpenDrawer: () -> Unit = {},
    onSelectTab: (HealthTab) -> Unit = {},
    onRefreshHealth: () -> Unit = {},
    onToggleWeekday: (Int) -> Unit = {},
    onSelectPhase: (ExercisePhase) -> Unit = {},
    onSelectRounds: (Int) -> Unit = {},
    onToggleExerciseDone: () -> Unit = {},
    onToggleDietFailed: () -> Unit = {},
    onToggleDietTag: (String) -> Unit = {},
    onPickExerciseDate: (LocalDate?) -> Unit = {},
    onPickDietDate: (LocalDate?) -> Unit = {},
    onSetPhaseInfoSheet: (Boolean) -> Unit = {},
    onWeightEvent: (WeightEvent) -> Unit = {},
    onOpenWeightHistory: () -> Unit = {},
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("health_screen"),
        topBar = {
            TopAppBar(
                title = {
                    val title = when (healthState.selectedTab) {
                        HealthTab.Overview -> "健康"
                        HealthTab.Exercise -> "运动"
                        HealthTab.Diet -> "饮食"
                        HealthTab.Weight -> "体重"
                    }
                    Text(title)
                },
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("top_bar_menu_button"),
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = "打开抽屉")
                    }
                },
                actions = {
                    if (healthState.selectedTab == HealthTab.Exercise) {
                        IconButton(
                            onClick = { onSetPhaseInfoSheet(true) },
                            modifier = Modifier.testTag("health_phase_info_button"),
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = "进阶标准")
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(modifier = Modifier.testTag("health_bottom_nav")) {
                HealthTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        HealthTab.Overview -> Icons.Filled.Favorite
                        HealthTab.Exercise -> Icons.Filled.FitnessCenter
                        HealthTab.Diet -> Icons.Filled.Eco
                        HealthTab.Weight -> Icons.Outlined.MonitorWeight
                    }
                    NavigationBarItem(
                        selected = healthState.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (healthState.selectedTab) {
                HealthTab.Overview -> PullToRefreshBox(
                    isRefreshing = healthState.isLoading || weightState.isLoading,
                    onRefresh = {
                        onRefreshHealth()
                        onWeightEvent(WeightEvent.RefreshWeightList)
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    HealthOverviewTab(
                        healthState = healthState,
                        weightState = weightState,
                        onSelectTab = onSelectTab,
                        onToggleExerciseDone = onToggleExerciseDone,
                        onToggleDietFailed = onToggleDietFailed,
                    )
                }

                HealthTab.Exercise -> PullToRefreshBox(
                    isRefreshing = healthState.isLoading,
                    onRefresh = onRefreshHealth,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    HealthExerciseTab(
                        state = healthState,
                        onToggleWeekday = onToggleWeekday,
                        onSelectPhase = onSelectPhase,
                        onSelectRounds = onSelectRounds,
                        onToggleExerciseDone = onToggleExerciseDone,
                        onPickExerciseDate = onPickExerciseDate,
                    )
                }

                HealthTab.Diet -> PullToRefreshBox(
                    isRefreshing = healthState.isLoading,
                    onRefresh = onRefreshHealth,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    HealthDietTab(
                        state = healthState,
                        onToggleDietFailed = onToggleDietFailed,
                        onToggleDietTag = onToggleDietTag,
                        onPickDietDate = onPickDietDate,
                    )
                }

                HealthTab.Weight -> WeightScreen(
                    state = weightState,
                    onEvent = onWeightEvent,
                    onOpenHistory = onOpenWeightHistory,
                )
            }
        }
    }

    if (healthState.showPhaseInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { onSetPhaseInfoSheet(false) },
            modifier = Modifier.testTag("health_phase_info_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("进阶标准", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "标准动作轻松做完当前阶段上限次数，且次日无明显酸痛 → 升阶。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ExercisePhase.entries.forEach { phase ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${phase.shortLabel} (${phase.weeksLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${phase.maxRounds}轮 · ${phase.squatReps} / ${phase.pushupReps} / ${phase.plankDuration}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthOverviewTab(
    healthState: HealthUiState,
    weightState: WeightUiState,
    onSelectTab: (HealthTab) -> Unit,
    onToggleExerciseDone: () -> Unit,
    onToggleDietFailed: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val phase = healthState.settings.phase
    val latestWeight = weightState.weightControlCardUiState.newWeight

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("health_overview_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
    ) {
        // 3 Minimal Icon + Number KPI Tiles
        item("kpi_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HealthKpiTile(
                    icon = Icons.Outlined.MonitorWeight,
                    value = latestWeight?.let { "%.1f".format(Locale.US, it) } ?: "—",
                    unit = "斤",
                    statusDotColor = if (weightState.weightControlCardUiState.isTodayRecorded) colors.primary else colors.error,
                    iconTint = colors.primary,
                    tag = "health_kpi_weight",
                    onClick = { onSelectTab(HealthTab.Weight) },
                    modifier = Modifier.weight(1f),
                )
                HealthKpiTile(
                    icon = Icons.Filled.FitnessCenter,
                    value = healthState.yearExerciseCount.toString(),
                    unit = "次",
                    statusDotColor = if (healthState.isTodayExerciseDone) colors.primary else colors.outlineVariant,
                    iconTint = colors.primary,
                    tag = "health_kpi_exercise",
                    onClick = { onSelectTab(HealthTab.Exercise) },
                    modifier = Modifier.weight(1f),
                )
                HealthKpiTile(
                    icon = if (healthState.isTodayDietFailed) Icons.Filled.Warning else Icons.Filled.Eco,
                    value = healthState.cleanDietStreak.toString(),
                    unit = "天",
                    statusDotColor = if (healthState.isTodayDietFailed) colors.error else colors.primary,
                    iconTint = if (healthState.isTodayDietFailed) colors.error else colors.primary,
                    tag = "health_kpi_diet",
                    onClick = { onSelectTab(HealthTab.Diet) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Tonal Exercise Quick Card
        item("overview_exercise") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = colors.surfaceContainerLowest,
                                contentColor = colors.primary,
                            ) {
                                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = phase.shortLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (healthState.isTodayExerciseDone) colors.primary else colors.surfaceContainerLowest.copy(alpha = 0.7f),
                            contentColor = if (healthState.isTodayExerciseDone) colors.onPrimary else colors.onPrimaryContainer,
                        ) {
                            Text(
                                text = if (healthState.isTodayExerciseDone) "✓ 完成" else "${phase.maxRounds} 轮",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MiniPoseStat(
                            pose = PoseKind.Squat,
                            value = phase.squatReps,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MiniPoseStat(
                            pose = PoseKind.Pushup,
                            value = phase.pushupReps,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MiniPoseStat(
                            pose = PoseKind.Plank,
                            value = phase.plankDuration,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onToggleExerciseDone,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("health_overview_exercise_done"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (healthState.isTodayExerciseDone) "已完成" else "完成打卡")
                        }
                        FilledTonalIconButton(
                            onClick = { onSelectTab(HealthTab.Exercise) },
                            modifier = Modifier.size(46.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "运动详情")
                        }
                    }
                }
            }
        }

        // Compact Single-Row Unhealthy Food Toggle Card
        item("overview_diet") {
            val failed = healthState.isTodayDietFailed
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (failed) colors.errorContainer else colors.surfaceContainerLow,
                    contentColor = if (failed) colors.onErrorContainer else colors.onSurface,
                ),
                border = if (failed) null else BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (failed) colors.error else colors.tertiaryContainer,
                            contentColor = if (failed) colors.onError else colors.onTertiaryContainer,
                        ) {
                            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (failed) Icons.Filled.Warning else Icons.Filled.Eco,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = if (failed) "今日破戒" else "${healthState.cleanDietStreak} 天自律",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (failed) {
                        OutlinedButton(
                            onClick = onToggleDietFailed,
                            modifier = Modifier.testTag("health_overview_diet_toggle"),
                            border = BorderStroke(1.dp, colors.onErrorContainer),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onErrorContainer),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("撤销")
                        }
                    } else {
                        Button(
                            onClick = onToggleDietFailed,
                            modifier = Modifier.testTag("health_overview_diet_toggle"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.errorContainer,
                                contentColor = colors.onErrorContainer,
                            ),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("破戒")
                        }
                    }
                }
            }
        }

        // Exercise GitHub Heatmap Preview
        item("overview_graph") {
            ExerciseContributionCard(
                state = healthState,
                pickedDate = null,
                onPickDate = { onSelectTab(HealthTab.Exercise) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HealthExerciseTab(
    state: HealthUiState,
    onToggleWeekday: (Int) -> Unit,
    onSelectPhase: (ExercisePhase) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onToggleExerciseDone: () -> Unit,
    onPickExerciseDate: (LocalDate?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val phase = state.settings.phase
    val todayDow = state.today.dayOfWeek.value

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("health_exercise_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
    ) {
        // Weekday schedule chips
        item("weekdays") {
            OutlinedCard(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${state.settings.weekdays.size} 天/周",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        val daySummary = HEALTH_WEEKDAY_LABELS
                            .filter { it.first in state.settings.weekdays }
                            .joinToString(" ") { "周${it.second}" }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                        ) {
                            Text(
                                text = daySummary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        HEALTH_WEEKDAY_LABELS.forEach { (dow, label) ->
                            val selected = dow in state.settings.weekdays
                            val isToday = dow == todayDow
                            Surface(
                                onClick = { onToggleWeekday(dow) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.primary else colors.surfaceContainerLowest,
                                contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                border = BorderStroke(
                                    width = if (isToday) 2.dp else 1.dp,
                                    color = when {
                                        isToday -> colors.tertiary
                                        selected -> colors.primary
                                        else -> colors.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("health_weekday_$dow"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phase selector + 3-pose circuit + rounds + check-in
        item("circuit") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ExercisePhase.entries.forEachIndexed { idx, item ->
                            SegmentedButton(
                                selected = item == phase,
                                onClick = { onSelectPhase(item) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = ExercisePhase.entries.size,
                                ),
                                modifier = Modifier.testTag("health_phase_${item.apiValue}"),
                            ) {
                                Text(item.shortLabel, maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExerciseMoveTile(
                            pose = PoseKind.Squat,
                            reps = phase.squatReps,
                            label = "深蹲",
                            modifier = Modifier.weight(1f),
                        )
                        ExerciseMoveTile(
                            pose = PoseKind.Pushup,
                            reps = phase.pushupReps,
                            label = "俯卧撑",
                            modifier = Modifier.weight(1f),
                        )
                        ExerciseMoveTile(
                            pose = PoseKind.Plank,
                            reps = phase.plankDuration,
                            label = "平板",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Compact iconic rest rhythm chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        IconBadgeChip(icon = Icons.Filled.Timer, text = phase.moveRest)
                        IconBadgeChip(icon = Icons.Filled.Repeat, text = phase.roundRest)
                    }

                    // Round toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        for (round in 1..phase.maxRounds) {
                            val checked = round <= state.selectedRounds
                            Surface(
                                onClick = { onSelectRounds(round) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) colors.primaryContainer else colors.surfaceContainerLowest,
                                contentColor = if (checked) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                border = BorderStroke(1.5.dp, if (checked) colors.primary else colors.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("health_round_$round"),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (checked) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    Text("$round", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onToggleExerciseDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("health_exercise_done_button"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isTodayExerciseDone) "已完成" else "完成打卡")
                    }
                }
            }
        }

        // GitHub Contribution Graph
        item("exercise_graph") {
            ExerciseContributionCard(
                state = state,
                pickedDate = state.pickedExerciseDate,
                onPickDate = onPickExerciseDate,
            )
        }
    }
}

@Composable
private fun ExerciseContributionCard(
    state: HealthUiState,
    pickedDate: LocalDate?,
    onPickDate: (LocalDate?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val level0 = colors.surfaceVariant.copy(alpha = 0.6f)
    val level1 = colors.primary.copy(alpha = 0.35f)
    val level2 = colors.primary.copy(alpha = 0.68f)
    val level3 = colors.primary

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${state.today.year} · ${state.yearExerciseCount} 次",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(level0, level1, level2, level3).forEach { color ->
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(color),
                        )
                    }
                }
            }

            HealthContributionGraph(
                year = state.today.year,
                today = state.today,
                testTagName = "health_exercise_graph",
                cellColor = { date ->
                    val log = state.exerciseLogsByDate[date]
                    when {
                        log == null -> level0
                        log.rounds >= 4 -> level3
                        log.rounds == 3 -> level2
                        else -> level1
                    }
                },
                onSelectDate = { onPickDate(it) },
            )

            pickedDate?.let { d ->
                val log = state.exerciseLogsByDate[d]
                val info = if (log != null) {
                    "${d.monthValue}/${d.dayOfMonth} · ${log.phase.shortLabel} · ${log.rounds} 轮"
                } else {
                    "${d.monthValue}/${d.dayOfMonth} · 休"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceContainerHighest,
                ) {
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthDietTab(
    state: HealthUiState,
    onToggleDietFailed: () -> Unit,
    onToggleDietTag: (String) -> Unit,
    onPickDietDate: (LocalDate?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val failed = state.isTodayDietFailed
    val cleanColor = colors.primary.copy(alpha = 0.65f)
    val failColor = colors.error

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("health_diet_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
    ) {
        // Hero Diet Card
        item("diet_hero") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (failed) colors.errorContainer else colors.primaryContainer,
                    contentColor = if (failed) colors.onErrorContainer else colors.onPrimaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (failed) colors.error else colors.surfaceContainerLowest,
                                contentColor = if (failed) colors.onError else colors.primary,
                            ) {
                                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (failed) Icons.Filled.Warning else Icons.Filled.Eco,
                                        contentDescription = null,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = state.cleanDietStreak.toString(),
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 38.sp,
                                    modifier = Modifier.testTag("health_diet_streak"),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "天",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (failed) colors.error else colors.primary,
                            contentColor = if (failed) colors.onError else colors.onPrimary,
                        ) {
                            Text(
                                text = "${state.dietPassRate30d}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (failed) {
                        OutlinedButton(
                            onClick = onToggleDietFailed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("health_diet_fail_button"),
                            border = BorderStroke(1.5.dp, colors.onErrorContainer),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onErrorContainer),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("撤销今日失败")
                        }
                    } else {
                        Button(
                            onClick = onToggleDietFailed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("health_diet_fail_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.error,
                                contentColor = colors.onError,
                            ),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("今日破戒")
                        }
                    }
                }
            }
        }

        // 4 Iconic Quick Tags
        item("diet_tags") {
            val tagSpecs = listOf(
                "饮料" to Icons.Filled.LocalBar,
                "油炸" to Icons.Filled.Fastfood,
                "甜品" to Icons.Filled.Cake,
                "夜宵" to Icons.Filled.NightsStay,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tagSpecs.forEach { (tag, icon) ->
                    val picked = tag in state.todayDietTags
                    Surface(
                        onClick = { onToggleDietTag(tag) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (picked) colors.error else colors.surfaceContainerLow,
                        contentColor = if (picked) colors.onError else colors.onSurface,
                        border = BorderStroke(1.dp, if (picked) colors.error else colors.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("health_diet_tag_$tag"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Diet Heatmap Card
        item("diet_graph") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = state.today.year.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LegendDot(color = cleanColor, label = "自律")
                            LegendDot(color = failColor, label = "破戒 ${state.recentDietFails30d}")
                        }
                    }

                    HealthContributionGraph(
                        year = state.today.year,
                        today = state.today,
                        testTagName = "health_diet_graph",
                        cellColor = { date ->
                            if (date in state.dietLogsByDate) failColor else cleanColor
                        },
                        onSelectDate = { onPickDietDate(it) },
                    )

                    state.pickedDietDate?.let { d ->
                        val log = state.dietLogsByDate[d]
                        val info = if (log != null) {
                            val tagsText = if (log.tags.isNotEmpty()) " · ${log.tags.joinToString("/")}" else ""
                            "${d.monthValue}/${d.dayOfMonth} · 破戒$tagsText"
                        } else {
                            "${d.monthValue}/${d.dayOfMonth} · ✓"
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surfaceContainerHighest,
                        ) {
                            Text(
                                text = info,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthKpiTile(
    icon: ImageVector,
    value: String,
    unit: String,
    statusDotColor: Color,
    iconTint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.testTag(tag),
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(2.dp))
                    Text(
                        unit,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
        }
    }
}

private enum class PoseKind { Squat, Pushup, Plank }

@Composable
private fun MiniPoseStat(
    pose: PoseKind,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            ExercisePoseIcon(pose = pose, color = tint, modifier = Modifier.size(22.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = tint)
        }
    }
}

@Composable
private fun ExerciseMoveTile(
    pose: PoseKind,
    reps: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ExercisePoseIcon(
                pose = pose,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Text(reps, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExercisePoseIcon(pose: PoseKind, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        when (pose) {
            PoseKind.Squat -> {
                drawCircle(color, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.19f), style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.5f, h * 0.30f)
                    lineTo(w * 0.5f, h * 0.48f)
                    lineTo(w * 0.32f, h * 0.62f)
                    lineTo(w * 0.39f, h * 0.86f)
                    moveTo(w * 0.5f, h * 0.48f)
                    lineTo(w * 0.68f, h * 0.62f)
                    lineTo(w * 0.61f, h * 0.86f)
                    moveTo(w * 0.32f, h * 0.38f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
                drawPath(body, color, style = stroke)
            }

            PoseKind.Pushup -> {
                drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.77f, h * 0.35f), style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.69f, h * 0.44f)
                    lineTo(w * 0.27f, h * 0.62f)
                    lineTo(w * 0.14f, h * 0.76f)
                    moveTo(w * 0.63f, h * 0.47f)
                    lineTo(w * 0.63f, h * 0.76f)
                    moveTo(w * 0.14f, h * 0.78f)
                    lineTo(w * 0.86f, h * 0.78f)
                }
                drawPath(body, color, style = stroke)
            }

            PoseKind.Plank -> {
                drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.79f, h * 0.48f), style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.71f, h * 0.53f)
                    lineTo(w * 0.27f, h * 0.53f)
                    lineTo(w * 0.16f, h * 0.75f)
                    moveTo(w * 0.67f, h * 0.53f)
                    lineTo(w * 0.67f, h * 0.74f)
                    lineTo(w * 0.79f, h * 0.74f)
                    moveTo(w * 0.14f, h * 0.78f)
                    lineTo(w * 0.86f, h * 0.78f)
                }
                drawPath(body, color, style = stroke)
            }
        }
    }
}

@Composable
private fun IconBadgeChip(icon: ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(widthDp = 320, heightDp = 640, locale = "zh")
@Composable
private fun HealthOverviewPreview() {
    val today = LocalDate.of(2026, 12, 14)
    HealthScreen(
        healthState = HealthUiState(
            selectedTab = HealthTab.Overview,
            today = today,
            settings = HealthExerciseSettings(setOf(1, 3, 5), ExercisePhase.Progression),
            exerciseLogsByDate = mapOf(
                today.minusDays(3) to HealthExerciseLog(today.minusDays(3), ExercisePhase.Progression, 4),
                today.minusDays(5) to HealthExerciseLog(today.minusDays(5), ExercisePhase.Progression, 3),
            ),
            dietLogsByDate = mapOf(
                today.minusDays(6) to HealthDietLog(today.minusDays(6), listOf("饮料")),
            ),
        ),
        weightState = WeightUiState(
            isLoading = false,
            weightControlCardUiState = app.tinks.tink.weight.WeightControlCardUiState(
                isTodayRecorded = true,
                lastDateText = "2026-12-14",
                showConfirm = false,
                newWeight = 141.2,
            ),
            trendChartCardUiState = app.tinks.tink.weight.TrendChartCardUiState(0, emptyList()),
            allWeights = emptyList(),
        ),
    )
}
