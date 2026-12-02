package com.zavedahmad.yaHabit.ui.routinesDetailPage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import com.zavedahmad.yaHabit.database.engine.RoutineDayClass
import com.zavedahmad.yaHabit.database.engine.StatsEngine
import com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.database.utils.getAmoledThemeMode
import com.zavedahmad.yaHabit.database.utils.getTheme
import com.zavedahmad.yaHabit.ui.stats.CompactHeatmapCard
import com.zavedahmad.yaHabit.ui.stats.InsightsCard
import com.zavedahmad.yaHabit.ui.stats.KpiGrid
import com.zavedahmad.yaHabit.ui.stats.WeekdayBreakdownCard
import com.zavedahmad.yaHabit.ui.theme.YaHabitTheme
import java.time.LocalDate

private const val STEP_RECENT_DAYS = 14

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoutineDetailsPage(viewModel: RoutineDetailsPageViewModel, backStack: NavBackStack) {
    val allPreferences by viewModel.allPreferences.collectAsStateWithLifecycle()
    val routine by viewModel.routine.collectAsStateWithLifecycle()
    val steps by viewModel.steps.collectAsStateWithLifecycle()
    val completions by viewModel.completions.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val currentRoutine = routine
    if (allPreferences.isEmpty() || currentRoutine == null) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        )
        return
    }

    val stats = remember(steps, completions) {
        StatsEngine.computeRoutineStats(steps, completions)
    }

    YaHabitTheme(
        theme = allPreferences.getTheme(),
        primaryColor = currentRoutine.color,
        isAmoled = allPreferences.getAmoledThemeMode()
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                MediumFlexibleTopAppBar(
                    title = {
                        Text(
                            text = currentRoutine.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { backStack.removeLastOrNull() }) {
                            Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "back")
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (currentRoutine.description.isNotEmpty()) {
                    Text(
                        currentRoutine.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                KpiGrid(
                    successRate = stats.successRate,
                    currentStreak = stats.currentStreak,
                    bestStreak = stats.bestStreak,
                    metDays = stats.metDays,
                    trackedDays = stats.trackedDays,
                    cycleBased = false
                )

                InsightsCard(
                    streakAtRisk = stats.streakAtRisk,
                    daysToPersonalRecord = stats.daysToPersonalRecord,
                    weakestWeekday = stats.weakestWeekday,
                    cycleBased = false
                )

                CompactHeatmapCard(
                    title = "16-Week History",
                    subtitle = "${steps.size} steps",
                    intensityForDate = { date ->
                        when (stats.dayClasses[date]) {
                            RoutineDayClass.MET -> 1f
                            RoutineDayClass.PARTIAL -> 0.4f
                            RoutineDayClass.SKIP -> -1f
                            else -> 0f
                        }
                    }
                )

                WeekdayBreakdownCard(
                    weekdayRates = stats.weekdayRates,
                    weakestWeekday = stats.weakestWeekday
                )

                Text(
                    "Step Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                if (steps.isEmpty()) {
                    Text(
                        "No steps yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val byStep = remember(completions) { completions.groupBy { it.stepId } }
                    steps.forEach { step ->
                        StepStatCard(
                            step = step,
                            completions = byStep[step.id].orEmpty()
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StepStatCard(
    step: RoutineStepEntity,
    completions: List<RoutineStepCompletionEntity>
) {
    val doneCount = remember(completions) { completions.count { it.isDone } }
    val skipCount = remember(completions) { completions.count { it.isSkip && !it.isDone } }
    val byDate = remember(completions) { completions.associateBy { it.completionDate } }
    val days = remember {
        (STEP_RECENT_DAYS - 1 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        step.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (step.description.isNotEmpty()) {
                        Text(
                            step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (skipCount > 0) "$doneCount done · $skipCount skipped" else "$doneCount done",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                days.forEach { date ->
                    val c = byDate[date]
                    val color = when {
                        c?.isDone == true -> MaterialTheme.colorScheme.primary
                        c?.isSkip == true -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(color)
                    )
                }
            }
        }
    }
}
