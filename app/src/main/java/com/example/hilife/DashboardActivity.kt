package com.example.hilife

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {

    private lateinit var dashboardManager: DashboardManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dashboardManager = DashboardManager()

        val tvWaterSummary = findViewById<TextView>(R.id.tvWaterSummary)
        val tvExerciseSummary = findViewById<TextView>(R.id.tvExerciseSummary)
        val tvWellnessSummary = findViewById<TextView>(R.id.tvWellnessSummary)

        val summary = dashboardManager.getDailySummary()
        tvWaterSummary.text = dashboardManager.formatWaterText(summary)
        tvExerciseSummary.text = dashboardManager.formatExerciseText(summary)
        tvWellnessSummary.text = dashboardManager.formatWellnessText(summary)

        findViewById<ImageButton>(R.id.btnWaterTracker).setOnClickListener {
            showSectionToast("Water Tracker")
        }

        findViewById<ImageButton>(R.id.btnExerciseTracker).setOnClickListener {
            val intent = Intent(this, ExerciseActivity::class.java)
            startActivity(intent)
        }

        findViewById<ImageButton>(R.id.btnProgress).setOnClickListener {
            val intent = Intent(this, ProgressActivity::class.java)
            startActivity(intent)
        }

        findViewById<ImageButton>(R.id.btnReminders).setOnClickListener {
            val intent = Intent(this, ReminderActivity::class.java)
            startActivity(intent)
        }

        findViewById<ImageButton>(R.id.btnNavHome).setOnClickListener {
            showSectionToast("Home")
        }

        findViewById<ImageButton>(R.id.btnNavJournal).setOnClickListener {
            showJournalOptionsDialog()
        }

        findViewById<ImageButton>(R.id.btnNavSettings).setOnClickListener {
            showSectionToast("Setting")
        }
    }

    private fun showJournalOptionsDialog() {
        val options = arrayOf("New Journal (+)", "Already Saved")
        AlertDialog.Builder(this)
            .setTitle("My Journal")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showSectionToast("New Journal (+)")
                    1 -> showSectionToast("Already Saved Journals")
                }
            }
            .show()
    }

    private fun showSectionToast(sectionName: String) {
        Toast.makeText(this, "Opening $sectionName", Toast.LENGTH_SHORT).show()
    }
}