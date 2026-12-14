package app.tinks.tink.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Interactive GitHub-style yearly contribution graph (Mon–Sun rows x 52–53 week columns).
 * Scrolls automatically to the latest week and supports tapping any cell to inspect its date.
 */
@Composable
fun HealthContributionGraph(
    year: Int,
    today: LocalDate,
    cellColor: (LocalDate) -> Color,
    modifier: Modifier = Modifier,
    testTagName: String = "health_contribution_graph",
    onSelectDate: (LocalDate) -> Unit = {},
) {
    val grid = remember(year) {
        val firstDay = LocalDate.of(year, 1, 1)
        val lastDay = LocalDate.of(year, 12, 31)
        val gridStart = firstDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekCount = (ChronoUnit.WEEKS.between(gridStart, lastDay) + 1).toInt()
        val dates = (0 until weekCount).flatMap { week ->
            (0..6).map { day -> gridStart.plusDays((week * 7 + day).toLong()) }
        }
        Pair(weekCount, dates)
    }
    val (weekCount, dates) = grid
    val yearValue = remember(year) { Year.of(year) }
    val cellDp = 11.dp
    val gapDp = 3.dp
    val stepDp = cellDp + gapDp
    val gridWidth = stepDp * weekCount - gapDp
    val gridHeight = stepDp * 7 - gapDp
    val scrollState = rememberScrollState()
    val outlineColor = MaterialTheme.colorScheme.onSurface
    val density = LocalDensity.current

    LaunchedEffect(year, today) {
        if (today.year == year) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.height(gridHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            val labels = listOf("一", "", "三", "", "五", "", "日")
            labels.forEach { text ->
                Text(
                    text = text,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val cellPx = with(density) { cellDp.toPx() }
        val stepPx = with(density) { stepDp.toPx() }

        Canvas(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .width(gridWidth)
                .height(gridHeight)
                .testTag(testTagName)
                .pointerInput(year, dates) {
                    detectTapGestures { offset ->
                        val col = (offset.x / stepPx).toInt()
                        val row = (offset.y / stepPx).toInt()
                        if (col in 0 until weekCount && row in 0..6) {
                            val idx = col * 7 + row
                            val tapped = dates.getOrNull(idx)
                            if (tapped != null && Year.from(tapped) == yearValue && !tapped.isAfter(today)) {
                                onSelectDate(tapped)
                            }
                        }
                    }
                },
        ) {
            val corner = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
            dates.forEachIndexed { index, date ->
                if (Year.from(date) != yearValue) return@forEachIndexed
                val col = index / 7
                val row = index % 7
                val topLeft = Offset(col * stepPx, row * stepPx)
                val fill = if (date.isAfter(today)) {
                    Color.Transparent
                } else {
                    cellColor(date)
                }
                if (fill != Color.Transparent) {
                    drawRoundRect(
                        color = fill,
                        topLeft = topLeft,
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                    )
                }
                if (date == today) {
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = topLeft,
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                }
            }
        }
    }
}
