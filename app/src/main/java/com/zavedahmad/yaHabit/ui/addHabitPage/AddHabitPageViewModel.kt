package com.zavedahmad.yaHabit.ui.addHabitPage

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.zavedahmad.yahabit.common.HabitColors
import androidx.lifecycle.viewModelScope
import com.zavedahmad.yaHabit.Screen
import com.zavedahmad.yaHabit.database.daos.HabitDao
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.enums.DayPart
import com.zavedahmad.yaHabit.database.enums.HabitStreakType
import com.zavedahmad.yaHabit.database.PreferenceEntity
import com.zavedahmad.yaHabit.database.daos.PreferencesDao
import com.zavedahmad.yaHabit.database.repositories.HabitRepository
import com.zavedahmad.yaHabit.database.repositories.PreferencesRepository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AddHabitPageViewModel(
    val navKey: Screen.AddHabitPageRoute,
    val habitDao: HabitDao,
    val habitRepositoryImpl: HabitRepository,
    val preferencesDao: PreferencesDao,
    val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val colors = HabitColors.palette
    private val _allPreferences = MutableStateFlow<List<PreferenceEntity>>(emptyList())
    val allPreferences = _allPreferences.asStateFlow()
    private val _themeMode = MutableStateFlow<PreferenceEntity?>(null)
    val themeMode = _themeMode.asStateFlow()
    private val _selectedColor = MutableStateFlow<Color>(colors[0])
    val selectedColor = _selectedColor.asStateFlow()
    private val _habitName = MutableStateFlow("")
    val habitName = _habitName.asStateFlow()
    private val _existingHabitData = MutableStateFlow<HabitEntity?>(null)
    val existingHabitData = _existingHabitData.asStateFlow()
    private val _habitDescription = MutableStateFlow("")
    val habitDescription = _habitDescription.asStateFlow()
    private val _habitFrequency = MutableStateFlow<Double?>(null)
    val habitFrequency = _habitFrequency.asStateFlow()
    private val _habitCycle = MutableStateFlow<Int?>(null)
    val habitCycle = _habitCycle.asStateFlow()
    private val _habitStreakType = MutableStateFlow<HabitStreakType>(HabitStreakType.DAILY)
    val habitStreakType = _habitStreakType.asStateFlow()

    private val _isNegative = MutableStateFlow(false)
    val isNegative = _isNegative.asStateFlow()

    private val _measurementUnit = MutableStateFlow<String?>(null)
    val measurementUnit = _measurementUnit.asStateFlow()
    private val _repetitionPerDay = MutableStateFlow<Double?>(null)
    val repetitionPerDay = _repetitionPerDay.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(false)
    val reminderEnabled = _reminderEnabled.asStateFlow()
    private val _reminderHour = MutableStateFlow<Int?>(null)
    val reminderHour = _reminderHour.asStateFlow()
    private val _reminderMinute = MutableStateFlow<Int?>(null)
    val reminderMinute = _reminderMinute.asStateFlow()

    private val _dayPart = MutableStateFlow(DayPart.ANYTIME)
    val dayPart = _dayPart.asStateFlow()

    fun setDayPart(part: DayPart) {
        _dayPart.value = part
    }


    init {
        collectPreferences()
        collectThemeMode()

        getHabitDetails()
        collectDefaultReminder()
    }

    fun setIsNegative(value: Boolean) {
        _isNegative.value = value
        // For negative habits (e.g., "do 0 times"), default to 0 instead of 1
        if (_repetitionPerDay.value == null || _repetitionPerDay.value == 1.0) {
            _repetitionPerDay.value = if (value) 0.0 else 1.0
        }
    }

    fun setRepetitionPerDay(repetition: Double) {
        _repetitionPerDay.value = repetition
    }

    fun setMeasurementUnit(unit: String?) {
        _measurementUnit.value = unit
    }

    fun setReminderEnabled(enabled: Boolean) {
        _reminderEnabled.value = enabled
        if (enabled && _reminderHour.value == null) {
            // Default to 9:00 if no time set
            _reminderHour.value = 9
            _reminderMinute.value = 0
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        _reminderHour.value = hour
        _reminderMinute.value = minute
        _reminderEnabled.value = true
    }

    private fun collectDefaultReminder() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesDao.getPreferenceFlow("defaultReminderHour").collect { pref ->
                if (navKey.habitId == null && _reminderHour.value == null) {
                    pref?.value?.toIntOrNull()?.let { _reminderHour.value = it }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferencesDao.getPreferenceFlow("defaultReminderMinute").collect { pref ->
                if (navKey.habitId == null && _reminderMinute.value == null) {
                    pref?.value?.toIntOrNull()?.let { _reminderMinute.value = it }
                }
            }
        }
    }

    fun collectPreferences() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.preferences.collect { _allPreferences.value = it }
        }
    }

    fun setColor(color: Color) {
        _selectedColor.value = color
    }

    fun setHabitName(name: String) {
        _habitName.value = name
    }

    fun setHabitDescription(description: String) {
        _habitDescription.value = description
    }

    fun repairPartials() {

    }

    fun addHabit() {
        if (navKey.habitId != null) {
            val newHabitEntity = HabitEntity(
                id = navKey.habitId,
                name = habitName.value,
                color = _selectedColor.value,
                description = _habitDescription.value,
                index = _existingHabitData.value?.index ?: 0,
                streakType = _habitStreakType.value,
                frequency = _habitFrequency.value ?: 1.0,
                cycle = _habitCycle.value ?: 7,
                measurementUnit = _measurementUnit.value ?: "Unit",
                repetitionPerDay = _repetitionPerDay.value ?: 1.0,
                isNegative = _isNegative.value,
                reminderEnabled = _reminderEnabled.value,
                reminderHour = _reminderHour.value,
                reminderMinute = _reminderMinute.value,
                dayPart = _dayPart.value

            )
            viewModelScope.launch(Dispatchers.IO) {
                habitRepositoryImpl.editItem(
                    newHabitEntity

                )
//                habitRepository.repairPartials(newHabitEntity)
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                habitRepositoryImpl.addHabitItem(
                    HabitEntity(
                        name = habitName.value,
                        color = _selectedColor.value,
                        description = _habitDescription.value,
                        streakType = _habitStreakType.value,
                        frequency = _habitFrequency.value ?: 1.0,
                        cycle = _habitCycle.value ?: 7,
                        measurementUnit = _measurementUnit.value ?: "Unit",
                        repetitionPerDay = _repetitionPerDay.value ?: 1.0,
                        isNegative = _isNegative.value,
                        reminderEnabled = _reminderEnabled.value,
                        reminderHour = _reminderHour.value,
                        reminderMinute = _reminderMinute.value,
                        dayPart = _dayPart.value
                    )
                )
            }
        }
    }

    fun collectThemeMode() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesDao.getPreferenceFlow("ThemeMode").collect { preference ->
                _themeMode.value = preference ?: PreferenceEntity("ThemeMode", "system")
            }
        }
    }

    fun setHabitFrequency(frequency: Double) {
        _habitFrequency.value = frequency
    }

    fun setHabitCycle(cycle: Int) {
        _habitCycle.value = cycle
    }

    fun setHabitStreakType(streakType: HabitStreakType) {
        _habitStreakType.value = streakType
        if (streakType == HabitStreakType.DAILY) {
            _habitFrequency.value = 1.0
            _habitCycle.value = 1
        }
    }

    fun getHabitDetails() {
        if (navKey.habitId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                _existingHabitData.value = habitDao.getHabitById(navKey.habitId)
                val existingHabitHolder = _existingHabitData.value
                if (existingHabitHolder != null) {
                    setHabitName(existingHabitHolder.name)
                    setHabitDescription(existingHabitHolder.description)
                    setColor(existingHabitHolder.color)
                    setHabitFrequency(existingHabitHolder.frequency)
                    setHabitCycle(existingHabitHolder.cycle)
                    setHabitStreakType(existingHabitHolder.streakType)
                    setMeasurementUnit(existingHabitHolder.measurementUnit)
                    setRepetitionPerDay(existingHabitHolder.repetitionPerDay)
                    setIsNegative(existingHabitHolder.isNegative)
                    _reminderEnabled.value = existingHabitHolder.reminderEnabled
                    _reminderHour.value = existingHabitHolder.reminderHour
                    _reminderMinute.value = existingHabitHolder.reminderMinute
                    _dayPart.value = existingHabitHolder.dayPart
                }
            }
        }
    }
}