package com.zavedahmad.yaHabit.database.engine

import com.zavedahmad.yaHabit.database.entities.HabitCompletionEntity
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.database.entities.RoutineEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity
import com.zavedahmad.yaHabit.database.entities.RoutineStepEntity
import com.zavedahmad.yaHabit.database.entities.isPartial
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod(val label: String) {
    DAY("D"),
    WEEK("W"),
    MONTH("M"),
    YEAR("Y")
}

data class PeriodBucket(
    val label: String,
    val value: Double
)

data class WeekdayRate(
    val dayOfWeek: DayOfWeek,
    val met: Int,
    val scheduled: Int
) {
    val rate: Int? get() = if (scheduled > 0) (met * 100 / scheduled) else null
}

data class QuantityStats(
    val unit: String,
    val totalAllTime: Double,
    val todayTotal: Double,
    val weekTotal: Double,
    val monthTotal: Double,
    val yearTotal: Double,
    val dailyAvgWeek: Double,
    val dailyAvgMonth: Double,
    val dailyAvgYear: Double,
    val bestDayValue: Double,
    val bestDayDate: LocalDate?,
    val dailySeries: List<PeriodBucket>,
    val weeklySeries: List<PeriodBucket>,
    val monthlySeries: List<PeriodBucket>,
    val yearlySeries: List<PeriodBucket>
) {
    fun seriesFor(period: StatsPeriod): List<PeriodBucket> = when (period) {
        StatsPeriod.DAY -> dailySeries
        StatsPeriod.WEEK -> weeklySeries
        StatsPeriod.MONTH -> monthlySeries
        StatsPeriod.YEAR -> yearlySeries
    }
}

data class HabitStats(
    val metDays: Int,
    val missedDays: Int,
    val skipDays: Int,
    val excusedDays: Int,
    val trackedDays: Int,
    val successRate: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val cycleBased: Boolean,
    val strictSchedule: Boolean,
    val streakAtRisk: Boolean,
    val daysToPersonalRecord: Int?,
    val weekdayRates: Map<DayOfWeek, WeekdayRate>,
    val weakestWeekday: DayOfWeek?,
    val quantity: QuantityStats?
)

data class RoutineStats(
    val metDays: Int,
    val partialDays: Int,
    val missedDays: Int,
    val skipDays: Int,
    val trackedDays: Int,
    val successRate: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val streakAtRisk: Boolean,
    val daysToPersonalRecord: Int?,
    val weekdayRates: Map<DayOfWeek, WeekdayRate>,
    val weakestWeekday: DayOfWeek?,
    val dayClasses: Map<LocalDate, RoutineDayClass>
)

data class StreakAtRiskItem(
    val id: Int,
    val name: String,
    val isRoutine: Boolean,
    val currentStreak: Int,
    val cycleBased: Boolean
)

data class MeasurableHighlight(
    val habit: HabitEntity,
    val todayValue: Double,
    val weekTotal: Double,
    val dailyAvgWeek: Double,
    val unit: String
)

data class GlobalStats(
    val todayMetCount: Int,
    val todayTotalCount: Int,
    val weeklyCompletionRate: Int,
    val monthlyCompletionRate: Int,
    val streaksAtRisk: List<StreakAtRiskItem>,
    val weakestWeekdayOverall: DayOfWeek?,
    val dailyActivityMap: Map<LocalDate, Float>,
    val measurableHighlights: List<MeasurableHighlight>
)

object StatsEngine {

    private val dayLabelFmt = DateTimeFormatter.ofPattern("d")
    private val weekLabelFmt = DateTimeFormatter.ofPattern("M/d")
    private val monthLabelFmt = DateTimeFormatter.ofPattern("MMM")

