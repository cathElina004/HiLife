package com.example.hilife

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.android.gms.tasks.Task

class ExerciseFirestoreManager {

    private val firestore = FirebaseFirestore.getInstance()

    private val exerciseCollection =
        firestore.collection("exercises")

    // CREATE
    fun addExercise(exercise: ExerciseRecord): Task<Void> {
        return exerciseCollection
            .document(exercise.id.toString())
            .set(
                mapOf(
                    "id" to exercise.id,
                    "exerciseType" to exercise.exerciseType,
                    "durationMinutes" to exercise.durationMinutes,
                    "date" to exercise.date
                )
            )
    }

    // READ
    fun getAllExercises(): Task<QuerySnapshot> {
        return exerciseCollection.get()
    }

    // UPDATE
    fun updateExercise(exercise: ExerciseRecord): Task<Void> {
        return exerciseCollection
            .document(exercise.id.toString())
            .set(
                mapOf(
                    "id" to exercise.id,
                    "exerciseType" to exercise.exerciseType,
                    "durationMinutes" to exercise.durationMinutes,
                    "date" to exercise.date
                )
            )
    }

    // DELETE
    fun deleteExercise(id: Int): Task<Void> {
        return exerciseCollection
            .document(id.toString())
            .delete()
    }
}
