
package com.example.hilife

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun scheduleReminder(
        context: Context,
        reminderType: String,
        intervalHours: Long
    ) {
        val inputData = Data.Builder()
            .putString("REMINDER_TYPE", reminderType)
            .build()

        val workRequest =
            PeriodicWorkRequestBuilder<ReminderWorker>(
                intervalHours,
                TimeUnit.HOURS
            )
                .setInputData(inputData)
                .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "HiLife_$reminderType",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    fun cancelReminder(
        context: Context,
        reminderType: String
    ) {
        WorkManager.getInstance(context)
            .cancelUniqueWork("HiLife_$reminderType")
    }
}