    fun computeHabitStats(
        habit: HabitEntity,
        completions: List<HabitCompletionEntity>?,
        today: LocalDate = LocalDate.now()
    ): HabitStats {
        if (completions.isNullOrEmpty()) {
            return HabitStats(
                metDays = 0,
                missedDays = 0,
                skipDays = 0,
                excusedDays = 0,
                trackedDays = 0,
                successRate = 0,
                currentStreak = 0,
                bestStreak = 0,
                cycleBased = false,
                strictSchedule = DayEngine.isStrictSchedule(habit),
                streakAtRisk = false,
                daysToPersonalRecord = null,
                weekdayRates = DayOfWeek.entries.associateWith { WeekdayRate(it, 0, 0) },
                weakestWeekday = null,
                quantity = if (DayEngine.isMeasurable(habit)) computeQuantityStats(habit, emptyMap(), today) else null
            )
        }

        // One entry per date; prefer real logs over placeholders.
        val byDate = HashMap<LocalDate, HabitCompletionEntity>(completions.size)
        for (entry in completions) {
            val existing = byDate[entry.completionDate]
            if (existing == null || (existing.isPartial() && !entry.isPartial())) {
                byDate[entry.completionDate] = entry
            }
        }

        val earliest = byDate.keys.minOrNull() ?: today
        val floorDate = earliest.coerceAtLeast(today.minusYears(2))

        var metDays = 0
        var missedDays = 0
        var skipDays = 0
        var excusedDays = 0
        val wdMet = IntArray(8)
        val wdScheduled = IntArray(8)

        var d = floorDate
        while (!d.isAfter(today)) {
            val cls = DayEngine.classifyHabitDay(habit, byDate[d], d, today)
            val dow = d.dayOfWeek.value
            when (cls) {
                DayClass.MET -> {
                    metDays++
                    wdMet[dow]++
                    wdScheduled[dow]++
                }
                DayClass.MISSED, DayClass.OVER_LIMIT -> {
                    missedDays++
                    wdScheduled[dow]++
                }
                DayClass.SKIP -> skipDays++
                DayClass.EXCUSED -> excusedDays++
                DayClass.NEUTRAL -> Unit
            }
            d = d.plusDays(1)
        }

        val strict = DayEngine.isStrictSchedule(habit)
        val cycleBased = !habit.isNegative && habit.cycle > 0 && habit.frequency < habit.cycle

        fun windowMet(windowEnd: LocalDate): Boolean {
            var count = 0
            var w = windowEnd.minusDays(habit.cycle - 1L)
            while (!w.isAfter(windowEnd)) {
                if (DayEngine.classifyHabitDay(habit, byDate[w], w, today) == DayClass.MET) count++
                w = w.plusDays(1)
            }
            return count >= habit.frequency
        }

        var currentStreak = 0
        var bestStreak = 0

        if (cycleBased) {
            var end = today
            if (!windowMet(end)) end = end.minusDays(habit.cycle.toLong())
            while (!end.isBefore(floorDate)) {
                if (windowMet(end)) {
                    currentStreak++
                    end = end.minusDays(habit.cycle.toLong())
                } else break
            }

            var end2 = earliest.plusDays(habit.cycle - 1L)
            var temp = 0
            while (!end2.isAfter(today)) {
                if (windowMet(end2)) {
                    temp++
                    if (temp > bestStreak) bestStreak = temp
                } else temp = 0
                end2 = end2.plusDays(habit.cycle.toLong())
            }
        } else {
            var checkDate = today
            if (DayEngine.classifyHabitDay(habit, byDate[checkDate], checkDate, today) != DayClass.MET) {
                checkDate = checkDate.minusDays(1)
            }
            while (!checkDate.isBefore(floorDate)) {
                if (DayEngine.classifyHabitDay(habit, byDate[checkDate], checkDate, today) == DayClass.MET) {
                    currentStreak++
                    checkDate = checkDate.minusDays(1)
                } else break
            }

            var temp = 0
            var date = floorDate
            while (!date.isAfter(today)) {
                if (DayEngine.classifyHabitDay(habit, byDate[date], date, today) == DayClass.MET) {
                    temp++
                    if (temp > bestStreak) bestStreak = temp
                } else temp = 0
                date = date.plusDays(1)
            }
        }

        val trackedDays = metDays + missedDays
        val successRate = if (trackedDays > 0) (metDays * 100 / trackedDays) else 0
        val todayCls = DayEngine.classifyHabitDay(habit, byDate[today], today, today)
        val streakAtRisk = currentStreak > 0 &&
            todayCls != DayClass.MET && todayCls != DayClass.SKIP && todayCls != DayClass.EXCUSED
        val daysToRecord = if (currentStreak > 0 && currentStreak < bestStreak) {
            bestStreak - currentStreak
        } else null

        val weekdayRates = DayOfWeek.entries.associateWith { dow ->
            WeekdayRate(dow, wdMet[dow.value], wdScheduled[dow.value])
        }
        val weakestWeekday = pickWeakestWeekday(weekdayRates)

        val quantity = if (DayEngine.isMeasurable(habit)) {
            computeQuantityStats(habit, byDate, today)
        } else null

        return HabitStats(
            metDays = metDays,
            missedDays = missedDays,
            skipDays = skipDays,
            excusedDays = excusedDays,
            trackedDays = trackedDays,
            successRate = successRate,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            cycleBased = cycleBased,
            strictSchedule = strict,
            streakAtRisk = streakAtRisk,
            daysToPersonalRecord = daysToRecord,
            weekdayRates = weekdayRates,
            weakestWeekday = weakestWeekday,
            quantity = quantity
        )
    }

