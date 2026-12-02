package com.zavedahmad.yaHabit.ui.habitsDetailPage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.zavedahmad.yaHabit.R
import com.zavedahmad.yaHabit.Screen
import com.zavedahmad.yaHabit.database.engine.StatsEngine
import com.zavedahmad.yaHabit.database.utils.getAmoledThemeMode
import com.zavedahmad.yaHabit.database.utils.getFirstDayOfWeek
import com.zavedahmad.yaHabit.database.utils.getTheme
import com.zavedahmad.yaHabit.ui.components.ConfirmationDialog
import com.zavedahmad.yaHabit.ui.mainPage.DialogueForHabit
import com.zavedahmad.yaHabit.ui.stats.InsightsCard
import com.zavedahmad.yaHabit.ui.stats.KpiGrid
import com.zavedahmad.yaHabit.ui.stats.QuantityStatsCard
import com.zavedahmad.yaHabit.ui.stats.WeekdayBreakdownCard
import com.zavedahmad.yaHabit.ui.theme.YaHabitTheme
import com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitDetailsPage(viewModel: HabitDetailsPageViewModel, backStack: SnapshotStateList<NavKey>) {
    val habit = viewModel.habitDetails.collectAsStateWithLifecycle().value
    val habitAllData = viewModel.habitAllData.collectAsStateWithLifecycle().value
    val coroutineScope = rememberCoroutineScope()
    val dialogueVisible = rememberSaveable { mutableStateOf(false) }
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val allPreferences = viewModel.allPreferences.collectAsStateWithLifecycle().value


    if (allPreferences.isEmpty()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        )
    } else {
        if (habitAllData == null || habit == null) {
            Scaffold { innerPadding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator()
                }
            }
        } else {
            YaHabitTheme(
                theme = allPreferences.getTheme(),
                primaryColor = habit.color,
                isAmoled = allPreferences.getAmoledThemeMode()
            ) {
                Scaffold(Modifier.nestedScroll(scrollBehavior.nestedScrollConnection), topBar = {
                    MediumFlexibleTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { backStack.removeLastOrNull() }) {
                                Icon(
                                    Icons.AutoMirrored.Default.ArrowBack,
                                    contentDescription = "go back"
                                )
                            }
                        },
                        title = {
                            Row {
                                AnimatedVisibility(visible = habit.isArchived) {
                                    val shape = MaterialShapes.Cookie6Sided
                                    Box(
                                        Modifier
                                            .clip(shape.toShape())
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(0.7f)
                                            )
                                            .border(
                                                border = BorderStroke(
                                                    width = 2.dp,
                                                    brush = SolidColor(
                                                        MaterialTheme.colorScheme.primary.copy(
                                                            0.5f
                                                        )
                                                    )
                                                ), shape = shape.toShape()
                                            )
                                            .padding(5.dp)
                                    ) {
                                        Icon(

                                            painter = painterResource(R.drawable.archive_outline),
                                            contentDescription = "archived habit",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.Companion.width(10.dp))
                                    }
                                }

                            Text(habit.name, fontWeight = FontWeight.Bold, maxLines = 3 , overflow = TextOverflow.Ellipsis)}
                        },
                        actions = { Menu(viewModel, backStack) },
                        scrollBehavior = scrollBehavior
                    )
                }) { innerPadding ->
                    if (dialogueVisible.value) {


                        Dialog(
                            onDismissRequest = { dialogueVisible.value = false },
                            properties = DialogProperties(
                                usePlatformDefaultWidth = false // This is the key change
                            )
                        ) {
                            Box(
                                Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .fillMaxWidth()
                            ) {
                                FullDataGridCalender(
                                    gridHeight = if (LocalConfiguration.current.screenHeightDp < 350) {
                                        LocalConfiguration.current.screenHeightDp
                                    } else {
                                        350
                                    },
                                    incrementHabit = { date ->

                                        coroutineScope.launch(
                                            Dispatchers.IO
                                        ) {
                                            viewModel.habitRepository.incrementRepetitions(
                                                date = date,
                                                habitId = habit.id
                                            )
                                        }
                                    },
                                    deleteHabit = { date ->
                                        coroutineScope.launch(
                                            Dispatchers.IO
                                        ) {
                                            viewModel.habitRepository.deleteHabitCompletionEntry(
                                                habitId = habit.id,
                                                date = date
                                            )
                                        }
                                    },
                                    habitData = habitAllData,
                                    showDate = true,
                                    interactive = true,
                                    firstDayOfWeek = allPreferences.getFirstDayOfWeek(),
                                    dialogueComposable = { visible, onDismiss, habitCompletionEntity, completionDate ->
                                        DialogueForHabit(
                                            isVisible = visible,
                                            onDismissRequest = { onDismiss() },
                                            habitCompletionEntity = habitCompletionEntity,
                                            updateHabitCompletionEntity = { habitCompletionEntity ->

                                            },
                                            habitEntity = habit,
                                            onSkipChanged = { skipValue ->
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    viewModel.habitRepository.setSkip(completionDate, habit.id, skipValue)
                                                }
                                            },
                                            onFinalised = { isRepetitionsChanged, isNotesChanged, userTypedRepetition, userTypedNote ->
                                                if (isRepetitionsChanged && userTypedRepetition.toDoubleOrNull() != null) {
                                                    coroutineScope.launch(Dispatchers.IO) {
                                                        viewModel.habitRepository.applyRepetitionForADate(
                                                            date = completionDate,
                                                            habitId = habit.id,
                                                            newRepetitionValue = userTypedRepetition.toDouble()
                                                        )
                                                        if (isNotesChanged) {
                                                            viewModel.habitRepository.applyNotes(
                                                                date = completionDate,
                                                                habitId = habit.id,
                                                                newNote = userTypedNote
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    if (isNotesChanged) {
                                                        coroutineScope.launch(Dispatchers.IO) {
                                                            viewModel.habitRepository.applyNotes(
                                                                date = completionDate,
                                                                habitId = habit.id,
                                                                newNote = userTypedNote
                                                            )
                                                        }

                                                    }
                                                }
                                            })
                                    },
                                    skipHabit = { date ->
                                        coroutineScope.launch(Dispatchers.IO) {
                                            viewModel.habitRepository.setSkip(
                                                date = date, habitId = habit.id, skipValue = true
                                            )
                                        }
                                    },
                                    unSkipHabit = { date ->
                                        coroutineScope.launch {
                                            viewModel.habitRepository.setSkip(
                                                date = date, habitId = habit.id, skipValue = false
                                            )
                                        }
                                    },
                                    habitEntity = habit,

                                    )
                            }
                        }
                    }
                    Column(
                        Modifier
                            .padding(innerPadding)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Surface(tonalElevation = 20.dp) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Icon(Icons.Default.Repeat, "")
                                Spacer(Modifier.width(10.dp))

                                Text(
                                    formatHabitFrequency(
                                        habit.streakType, habit.frequency, habit.cycle
                                    )
                                )
                                Spacer(Modifier.width(20.dp))
                                Icon(androidx.compose.material.icons.Icons.Default.Adjust, "")
                                Spacer(Modifier.width(10.dp))
                                Text("Goal: ${formatNumberToReadable(habit.repetitionPerDay)} ${habit.measurementUnit}")
                            }
                        }
                        val stats = androidx.compose.runtime.remember(habit, habitAllData) {
                            StatsEngine.computeHabitStats(habit, habitAllData)
                        }
                        Column(
                            Modifier.padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (habit.description.isNotEmpty()) {
                                Text(
                                    habit.description,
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
                                cycleBased = stats.cycleBased
                            )

                            InsightsCard(
                                streakAtRisk = stats.streakAtRisk,
                                daysToPersonalRecord = stats.daysToPersonalRecord,
                                weakestWeekday = stats.weakestWeekday,
                                cycleBased = stats.cycleBased
                            )

                            stats.quantity?.let { q ->
                                QuantityStatsCard(quantity = q)
                            }

                            androidx.compose.material3.Card(
                                shape = MaterialTheme.shapes.large,
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "History Heatmap",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Tap to edit",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable(onClick = { dialogueVisible.value = true })
                                    ) {
                                        FullDataGridCalender(
                                            habitData = habitAllData,
                                            incrementHabit = { date ->
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    viewModel.habitRepository.incrementRepetitions(
                                                        date = date,
                                                        habitId = habit.id
                                                    )
                                                }
                                            },
                                            deleteHabit = { date ->
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    viewModel.habitRepository.deleteHabitCompletionEntry(
                                                        habitId = habit.id,
                                                        date = date
                                                    )
                                                }
                                            },
                                            firstDayOfWeek = allPreferences.getFirstDayOfWeek(),
                                            interactive = false,
                                            skipHabit = { },
                                            unSkipHabit = {},
                                            habitEntity = habit,
                                            dialogueComposable = { _, _, _, _ -> },
                                        )
                                    }
                                }
                            }

                            WeekdayBreakdownCard(
                                weekdayRates = stats.weekdayRates,
                                weakestWeekday = stats.weakestWeekday
                            )

                            androidx.compose.material3.Card(
                                shape = MaterialTheme.shapes.large,
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Box(Modifier.padding(14.dp)) {
                                    PieChartDetail(habitAllData, habit)
                                }
                            }

                            androidx.compose.material3.Card(
                                shape = MaterialTheme.shapes.large,
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        "Top Streaks",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    StreakChartWidget(habitAllData, habit)
                                }
                            }

                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Menu(viewModel: HabitDetailsPageViewModel, backStack: SnapshotStateList<NavKey>) {
    val showDialog = rememberSaveable { mutableStateOf(false) }
    val habit = viewModel.habitDetails.collectAsStateWithLifecycle().value
    ConfirmationDialog(
        visible = showDialog.value,
        text = "Do you want to delete this Habit?",
        confirmAction = {
            showDialog.value = false
            backStack.removeLastOrNull()
            viewModel.deleteHabitById(viewModel.navKey.habitId)
        },
        onDismiss = { showDialog.value = false },
        confirmationColor = ButtonDefaults.buttonColors(
            contentColor = MaterialTheme.colorScheme.onError,
            containerColor = MaterialTheme.colorScheme.error
        )
    )

    val menuVisible = rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { menuVisible.value = !menuVisible.value }) {
        Icon(
            imageVector = Icons.Outlined.MoreVert, contentDescription = "More"
        )
    }
    DropdownMenu(
        modifier = Modifier.Companion.border(
            width = 1.dp,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.outline
        ),
        shape = MaterialTheme.shapes.medium,
        expanded = menuVisible.value, // Set to true to show the menu
        onDismissRequest = { menuVisible.value = false }) {
        DropdownMenuItem(text = {
            Row {
                Text("Edit Habit")

            }
        }, onClick = {
            menuVisible.value = false
            backStack.add(Screen.AddHabitPageRoute(viewModel.navKey.habitId))
        })
        habit?.let {
            if (habit.isArchived) {
                DropdownMenuItem(text = {
                    Row {
                        Text("Unarchive Habit")

                    }
                }, onClick = {
                    menuVisible.value = false
                    viewModel.unArchive(habit.id)
                })
            } else {
                DropdownMenuItem(text = {
                    Row {
                        Text("Archive Habit")

                    }
                }, onClick = {
                    menuVisible.value = false
                    viewModel.archive(habit.id)
                })

            }
        }
        DropdownMenuItem(text = {
            Row {
                Text("Delete Habit")

            }
        }, onClick = {
            menuVisible.value = false
            showDialog.value = true
        })
    }
}