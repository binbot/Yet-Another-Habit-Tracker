package com.zavedahmad.yaHabit.ui.mainPage



import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zavedahmad.yaHabit.database.PreferenceEntity
import com.zavedahmad.yaHabit.database.constants.PreferenceKeys
import com.zavedahmad.yaHabit.database.engine.GlobalStats
import com.zavedahmad.yaHabit.database.engine.StatsEngine
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.repositories.HabitRepository
import com.zavedahmad.yaHabit.database.repositories.PreferencesRepository
import com.zavedahmad.yaHabit.database.repositories.RoutineRepository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate


class MainPageViewModel(
    val habitRepository: HabitRepository,
    val preferencesRepository: PreferencesRepository,
    val routineRepository: RoutineRepository,


    ) :
    ViewModel() {
    override fun onCleared() {
        println("mainViewModelCleared")
    }

    private val _isBottomSheetVisible = MutableStateFlow(false)
    val isBottomSheetVisible = _isBottomSheetVisible.asStateFlow()
    private val _allPreferences = MutableStateFlow<List<PreferenceEntity>>(emptyList())
    val allPreferences = _allPreferences.asStateFlow()
    private val _habits = MutableStateFlow<List<HabitEntity>>(emptyList())
    val habits: StateFlow<List<HabitEntity>> = _habits
    private val _isReorderableMode = MutableStateFlow(false)
    val isReorderableMode = _isReorderableMode.asStateFlow()

    private val _routines = MutableStateFlow<List<RoutineEntity>>(emptyList())
    val routines: StateFlow<List<RoutineEntity>> = _routines

    val globalStats: StateFlow<GlobalStats?> = run {
        val today = LocalDate.now()
        val windowStart = today.minusDays(180)
        combine(
            habitRepository.getHabitsFlowSortedByIndex(),
            habitRepository.getCompletionsInRangeFlow(windowStart, today),
            routineRepository.getRoutinesFlowSorted(),
            routineRepository.getAllStepsFlow(),
            routineRepository.getStepCompletionsInRangeFlow(windowStart, today)
        ) { allHabits, rangeHabitComps, allRoutines, allSteps, rangeStepComps ->
            val stepsByRoutine = allSteps.groupBy { it.routineId }
            val stepIdToRoutineId = allSteps.associate { it.id to it.routineId }
            val stepCompsByRoutine = rangeStepComps.groupBy { stepIdToRoutineId[it.stepId] ?: -1 }
            StatsEngine.computeGlobalStats(
                habits = allHabits,
                completionsByHabit = rangeHabitComps.groupBy { it.habitId },
                routines = allRoutines,
                stepsByRoutine = stepsByRoutine,
                completionsByRoutine = stepCompsByRoutine,
                today = LocalDate.now()
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    init {
        collectPreferences()
        collectHabits()
        collectRoutines()
    }

    fun collectHabits() {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.getHabitsFlowSortedByIndex().collect { it ->
                _habits.value = it
            }
        }
    }

    fun collectRoutines() {
        viewModelScope.launch(Dispatchers.IO) {
            routineRepository.getRoutinesFlowSorted().collect { _routines.value = it }
        }
    }

    fun deleteRoutineById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { routineRepository.deleteRoutine(id) }
    }

    fun archiveRoutineById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { routineRepository.archiveRoutine(id, true) }
    }

    fun unArchiveRoutineById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { routineRepository.archiveRoutine(id, false) }
    }

    fun setArchivedFilter(value: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setPreference(PreferenceKeys.ShowArchive.key, value.toString())
        }
    }

    fun setActiveFilter(value: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setPreference(PreferenceKeys.ShowActive.key, value.toString())
        }
    }

    fun setGroupByDayPart(value: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setPreference(PreferenceKeys.GroupByDayPart.key, value.toString())
        }
    }

    fun collectPreferences() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.preferences.collect { _allPreferences.value = it }
        }
    }

    fun setBottomSheetVisibility(value: Boolean) {
        _isBottomSheetVisible.value = value
    }

    fun changeReorderableMode(value: Boolean) {
        _isReorderableMode.value = value
    }

    fun deleteHabitById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { habitRepository.deleteHabit(id) }
    }


    fun move(from: Int, to: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.move(from, to)
        }
    }

    fun archive(id: Int): Unit {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.archive(id)
        }

    }

    fun unArchive(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.unArchive(id)
        }
    }


}

