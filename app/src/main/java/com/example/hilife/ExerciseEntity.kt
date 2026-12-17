package com.example.hilife

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val exerciseType: String,

    val durationMinutes: Int,

    val date: String
)
