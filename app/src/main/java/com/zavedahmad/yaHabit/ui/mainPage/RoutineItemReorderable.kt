package com.zavedahmad.yaHabit.ui.mainPage

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import com.kizitonwose.calendar.compose.WeekCalendar
import com.kizitonwose.calendar.compose.weekcalendar.rememberWeekCalendarState
import com.kizitonwose.calendar.core.daysOfWeek
import com.zavedahmad.yaHabit.database.entities.DayState
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.ui.components.ConfirmationDialog
import com.zavedahmad.yaHabit.ui.components.DaysOfWeekTitle
import com.zavedahmad.yaHabit.ui.mainPage.habitItemReorderable.resolveDayVisuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val ShortDateFormat = DateTimeFormatter.ofPattern("MMM d")

@Composable
fun RoutineItemReorderable(
    backStack: NavBackStack,
    viewModel: MainPageViewModel,
    routine: RoutineEntity,
    firstDayOfWeek: DayOfWeek
) {
    val today = remember { LocalDate.now() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay) }
    val coroutineScope = rememberCoroutineScope()
    val isArchived = routine.isArchived
    val alphaValue = if (isArchived) 0.5f else 1f
    val showDeleteDialog = rememberSaveable { mutableStateOf(false) }

    val steps by viewModel.routineRepository.getStepsForRoutineFlow(routine.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val routineCompletions by viewModel.routineRepository.getStepCompletionsForRoutineFlow(routine.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val completionsByDate = remember(routineCompletions) {
        routineCompletions.groupBy { it.completionDate }
    }
    val selectedByStep = remember(completionsByDate, selectedDate) {
        completionsByDate[selectedDate].orEmpty().associateBy { it.stepId }
    }

    val completedStepsOnSelected = steps.count { step ->
        val c = selectedByStep[step.id]
        c?.isDone == true || c?.isSkip == true
    }
    val metOnSelected = steps.isNotEmpty() && completedStepsOnSelected == steps.size
    val dateSuffix = if (selectedDate == today) "" else " · ${selectedDate.format(ShortDateFormat)}"

    ConfirmationDialog(
        visible = showDeleteDialog.value,
        text = "Do you want to delete this Routine?",
        confirmAction = { viewModel.deleteRoutineById(routine.id) },
        onDismiss = { showDeleteDialog.value = false },
        confirmationColor = ButtonDefaults.buttonColors(
            contentColor = MaterialTheme.colorScheme.onError,
            containerColor = MaterialTheme.colorScheme.error
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
        onClick = { expanded = !expanded }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header — aligned with HabitItemReorderableNew
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        routine.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (isArchived) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.alpha(alphaValue)
                    )
                    if (routine.description.isNotEmpty()) {
                        Text(
                            routine.description,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alpha(alphaValue)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (metOnSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (metOnSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.alpha(alphaValue)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (metOnSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "completed",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (steps.isEmpty()) "0" else "$completedStepsOnSelected/${steps.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "expand"
                    )
                }
                RoutineActionsDialogue(routine, viewModel, backStack, showDeleteDialog)
            }

            // Paged week calendar matching HabitItemReorderableNew
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .padding(bottom = 12.dp)
                    .alpha(alphaValue)
            ) {
                RoutineWeekCalendar(
                    steps = steps,
                    completionsByDate = completionsByDate,
                    firstDayOfWeek = firstDayOfWeek,
                    today = today,
                    selectedDate = selectedDate,
                    isExpanded = expanded,
                    onSelectDate = { date ->
                        if (expanded && date == selectedDate) {
                            expanded = false
                        } else {
                            selectedEpochDay = date.toEpochDay()
                            expanded = true
                        }
                    }
                )
            }

            // Expanded step checklist for selectedDate
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    if (selectedDate != today) {
                        Text(
                            text = "Editing ${selectedDate.format(ShortDateFormat)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (steps.isEmpty()) {
                        Text(
                            "No steps yet — edit routine to add steps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        steps.forEach { step ->
                            RoutineStepRow(
                                step = step,
                                done = selectedByStep[step.id]?.isDone == true,
                                skipped = selectedByStep[step.id]?.isSkip == true,
                                onToggleDone = { done ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        viewModel.routineRepository.setStepDone(step.id, selectedDate, done)
                                    }
                                },
                                onToggleSkip = {
                                    val newSkip = selectedByStep[step.id]?.isSkip != true
                                    coroutineScope.launch(Dispatchers.IO) {
                                        viewModel.routineRepository.setStepSkip(step.id, selectedDate, newSkip)
                                    }
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                val allSkipped = steps.all { selectedByStep[it.id]?.isSkip == true }
                                coroutineScope.launch(Dispatchers.IO) {
                                    steps.forEach { s ->
                                        viewModel.routineRepository.setStepSkip(s.id, selectedDate, !allSkipped)
                                    }
                                }
                            }) {
                                Icon(Icons.Default.DoubleArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Skip all$dateSuffix")
                            }
                            TextButton(onClick = {
                                val allDone = steps.all { selectedByStep[it.id]?.isDone == true }
                                coroutineScope.launch(Dispatchers.IO) {
                                    steps.forEach { s ->
                                        viewModel.routineRepository.setStepDone(s.id, selectedDate, !allDone)
                                    }
                                }
                            }) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (metOnSelected) "Clear all$dateSuffix" else "Complete all$dateSuffix")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineWeekCalendar(
    steps: List<RoutineStepEntity>,
    completionsByDate: Map<LocalDate, List<RoutineStepCompletionEntity>>,
    firstDayOfWeek: DayOfWeek,
    today: LocalDate,
    selectedDate: LocalDate,
    isExpanded: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val state = rememberWeekCalendarState(
        startDate = today.minusDays(10),
        endDate = today,
        firstVisibleWeekDate = today,
        firstDayOfWeek = firstDayOfWeek
    )

    LaunchedEffect(firstDayOfWeek) {
        state.firstDayOfWeek = firstDayOfWeek
        state.scrollToWeek(today)
    }
    LaunchedEffect(state.firstVisibleWeek) {
        if (!state.firstVisibleWeek.days.any { it.date == today }) {
            state.startDate = state.firstVisibleWeek.days.first().date.minusDays(14)
        }
    }

    Column {
        DaysOfWeekTitle(daysOfWeek(firstDayOfWeek = firstDayOfWeek))
        WeekCalendar(
            state = state,
            dayContent = { day ->
                val dayCompletions = completionsByDate[day.date].orEmpty().associateBy { it.stepId }
                val totalSteps = steps.size
                val metCount = steps.count { step ->
                    val c = dayCompletions[step.id]
                    c?.isDone == true || c?.isSkip == true
                }
                val allSkipped = totalSteps > 0 && steps.all { dayCompletions[it.id]?.isSkip == true }
                val isFuture = day.date.isAfter(today)

                val dayState = when {
                    isFuture -> DayState.IncompleteDisabled
                    allSkipped -> DayState.Skip
                    totalSteps > 0 && metCount == totalSteps -> DayState.Absolute
                    metCount > 0 -> DayState.Partial
                    else -> DayState.Incomplete
                }

                Box(modifier = Modifier.padding(2.dp)) {
                    RoutineDayItem(
                        date = day.date,
                        state = dayState,
                        metCount = metCount,
                        totalSteps = totalSteps,
                        isSelected = isExpanded && day.date == selectedDate,
                        isFuture = isFuture,
                        onClick = { onSelectDate(day.date) }
                    )
                }
            }
        )
    }
}

@Composable
private fun RoutineDayItem(
    date: LocalDate,
    state: DayState,
    metCount: Int,
    totalSteps: Int,
    isSelected: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val visuals = remember(state, colorScheme) { resolveDayVisuals(state, colorScheme) }
    val borderWidth = if (isSelected) 2.dp else 1.dp
    val borderColor = if (isSelected) colorScheme.primary else visuals.borderColor

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .background(visuals.bgColor)
                .border(width = borderWidth, color = borderColor, shape = MaterialTheme.shapes.medium)
                .clickable {
                    if (isFuture) {
                        Toast.makeText(context, "Cannot modify future data", Toast.LENGTH_SHORT).show()
                    } else {
                        onClick()
                    }
                }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = visuals.textColor
                    )
                    HorizontalDivider(
                        modifier = Modifier
                            .height(5.dp)
                            .fillMaxWidth(0.8f),
                        color = colorScheme.outlineVariant.copy(0.5f),
                        thickness = 0.5.dp
                    )
                }
                Column(
                    Modifier
                        .padding(5.dp)
                        .height(25.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (state) {
                        DayState.Absolute -> Icon(
                            Icons.Default.Check,
                            contentDescription = "met",
                            tint = visuals.textColor
                        )
                        DayState.Skip -> Icon(
                            Icons.Default.DoubleArrow,
                            contentDescription = "skipped",
                            tint = visuals.textColor
                        )
                        DayState.Partial -> Text(
                            text = "$metCount/$totalSteps",
                            textAlign = TextAlign.Center,
                            color = visuals.textColor,
                            maxLines = 1,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        else -> Unit // Incomplete & future stay clean date-only
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineStepRow(
    step: RoutineStepEntity,
    done: Boolean,
    skipped: Boolean,
    onToggleDone: (Boolean) -> Unit,
    onToggleSkip: () -> Unit
) {
    val containerColor = when {
        done -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        skipped -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        done -> MaterialTheme.colorScheme.onPrimaryContainer
        skipped -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onToggleDone(!done) },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = when {
                        done -> Icons.Default.CheckCircle
                        skipped -> Icons.Default.DoubleArrow
                        else -> Icons.Outlined.Circle
                    },
                    contentDescription = if (done) "done" else if (skipped) "skipped" else "pending",
                    tint = when {
                        done -> MaterialTheme.colorScheme.primary
                        skipped -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = step.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (done) FontWeight.Medium else FontWeight.Normal,
                        textDecoration = if (done || skipped) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (step.description.isNotEmpty()) {
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleSkip,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.DoubleArrow,
                    contentDescription = if (skipped) "unskip" else "skip",
                    tint = if (skipped) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
