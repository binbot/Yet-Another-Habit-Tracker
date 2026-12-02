package com.zavedahmad.yaHabit.ui.addHabitPage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import com.zavedahmad.yaHabit.Screen
import com.zavedahmad.yaHabit.database.utils.getAmoledThemeMode
import com.zavedahmad.yaHabit.database.utils.getTheme
import com.zavedahmad.yaHabit.ui.theme.YaHabitTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddHabitPage(viewModel: AddHabitPageViewModel, backStack: NavBackStack) {

    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val themeReal = theme
    val existingHabitData = viewModel.existingHabitData.collectAsStateWithLifecycle().value
    val allPreferences = viewModel.allPreferences.collectAsStateWithLifecycle().value
//  if preferences are fetched and if navKey Exists then habitData is fetched
    if (allPreferences.isEmpty() || existingHabitData == null && viewModel.navKey.habitId != null) {

        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        )

    } else {
        var title by rememberSaveable { mutableStateOf("Add Habit") }


        val name by viewModel.habitName.collectAsStateWithLifecycle()
        val description by viewModel.habitDescription.collectAsStateWithLifecycle()
        val measurementUnit by viewModel.measurementUnit.collectAsStateWithLifecycle()
        val isNameError = remember { derivedStateOf { name.isEmpty() } }
        val setColor = viewModel.selectedColor.collectAsStateWithLifecycle()

        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())


        val frequencySelectorError = rememberSaveable { mutableStateOf(false) }

        val errorCommon = remember {
            derivedStateOf {
                !(!isNameError.value && !frequencySelectorError.value)

            }
        }

        LaunchedEffect(Unit) {
            if (viewModel.navKey.habitId != null) {
                title = "Edit Habit"
            }
        }


        YaHabitTheme(
            isAmoled = allPreferences.getAmoledThemeMode(),
            theme = allPreferences.getTheme(),
            primaryColor = setColor.value,

            ) {
            Scaffold(
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    TopAppBar(
                        title = { Text(title) },
                        navigationIcon = {
                            IconButton(onClick = { backStack.removeLastOrNull() }) {
                                Icon(
                                    Icons.AutoMirrored.Default.ArrowBack,
                                    contentDescription = "go back"
                                )
                            }
                        },
                        actions = {
                            AnimatedVisibility(
                                visible = !errorCommon.value,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Button(
                                    onClick = {


                                        viewModel.addHabit()
                                        backStack.removeLastOrNull()

                                    },
                                    modifier = Modifier,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) { Icon(Icons.Default.Check, contentDescription = "add Habit") }
                            }


                        },
                        colors = TopAppBarDefaults.topAppBarColors(titleContentColor = MaterialTheme.colorScheme.primary),
                        scrollBehavior = scrollBehavior
                    )


                },
            ) { innerPadding ->


                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(innerPadding)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Text("Basic", style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider()
                    Spacer(Modifier.height(20.dp))

                    val isNegativeByViewModel by viewModel.isNegative.collectAsStateWithLifecycle()
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = !isNegativeByViewModel,
                            onClick = { viewModel.setIsNegative(false) },
                            label = { Text("Build Habit (+)", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4CAF50).copy(0.2f),
                                selectedLabelColor = Color(0xFF4CAF50)
                            )
                        )
                        androidx.compose.material3.FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = isNegativeByViewModel,
                            onClick = { viewModel.setIsNegative(true) },
                            label = { Text("Quit Habit (-)", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFF44336).copy(0.2f),
                                selectedLabelColor = Color(0xFFF44336)
                            )
                        )
                    }
                    Text(
                        if (isNegativeByViewModel) "Success = Staying UNDER your limit" else "Success = Meeting your goal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = name,
                        placeholder = {
                            Text(
                                "Title of Habit",
                                fontStyle = FontStyle.Italic,
                                color = Color.Gray
                            )
                        },
                        onValueChange = {

                            viewModel.setHabitName(it)
                        },

                        shape = MaterialTheme.shapes.large,
                        isError = false,
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences
                        )
                    )








                    Spacer(Modifier.height(20.dp))

                    TextField(

                        modifier = Modifier
                            .fillMaxWidth(),

                        value = description,
                        placeholder = {
                            Text(
                                "Description",
                                fontStyle = FontStyle.Italic,
                                color = Color.Gray
                            )
                        },
                        onValueChange = {
                            viewModel.setHabitDescription(it)
                        },
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = MaterialTheme.shapes.large,
                        maxLines = 8

                    )
                    Heading("Time of Day")
                    val selectedDayPart = viewModel.dayPart.collectAsStateWithLifecycle().value
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 2
                    ) {
                        com.zavedahmad.yaHabit.database.enums.DayPart.entries.forEach { part ->
                            androidx.compose.material3.FilterChip(
                                selected = selectedDayPart == part,
                                onClick = { viewModel.setDayPart(part) },
                                label = { Text(part.label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Heading("Target Days")
                    FrequencySelector(
                        viewModel,
                        onErrorValueChange = { it ->
                            frequencySelectorError.value = it
                        })

                    Heading("Measurement Unit (e.g. Cups, Miles)")
                    TextField(

                        modifier = Modifier
                            .fillMaxWidth(),

                        value = measurementUnit ?: "",
                        placeholder = {
                            Text(
                                "Unit (Default is 'Unit')",


                                )
                        },
                        onValueChange = {
                            if (it == "") {
                                viewModel.setMeasurementUnit(null)
                            } else {
                                if (it.length <= 12) {
                                    viewModel.setMeasurementUnit(it)
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = MaterialTheme.shapes.large,
                        maxLines = 1


                    )
                    Heading("Daily Goal (Sessions/Units)")
                    RepetitionPerDaySelector(viewModel)
                    Heading("Reminder")
                    ReminderSection(viewModel)
                    Heading("Color")
                    ColorSelector(viewModel)
                    Spacer(Modifier.height(30.dp))
                }

            }
        }
    }
}

@Composable
private fun Heading(heading: String) {
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Text(heading, style = MaterialTheme.typography.titleMedium)
    }
    HorizontalDivider()
    Spacer(Modifier.height(20.dp))

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSection(viewModel: AddHabitPageViewModel) {
    val enabled by viewModel.reminderEnabled.collectAsStateWithLifecycle()
    val hour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val minute by viewModel.reminderMinute.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (enabled) "Tap time to change" else "Get notified at your chosen time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = enabled, onCheckedChange = { viewModel.setReminderEnabled(it) })
            }
            if (enabled) {
                val timeText = if (hour != null && minute != null) String.format("%02d:%02d", hour, minute) else "09:00"
                Button(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                    Text(timeText)
                }
                Text(
                    "Only when still due, max once per day, skipped during quiet 22:00–07:00",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPicker) {
        val state = rememberTimePickerState(initialHour = hour ?: 9, initialMinute = minute ?: 0, is24Hour = true)
        androidx.compose.ui.window.Dialog(onDismissRequest = { showPicker = false }) {
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = state)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showPicker = false }) { Text("Cancel") }
                        TextButton(onClick = {
                            viewModel.setReminderTime(state.hour, state.minute)
                            showPicker = false
                        }) { Text("OK") }
                    }
                }
            }
        }
    }
}