    fun computeRoutineStats(
        steps: List<RoutineStepEntity>,
        completions: List<RoutineStepCompletionEntity>,
        today: LocalDate = LocalDate.now()
    ): RoutineStats {
        if (steps.isEmpty() || completions.isEmpty()) {
            return RoutineStats(
                metDays = 0,
                partialDays = 0,
                missedDays = 0,
                skipDays = 0,
                trackedDays = 0,
                successRate = 0,
                currentStreak = 0,
                bestStreak = 0,
                streakAtRisk = false,
                daysToPersonalRecord = null,
                weekdayRates = DayOfWeek.entries.associateWith { WeekdayRate(it, 0, 0) },
                weakestWeekday = null,
                dayClasses = emptyMap()
            )
        }

        val byDate = completions.groupBy { it.completionDate }
            .mapValues { (_, list) -> list.associateBy { it.stepId } }
        val earliest = byDate.keys.minOrNull() ?: today
        val floorDate = earliest.coerceAtLeast(today.minusYears(2))

        var metDays = 0
        var partialDays = 0
        var missedDays = 0
        var skipDays = 0
        val wdMet = IntArray(8)
        val wdScheduled = IntArray(8)
        val dayClasses = HashMap<LocalDate, RoutineDayClass>()

        var d = floorDate
        while (!d.isAfter(today)) {
            val cls = DayEngine.classifyRoutineDay(steps, byDate[d].orEmpty(), d, today)
            dayClasses[d] = cls
            val dow = d.dayOfWeek.value
            when (cls) {
                RoutineDayClass.MET -> {
                    metDays++
                    wdMet[dow]++
                    wdScheduled[dow]++
                }
                RoutineDayClass.PARTIAL -> {
                    partialDays++
                    missedDays++
                    wdScheduled[dow]++
                }
                RoutineDayClass.MISSED -> {
                    missedDays++
                    wdScheduled[dow]++
                }
                RoutineDayClass.SKIP -> skipDays++
                RoutineDayClass.NEUTRAL -> Unit
            }
            d = d.plusDays(1)
        }

        fun isStreakDay(date: LocalDate): Boolean {
            val c = dayClasses[date]
            return c == RoutineDayClass.MET || c == RoutineDayClass.SKIP
        }

        var currentStreak = 0
        var checkDate = today
        if (!isStreakDay(checkDate)) checkDate = checkDate.minusDays(1)
        while (!checkDate.isBefore(floorDate) && isStreakDay(checkDate)) {
            currentStreak++
            checkDate = checkDate.minusDays(1)
        }

        var bestStreak = 0
        var temp = 0
        var date = floorDate
        while (!date.isAfter(today)) {
            if (isStreakDay(date)) {
                temp++
                if (temp > bestStreak) bestStreak = temp
            } else temp = 0
            date = date.plusDays(1)
        }

        val trackedDays = metDays + missedDays
        val successRate = if (trackedDays > 0) (metDays * 100 / trackedDays) else 0
        val todayCls = dayClasses[today]
        val streakAtRisk = currentStreak > 0 && todayCls != RoutineDayClass.MET && todayCls != RoutineDayClass.SKIP
        val daysToRecord = if (currentStreak > 0 && currentStreak < bestStreak) {
            bestStreak - currentStreak
        } else null

        val weekdayRates = DayOfWeek.entries.associateWith { dow ->
            WeekdayRate(dow, wdMet[dow.value], wdScheduled[dow.value])
        }
        val weakestWeekday = pickWeakestWeekday(weekdayRates)

        return RoutineStats(
            metDays = metDays,
            partialDays = partialDays,
            missedDays = missedDays,
            skipDays = skipDays,
            trackedDays = trackedDays,
            successRate = successRate,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            streakAtRisk = streakAtRisk,
            daysToPersonalRecord = daysToRecord,
            weekdayRates = weekdayRates,
            weakestWeekday = weakestWeekday,
            dayClasses = dayClasses
        )
    }

