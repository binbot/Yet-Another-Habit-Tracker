package com.zavedahmad.yaHabit.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zavedahmad.yaHabit.database.engine.PeriodBucket
import com.zavedahmad.yaHabit.database.engine.QuantityStats
import com.zavedahmad.yaHabit.database.engine.StatsPeriod
import com.zavedahmad.yaHabit.database.engine.WeekdayRate
import com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val ShortDateFmt = DateTimeFormatter.ofPattern("MMM d")

@Composable
fun KpiGrid(
    successRate: Int,
    currentStreak: Int,
    bestStreak: Int,
    metDays: Int,
    trackedDays: Int,
    cycleBased: Boolean
) {
    val streakUnit = if (cycleBased) {
        if (currentStreak == 1) "cycle" else "cycles"
    } else {
        if (currentStreak == 1) "day" else "days"
    }
    val bestUnit = if (cycleBased) {
        if (bestStreak == 1) "cycle" else "cycles"
    } else {
        if (bestStreak == 1) "day" else "days"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Consistency",
                value = "$successRate%",
                sublabel = "$metDays of $trackedDays days",
                highlight = true
            )
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Current streak",
                value = "$currentStreak",
                sublabel = streakUnit,
                highlight = currentStreak > 0
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Best streak",
                value = "$bestStreak",
                sublabel = bestUnit,
                highlight = false
            )
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Completed",
                value = "$metDays",
                sublabel = if (metDays == 1) "day total" else "days total",
                highlight = false
            )
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier,
    label: String,
    value: String,
    sublabel: String,
    highlight: Boolean
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InsightsCard(
    streakAtRisk: Boolean,
    daysToPersonalRecord: Int?,
    weakestWeekday: DayOfWeek?,
    cycleBased: Boolean
) {
    val items = buildList<Triple<ImageVector, String, Color>> {
        if (streakAtRisk) {
            add(
                Triple(
                    Icons.Default.WarningAmber,
                    "Streak at risk today — log today to keep it alive",
                    MaterialTheme.colorScheme.error
                )
            )
        }
        if (daysToPersonalRecord != null && daysToPersonalRecord > 0) {
            val unit = if (cycleBased) {
                if (daysToPersonalRecord == 1) "cycle" else "cycles"
            } else {
                if (daysToPersonalRecord == 1) "day" else "days"
            }
            add(
                Triple(
                    Icons.Default.EmojiEvents,
                    "$daysToPersonalRecord $unit away from your personal record",
                    MaterialTheme.colorScheme.primary
                )
            )
        }
        if (weakestWeekday != null) {
            val name = weakestWeekday.getDisplayName(TextStyle.FULL, Locale.getDefault())
            add(
                Triple(
                    Icons.Default.TrendingDown,
                    "Most missed on ${name}s",
                    MaterialTheme.colorScheme.tertiary
                )
            )
        }
    }

    if (items.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            items.forEach { (icon, text, tint) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun QuantityStatsCard(quantity: QuantityStats) {
    var selectedPeriod by rememberSaveable { mutableStateOf(StatsPeriod.DAY) }
    val series = remember(quantity, selectedPeriod) { quantity.seriesFor(selectedPeriod) }

    val (periodTotal, periodAvgLabel, periodHeading) = when (selectedPeriod) {
        StatsPeriod.DAY -> Triple(quantity.weekTotal, "${formatNumberToReadable(quantity.dailyAvgWeek)}/day avg", "Last 14 days")
        StatsPeriod.WEEK -> Triple(quantity.monthTotal, "${formatNumberToReadable(quantity.dailyAvgMonth)}/day avg", "Last 12 weeks")
        StatsPeriod.MONTH -> Triple(quantity.yearTotal, "${formatNumberToReadable(quantity.dailyAvgYear)}/day avg", "Last 12 months")
        StatsPeriod.YEAR -> Triple(quantity.totalAllTime, "All-time total", "Yearly totals")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Volume (${quantity.unit})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = periodHeading,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }
            }

            // Period summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${formatNumberToReadable(periodTotal)} ${quantity.unit}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = periodAvgLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                quantity.bestDayDate?.let { bestDate ->
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Best: ${formatNumberToReadable(quantity.bestDayValue)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = bestDate.format(ShortDateFmt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Crisp native Compose bar chart with non-overlapping labels
            CleanBarChart(
                buckets = series,
                barColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CleanBarChart(
    buckets: List<PeriodBucket>,
    barColor: Color
) {
    if (buckets.isEmpty()) return
    val maxVal = buckets.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0
    val labelStep = when {
        buckets.size <= 6 -> 1
        buckets.size <= 12 -> 2
        else -> 3
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Max scale hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Peak: ${formatNumberToReadable(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Today/Latest: ${formatNumberToReadable(buckets.last().value)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }

        // Bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val frac = (bucket.value / maxVal).toFloat().coerceIn(0f, 1f)
                val isLast = idx == buckets.lastIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(if (bucket.value > 0.0) frac.coerceAtLeast(0.06f) else 0.03f)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(
                                when {
                                    bucket.value <= 0.0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    isLast -> barColor
                                    else -> barColor.copy(alpha = 0.72f)
                                }
                            )
                    )
                }
            }
        }

        // Properly spaced x-axis labels (never squished)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val showLabel = idx % labelStep == 0 || idx == buckets.lastIndex
                Text(
                    text = if (showLabel) bucket.label else "",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun WeekdayBreakdownCard(
    weekdayRates: Map<DayOfWeek, WeekdayRate>,
    weakestWeekday: DayOfWeek?
) {
    val orderedDays = remember {
        listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "By Weekday",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                orderedDays.forEach { dow ->
                    val wr = weekdayRates[dow]
                    val rate = wr?.rate
                    val frac = ((rate ?: 0) / 100f).coerceIn(0f, 1f)
                    val isWeakest = dow == weakestWeekday

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (rate != null) "$rate%" else "–",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWeakest) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(if (rate != null && rate > 0) frac.coerceAtLeast(0.08f) else 0.05f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(
                                        when {
                                            rate == null -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            isWeakest -> MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isWeakest) FontWeight.Bold else FontWeight.Medium,
                            color = if (isWeakest) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean 16-week heatmap grid with non-overlapping month headers (only shown when at least 3 weeks apart).
 */
@Composable
fun CompactHeatmapCard(
    title: String,
    subtitle: String? = null,
    today: LocalDate = LocalDate.now(),
    weeksCount: Int = 16,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    intensityForDate: (LocalDate) -> Float // 0f = empty, 0.01f..1f = filled, -1f = skipped
) {
    val weeks = remember(today, weeksCount) {
        val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (weeksCount - 1 downTo 0).map { w ->
            val monday = currentMonday.minusWeeks(w.toLong())
            (0..6).map { d -> monday.plusDays(d.toLong()) }
        }
    }

    // Compute spaced month labels so labels never collide into "JanFebMarApr"
    val monthLabels = remember(weeks) {
        val labels = MutableList(weeks.size) { "" }
        var lastLabeledIdx = -3
        var prevMonth = -1
        weeks.forEachIndexed { idx, week ->
            val m = week.first().monthValue
            if (m != prevMonth) {
                prevMonth = m
                if (idx - lastLabeledIdx >= 3) {
                    labels[idx] = week.first().month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    lastLabeledIdx = idx
                }
            }
        }
        labels
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Month headers row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                monthLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 7 rows (Mon..Sun) x weeksCount columns
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (dayIdx in 0..6) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        weeks.forEach { week ->
                            val date = week[dayIdx]
                            val intensity = if (date.isAfter(today)) 0f else intensityForDate(date)
                            val cellColor = when {
                                date.isAfter(today) -> Color.Transparent
                                intensity < 0f -> MaterialTheme.colorScheme.tertiaryContainer
                                intensity == 0f -> MaterialTheme.colorScheme.surfaceContainerHighest
                                else -> accentColor.copy(alpha = (0.25f + 0.75f * intensity.coerceIn(0f, 1f)))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(cellColor)
                            )
                        }
                    }
                }
            }
        }
    }
}
