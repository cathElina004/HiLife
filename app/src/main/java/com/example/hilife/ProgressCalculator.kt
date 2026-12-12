package com.example.hilife // TODO: change to your real package name

import java.time.LocalDate

/** Daily goals used to turn raw totals into percentages (fictional defaults). */
data class ProgressGoals(
    val waterGoalMl: Int = 2000,
    val exerciseGoalMinutes: Int = 30
)

/** One day's summary shown in ProgressActivity. */
data class DailyProgress(
    val date: LocalDate,
    val waterMl: Int,
    val exerciseMinutes: Int,
    val waterPercent: Int,
    val exercisePercent: Int,
    val overallPercent: Int
)

/** The states ProgressActivity must handle (empty / loading / error / success). */
sealed class ProgressState {
    object Loading : ProgressState()
    object Empty : ProgressState()
    data class Error(val message: String) : ProgressState()
    data class Success(
        val days: List<DailyProgress>,
        val weeklyAveragePercent: Int,
        val streakDays: Int
    ) : ProgressState()
}

class ProgressCalculator(private val goals: ProgressGoals = ProgressGoals()) {

    /** Percentage capped at 100 so one big day cannot hide the others. */
    private fun percent(value: Int, goal: Int): Int {
        if (goal <= 0) return 0
        return ((value * 100) / goal).coerceIn(0, 100)
    }

    fun calculateDaily(date: LocalDate, waterMl: Int, exerciseMinutes: Int): DailyProgress {
        val waterPct = percent(waterMl, goals.waterGoalMl)
        val exercisePct = percent(exerciseMinutes, goals.exerciseGoalMinutes)
        return DailyProgress(
            date = date,
            waterMl = waterMl,
            exerciseMinutes = exerciseMinutes,
            waterPercent = waterPct,
            exercisePercent = exercisePct,
            overallPercent = (waterPct + exercisePct) / 2
        )
    }

    /**
     * Builds the last 7 days ending on [endDate].
     * waterByDate / exerciseByDate = total per day, summed from your Room records.
     */
    fun calculateWeek(
        endDate: LocalDate,
        waterByDate: Map<LocalDate, Int>,
        exerciseByDate: Map<LocalDate, Int>
    ): List<DailyProgress> =
        (6 downTo 0).map { offset ->
            val d = endDate.minusDays(offset.toLong())
            calculateDaily(d, waterByDate[d] ?: 0, exerciseByDate[d] ?: 0)
        }

    fun weeklyAverage(days: List<DailyProgress>): Int =
        if (days.isEmpty()) 0 else days.sumOf { it.overallPercent } / days.size

    /** Consecutive days (ending at the latest day) where overall progress is at least [minPercent]. */
    fun currentStreak(days: List<DailyProgress>, minPercent: Int = 50): Int {
        var streak = 0
        for (day in days.sortedByDescending { it.date }) {
            if (day.overallPercent >= minPercent) streak++ else break
        }
        return streak
    }

    /** Convenience: turns raw totals into a ProgressState for the UI. */
    fun buildState(
        endDate: LocalDate,
        waterByDate: Map<LocalDate, Int>,
        exerciseByDate: Map<LocalDate, Int>
    ): ProgressState {
        if (waterByDate.isEmpty() && exerciseByDate.isEmpty()) return ProgressState.Empty
        val week = calculateWeek(endDate, waterByDate, exerciseByDate)
        return ProgressState.Success(week, weeklyAverage(week), currentStreak(week))
    }
}