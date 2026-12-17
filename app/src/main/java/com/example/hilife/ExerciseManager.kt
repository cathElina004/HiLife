package com.example.hilife

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class ExerciseRecord(
    val id: Int,
    val exerciseType: String,
    val durationMinutes: Int,
    val date: String
)

class ExerciseManager(context: Context) {

    private val dao = ExerciseDatabase
        .getDatabase(context.applicationContext)
        .exerciseDao()

    private val prefs = context.getSharedPreferences(
        "hilife_exercise_records",
        Context.MODE_PRIVATE
    )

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

    // Migrate old SharedPreferences records once
    suspend fun migrateLegacyDataOnce() {

        if (prefs.getBoolean("room_migrated", false)) return

        val raw = prefs.getString("records_data", "") ?: ""

        if (raw.isNotBlank()) {
            for (item in raw.split("||")) {
                val parts = item.split("::")

                if (parts.size == 4) {
                    val id = parts[0].toIntOrNull() ?: continue
                    val type = parts[1]
                    val duration = parts[2].toIntOrNull() ?: continue
                    val date = parts[3]

                    if (id > 0 && isValidExercise(type, duration, date)) {
                        dao.insertExercise(
                            ExerciseEntity(
                                id = id,
                                exerciseType = type,
                                durationMinutes = duration,
                                date = date
                            )
                        )
                    }
                }
            }
        }

        prefs.edit()
            .putBoolean("room_migrated", true)
            .apply()
    }

    // CREATE
    suspend fun addExercise(
        type: String,
        duration: Int,
        date: String
    ): Boolean {

        if (!isValidExercise(type, duration, date)) {
            return false
        }

        dao.insertExercise(
            ExerciseEntity(
                exerciseType = type,
                durationMinutes = duration,
                date = date.trim()
            )
        )

        return true
    }

    suspend fun addExerciseAndGetRecord(
        type: String,
        duration: Int,
        date: String
    ): ExerciseRecord? {

        if (!isValidExercise(type, duration, date)) {
            return null
        }

        val newId = dao.insertExercise(
            ExerciseEntity(
                exerciseType = type,
                durationMinutes = duration,
                date = date.trim()
            )
        ).toInt()

        val savedExercise = dao.getExerciseById(newId)
            ?: return null

        return ExerciseRecord(
            id = savedExercise.id,
            exerciseType = savedExercise.exerciseType,
            durationMinutes = savedExercise.durationMinutes,
            date = savedExercise.date
        )
    }
    // SAVE REMOTE FIRESTORE DATA INTO ROOM
    suspend fun saveRemoteExercise(record: ExerciseRecord) {
        dao.insertOrReplaceExercise(
            ExerciseEntity(
                id = record.id,
                exerciseType = record.exerciseType,
                durationMinutes = record.durationMinutes,
                date = record.date
            )
        )
    }


    // READ
    fun getAllExercises(): Flow<List<ExerciseRecord>> {
        return dao.getAllExercises().map { entities ->
            entities.map { entity ->
                ExerciseRecord(
                    entity.id,
                    entity.exerciseType,
                    entity.durationMinutes,
                    entity.date
                )
            }
        }
    }

    // UPDATE
    suspend fun updateExercise(
        id: Int,
        type: String,
        duration: Int,
        date: String
    ): Boolean {

        if (!isValidExercise(type, duration, date)) {
            return false
        }

        val existing = dao.getExerciseById(id) ?: return false

        dao.updateExercise(
            existing.copy(
                exerciseType = type,
                durationMinutes = duration,
                date = date.trim()
            )
        )

        return true
    }

    // DELETE
    suspend fun deleteExercise(id: Int): Boolean {

        val existing = dao.getExerciseById(id) ?: return false

        dao.deleteExercise(existing)

        return true
    }
}
