package com.zavedahmad.yaHabit.ui.habitsDetailPage

import androidx.compose.ui.graphics.Color
import com.zavedahmad.yaHabit.database.engine.DayClass as EngineDayClass
import com.zavedahmad.yaHabit.database.engine.DayEngine
import com.zavedahmad.yaHabit.database.engine.StatsEngine
import com.zavedahmad.yaHabit.database.entities.HabitCompletionEntity
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import java.time.LocalDate

/** Shared failure color for stats surfaces (pie, frequency bars, heatmap). */
val FailedRed: Color = Color(0xFFF44336)

typealias DayClass = EngineDayClass

fun isStrictSchedule(habit: HabitEntity): Boolean = DayEngine.isStrictSchedule(habit)

fun heatLevel(habit: HabitEntity, entry: HabitCompletionEntity?): Int? =
    DayEngine.habitHeatLevel(habit, entry)

fun classifyDay(
    habit: HabitEntity,
    entry: HabitCompletionEntity?,
    date: LocalDate,
    today: LocalDate
): DayClass = DayEngine.classifyHabitDay(habit, entry, date, today)

data class CycleMetrics(
    val metDays: Int,
    val missedDays: Int,
    val skipDays: Int,
    val excusedDays: Int,
    val trackedDays: Int,
    val successRate: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val cycleBased: Boolean,
    val strictSchedule: Boolean
)

fun computeCycleMetrics(
    habit: HabitEntity,
    habitAllData: List<HabitCompletionEntity>?,
    today: LocalDate = LocalDate.now()
): CycleMetrics {
    val stats = StatsEngine.computeHabitStats(habit, habitAllData, today)
    return CycleMetrics(
        metDays = stats.metDays,
        missedDays = stats.missedDays,
        skipDays = stats.skipDays,
        excusedDays = stats.excusedDays,
        trackedDays = stats.trackedDays,
        successRate = stats.successRate,
        currentStreak = stats.currentStreak,
        bestStreak = stats.bestStreak,
        cycleBased = stats.cycleBased,
        strictSchedule = stats.strictSchedule
    )
}