    fun computeGlobalStats(
        habits: List<HabitEntity>,
        completionsByHabit: Map<Int, List<HabitCompletionEntity>>,
        routines: List<RoutineEntity>,
        stepsByRoutine: Map<Int, List<RoutineStepEntity>>,
        completionsByRoutine: Map<Int, List<RoutineStepCompletionEntity>>,
        today: LocalDate = LocalDate.now()
    ): GlobalStats {
        val activeHabits = habits.filter { !it.isArchived }
        val activeRoutines = routines.filter { !it.isArchived }

        var todayMet = 0
        val todayTotal = activeHabits.size + activeRoutines.size
        val streaksAtRisk = mutableListOf<StreakAtRiskItem>()
        val measurableHighlights = mutableListOf<MeasurableHighlight>()

        val aggWdMet = IntArray(8)
        val aggWdScheduled = IntArray(8)

        val weekStart = today.minusDays(6)
        val monthStart = today.minusDays(29)
        var weekMet = 0
        var weekScheduled = 0
        var monthMet = 0
        var monthScheduled = 0

        // Daily activity ratio over the past 180 days for global consistency heatmap
        val heatmapStart = today.minusDays(179)
        val dailyMetCounts = HashMap<LocalDate, Int>()
        val dailySchedCounts = HashMap<LocalDate, Int>()

        for (habit in activeHabits) {
            val comps = completionsByHabit[habit.id].orEmpty()
            val stats = computeHabitStats(habit, comps, today)
            val byDate = comps.associateBy { it.completionDate }

            val todayCls = DayEngine.classifyHabitDay(habit, byDate[today], today, today)
            if (todayCls == DayClass.MET || todayCls == DayClass.SKIP || todayCls == DayClass.EXCUSED) {
                todayMet++
            }
            if (stats.streakAtRisk) {
                streaksAtRisk += StreakAtRiskItem(habit.id, habit.name, false, stats.currentStreak, stats.cycleBased)
            }
            stats.weekdayRates.forEach { (dow, wr) ->
                aggWdMet[dow.value] += wr.met
                aggWdScheduled[dow.value] += wr.scheduled
            }

            if (stats.quantity != null) {
                measurableHighlights += MeasurableHighlight(
                    habit = habit,
                    todayValue = stats.quantity.todayTotal,
                    weekTotal = stats.quantity.weekTotal,
                    dailyAvgWeek = stats.quantity.dailyAvgWeek,
                    unit = stats.quantity.unit
                )
            }

            var d = heatmapStart
            while (!d.isAfter(today)) {
                val cls = DayEngine.classifyHabitDay(habit, byDate[d], d, today)
                if (cls == DayClass.MET || cls == DayClass.MISSED || cls == DayClass.OVER_LIMIT) {
                    val isMet = cls == DayClass.MET
                    dailySchedCounts[d] = (dailySchedCounts[d] ?: 0) + 1
                    if (isMet) dailyMetCounts[d] = (dailyMetCounts[d] ?: 0) + 1
                    if (!d.isBefore(monthStart)) {
                        monthScheduled++
                        if (isMet) monthMet++
                    }
                    if (!d.isBefore(weekStart)) {
                        weekScheduled++
                        if (isMet) weekMet++
                    }
                }
                d = d.plusDays(1)
            }
        }

        for (routine in activeRoutines) {
            val steps = stepsByRoutine[routine.id].orEmpty()
            if (steps.isEmpty()) continue
            val comps = completionsByRoutine[routine.id].orEmpty()
            val stats = computeRoutineStats(steps, comps, today)
            val byDate = comps.groupBy { it.completionDate }.mapValues { (_, l) -> l.associateBy { it.stepId } }

            val todayCls = DayEngine.classifyRoutineDay(steps, byDate[today].orEmpty(), today, today)
            if (todayCls == RoutineDayClass.MET || todayCls == RoutineDayClass.SKIP) {
                todayMet++
            }
            if (stats.streakAtRisk) {
                streaksAtRisk += StreakAtRiskItem(routine.id, routine.name, true, stats.currentStreak, false)
            }
            stats.weekdayRates.forEach { (dow, wr) ->
                aggWdMet[dow.value] += wr.met
                aggWdScheduled[dow.value] += wr.scheduled
            }

            var d = heatmapStart
            while (!d.isAfter(today)) {
                val cls = stats.dayClasses[d] ?: RoutineDayClass.NEUTRAL
                if (cls == RoutineDayClass.MET || cls == RoutineDayClass.PARTIAL || cls == RoutineDayClass.MISSED) {
                    val isMet = cls == RoutineDayClass.MET
                    dailySchedCounts[d] = (dailySchedCounts[d] ?: 0) + 1
                    if (isMet) dailyMetCounts[d] = (dailyMetCounts[d] ?: 0) + 1
                    if (!d.isBefore(monthStart)) {
                        monthScheduled++
                        if (isMet) monthMet++
                    }
                    if (!d.isBefore(weekStart)) {
                        weekScheduled++
                        if (isMet) weekMet++
                    }
                }
                d = d.plusDays(1)
            }
        }

        val overallWeekdayRates = DayOfWeek.entries.associateWith { dow ->
            WeekdayRate(dow, aggWdMet[dow.value], aggWdScheduled[dow.value])
        }
        val dailyActivityMap = HashMap<LocalDate, Float>()
        var d = heatmapStart
        while (!d.isAfter(today)) {
            val sched = dailySchedCounts[d] ?: 0
            if (sched > 0) {
                dailyActivityMap[d] = (dailyMetCounts[d] ?: 0).toFloat() / sched.toFloat()
            }
            d = d.plusDays(1)
        }

        return GlobalStats(
            todayMetCount = todayMet,
            todayTotalCount = todayTotal,
            weeklyCompletionRate = if (weekScheduled > 0) (weekMet * 100 / weekScheduled) else 0,
            monthlyCompletionRate = if (monthScheduled > 0) (monthMet * 100 / monthScheduled) else 0,
            streaksAtRisk = streaksAtRisk.sortedByDescending { it.currentStreak },
            weakestWeekdayOverall = pickWeakestWeekday(overallWeekdayRates),
            dailyActivityMap = dailyActivityMap,
            measurableHighlights = measurableHighlights
        )
    }

