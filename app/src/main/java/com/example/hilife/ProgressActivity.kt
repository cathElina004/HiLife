package com.example.hilife

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate

class ProgressActivity : AppCompatActivity() {

    private val calculator = ProgressCalculator()

    private lateinit var loadingBar: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var errorText: TextView
    private lateinit var contentLayout: View
    private lateinit var todayText: TextView
    private lateinit var overallBar: ProgressBar
    private lateinit var weeklyText: TextView
    private lateinit var streakText: TextView
    private lateinit var dayList: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)

        loadingBar = findViewById(R.id.loadingBar)
        emptyText = findViewById(R.id.emptyText)
        errorText = findViewById(R.id.errorText)
        contentLayout = findViewById(R.id.contentLayout)
        todayText = findViewById(R.id.todayText)
        overallBar = findViewById(R.id.overallBar)
        weeklyText = findViewById(R.id.weeklyText)
        streakText = findViewById(R.id.streakText)
        dayList = findViewById(R.id.dayList)

        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }

        loadProgress()
    }

    override fun onResume() {
        super.onResume()
        // Refresh when coming back from the Water / Exercise screens
        if (::loadingBar.isInitialized) loadProgress()
    }

    private fun loadProgress() {
        render(ProgressState.Loading)
        try {
            val (water, exercise) = loadTotals()
            val state = calculator.buildState(LocalDate.now(), water, exercise)
            render(state)
        } catch (e: Exception) {
            render(ProgressState.Error("Could not load your progress. Please try again."))
        }
    }

    /**
     * TODO (Member 4): replace this placeholder with REAL data.
     * Sum each day's water (ml) and exercise (minutes) from your teammates'
     * ExerciseManager / water records. The data below is FICTIONAL, only so the screen runs.
     * If you read from Room, do it on a background thread.
     */
    private fun loadTotals(): Pair<Map<LocalDate, Int>, Map<LocalDate, Int>> {
        val today = LocalDate.now()
        val water = mapOf(
            today to 1500,
            today.minusDays(1) to 2000,
            today.minusDays(2) to 1200,
            today.minusDays(3) to 1800
        )
        val exercise = mapOf(
            today to 20,
            today.minusDays(1) to 35,
            today.minusDays(3) to 30
        )
        return Pair(water, exercise)
    }

    private fun render(state: ProgressState) {
        loadingBar.visibility = View.GONE
        emptyText.visibility = View.GONE
        errorText.visibility = View.GONE
        contentLayout.visibility = View.GONE

        when (state) {
            ProgressState.Loading -> loadingBar.visibility = View.VISIBLE

            ProgressState.Empty -> emptyText.visibility = View.VISIBLE

            is ProgressState.Error -> {
                errorText.text = state.message
                errorText.visibility = View.VISIBLE
            }

            is ProgressState.Success -> {
                contentLayout.visibility = View.VISIBLE
                val today = state.days.last()
                todayText.text = "Today: ${today.waterMl} ml water (${today.waterPercent}%), " +
                        "${today.exerciseMinutes} min exercise (${today.exercisePercent}%)"
                overallBar.progress = today.overallPercent
                weeklyText.text = "Weekly average: ${state.weeklyAveragePercent}%"
                streakText.text = "Streak: ${state.streakDays} day(s)"

                val rows = state.days.reversed().map {
                    "${it.date}\nWater ${it.waterPercent}%  •  Exercise ${it.exercisePercent}%  •  Overall ${it.overallPercent}%"
                }
                dayList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows)
            }
        }
    }
}