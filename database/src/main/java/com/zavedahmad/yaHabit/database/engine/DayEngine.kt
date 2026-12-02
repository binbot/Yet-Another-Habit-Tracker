package com.zavedahmad.yaHabit.database.engine

import com.zavedahmad.yaHabit.database.entities.HabitCompletionEntity
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.database.entities.isCompleted
import com.zavedahmad.yaHabit.database.entities.isNotNeeded
import com.zavedahmad.yaHabit.database.entities.isSkip
import java.time.LocalDate

/**
 * Single source of truth for classifying a single calendar day for habits and routines.
 * Used by stats, charts, heatmaps, Progress tab, and widgets.
 */
enum class DayClass { MET, MISSED, OVER_LIMIT, SKIP, EXCUSED, NEUTRAL }

enum class RoutineDayClass { MET, PARTIAL, SKIP, MISSED, NEUTRAL }

object DayEngine {

    /** True when every day is expected (frequency >= cycle): unlogged past days are misses. */
    fun isStrictSchedule(habit: HabitEntity): Boolean =
        !habit.isNegative && habit.cycle > 0 && habit.frequency >= habit.cycle

    /** True when the habit tracks a measurable quantity or limit rather than a plain yes/no. */
    fun isMeasurable(habit: HabitEntity): Boolean =
        habit.repetitionPerDay != 1.0 || habit.isNegative ||
            (habit.measurementUnit.isNotBlank() && !habit.measurementUnit.equals("Unit", ignoreCase = true))

    /**
     * Classifies a single calendar date for a habit.
     * - Future dates are NEUTRAL.
     * - Skips and excused (not-needed) entries take precedence.
     * - Negative habits: any day without an over-limit log is MET (clean).
     * - Strict positive habits: unlogged past/today days are MISSED.
     * - Flexible positive habits (e.g. 3/7): unlogged days are NEUTRAL.
     */
    fun classifyHabitDay(
        habit: HabitEntity,
        entry: HabitCompletionEntity?,
        date: LocalDate,
        today: LocalDate
    ): DayClass {
        if (date.isAfter(today)) return DayClass.NEUTRAL
        if (entry?.isSkip() == true) return DayClass.SKIP
        if (entry?.isNotNeeded() == true) return DayClass.EXCUSED

        return if (habit.isNegative) {
            val reps = entry?.repetitionsOnThisDay ?: 0.0
            if (reps <= habit.repetitionPerDay) DayClass.MET else DayClass.OVER_LIMIT
        } else {
            when {
                entry == null ->
                    if (isStrictSchedule(habit)) DayClass.MISSED else DayClass.NEUTRAL
                habit.isCompleted(entry) -> DayClass.MET
                else -> DayClass.MISSED
            }
        }
    }

    /**
     * Quantized heat level 0..4 (or -4..-1 for over-limit negative habits).
     * Null = nothing to heat (unlogged, skipped, or excused).
     */
    fun habitHeatLevel(habit: HabitEntity, entry: HabitCompletionEntity?): Int? {
        if (entry == null || entry.isSkip() || entry.isNotNeeded()) return null
        return if (habit.isNegative) {
            val reps = entry.repetitionsOnThisDay
            when {
                reps <= habit.repetitionPerDay -> 4
                habit.repetitionPerDay <= 0.0 -> -4
                else -> {
                    val excess = (reps / habit.repetitionPerDay) - 1.0
                    -((excess * 4.0).toInt().coerceIn(1, 4))
                }
            }
        } else {
            val target = if (habit.repetitionPerDay <= 0.0) 1.0 else habit.repetitionPerDay
            val ratio = entry.repetitionsOnThisDay / target
            when {
                ratio >= 1.0 -> 4
                ratio >= 0.75 -> 3
                ratio >= 0.5 -> 2
                ratio > 0.0 -> 1
                else -> 0
            }
        }
    }

    /**
     * Classifies a single calendar date for a routine given its steps and that day's completions.
     * - Future dates or empty routines are NEUTRAL.
     * - All steps skipped -> SKIP.
     * - Every step done or skipped (with at least one done) -> MET.
     * - Some steps done/skipped -> PARTIAL.
     * - No steps done/skipped on a past/today date -> MISSED.
     */
    fun classifyRoutineDay(
        steps: List<RoutineStepEntity>,
        dayCompletionsByStep: Map<Int, RoutineStepCompletionEntity>,
        date: LocalDate,
        today: LocalDate
    ): RoutineDayClass {
        if (date.isAfter(today) || steps.isEmpty()) return RoutineDayClass.NEUTRAL
        val allSkipped = steps.all { dayCompletionsByStep[it.id]?.isSkip == true }
        if (allSkipped) return RoutineDayClass.SKIP

        val metCount = steps.count { step ->
            val c = dayCompletionsByStep[step.id]
            c?.isDone == true || c?.isSkip == true
        }
        return when {
            metCount == steps.size -> RoutineDayClass.MET
            metCount > 0 -> RoutineDayClass.PARTIAL
            else -> RoutineDayClass.MISSED
        }
    }

    /** Returns all dates where every step in the routine was done or skipped. */
    fun routineMetDates(
        steps: List<RoutineStepEntity>,
        completions: List<RoutineStepCompletionEntity>,
        today: LocalDate = LocalDate.now()
    ): Set<LocalDate> {
        if (steps.isEmpty()) return emptySet()
        val byDate = completions.groupBy { it.completionDate }
        val result = HashSet<LocalDate>()
        for ((date, list) in byDate) {
            if (date.isAfter(today)) continue
            val byStep = list.associateBy { it.stepId }
            val cls = classifyRoutineDay(steps, byStep, date, today)
            if (cls == RoutineDayClass.MET || cls == RoutineDayClass.SKIP) {
                result.add(date)
            }
        }
        return result
    }
}
