package com.zavedahmad.yaHabit.ui.mainPage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.materialkolor.Contrast
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.zavedahmad.yaHabit.Screen
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.enums.DayPart
import com.zavedahmad.yaHabit.database.utils.getAmoledThemeMode
import com.zavedahmad.yaHabit.database.utils.getFirstDayOfWeek
import com.zavedahmad.yaHabit.database.utils.getGroupByDayPart
import com.zavedahmad.yaHabit.database.utils.getShowActive
import com.zavedahmad.yaHabit.database.utils.getShowArchive
import com.zavedahmad.yaHabit.database.utils.getTheme
import com.zavedahmad.yaHabit.ui.mainPage.habitItemReorderable.HabitItemReorderableNew
import kotlinx.coroutines.channels.Channel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HABITS("Habits", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    PROGRESS("Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    ROUTINES("Routines", Icons.AutoMirrored.Filled.FormatListBulleted, Icons.AutoMirrored.Filled.FormatListBulleted)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainPageReorderable(backStack: SnapshotStateList<NavKey>, viewModel: MainPageViewModel) {
    val listUpdatedChannel = remember { Channel<Unit>() }
    val habits = viewModel.habits.collectAsStateWithLifecycle()
    val routines = viewModel.routines.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    val isReorderableMode = viewModel.isReorderableMode.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HABITS) }

    LaunchedEffect(habits.value) {
        listUpdatedChannel.trySend(Unit)
    }

    // Leaving Habits tab exits reorder mode cleanly
    LaunchedEffect(selectedTab) {
        if (selectedTab != MainTab.HABITS && isReorderableMode.value) {
            viewModel.changeReorderableMode(false)
        }
    }

    val allPreferences = viewModel.allPreferences.collectAsStateWithLifecycle().value
    val showFloatingActionButton = remember { mutableStateOf(true) }

    BackHandler(enabled = isReorderableMode.value) {
        viewModel.changeReorderableMode(false)
    }

    LaunchedEffect(lazyListState.lastScrolledBackward, lazyListState.lastScrolledForward) {
        if (lazyListState.lastScrolledBackward && !showFloatingActionButton.value) {
            showFloatingActionButton.value = true
        }
        if (lazyListState.lastScrolledForward && showFloatingActionButton.value) {
            showFloatingActionButton.value = false
        }
    }

    if (allPreferences.isEmpty()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        )
    } else {
        val currentHabits = habits.value
        val filteredHabits by remember(allPreferences, currentHabits) {
            derivedStateOf {
                filterHabitsList(
                    allPreferences.getShowArchive(),
                    allPreferences.getShowActive(),
                    currentHabits
                )
            }
        }
        val currentRoutines = routines.value
        val filteredRoutines by remember(allPreferences, currentRoutines) {
            derivedStateOf {
                filterRoutinesList(
                    allPreferences.getShowArchive(),
                    allPreferences.getShowActive(),
                    currentRoutines
                )
            }
        }

        val darkTheme = when (allPreferences.getTheme()) {
            "light" -> false
            "dark" -> true
            else -> isSystemInDarkTheme()
        }

        val habitColorSchemes: Map<Int, ColorScheme> = remember(
            filteredHabits,
            allPreferences.getTheme(),
            allPreferences.getAmoledThemeMode(),
            isSystemInDarkTheme()
        ) {
            filteredHabits.associate { habit ->
                habit.id to dynamicColorScheme(
                    primary = habit.color,
                    isDark = darkTheme,
                    isAmoled = allPreferences.getAmoledThemeMode(),
                    specVersion = ColorSpec.SpecVersion.SPEC_2025,
                    contrastLevel = Contrast.Medium.value
                )
            }
        }
        val routineColorSchemes: Map<Int, ColorScheme> = remember(
            filteredRoutines,
            allPreferences.getTheme(),
            allPreferences.getAmoledThemeMode(),
            isSystemInDarkTheme()
        ) {
            filteredRoutines.associate { routine ->
                routine.id to dynamicColorScheme(
                    primary = routine.color,
                    isDark = darkTheme,
                    isAmoled = allPreferences.getAmoledThemeMode(),
                    specVersion = ColorSpec.SpecVersion.SPEC_2025,
                    contrastLevel = Contrast.Medium.value
                )
            }
        }

        val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
            val fromHabit = filteredHabits.firstOrNull { it.id == from.key }
                ?: return@rememberReorderableLazyListState
            val toHabit = filteredHabits.firstOrNull { it.id == to.key }
                ?: return@rememberReorderableLazyListState
            listUpdatedChannel.tryReceive()
            viewModel.move(fromHabit.index, toHabit.index)
            listUpdatedChannel.receive()
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                MainPageTopAppBar(
                    viewModel = viewModel,
                    backStack = backStack,
                    scrollBehavior = scrollBehavior,
                    showFilterAction = selectedTab != MainTab.PROGRESS
                )
            },
            bottomBar = {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            },
            floatingActionButton = {
                val showFab = !isReorderableMode.value &&
                    showFloatingActionButton.value &&
                    selectedTab != MainTab.PROGRESS
                AnimatedVisibility(
                    visible = showFab,
                    enter = slideInVertically { it * 30 / 20 } + fadeIn(),
                    exit = slideOutVertically { it * 30 / 20 } + fadeOut()
                ) {
                    MediumFloatingActionButton(
                        onClick = {
                            when (selectedTab) {
                                MainTab.HABITS -> backStack.add(Screen.AddHabitPageRoute())
                                MainTab.ROUTINES -> backStack.add(Screen.AddRoutinePageRoute())
                                MainTab.PROGRESS -> Unit
                            }
                        },
                        modifier = Modifier.border(
                            shape = FloatingActionButtonDefaults.shape,
                            border = BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary.copy(0.5f)
                                    .compositeOver(MaterialTheme.colorScheme.surface)
                            )
                        ),
                        shape = FloatingActionButtonDefaults.shape,
                        containerColor = MaterialTheme.colorScheme.primary.copy(0.3f)
                            .compositeOver(MaterialTheme.colorScheme.surface),
                        contentColor = MaterialTheme.colorScheme.primary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 2.dp,
                            pressedElevation = 4.dp
                        )
                    ) {
                        Box(
                            Modifier
                                .clip(MaterialShapes.Cookie12Sided.toShape())
                                .background(MaterialTheme.colorScheme.primary.copy(0.7f))
                                .border(
                                    border = BorderStroke(
                                        width = 2.dp,
                                        brush = SolidColor(MaterialTheme.colorScheme.primary)
                                    ),
                                    shape = MaterialShapes.Cookie12Sided.toShape()
                                )
                                .padding(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = if (selectedTab == MainTab.ROUTINES) "Add Routine" else "Add Habit",
                                modifier = Modifier.size(30.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            BottomSheetForFiltersAndSorting(viewModel)

            when (selectedTab) {
                MainTab.HABITS -> {
                    if (filteredHabits.isEmpty()) {
                        NoHabitsPage(Modifier.padding(innerPadding))
                    } else {
                        val hasDayParts = remember(filteredHabits) {
                            filteredHabits.any { it.dayPart != DayPart.ANYTIME }
                        }
                        val showDayPartGroups =
                            allPreferences.getGroupByDayPart() && hasDayParts && !isReorderableMode.value
                        val groupedHabits = remember(filteredHabits) {
                            DayPart.entries.mapNotNull { part ->
                                val list = filteredHabits.filter { it.dayPart == part }
                                if (list.isEmpty()) null else part to list
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            state = lazyListState,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item { Spacer(Modifier.height(2.dp)) }

                            if (!showDayPartGroups) {
                                items(filteredHabits, key = { it.id }) { habit ->
                                    ReorderableItem(
                                        reorderableLazyListState,
                                        key = habit.id
                                    ) { isDragging ->
                                        val habitCompletions by remember(habit.id) {
                                            viewModel.habitRepository.getAllHabitCompletionsByIdFlow(habit.id)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val scheme = habitColorSchemes[habit.id]
                                        if (scheme != null) {
                                            MaterialTheme(colorScheme = scheme) {
                                                HabitItemReorderableNew(
                                                    backStack = backStack,
                                                    viewModel = viewModel,
                                                    habit = habit,
                                                    habitCompletions = habitCompletions.orEmpty(),
                                                    reorderableListScope = this,
                                                    isDragging = isDragging,
                                                    isReorderableMode = isReorderableMode.value,
                                                    firstDayOfWeek = allPreferences.getFirstDayOfWeek()
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                groupedHabits.forEach { (part, partHabits) ->
                                    item(key = "daypart-${part.name}") {
                                        DayPartHeader(part = part, count = partHabits.size)
                                    }
                                    items(partHabits, key = { it.id }) { habit ->
                                        val habitCompletions by remember(habit.id) {
                                            viewModel.habitRepository.getAllHabitCompletionsByIdFlow(habit.id)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val scheme = habitColorSchemes[habit.id]
                                        if (scheme != null) {
                                            MaterialTheme(colorScheme = scheme) {
                                                HabitItemReorderableNew(
                                                    backStack = backStack,
                                                    viewModel = viewModel,
                                                    habit = habit,
                                                    habitCompletions = habitCompletions.orEmpty(),
                                                    reorderableListScope = null,
                                                    isDragging = false,
                                                    isReorderableMode = false,
                                                    firstDayOfWeek = allPreferences.getFirstDayOfWeek()
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item { Spacer(Modifier.height(80.dp)) }
                        }
                    }
                }

                MainTab.PROGRESS -> {
                    val globalStats by viewModel.globalStats.collectAsStateWithLifecycle()
                    ProgressTabOverview(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        globalStats = globalStats,
                        backStack = backStack
                    )
                }

                MainTab.ROUTINES -> {
                    if (filteredRoutines.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "No routines yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Tap + to create a multi-step routine",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item { Spacer(Modifier.height(2.dp)) }
                            items(filteredRoutines, key = { "routine-${it.id}" }) { routine ->
                                val scheme = routineColorSchemes[routine.id]
                                if (scheme != null) {
                                    MaterialTheme(colorScheme = scheme) {
                                        RoutineItemReorderable(
                                            backStack = backStack,
                                            viewModel = viewModel,
                                            routine = routine,
                                            firstDayOfWeek = allPreferences.getFirstDayOfWeek()
                                        )
                                    }
                                } else {
                                    RoutineItemReorderable(
                                        backStack = backStack,
                                        viewModel = viewModel,
                                        routine = routine,
                                        firstDayOfWeek = allPreferences.getFirstDayOfWeek()
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(80.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayPartHeader(part: DayPart, count: Int) {
    val icon = when (part) {
        DayPart.MORNING -> Icons.Default.WbSunny
        DayPart.AFTERNOON -> Icons.Default.WbTwilight
        DayPart.EVENING -> Icons.Default.NightsStay
        DayPart.ANYTIME -> Icons.Default.AllInclusive
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = part.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProgressTabOverview(
    modifier: Modifier,
    globalStats: com.zavedahmad.yaHabit.database.engine.GlobalStats?,
    backStack: SnapshotStateList<NavKey>
) {
    if (globalStats == null) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                "Loading progress…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val todayProgress = if (globalStats.todayTotalCount > 0) {
        globalStats.todayMetCount.toFloat() / globalStats.todayTotalCount.toFloat()
    } else 0f

    LazyColumn(
        modifier = modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Today's completion + 7-day / 30-day consistency
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${globalStats.todayMetCount} / ${globalStats.todayTotalCount} done",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${globalStats.weeklyCompletionRate}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "7-day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${globalStats.monthlyCompletionRate}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "30-day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { todayProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.small),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }

        // Combined 16-week consistency heatmap
        item {
            com.zavedahmad.yaHabit.ui.stats.CompactHeatmapCard(
                title = "Overall Consistency",
                subtitle = "Last 16 weeks",
                intensityForDate = { date -> globalStats.dailyActivityMap[date] ?: 0f }
            )
        }

        // Weakest weekday overall insight
        if (globalStats.weakestWeekdayOverall != null) {
            item {
                val dayName = globalStats.weakestWeekdayOverall!!.getDisplayName(
                    java.time.format.TextStyle.FULL,
                    java.util.Locale.getDefault()
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Across all scheduled items, ${dayName}s are your toughest day.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Streaks at risk today
        if (globalStats.streaksAtRisk.isNotEmpty()) {
            item {
                Text(
                    "Streaks at Risk Today",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(
                globalStats.streaksAtRisk,
                key = { "risk-${if (it.isRoutine) "r" else "h"}-${it.id}" }
            ) { item ->
                val unit = if (item.cycleBased) {
                    if (item.currentStreak == 1) "cycle" else "cycles"
                } else {
                    if (item.currentStreak == 1) "day" else "days"
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (item.isRoutine) {
                                backStack.add(Screen.RoutineDetailsPageRoute(item.id))
                            } else {
                                backStack.add(Screen.HabitDetailsPageRoute(item.id))
                            }
                        },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                "${item.currentStreak} $unit streak on the line",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Open",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Tracked Totals (dedicated per-unit measurable highlights, never lumped together)
        if (globalStats.measurableHighlights.isNotEmpty()) {
            item {
                Text(
                    "Tracked Totals",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(
                globalStats.measurableHighlights,
                key = { "meas-${it.habit.id}" }
            ) { mh ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { backStack.add(Screen.HabitDetailsPageRoute(mh.habit.id)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(mh.habit.color)
                            )
                            Column {
                                Text(mh.habit.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    "Today: ${com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable(mh.todayValue)} ${mh.unit} · 7d: ${com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable(mh.weekTotal)} (${com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable(mh.dailyAvgWeek)}/d)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Open D/W/M/Y stats",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun filterHabitsList(
    showArchived: Boolean,
    showActive: Boolean,
    habits: List<HabitEntity>
): List<HabitEntity> {
    return habits.filter { showArchived && it.isArchived || showActive && !it.isArchived }
        .sortedBy { it.index }
}

private fun filterRoutinesList(
    showArchived: Boolean,
    showActive: Boolean,
    routines: List<RoutineEntity>
): List<RoutineEntity> {
    return routines.filter { showArchived && it.isArchived || showActive && !it.isArchived }
        .sortedBy { it.index }
}
