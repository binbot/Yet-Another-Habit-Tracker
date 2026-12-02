package com.zavedahmad.yaHabit.ui.mainPage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.ui.components.ConfirmationDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun RoutineItemReorderable(
    backStack: NavBackStack,
    viewModel: MainPageViewModel,
    routine: RoutineEntity,
    isReorderableMode: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val isArchived = routine.isArchived
    val alphaValue = if (isArchived) 0.5f else 1f
    val showDeleteDialog = rememberSaveable { mutableStateOf(false) }

    val steps by viewModel.routineRepository.getStepsForRoutineFlow(routine.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val today = remember { LocalDate.now() }
    val routineCompletions by viewModel.routineRepository.getStepCompletionsForRoutineFlow(routine.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val completionsByDate = remember(routineCompletions) {
        routineCompletions.groupBy { it.completionDate }
    }
    val todayByStep = remember(completionsByDate, today) {
        completionsByDate[today].orEmpty().associateBy { it.stepId }
    }

    val completedStepsToday = steps.count { step ->
        val c = todayByStep[step.id]
        c?.isDone == true || c?.isSkip == true
    }
    val metToday = steps.isNotEmpty() && completedStepsToday == steps.size
    val progress = if (steps.isEmpty()) 0f else completedStepsToday.toFloat() / steps.size.toFloat()

    val last7Days = remember(today) {
        (6 downTo 0).map { today.minusDays(it.toLong()) }
    }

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
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (metToday) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        onClick = {
            if (!isReorderableMode) expanded = !expanded
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: title + progress pill + expand/overflow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        routine.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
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
                    color = if (metToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (metToday) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (metToday) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "completed today",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (steps.isEmpty()) "0 steps" else "$completedStepsToday/${steps.size}",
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
                if (!isReorderableMode) {
                    RoutineActionsDialogue(routine, viewModel, backStack, showDeleteDialog)
                }
            }

            // Progress bar
            if (steps.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            // 7-day completion strip (visual parity with habit cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                last7Days.forEach { date ->
                    val dayCompletions = completionsByDate[date].orEmpty().associateBy { it.stepId }
                    val metCount = steps.count { step ->
                        val c = dayCompletions[step.id]
                        c?.isDone == true || c?.isSkip == true
                    }
                    val allMet = steps.isNotEmpty() && metCount == steps.size
                    val someMet = metCount > 0 && !allMet
                    val isToday = date == today

                    val bgColor = when {
                        allMet -> MaterialTheme.colorScheme.primary
                        someMet -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    val fgColor = when {
                        allMet -> MaterialTheme.colorScheme.onPrimary
                        someMet -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (allMet) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "met",
                                    tint = fgColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else if (someMet) {
                                Text(
                                    text = "$metCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }

            // Expanded step checklist
            AnimatedVisibility(visible = expanded && !isReorderableMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
                                done = todayByStep[step.id]?.isDone == true,
                                skipped = todayByStep[step.id]?.isSkip == true,
                                onToggleDone = { done ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        viewModel.routineRepository.setStepDone(step.id, today, done)
                                    }
                                },
                                onToggleSkip = {
                                    val newSkip = todayByStep[step.id]?.isSkip != true
                                    coroutineScope.launch(Dispatchers.IO) {
                                        viewModel.routineRepository.setStepSkip(step.id, today, newSkip)
                                    }
                                }
                            )
                        }
                        // Quick routine-level actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                val allSkipped = steps.all { todayByStep[it.id]?.isSkip == true }
                                coroutineScope.launch(Dispatchers.IO) {
                                    steps.forEach { s ->
                                        viewModel.routineRepository.setStepSkip(s.id, today, !allSkipped)
                                    }
                                }
                            }) {
                                Icon(Icons.Default.DoubleArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Skip all")
                            }
                            TextButton(onClick = {
                                val allDone = steps.all { todayByStep[it.id]?.isDone == true }
                                coroutineScope.launch(Dispatchers.IO) {
                                    steps.forEach { s ->
                                        viewModel.routineRepository.setStepDone(s.id, today, !allDone)
                                    }
                                }
                            }) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (metToday) "Clear all" else "Complete all")
                            }
                        }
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
