
package com.example.hilife

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val reminderType: String,

    val isEnabled: Boolean = true,

    val intervalHours: Long
)
