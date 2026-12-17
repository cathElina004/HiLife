
package com.example.hilife

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.core.content.edit
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExerciseActivity : AppCompatActivity() {

    private lateinit var exerciseManager: ExerciseManager
    private lateinit var firestoreManager: ExerciseFirestoreManager

    private val dailyTargetMinutes = 30
    private var editingId: Int? = null

    private lateinit var spinner: Spinner
    private lateinit var npHours: NumberPicker
    private lateinit var npMinutes: NumberPicker
    private lateinit var date: EditText
    private lateinit var saveButton: Button
    private lateinit var recordsLayout: LinearLayout

    private val exerciseTypes = listOf(
        "Walking", "Cycling", "Stretching"
    )

    private var currentRecords = emptyList<ExerciseRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise)

        exerciseManager = ExerciseManager(this)
        firestoreManager = ExerciseFirestoreManager()

        bindBottomBar(this, "exercise")

        spinner = findViewById(R.id.spExerciseType)
        npHours = findViewById(R.id.npHours)
        npMinutes = findViewById(R.id.npMinutes)
        date = findViewById(R.id.etExerciseDate)
        saveButton = findViewById(R.id.btnSaveExercise)
        recordsLayout = findViewById(R.id.layoutExerciseRecords)

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            exerciseTypes
        )

        setupPickers()
        setTodayDate()

        saveButton.setOnClickListener {
            saveExercise()
        }

        observeExercises()
    }

    private fun setupPickers() {
        npHours.minValue = 0
        npHours.maxValue = 23
        npHours.value = 0
        npHours.wrapSelectorWheel = true
        npHours.setFormatter { value ->
            String.format(Locale.getDefault(), "%02d", value)
        }

        npMinutes.minValue = 0
        npMinutes.maxValue = 59
        npMinutes.value = 30
        npMinutes.wrapSelectorWheel = true
        npMinutes.setFormatter { value ->
            String.format(Locale.getDefault(), "%02d", value)
        }
    }

    private fun setTodayDate() {
        val today = SimpleDateFormat(
            "yyyy-MM-dd", Locale.US
        ).format(Date())

        date.setText(today)
    }

    // READ: Observe Room records

    // READ: Load Firestore data and observe Room records
    private fun observeExercises() {
        lifecycleScope.launch {
            try {
                // Migrate old records first
                exerciseManager.migrateLegacyDataOnce()

                // READ from Firestore
                firestoreManager.getAllExercises()
                    .addOnSuccessListener { snapshot ->
                        android.util.Log.d(
                            "ExerciseFirestore",
                            "Firestore READ SUCCESS: ${snapshot.size()} records found"
                        )
                        lifecycleScope.launch {
                            for (document in snapshot.documents) {

                                val id = document.getLong("id")?.toInt()
                                    ?: document.id.toIntOrNull()
                                    ?: continue

                                val type = document.getString("exerciseType")
                                    ?: continue

                                val duration = document.getLong("durationMinutes")?.toInt()
                                    ?: continue

                                val recordDate = document.getString("date")
                                    ?: continue

                                val remoteRecord = ExerciseRecord(
                                    id = id,
                                    exerciseType = type,
                                    durationMinutes = duration,
                                    date = recordDate
                                )

                                // Save Firestore record into Room
                                exerciseManager.saveRemoteExercise(remoteRecord)
                            }
                        }
                    }
                    .addOnFailureListener { error ->
                        android.util.Log.e(
                            "ExerciseFirestore",
                            "Failed to read exercises: ${error.message}",
                            error
                        )

                        Toast.makeText(
                            this@ExerciseActivity,
                            "Unable to load cloud exercise records",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                // Continue observing Room
                exerciseManager.getAllExercises().collect { records ->
                    currentRecords = records
                    displayRecords(records)
                    updateExerciseProgressDisplay(records)
                }

            } catch (e: Exception) {
                android.util.Log.e(
                    "ExerciseActivity",
                    "Unable to load exercise records",
                    e
                )

                Toast.makeText(
                    this@ExerciseActivity,
                    "Unable to load exercise records",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }


    // CREATE and UPDATE
    private fun saveExercise() {
        val selectedType = spinner.selectedItem.toString()

        val totalMinutes =
            (npHours.value * 60) + npMinutes.value

        val selectedDate = date.text.toString().trim()

        if (totalMinutes <= 0) {
            Toast.makeText(
                this,
                "Enter a valid duration",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        lifecycleScope.launch {
            try {
                val currentEditingId = editingId

                if (currentEditingId == null) {

                    // Save to Room first
                    val savedRecord =
                        exerciseManager.addExerciseAndGetRecord(
                            selectedType,
                            totalMinutes,
                            selectedDate
                        )

                    if (savedRecord != null) {

                        // Sync new record to Firestore
                        firestoreManager.addExercise(savedRecord)
                            .addOnFailureListener { e ->
                                android.util.Log.e(
                                    "ExerciseFirestore",
                                    "Firebase sync failed: ${e.message}",
                                    e
                                )

                                Toast.makeText(
                                    this@ExerciseActivity,
                                    "Firebase error: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }

                        Toast.makeText(
                            this@ExerciseActivity,
                            "Exercise added successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        clearForm()

                    } else {
                        Toast.makeText(
                            this@ExerciseActivity,
                            "Please check your exercise details and date",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {

                    // Update Room first
                    val success = exerciseManager.updateExercise(
                        currentEditingId,
                        selectedType,
                        totalMinutes,
                        selectedDate
                    )

                    if (success) {

                        val updatedRecord = ExerciseRecord(
                            id = currentEditingId,
                            exerciseType = selectedType,
                            durationMinutes = totalMinutes,
                            date = selectedDate
                        )

                        // Sync updated record to Firestore
                        firestoreManager.updateExercise(updatedRecord)
                            .addOnFailureListener {
                                Toast.makeText(
                                    this@ExerciseActivity,
                                    "Updated locally, but Firebase sync failed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }

                        Toast.makeText(
                            this@ExerciseActivity,
                            "Exercise updated successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        clearForm()

                    } else {
                        Toast.makeText(
                            this@ExerciseActivity,
                            "Unable to update exercise",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@ExerciseActivity,
                    "Unable to save exercise",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // READ and display records
    private fun displayRecords(records: List<ExerciseRecord>) {
        recordsLayout.removeAllViews()

        for (record in records) {
            val id = record.id
            val exerciseType = record.exerciseType
            val durationMinutes = record.durationMinutes
            val recordDate = record.date

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(4, 8, 4, 8)

            val textView = TextView(this)
            textView.text = getString(
                R.string.exercise_record_item,
                exerciseType,
                durationMinutes,
                recordDate
            )
            textView.textSize = 14f

            val textParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )

            row.addView(textView, textParams)

            // EDIT button
            val editButton = Button(this)
            editButton.text = getString(R.string.edit_button)

            editButton.setOnClickListener {
                editingId = id

                spinner.setSelection(
                    exerciseTypes.indexOf(exerciseType).coerceAtLeast(0)
                )

                npHours.value =
                    (durationMinutes / 60).coerceIn(0, 23)

                npMinutes.value =
                    (durationMinutes % 60).coerceIn(0, 59)

                date.setText(recordDate)
                saveButton.text = getString(R.string.update_exercise)
            }

            row.addView(editButton)

            // DELETE button
            val deleteButton = Button(this)
            deleteButton.text = "Delete"

            deleteButton.setOnClickListener {
                lifecycleScope.launch {
                    try {
                        val deleted =
                        exerciseManager.deleteExercise(id)

                        if (deleted) {
                            firestoreManager.deleteExercise(id)
                                .addOnFailureListener {
                                    Toast.makeText(
                                        this@ExerciseActivity,
                                        "Deleted locally, but Firebase delete failed",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                            if (editingId == id) {
                                clearForm()
                            }

                            Toast.makeText(
                                this@ExerciseActivity,
                                getString(R.string.exercise_deleted),
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ExerciseActivity,
                            "Unable to delete exercise",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            row.addView(deleteButton)
            recordsLayout.addView(row)
        }
    }

    // Update exercise progress
    private fun updateExerciseProgressDisplay(
        records: List<ExerciseRecord>
    ) {
        val totalMinutes = records.sumOf {
            it.durationMinutes
        }

        getSharedPreferences(
            "hilife_prefs",
            MODE_PRIVATE
        ).edit {
            putInt("exercise_total_minutes", totalMinutes)
            putInt("exercise_target_minutes", dailyTargetMinutes)
        }
    }

    // Clear form
    private fun clearForm() {
        npHours.value = 0
        npMinutes.value = 30

        setTodayDate()

        editingId = null
        saveButton.text = getString(R.string.add_exercise)
    }

    companion object {
        fun formatExerciseProgress(
            totalMinutes: Int,
            targetMinutes: Int = 30
        ): String {
            return if (totalMinutes <= 0) {
                "No Progress/$targetMinutes Minutes"
            } else {
                "$totalMinutes/$targetMinutes Minutes"
            }
        }
    }
}
