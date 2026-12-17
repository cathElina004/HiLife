package com.example.hilife

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

@SuppressLint("SetTextI18n")
class ProgressActivity : AppCompatActivity() {

    private val calculator = ProgressCalculator()
    private lateinit var exerciseManager: ExerciseManager
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // HiLife palette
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

        // Keep the page below the status bar, and let the lavender bottom bar reach the very bottom
        val pageContent = findViewById<View>(R.id.pageContent)
        val navWrapper = findViewById<View>(R.id.navWrapper)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootLayout)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            pageContent.setPadding(dp(16), bars.top + dp(16), dp(16), dp(16))
            navWrapper.setPadding(0, 0, 0, maxOf(bars.bottom, dp(NAV_EXTRA_BOTTOM_DP)))
            insets
        }

        // ExerciseManager now needs a Context (Member 3 updated it)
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

        // Backgrounds set in code, so no extra drawable files are needed
        weeklyCard.background = roundBg("#E9D5FF".toColorInt(), 24)
        val backButton = findViewById<View>(R.id.backButton)
        backButton.setOnClickListener { finish() }

        // Bottom bar navigation
        findViewById<View>(R.id.btnNavHome).setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }
        // Same behavior as the Dashboard's bottom bar
        findViewById<View>(R.id.btnNavJournal).setOnClickListener {
            JournalManager(this).showJournalListDialog()
        }
        findViewById<View>(R.id.btnNavSettings).setOnClickListener {
            Toast.makeText(this, "Opening Setting", Toast.LENGTH_SHORT).show()
        }
        pillWater.setOnClickListener { selectMetric(METRIC_WATER) }
        pillExercise.setOnClickListener { selectMetric(METRIC_EXERCISE) }
        pillOverall.setOnClickListener { selectMetric(METRIC_OVERALL) }
    }

    override fun onResume() {
        super.onResume()
        // Refresh when coming back from the Water / Exercise screens
        loadProgress()
    }

    private fun loadProgress() {
        render(ProgressState.Loading)
        lifecycleScope.launch {
            try {
                val records = exerciseManager.getAllExercises().first()
                val exercise = loadExerciseTotals(records)
                val water = loadWaterTotalsFromFirestore()
                val state = calculator.buildState(LocalDate.now(), water, exercise)
                render(state)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ProgressActivity", "Failed to load progress", e)
                render(ProgressState.Error("Could not load your progress. Please try again."))
            }
        }
    }

    private fun loadExerciseTotals(records: List<ExerciseRecord>): Map<LocalDate, Int> {
        return records
            .groupBy { LocalDate.parse(it.date) }
            .mapValues { entry -> entry.value.sumOf { it.durationMinutes } }
    }

    private suspend fun fetchWaterSnapshot(): QuerySnapshot =
        suspendCancellableCoroutine { continuation ->
            val tz = TimeZone.getTimeZone("Asia/Kuala_Lumpur")

            val startCal = Calendar.getInstance(tz).apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 7)
            }

            db.collection("water_records")
                .whereGreaterThanOrEqualTo("time", Timestamp(startCal.time))
                .whereLessThan("time", Timestamp(endCal.time))
                .get()
                .addOnSuccessListener { snapshot ->
                    if (continuation.isActive) continuation.resume(snapshot)
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resumeWithException(e)
                }
        }

    private suspend fun loadWaterTotalsFromFirestore(): Map<LocalDate, Int> {
        val zone = ZoneId.of("Asia/Kuala_Lumpur")
        val snapshot = fetchWaterSnapshot()
        val totals = mutableMapOf<LocalDate, Int>()

        for (doc in snapshot.documents) {
            val amount = doc.getLong("amount")?.toInt() ?: continue
            val ts = doc.getTimestamp("time") ?: continue
            val date = ts.toDate().toInstant().atZone(zone).toLocalDate()
            totals[date] = (totals[date] ?: 0) + amount
        }
        return totals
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
                val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekDates = (0L..6L).map { monday.plusDays(it) }
                val byDate = state.days.associateBy { it.date }
                days = weekDates.map { date ->
                    byDate[date] ?: DailyProgress(
                        date = date,
                        waterMl = 0,
                        exerciseMinutes = 0,
                        waterPercent = 0,
                        exercisePercent = 0,
                        overallPercent = 0
                    )
                }
                weeklyText.text = "${state.weeklyAveragePercent}%"
                streakText.text = "${state.streakDays} day(s)"
                buildWeekRow()
                selectMetric(selectedMetric)
            }
        }
    }

    /** Row of 7 circles (Mon–Sun): tick = overall progress of 50% or more that day. */
    private fun buildWeekRow() {
        weekRow.removeAllViews()
        val today = LocalDate.now()
        days.forEach { day ->
            val isToday = day.date == today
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

    /** Water / Exercise / Overall switch above the chart. */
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
        // Extra space under the bottom bar: 0 = same look as the Dashboard, 16 = icons lifted above the gesture line
        private const val NAV_EXTRA_BOTTOM_DP = 0
        private const val METRIC_WATER = 0
        private const val METRIC_EXERCISE = 1
        private const val METRIC_OVERALL = 2
    }
}

/** Simple bar chart (0-100%) drawn with Canvas, so no extra library is needed. */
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

    /** Each pair = (label under the bar, value from 0 to 100). */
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

        // Grid lines and the 0-100 axis labels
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

            // Light track behind each bar
            rect.set(cx - barWidth / 2, top, cx + barWidth / 2, bottom)
            canvas.drawRoundRect(rect, radius, radius, trackPaint)

            // The value bar
            val barHeight = chartHeight * value.coerceIn(0, 100) / 100f
            if (barHeight > 0f) {
                rect.set(cx - barWidth / 2, bottom - barHeight, cx + barWidth / 2, bottom)
                canvas.drawRoundRect(rect, radius, radius, barPaint)
            }

            canvas.drawText(label, cx, bottom + 16f * density, labelPaint)
        }
    }
}