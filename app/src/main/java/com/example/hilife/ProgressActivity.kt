package com.example.hilife

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class DailyTotals(
    val water: Map<LocalDate, Int>,
    val exercise: Map<LocalDate, Int>
)

@SuppressLint("SetTextI18n")
class ProgressActivity : AppCompatActivity() {

    private val calculator = ProgressCalculator()
    private lateinit var exerciseManager: ExerciseManager

    private val deepPurple = "#2E1065".toColorInt()
    private val primaryPurple = "#7C3AED".toColorInt()
    private val softPurple = "#A78BFA".toColorInt()
    private val lightLavender = "#F5F0FF".toColorInt()

    private lateinit var loadingBar: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var errorText: TextView
    private lateinit var contentLayout: View
    private lateinit var pillWater: TextView
    private lateinit var pillExercise: TextView
    private lateinit var pillOverall: TextView
    private lateinit var weeklyCard: View
    private lateinit var weekRow: LinearLayout
    private lateinit var progressChart: ProgressBarChartView
    private lateinit var weeklyText: TextView
    private lateinit var streakText: TextView

    private var days: List<DailyProgress> = emptyList()
    private var selectedMetric = METRIC_OVERALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)

        exerciseManager = ExerciseManager(this)

        loadingBar = findViewById(R.id.loadingBar)
        emptyText = findViewById(R.id.emptyText)
        errorText = findViewById(R.id.errorText)
        contentLayout = findViewById(R.id.contentLayout)
        pillWater = findViewById(R.id.pillWater)
        pillExercise = findViewById(R.id.pillExercise)
        pillOverall = findViewById(R.id.pillOverall)
        weeklyCard = findViewById(R.id.weeklyCard)
        weekRow = findViewById(R.id.weekRow)
        progressChart = findViewById(R.id.progressChart)
        weeklyText = findViewById(R.id.weeklyText)
        streakText = findViewById(R.id.streakText)

        weeklyCard.background = roundBg("#E9D5FF".toColorInt(), 24)
        findViewById<View>(R.id.backButton).setOnClickListener { finish() }
        pillWater.setOnClickListener { selectMetric(METRIC_WATER) }
        pillExercise.setOnClickListener { selectMetric(METRIC_EXERCISE) }
        pillOverall.setOnClickListener { selectMetric(METRIC_OVERALL) }

    }

    override fun onResume() {
        super.onResume()
        if (::loadingBar.isInitialized) {
            loadProgress()
        }
    }
    private fun loadProgress() {
        lifecycleScope.launch {
            render(ProgressState.Loading)

            try {
                exerciseManager.migrateLegacyDataOnce()

                val totals = loadTotals()
                val state = calculator.buildState(
                    LocalDate.now(),
                    totals.water,
                    totals.exercise
                )

                render(state)

            } catch (e: Exception) {
                Log.e("ProgressActivity", "Failed to load progress", e)
                render(
                    ProgressState.Error(
                        "Could not load your progress. Please try again."
                    )
                )
            }
        }
    }

    private suspend fun loadTotals(): DailyTotals {

        val exerciseRecords = exerciseManager
            .getAllExercises()
            .first()

        val exerciseTotals: Map<LocalDate, Int> =
            exerciseRecords
                .groupBy { LocalDate.parse(it.date) }
                .mapValues { entry ->
                    entry.value.sumOf { it.durationMinutes }
                }

        val waterTotals: Map<LocalDate, Int> = emptyMap()

        return DailyTotals(
            water = waterTotals,
            exercise = exerciseTotals
        )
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
                days = state.days
                weeklyText.text = "${state.weeklyAveragePercent}%"
                streakText.text = "${state.streakDays} day(s)"
                buildWeekRow()
                selectMetric(selectedMetric)
            }
        }
    }

    private fun buildWeekRow() {
        weekRow.removeAllViews()
        days.forEachIndexed { index, day ->
            val isToday = index == days.lastIndex
            val met = day.overallPercent >= 50

            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val circle = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                gravity = Gravity.CENTER
                textSize = 14f
                when {
                    isToday -> {
                        background = oval(primaryPurple)
                        text = if (met) "✓" else "•"
                        setTextColor(Color.WHITE)
                    }
                    met -> {
                        background = oval(Color.WHITE)
                        text = "✓"
                        setTextColor(primaryPurple)
                    }
                    else -> {
                        background = oval(lightLavender)
                        text = ""
                    }
                }
            }

            val label = TextView(this).apply {
                text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                textSize = 12f
                setTextColor(deepPurple)
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            }

            column.addView(circle)
            column.addView(label)
            weekRow.addView(column)
        }
    }

    private fun selectMetric(metric: Int) {
        selectedMetric = metric
        stylePill(pillWater, metric == METRIC_WATER)
        stylePill(pillExercise, metric == METRIC_EXERCISE)
        stylePill(pillOverall, metric == METRIC_OVERALL)

        val chartData = days.map { day ->
            val label = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            val value = when (metric) {
                METRIC_WATER -> day.waterPercent
                METRIC_EXERCISE -> day.exercisePercent
                else -> day.overallPercent
            }
            Pair(label, value)
        }
        progressChart.setData(chartData)
    }

    private fun stylePill(pill: TextView, selected: Boolean) {
        if (selected) {
            pill.background = roundBg(softPurple, 20)
            pill.setTextColor(Color.WHITE)
            pill.setTypeface(null, Typeface.BOLD)
        } else {
            pill.background = null
            pill.setTextColor(deepPurple)
            pill.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun oval(color: Int, strokeColor: Int? = null): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        if (strokeColor != null) setStroke(dp(1), strokeColor)
    }

    private fun roundBg(color: Int, radiusDp: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    companion object {
        private const val METRIC_WATER = 0
        private const val METRIC_EXERCISE = 1
        private const val METRIC_OVERALL = 2
    }
}

class ProgressBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var data: List<Pair<String, Int>> = emptyList()
    private val density = resources.displayMetrics.density
    private val rect = RectF()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#A78BFA".toColorInt()
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#F5F0FF".toColorInt()
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#E9D5FF".toColorInt()
        strokeWidth = density
        style = Paint.Style.STROKE
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#2E1065".toColorInt()
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
    }
    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#2E1065".toColorInt()
        textSize = sp(10f)
        textAlign = Paint.Align.RIGHT
    }

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    fun setData(newData: List<Pair<String, Int>>) {
        data = newData
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = 34f * density
        val right = width - 8f * density
        val top = 8f * density
        val bottom = height - 24f * density
        val chartHeight = bottom - top

        for (v in listOf(0, 25, 50, 75, 100)) {
            val y = bottom - chartHeight * v / 100f
            canvas.drawLine(left, y, right, y, gridPaint)
            canvas.drawText(v.toString(), left - 6f * density, y + 4f * density, axisPaint)
        }

        if (data.isEmpty()) return

        val slot = (right - left) / data.size
        val barWidth = slot * 0.5f
        val radius = barWidth / 3f

        data.forEachIndexed { i, (label, value) ->
            val cx = left + slot * (i + 0.5f)

            rect.set(cx - barWidth / 2, top, cx + barWidth / 2, bottom)
            canvas.drawRoundRect(rect, radius, radius, trackPaint)

            val barHeight = chartHeight * value.coerceIn(0, 100) / 100f
            if (barHeight > 0f) {
                rect.set(cx - barWidth / 2, bottom - barHeight, cx + barWidth / 2, bottom)
                canvas.drawRoundRect(rect, radius, radius, barPaint)
            }

            canvas.drawText(label, cx, bottom + 16f * density, labelPaint)
        }
    }
}