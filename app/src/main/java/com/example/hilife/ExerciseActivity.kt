package com.example.hilife

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ExerciseActivity : AppCompatActivity() {

    private val exerciseManager = ExerciseManager()
    private var editingId: Int? = null

    private lateinit var spinner: Spinner
    private lateinit var duration: EditText
    private lateinit var date: EditText
    private lateinit var saveButton: Button
    private lateinit var recordsLayout: LinearLayout

    private val exerciseTypes = listOf(
        "Walking", "Cycling", "Stretching"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise)

        bindBottomBar(this, "exercise")

        spinner = findViewById(R.id.spExerciseType)
        duration = findViewById(R.id.etDuration)
        date = findViewById(R.id.etExerciseDate)
        saveButton = findViewById(R.id.btnSaveExercise)
        recordsLayout = findViewById(R.id.layoutExerciseRecords)

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            exerciseTypes
        )

        saveButton.setOnClickListener {
            saveExercise()
        }

        displayRecords()
    }

    private fun saveExercise() {
        val selectedType = spinner.selectedItem.toString()
        val minutes = duration.text.toString().toIntOrNull()
        val selectedDate = date.text.toString().trim()

        if (minutes == null) {
            Toast.makeText(
                this, "Enter a valid duration",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val success = if (editingId == null) {
            exerciseManager.addExercise(
                selectedType, minutes, selectedDate
            )
        } else {
            exerciseManager.updateExercise(
                editingId!!, selectedType, minutes, selectedDate
            )
        }

        if (success) {
            val message = if (editingId == null) {
                "Exercise added successfully"
            } else {
                "Exercise updated successfully"
            }

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            clearForm()
            displayRecords()
        } else {
            Toast.makeText(
                this,
                "Please check your exercise details and date",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun displayRecords() {
        recordsLayout.removeAllViews()

        for (record in exerciseManager.getAllExercises()) {

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(4, 8, 4, 8)

            val textView = TextView(this)
            textView.text =
                "${record.exerciseType} - ${record.durationMinutes} minutes (${record.date})"
            textView.textSize = 14f

            val textParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            row.addView(textView, textParams)

            val editButton = Button(this)
            editButton.text = "Edit"
            editButton.setOnClickListener {
                editingId = record.id
                spinner.setSelection(
                    exerciseTypes.indexOf(record.exerciseType).coerceAtLeast(0)
                )
                duration.setText(record.durationMinutes.toString())
                date.setText(record.date)
                saveButton.text = "Update Exercise"
            }

            row.addView(editButton)

            val deleteButton = Button(this)
            deleteButton.text = "Delete"
            deleteButton.setOnClickListener {
                exerciseManager.deleteExercise(record.id)
                if (editingId == record.id) {
                    clearForm()
                }
                displayRecords()
                Toast.makeText(
                    this, "Exercise deleted",
                    Toast.LENGTH_SHORT
                ).show()
            }

            row.addView(deleteButton)
            recordsLayout.addView(row)
        }
    }

    private fun clearForm() {
        duration.text.clear()
        date.text.clear()
        editingId = null
        saveButton.text = "Add Exercise"
    }
}