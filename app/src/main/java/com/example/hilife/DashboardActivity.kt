package com.example.hilife

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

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

        findViewById<Button>(R.id.btnWaterTracker).setOnClickListener {
            showSectionToast("Water Tracker")
        }

        findViewById<Button>(R.id.btnExerciseTracker).setOnClickListener {
            val intent = Intent(this, ExerciseActivity::class.java)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnProgress).setOnClickListener {
            showSectionToast("Progress Overview")
        }

        findViewById<Button>(R.id.btnReminders).setOnClickListener {
            val intent = Intent(this, ReminderActivity::class.java)
            startActivity(intent)
        }
    }

    private fun showSectionToast(sectionName: String) {
        Toast.makeText(this, "Opening $sectionName", Toast.LENGTH_SHORT).show()
    }
}