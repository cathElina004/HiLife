
package com.example.hilife

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class ReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {

        val reminderType = inputData.getString("REMINDER_TYPE") ?: "Daily Habit"

        val channelId = "hilife_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "HiLife Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            val manager = applicationContext.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }

        val message = when (reminderType) {
            "Water" -> "Time to drink water!"
            "Exercise" -> "Time to stay active!"
            else -> "Remember your daily healthy habits!"
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            channelId
        )
            .setSmallIcon(applicationContext.applicationInfo.icon)
            .setContentTitle("HiLife Reminder")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext)
                .notify(reminderType.hashCode(), notification)
        } catch (e: SecurityException) {
            return Result.success()
        }

        return Result.success()
    }
}
