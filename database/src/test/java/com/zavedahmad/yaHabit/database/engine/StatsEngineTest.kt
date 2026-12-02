package com.zavedahmad.yaHabit.database.engine

import androidx.compose.ui.graphics.Color
import com.zavedahmad.yaHabit.database.entities.HabitCompletionEntity
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.database.enums.HabitStreakType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StatsEngineTest {

    private val today = LocalDate.of(2026, 12, 2) // Wednesday

    private fun dailyHabit(
        id: Int = 1,
        name: String = "Read",
        repetitionPerDay: Double = 1.0,
        unit: String = "Unit",
        isNegative: Boolean = false
    ) = HabitEntity(
        id = id,
        name = name,
        color = Color.Blue,
        streakType = HabitStreakType.DAILY,
        frequency = 1.0,
        cycle = 1,
        repetitionPerDay = repetitionPerDay,
        measurementUnit = unit,
        isNegative = isNegative
    )

    private fun flexibleHabit(id: Int = 2, freq: Double = 1.0, cycle: Int = 7) = HabitEntity(
        id = id,
        name = "Sunday Review",
        color = Color.Green,
        streakType = HabitStreakType.WEEKLY,
        frequency = freq,
        cycle = cycle,
        repetitionPerDay = 1.0,
        measurementUnit = "Unit"
    )

    @Test
    fun classifyHabitDay_handlesStrictFlexibleNegativeSkipFuture() {
        val strict = dailyHabit()
        val flex = flexibleHabit()
        val negative = dailyHabit(id = 3, name = "Soda", repetitionPerDay = 1.0, isNegative = true)

        assertEquals(DayClass.NEUTRAL, DayEngine.classifyHabitDay(strict, null, today.plusDays(1), today))
        assertEquals(DayClass.MISSED, DayEngine.classifyHabitDay(strict, null, today.minusDays(1), today))
        assertEquals(DayClass.NEUTRAL, DayEngine.classifyHabitDay(flex, null, today.minusDays(1), today))
        assertEquals(DayClass.MET, DayEngine.classifyHabitDay(negative, null, today.minusDays(1), today))

        val overLimit = HabitCompletionEntity(habitId = 3, completionDate = today, repetitionsOnThisDay = 2.0)
        assertEquals(DayClass.OVER_LIMIT, DayEngine.classifyHabitDay(negative, overLimit, today, today))

        val skipped = HabitCompletionEntity(habitId = 1, completionDate = today, skip = true)
        assertEquals(DayClass.SKIP, DayEngine.classifyHabitDay(strict, skipped, today, today))
    }

    @Test
    fun habitStats_computesStreakAtRiskAndDaysToRecord() {
        val habit = dailyHabit()
        // Past 5-day streak (days -10..-6), gap at -5, current 2-day streak (-2, -1), today not yet logged
        val completions = listOf(10, 9, 8, 7, 6, 2, 1).map { ago ->
            HabitCompletionEntity(habitId = 1, completionDate = today.minusDays(ago.toLong()), repetitionsOnThisDay = 1.0)
        }

        val stats = StatsEngine.computeHabitStats(habit, completions, today)
        assertEquals(2, stats.currentStreak)
        assertEquals(5, stats.bestStreak)
        assertTrue(stats.streakAtRisk)
        assertEquals(3, stats.daysToPersonalRecord)
    }

    @Test
    fun weakestWeekday_dividesByScheduledDays_notCalendarOccurrences() {
        // Flexible 1/7 habit logged ONLY on 4 Sundays -> Sundays are 100% met (4/4),
        // other weekdays have 0 scheduled days (NEUTRAL), so Sunday must NOT be flagged as weakest.
        val flex = flexibleHabit(id = 2, freq = 1.0, cycle = 7)
        val sundays = (0..3).map { w ->
            val d = LocalDate.of(2026, 11, 29).minusWeeks(w.toLong()) // Sunday
            HabitCompletionEntity(habitId = 2, completionDate = d, repetitionsOnThisDay = 1.0)
        }

        val stats = StatsEngine.computeHabitStats(flex, sundays, today)
        assertEquals(100, stats.weekdayRates[DayOfWeek.SUNDAY]?.rate)
        assertNull(stats.weakestWeekday)

        // Daily strict habit that always hits Mon-Sat but misses Sundays -> Sunday IS weakest.
        val strict = dailyHabit(id = 1)
        val start = today.minusDays(20)
        val strictLogs = generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .filter { it.dayOfWeek != DayOfWeek.SUNDAY }
            .map { HabitCompletionEntity(habitId = 1, completionDate = it, repetitionsOnThisDay = 1.0) }
            .toList()

        val strictStats = StatsEngine.computeHabitStats(strict, strictLogs, today)
        assertEquals(DayOfWeek.SUNDAY, strictStats.weakestWeekday)
    }

    @Test
    fun measurableHabit_computesDWMYQuantityStats() {
        val pushups = dailyHabit(id = 10, name = "Pushups", repetitionPerDay = 30.0, unit = "reps")
        val completions = listOf(
            HabitCompletionEntity(habitId = 10, completionDate = today, repetitionsOnThisDay = 40.0),
            HabitCompletionEntity(habitId = 10, completionDate = today.minusDays(1), repetitionsOnThisDay = 50.0),
            HabitCompletionEntity(habitId = 10, completionDate = today.minusDays(2), repetitionsOnThisDay = 30.0),
            HabitCompletionEntity(habitId = 10, completionDate = today.minusDays(10), repetitionsOnThisDay = 60.0)
        )

        val stats = StatsEngine.computeHabitStats(pushups, completions, today)
        val q = stats.quantity
        assertNotNull(q)
        q!!
        assertEquals("reps", q.unit)
        assertEquals(40.0, q.todayTotal, 0.001)
        assertEquals(120.0, q.weekTotal, 0.001)
        assertEquals(180.0, q.monthTotal, 0.001)
        assertEquals(180.0, q.totalAllTime, 0.001)
        assertEquals(60.0, q.bestDayValue, 0.001)
        assertEquals(today.minusDays(10), q.bestDayDate)
        assertEquals(14, q.seriesFor(StatsPeriod.DAY).size)
        assertEquals(12, q.seriesFor(StatsPeriod.WEEK).size)
        assertEquals(12, q.seriesFor(StatsPeriod.MONTH).size)
        assertTrue(q.seriesFor(StatsPeriod.YEAR).isNotEmpty())
    }

    @Test
    fun routineStatsAndGlobalStats_combineCleanly() {
        val routine = RoutineEntity(
            id = 1,
            name = "Morning",
            color = Color.Cyan,
            streakType = HabitStreakType.DAILY,
            frequency = 1.0,
            cycle = 1
        )
        val steps = listOf(
            RoutineStepEntity(id = 101, routineId = 1, name = "Stretch", position = 0),
            RoutineStepEntity(id = 102, routineId = 1, name = "Coffee", position = 1)
        )
        val stepCompletions = listOf(
            RoutineStepCompletionEntity(stepId = 101, completionDate = today.minusDays(1), isDone = true),
            RoutineStepCompletionEntity(stepId = 102, completionDate = today.minusDays(1), isDone = true),
            RoutineStepCompletionEntity(stepId = 101, completionDate = today, isDone = true)
        )

        val rStats = StatsEngine.computeRoutineStats(steps, stepCompletions, today)
        assertEquals(1, rStats.metDays)
        assertEquals(1, rStats.partialDays)
        assertEquals(1, rStats.currentStreak)
        assertTrue(rStats.streakAtRisk)
        assertEquals(RoutineDayClass.PARTIAL, rStats.dayClasses[today])

        val pushups = dailyHabit(id = 10, name = "Pushups", repetitionPerDay = 20.0, unit = "reps")
        val pushupLogs = listOf(
            HabitCompletionEntity(habitId = 10, completionDate = today, repetitionsOnThisDay = 25.0)
        )
        val global = StatsEngine.computeGlobalStats(
            habits = listOf(pushups),
            completionsByHabit = mapOf(10 to pushupLogs),
            routines = listOf(routine),
            stepsByRoutine = mapOf(1 to steps),
            completionsByRoutine = mapOf(1 to stepCompletions),
            today = today
        )
        assertEquals(1, global.todayMetCount)
        assertEquals(2, global.todayTotalCount)
        assertEquals(1, global.measurableHighlights.size)
        assertEquals(25.0, global.measurableHighlights.first().todayValue, 0.001)
        assertFalse(global.streaksAtRisk.isEmpty())
        assertNotEquals(0, global.weeklyCompletionRate)
    }
}
