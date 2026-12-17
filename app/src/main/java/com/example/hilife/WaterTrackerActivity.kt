package com.example.hilife

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.app.Activity
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import com.google.firebase.Timestamp
import java.util.TimeZone

class WaterTrackerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                WaterTrackerScreen()
            }
        }
    }
}
data class WaterRecord(
    val id: String,
    val time: String,
    val amount: Int
)

object HiLifeColors {
    val PrimaryPurple = Color(0xFF7C3AED)
    val SoftPurple = Color(0xFFA78BFA)
    val Lavender = Color(0xFFE9D5FF)
    val LightLavender = Color(0xFFF5F0FF)
    val White = Color(0xFFFFFFFF)
    val DeepPurple = Color(0xFF2E1065)
}
@Composable
fun WaterTrackerScreen() {

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    fun showError(message: String) {
        android.widget.Toast.makeText(
            context,
            message,
            android.widget.Toast.LENGTH_LONG
        ).show()
    }

    var totalWater by remember { mutableIntStateOf(0)
    }
    var saveMessage by remember { mutableStateOf("")
    }

    val dailyGoal = 2000

    val history = remember {
        mutableStateListOf<WaterRecord>()
    }
    val deletingIds = remember {
        mutableStateListOf<String>()
    }
    var editingRecord by remember {
        mutableStateOf<WaterRecord?>(null)
    }

    var editAmountText by remember {
        mutableStateOf("")
    }

    DisposableEffect(db) {

        val start = Calendar.getInstance(
            TimeZone.getTimeZone("Asia/Kuala_Lumpur")
        ).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val end = Calendar.getInstance(
            TimeZone.getTimeZone("Asia/Kuala_Lumpur")
        ).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val listener = db.collection("water_records")
            .whereGreaterThanOrEqualTo("time", Timestamp(start.time))
            .whereLessThan("time", Timestamp(end.time))
            .addSnapshotListener { snapshots, error ->

                if (error != null) {
                    showError(
                        "Failed to load water records: ${error.localizedMessage ?: "Please try again."}"
                    )
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    val records = snapshots.documents
                        .sortedByDescending {
                            it.getTimestamp("time")?.toDate()?.time ?: 0L
                        }
                        .mapNotNull { document ->

                            val amount = document.getLong("amount")?.toInt()
                                ?: return@mapNotNull null

                            val timestamp = document.getTimestamp("time")
                                ?: return@mapNotNull null

                            val time = SimpleDateFormat(
                                "hh:mm a",
                                Locale.getDefault()
                            ).format(timestamp.toDate())

                            WaterRecord(document.id, time, amount)
                        }

                    history.clear()
                    history.addAll(records)
                    totalWater = records.sumOf { it.amount }
                }
            }

        onDispose {
            listener.remove()
        }
    }

    val progress = (totalWater.toFloat() / dailyGoal)
        .coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "waterProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(
        label = "waveAnimation"
    )

    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 3000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HiLifeColors.LightLavender)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(HiLifeColors.LightLavender)
                    .clickable {

                        var currentContext = context

                        while (
                            currentContext is android.content.ContextWrapper &&
                            currentContext !is Activity
                        ) {
                            currentContext = currentContext.baseContext
                        }

                        (currentContext as? Activity)?.finish()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "←",
                    fontSize = 30.sp,
                    color = HiLifeColors.PrimaryPurple
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "HiLife \uD83D\uDCA7",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = HiLifeColors.PrimaryPurple
        )

        Text(
            text = "Water Tracker",
            fontSize = 18.sp,
            color = HiLifeColors.SoftPurple
        )

        Spacer(modifier = Modifier.height(25.dp))

        // Circular water progress
        Box(
            modifier = Modifier.size(300.dp),
            contentAlignment = Alignment.Center
        ) {

            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {

                val center = Offset(
                    size.width / 2,
                    size.height / 2
                )

                val radius = size.width / 2 - 15.dp.toPx()

                // Background circle
                drawCircle(
                    color = HiLifeColors.White,
                    radius = radius,
                    center = center
                )

                // Water inside the circle
                val circlePath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            center = center,
                            radius = radius
                        )
                    )
                }

                clipPath(circlePath) {

                    val waterHeight =
                        size.height * (1f - animatedProgress)

                    val waveY =
                        waterHeight +
                                kotlin.math.sin(
                                    waveOffset * Math.PI / 180
                                ).toFloat() * 8.dp.toPx()

                    val wavePath = Path().apply {

                        moveTo(0f, waveY)

                        cubicTo(
                            size.width * 0.25f,
                            waveY - 20.dp.toPx(),
                            size.width * 0.45f,
                            waveY + 20.dp.toPx(),
                            size.width * 0.65f,
                            waveY
                        )

                        cubicTo(
                            size.width * 0.8f,
                            waveY - 15.dp.toPx(),
                            size.width * 0.9f,
                            waveY + 15.dp.toPx(),
                            size.width,
                            waveY
                        )

                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }

                    drawPath(
                        path = wavePath,
                        color = HiLifeColors.Lavender
                    )
                }

                // Outer background progress circle
                drawArc(
                    color = HiLifeColors.White,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(
                        width = 12.dp.toPx()
                    ),
                    size = Size(
                        radius * 2,
                        radius * 2
                    ),
                    topLeft = Offset(
                        center.x - radius,
                        center.y - radius
                    )
                )

                // Outer progress arc
                drawArc(
                    color = HiLifeColors.SoftPurple,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(
                        width = 12.dp.toPx()
                    ),
                    size = Size(
                        radius * 2,
                        radius * 2
                    ),
                    topLeft = Offset(
                        center.x - radius,
                        center.y - radius
                    )
                )
            }

            // Text inside the circle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "$totalWater / $dailyGoal ml",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = HiLifeColors.DeepPurple
                )

                Text(
                    text = "Daily Drink Target",
                    fontSize = 16.sp,
                    color = HiLifeColors.DeepPurple
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = HiLifeColors.DeepPurple
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Circular Add Water button
        Surface(
            modifier = Modifier
                .size(90.dp)
                .clickable {

                    val time = SimpleDateFormat("hh:mm a", Locale.getDefault())
                        .format(System.currentTimeMillis())

                    val record = hashMapOf(
                        "amount" to 250,
                        "time" to Timestamp.now()
                    )

// Generate a document ID locally
                    val documentRef = db.collection("water_records").document()

// Update the screen immediately
                    totalWater += 250

                    history.add(
                        0,
                        WaterRecord(
                            documentRef.id,
                            time,
                            250
                        )
                    )

// Save to Firestore
                    documentRef.set(record)
                        .addOnFailureListener { e ->

                            // Roll back the local update if saving fails
                            val failedRecord = history.find {
                                it.id == documentRef.id
                            }

                            if (failedRecord != null) {
                                history.remove(failedRecord)
                                totalWater = history.sumOf { it.amount }
                            }

                            showError(
                                "Failed to save water record: ${e.localizedMessage ?: "Please try again."}"
                            )
                        }

                },
            shape = CircleShape,
            color = HiLifeColors.White,
            shadowElevation = 8.dp
        ) {

            Box(
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "\uD83E\uDD64",
                    fontSize = 35.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Add Water",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = HiLifeColors.DeepPurple
        )

        Text(
            text = "+250 ml",
            color = HiLifeColors.SoftPurple
        )

        Spacer(modifier = Modifier.height(25.dp))

        // Drink History
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = HiLifeColors.White
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "Today's Drink History",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = HiLifeColors.DeepPurple
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (history.isEmpty()) {

                    Text(
                        text = "No water records yet",
                        color = Color.Gray
                    )

                } else {

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 200.dp)
                    ) {

                        items(history) { record ->

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement =
                                    Arrangement.SpaceBetween,
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                Text(
                                    text = "\uD83D\uDD59 ${record.time}",
                                    fontSize = 16.sp
                                )

                                Text(
                                    text = "+${record.amount} ml",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HiLifeColors.DeepPurple
                                )

                                Text(
                                    text = "Edit",
                                    color = HiLifeColors.PrimaryPurple,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        editingRecord = record
                                        editAmountText = record.amount.toString()
                                    }
                                )

                                Text(
                                    text = "✕",
                                    color = Color.Red,
                                    fontSize = 20.sp,
                                    modifier = Modifier.clickable {

                                        db.collection("water_records")
                                            .document(record.id)
                                            .delete()
                                            .addOnFailureListener { e ->
                                                showError(
                                                    "Failed to delete water record: ${e.localizedMessage ?: "Please try again."}"
                                                )
                                            }
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = HiLifeColors.Lavender
                            )
                        }
                    }
                }
            }
        }

        // Edit Water Dialog
        if (editingRecord != null) {
            AlertDialog(
                onDismissRequest = {
                    editingRecord = null
                    editAmountText = ""
                },
                title = {
                    Text("Edit Water Intake")
                },
                text = {
                    OutlinedTextField(
                        value = editAmountText,
                        onValueChange = { editAmountText = it },
                        label = {
                            Text("Water amount (ml)")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                },

                confirmButton = {
                    TextButton(
                        onClick = {
                            val newAmount = editAmountText.toIntOrNull()

                            if (newAmount != null && newAmount > 0) {
                                val record = editingRecord

                                if (record != null) {
                                    db.collection("water_records")
                                        .document(record.id)
                                        .update("amount", newAmount)
                                        .addOnSuccessListener {

                                            val index = history.indexOfFirst {
                                                it.id == record.id
                                            }

                                            if (index != -1) {
                                                history[index] = record.copy(
                                                    amount = newAmount
                                                )
                                            }

                                            totalWater = history.sumOf {
                                                it.amount
                                            }

                                            editingRecord = null
                                            editAmountText = ""
                                        }
                                        .addOnFailureListener { e ->
                                            showError(
                                                "Failed to edit water record: ${e.localizedMessage ?: "Please try again."}"
                                            )
                                        }
                                }
                            }
                        }
                    ) {
                        Text("Save")
                    }
                },

                dismissButton = {
                    TextButton(
                        onClick = {
                            editingRecord = null
                            editAmountText = ""
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}