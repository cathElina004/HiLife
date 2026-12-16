package com.example.hilife

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReminderActivity : AppCompatActivity() {

    private lateinit var reminderDao: ReminderDao

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            val message = if (isGranted) {
                "Notification permission granted"
            } else {
                "Notification permission denied"
            }

            Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
            ).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminder)
        bindBottomBar(this, "reminder")

        reminderDao = ReminderDatabase.getDatabase(this).reminderDao()

        requestNotificationPermission()

        val switchWater = findViewById<SwitchCompat>(R.id.switchWater)
        val switchExercise = findViewById<SwitchCompat>(R.id.switchExercise)
        val switchHabit = findViewById<SwitchCompat>(R.id.switchHabit)

        lifecycleScope.launch {

            val reminders = withContext(Dispatchers.IO) {
                reminderDao.getAllRemindersOnce()
            }

            switchWater.isChecked =
                reminders.find { reminder ->
                    reminder.reminderType == "Water"
                }?.isEnabled ?: false

            switchExercise.isChecked =
                reminders.find { reminder ->
                    reminder.reminderType == "Exercise"
                }?.isEnabled ?: false

            switchHabit.isChecked =
                reminders.find { reminder ->
                    reminder.reminderType == "Daily Habit"
                }?.isEnabled ?: false

            setupReminderSwitch(switchWater, "Water", 2)
            setupReminderSwitch(switchExercise, "Exercise", 24)
            setupReminderSwitch(switchHabit, "Daily Habit", 24)

            reminders.filter { reminder ->
                reminder.isEnabled
            }.forEach { reminder ->

                ReminderScheduler.scheduleReminder(
                    this@ReminderActivity,
                    reminder.reminderType,
                    reminder.intervalHours
                )
            }
        }
    }

    private fun setupReminderSwitch(
        reminderSwitch: SwitchCompat,
        reminderType: String,
        intervalHours: Long
    ) {
        reminderSwitch.setOnCheckedChangeListener { _, isChecked ->

            lifecycleScope.launch {

                withContext(Dispatchers.IO) {

                    val existingReminder =
                        reminderDao.getReminderByType(reminderType)

                    if (existingReminder == null) {
                        reminderDao.insertReminder(
                            ReminderEntity(
                                reminderType = reminderType,
                                isEnabled = isChecked,
                                intervalHours = intervalHours
                            )
                        )
                    } else {
                        reminderDao.updateReminder(
                            existingReminder.copy(
                                isEnabled = isChecked,
                                intervalHours = intervalHours
                            )
                        )
                    }
                }

                if (isChecked) {
                    ReminderScheduler.scheduleReminder(
                        this@ReminderActivity,
                        reminderType,
                        intervalHours
                    )
                } else {
                    ReminderScheduler.cancelReminder(
                        this@ReminderActivity,
                        reminderType
                    )
                }

                val status = if (isChecked) "enabled" else "disabled"

                Toast.makeText(
                    this@ReminderActivity,
                    "$reminderType Reminder $status",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }
}