    private fun computeQuantityStats(
        habit: HabitEntity,
        byDate: Map<LocalDate, HabitCompletionEntity>,
        today: LocalDate
    ): QuantityStats {
        val validEntries = byDate.filter { (date, e) -> !date.isAfter(today) && !e.skip && e.repetitionsOnThisDay > 0.0 }
        val totalAllTime = validEntries.values.sumOf { it.repetitionsOnThisDay }
        val todayTotal = validEntries[today]?.repetitionsOnThisDay ?: 0.0

        val weekStart = today.minusDays(6)
        val monthStart = today.minusDays(29)
        val yearStart = today.minusDays(364)

        val weekTotal = validEntries.filterKeys { !it.isBefore(weekStart) }.values.sumOf { it.repetitionsOnThisDay }
        val monthTotal = validEntries.filterKeys { !it.isBefore(monthStart) }.values.sumOf { it.repetitionsOnThisDay }
        val yearTotal = validEntries.filterKeys { !it.isBefore(yearStart) }.values.sumOf { it.repetitionsOnThisDay }

        val bestEntry = validEntries.maxByOrNull { it.value.repetitionsOnThisDay }

        // D: last 14 days
        val dailySeries = (13 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            PeriodBucket(
                label = date.format(dayLabelFmt),
                value = validEntries[date]?.repetitionsOnThisDay ?: 0.0
            )
        }

        // W: last 12 weeks (Monday-aligned)
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeklySeries = (11 downTo 0).map { offset ->
            val wStart = currentWeekStart.minusWeeks(offset.toLong())
            val wEnd = wStart.plusDays(6).coerceAtMost(today)
            val sum = validEntries.filterKeys { !it.isBefore(wStart) && !it.isAfter(wEnd) }
                .values.sumOf { it.repetitionsOnThisDay }
            PeriodBucket(label = wStart.format(weekLabelFmt), value = sum)
        }

        // M: last 12 months
        val currentMonth = YearMonth.from(today)
        val monthlySeries = (11 downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val sum = validEntries.filterKeys { YearMonth.from(it) == ym }
                .values.sumOf { it.repetitionsOnThisDay }
            PeriodBucket(label = ym.atDay(1).format(monthLabelFmt), value = sum)
        }

        // Y: all years with data (up to last 5 years)
        val earliestYear = validEntries.keys.minOfOrNull { it.year } ?: today.year
        val startYear = earliestYear.coerceAtLeast(today.year - 4)
        val yearlySeries = (startYear..today.year).map { yr ->
            val sum = validEntries.filterKeys { it.year == yr }.values.sumOf { it.repetitionsOnThisDay }
            PeriodBucket(label = yr.toString(), value = sum)
        }

        return QuantityStats(
            unit = habit.measurementUnit,
            totalAllTime = totalAllTime,
            todayTotal = todayTotal,
            weekTotal = weekTotal,
            monthTotal = monthTotal,
            yearTotal = yearTotal,
            dailyAvgWeek = weekTotal / 7.0,
            dailyAvgMonth = monthTotal / 30.0,
            dailyAvgYear = yearTotal / 365.0,
            bestDayValue = bestEntry?.value?.repetitionsOnThisDay ?: 0.0,
            bestDayDate = bestEntry?.key,
            dailySeries = dailySeries,
            weeklySeries = weeklySeries,
            monthlySeries = monthlySeries,
            yearlySeries = yearlySeries
        )
    }

    private fun pickWeakestWeekday(rates: Map<DayOfWeek, WeekdayRate>): DayOfWeek? {
        return rates.values
            .filter { it.scheduled >= 2 && (it.rate ?: 100) < 100 }
            .minWithOrNull(compareBy<WeekdayRate> { it.rate }.thenByDescending { it.scheduled })
            ?.dayOfWeek
    }
}
