package com.example.hilife

import java.time.LocalDate

data class ExerciseRecord(
    val id: Int,
    val exerciseType: String,
    val durationMinutes: Int,
    val date: String
)

class ExerciseManager {

    private val records = mutableListOf<ExerciseRecord>()
    private var nextId = 1

    private val allowedTypes = listOf(
        "Walking", "Cycling", "Stretching"
    )

    private fun isValidExercise(
        type: String,
        duration: Int,
        date: String
    ): Boolean {

        if (type !in allowedTypes) return false
        if (duration <= 0) return false
        if (date.isBlank()) return false

        return try {
            val exerciseDate = LocalDate.parse(date.trim())
            !exerciseDate.isAfter(LocalDate.now())
        } catch (e: Exception) {
            false
        }
    }

    // CREATE
    fun addExercise(
        type: String,
        duration: Int,
        date: String
    ): Boolean {

        if (!isValidExercise(type, duration, date)) {
            return false
        }

        records.add(
            ExerciseRecord(
                nextId++,
                type,
                duration,
                date.trim()
            )
        )

        return true
    }

    // READ
    fun getAllExercises(): List<ExerciseRecord> {
        return records.toList()
    }

    // UPDATE
    fun updateExercise(
        id: Int,
        type: String,
        duration: Int,
        date: String
    ): Boolean {

        val index = records.indexOfFirst { it.id == id }

        if (index == -1 ||
            !isValidExercise(type, duration, date)
        ) {
            return false
        }

        records[index] = ExerciseRecord(
            id,
            type,
            duration,
            date.trim()
        )

        return true
    }

    // DELETE
    fun deleteExercise(id: Int): Boolean {
        return records.removeAll { it.id == id }
    }
}
