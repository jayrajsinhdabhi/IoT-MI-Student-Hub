package ca.sheridan.studenthub

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityGpaBinding
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class GpaCalculatorActivity : ComponentActivity() {
    private lateinit var ui: ActivityGpaBinding
    private var editingId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityGpaBinding.inflate(layoutInflater)
        setContentView(ui.root)
        editingId = savedInstanceState?.getString("editingId")
        updateFormTitle()
        ui.cancel.setOnClickListener { clearForm() }
        ui.save.setOnClickListener { saveGrade() }
        ui.degree.setOnClickListener {
            val degree = ui.degree.isChecked
            lifecycleScope.launch {
                try {
                    profileStore.edit { it[degreeKey] = degree }
                } catch (error: IOException) {
                    ui.degree.isChecked = !degree
                    showError()
                }
            }
        }
        lifecycleScope.launch {
            try {
                profileStore.data.collect { preferences ->
                    val degree = preferences[degreeKey] ?: false
                    val records = readGrades(preferences[gradeKey])
                    ui.degree.isChecked = degree
                    val gpa = calculateGpa(records)
                    ui.summary.text = if (gpa == null) "GPA pending · No graded credits"
                        else "GPA $gpa / 4.00\n${standing(gpa, degree)}"
                    renderRecords(records)
                }
            } catch (error: IOException) { showError() }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("editingId", editingId)
        super.onSaveInstanceState(outState)
    }

    private fun saveGrade() {
        val code = ui.code.text.toString().uppercase().filterNot(Char::isWhitespace)
        val credits = ui.credits.text.toString().trim().toBigDecimalOrNull()
        val mark = ui.mark.text.toString().trim().uppercase()
        val pending = ui.pending.isChecked
        if (code.isBlank()) { ui.code.error = "Enter a course code"; return }
        if (credits == null || credits.signum() <= 0) { ui.credits.error = "Enter credits above zero"; return }
        if (!(pending && mark.isBlank()) && !validMark(mark)) {
            ui.mark.error = "Enter 0–100 or a Sheridan grade such as A-"
            return
        }
        val id = editingId ?: UUID.randomUUID().toString()
        val grade = Grade(id, code, credits, mark, pending)
        ui.save.isEnabled = false
        lifecycleScope.launch {
            try {
                profileStore.edit {
                    val records = readGrades(it[gradeKey])
                    val index = records.indexOfFirst { row -> row.id == id }
                    if (index >= 0) records[index] = grade else records.add(grade)
                    it[gradeKey] = encodeGrades(records)
                }
                clearForm()
            } catch (error: IOException) { showError() }
            finally { ui.save.isEnabled = true }
        }
    }

    private fun renderRecords(records: List<Grade>) {
        ui.records.removeAllViews()
        for (grade in records) {
            ui.records.addView(TextView(this).apply {
                val status = if (grade.pending) "In progress" else "Completed"
                text = "${grade.code} · ${grade.credits} credits · $status  ${grade.mark}"
            })
            val actions = LinearLayout(this)
            actions.addView(Button(this).apply {
                text = "Edit"
                contentDescription = "Edit ${grade.code} attempt"
                setOnClickListener {
                    editingId = grade.id
                    ui.code.setText(grade.code)
                    ui.credits.setText(grade.credits.toPlainString())
                    ui.mark.setText(grade.mark)
                    ui.pending.isChecked = grade.pending
                    updateFormTitle()
                    ui.code.requestFocus()
                    ui.root.smoothScrollTo(0, 0)
                }
            })
            actions.addView(Button(this).apply {
                text = "Delete"
                contentDescription = "Delete ${grade.code} attempt"
                setOnClickListener { confirmDelete(grade) }
            })
            ui.records.addView(actions)
        }
    }

    private fun confirmDelete(grade: Grade) {
        AlertDialog.Builder(this).setMessage("Delete this ${grade.code} attempt?")
            .setNegativeButton("Cancel", null).setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        profileStore.edit {
                            it[gradeKey] = encodeGrades(readGrades(it[gradeKey]).filterNot { row -> row.id == grade.id })
                        }
                        if (editingId == grade.id) clearForm()
                    } catch (error: IOException) { showError() }
                }
            }.show()
    }

    private fun clearForm() {
        editingId = null
        ui.code.text.clear()
        ui.credits.text.clear()
        ui.mark.text.clear()
        ui.pending.isChecked = false
        updateFormTitle()
    }

    private fun updateFormTitle() {
        ui.formTitle.text = if (editingId == null) "Add course attempt" else "Edit course attempt"
        ui.cancel.visibility = if (editingId == null) View.GONE else View.VISIBLE
    }

    private fun showError() {
        Toast.makeText(this, "Could not access saved grades. Try again.", Toast.LENGTH_LONG).show()
    }
}
