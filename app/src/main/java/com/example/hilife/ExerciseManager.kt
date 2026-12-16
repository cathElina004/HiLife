package com.example.hilife

import android.content.Context
import java.time.LocalDate

data class ExerciseRecord(
    val id: Int,
    val exerciseType: String,
    val durationMinutes: Int,
    val date: String
)

class ExerciseManager(context: Context) {

    private val prefs = context.getSharedPreferences("hilife_exercise_records", Context.MODE_PRIVATE)
    private val records = mutableListOf<ExerciseRecord>()
    private var nextId = 1

    private val allowedTypes = listOf(
        "Walking", "Cycling", "Stretching"
    )

    init {
        loadRecords()
    }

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

    private fun loadRecords() {
        records.clear()
        val raw = prefs.getString("records_data", "") ?: ""
        nextId = prefs.getInt("next_id", 1)

        if (raw.isBlank()) return

        for (item in raw.split("||")) {
            val parts = item.split("::")
            if (parts.size == 4) {
                val id = parts[0].toIntOrNull() ?: continue
                val type = parts[1]
                val duration = parts[2].toIntOrNull() ?: continue
                val date = parts[3]
                records.add(ExerciseRecord(id, type, duration, date))
            }
        }
    }

    private fun saveRecords() {
        val serialized = records.joinToString("||") { rec ->
            val safeType = rec.exerciseType.replace("::", "").replace("||", "")
            val safeDate = rec.date.replace("::", "").replace("||", "")
            "${rec.id}::$safeType::${rec.durationMinutes}::$safeDate"
        }

        prefs.edit()
            .putString("records_data", serialized)
            .putInt("next_id", nextId)
            .apply()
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

        saveRecords()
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

        saveRecords()
        return true
    }

    // DELETE
    fun deleteExercise(id: Int): Boolean {
        val removed = records.removeAll { it.id == id }
        if (removed) {
            saveRecords()
        }
        return removed
    }
}