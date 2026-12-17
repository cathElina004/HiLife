package com.example.hilife

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {

    private lateinit var dashboardManager: DashboardManager
    private lateinit var journalManager: JournalManager
    private lateinit var tvExerciseSummary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dashboardManager = DashboardManager()
        journalManager = JournalManager(this)

        val tvWaterSummary = findViewById<TextView>(R.id.tvWaterSummary)
        tvExerciseSummary = findViewById(R.id.tvExerciseSummary)
        val tvWellnessSummary = findViewById<TextView>(R.id.tvWellnessSummary)

        val summary = dashboardManager.getDailySummary()
        tvWaterSummary.text = dashboardManager.formatWaterText(summary)
        tvExerciseSummary.text = dashboardManager.formatExerciseText(summary)
        tvWellnessSummary.text = dashboardManager.formatWellnessText(summary)

        refreshExerciseSummary()

        findViewById<ImageButton>(R.id.btnWaterTracker).setOnClickListener {
            val intent = Intent(this, WaterTrackerActivity::class.java)
            startActivity(intent)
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
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }

        findViewById<ImageButton>(R.id.btnNavJournal).setOnClickListener {
            journalManager.showJournalListDialog()
        }

        findViewById<ImageButton>(R.id.btnNavSettings).setOnClickListener {
            showSectionToast("Setting")
        }
    }

    override fun onResume() {
        super.onResume()
        refreshExerciseSummary()
    }

    private fun refreshExerciseSummary() {
        val prefs = getSharedPreferences("hilife_prefs", MODE_PRIVATE)
        val totalMinutes = prefs.getInt("exercise_total_minutes", 0)
        val targetMinutes = prefs.getInt("exercise_target_minutes", 30)

        tvExerciseSummary.text = ExerciseActivity.formatExerciseProgress(totalMinutes, targetMinutes)
    }

    private fun showSectionToast(sectionName: String) {
        Toast.makeText(this, "Opening $sectionName", Toast.LENGTH_SHORT).show()
    }
}