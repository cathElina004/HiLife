package com.example.hilife

data class DashboardSummary(
    val waterIntakeMl: Int = 0,
    val waterGoalMl: Int = 2000,
    val exerciseMinutes: Int = 0,
    val exerciseGoalMinutes: Int = 30,
    val completedHabits: Int = 0,
    val totalHabits: Int = 4,
    val hasWaterRecord: Boolean = false,
    val hasExerciseRecord: Boolean = false,
    val hasHabitRecord: Boolean = false
) {
    fun wellnessScorePercent(): Int {
        val waterRatio = (waterIntakeMl.toFloat() / waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
        val exerciseRatio = (exerciseMinutes.toFloat() / exerciseGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
        val habitRatio = (completedHabits.toFloat() / totalHabits.coerceAtLeast(1)).coerceIn(0f, 1f)
        return (((waterRatio + exerciseRatio + habitRatio) / 3f) * 100).toInt()
    }
}

class DashboardManager {
    fun getDailySummary(
        waterIntakeMl: Int = 0,
        waterGoalMl: Int = 2000,
        exerciseMinutes: Int = 0,
        exerciseGoalMinutes: Int = 30,
        completedHabits: Int = 0,
        totalHabits: Int = 4,
        hasWaterRecord: Boolean = waterIntakeMl > 0,
        hasExerciseRecord: Boolean = exerciseMinutes > 0,
        hasHabitRecord: Boolean = completedHabits > 0
    ): DashboardSummary {
        return DashboardSummary(
            waterIntakeMl = waterIntakeMl,
            waterGoalMl = waterGoalMl,
            exerciseMinutes = exerciseMinutes,
            exerciseGoalMinutes = exerciseGoalMinutes,
            completedHabits = completedHabits,
            totalHabits = totalHabits,
            hasWaterRecord = hasWaterRecord,
            hasExerciseRecord = hasExerciseRecord,
            hasHabitRecord = hasHabitRecord
        )
    }

    fun formatWaterText(summary: DashboardSummary): String {
        return if (!summary.hasWaterRecord) {
            "Water: No record"
        } else {
            "Water: ${summary.waterIntakeMl} / ${summary.waterGoalMl} ml"
        }
    }

    fun formatExerciseText(summary: DashboardSummary): String {
        return if (!summary.hasExerciseRecord) {
            "Exercise: No record"
        } else {
            "Exercise: ${summary.exerciseMinutes} / ${summary.exerciseGoalMinutes} mins"
        }
    }

    fun formatWellnessText(summary: DashboardSummary): String {
        val hasAnyRecord = summary.hasWaterRecord || summary.hasExerciseRecord || summary.hasHabitRecord
        return if (!hasAnyRecord) {
            "Wellness Progress: No record"
        } else {
            "Wellness Progress: ${summary.wellnessScorePercent()}%"
        }
    }
}