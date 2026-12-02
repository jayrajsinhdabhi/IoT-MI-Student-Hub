package ca.sheridan.studenthub

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityGpaBinding
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class GpaCalculatorActivity : ComponentActivity() {
    private val students by lazy { StudentDataStoreManager(this) }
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
                    students.setDegree(degree)
                } catch (error: IOException) {
                    ui.degree.isChecked = !degree
                    showError()
                }
            }
        }
        lifecycleScope.launch {
            try {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    students.grades.collect { book ->
                        val degree = book.degree
                        val records = book.records
                        ui.degree.isChecked = degree
                        val gpa = GpaCalculator.calculateGpa(records)
                        ui.summary.text = if (gpa == null) "GPA pending · No graded credits"
                            else "GPA $gpa / 4.00\n${GpaCalculator.standing(gpa, degree)}"
                        renderRecords(records)
                    }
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
        if (!(pending && mark.isBlank()) && !GpaCalculator.validMark(mark)) {
            ui.mark.error = "Enter 0–100 or a Sheridan grade such as A-"
            return
        }
        val id = editingId ?: UUID.randomUUID().toString()
        val grade = Grade(id, code, credits, mark, pending)
        ui.save.isEnabled = false
        lifecycleScope.launch {
            try {
                students.saveGrade(grade)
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
                        students.deleteGrade(grade.id)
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
