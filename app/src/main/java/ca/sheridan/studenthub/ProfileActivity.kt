package ca.sheridan.studenthub

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityProfileBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

class ProfileActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(ui.root)
        if (savedInstanceState == null) {
            ui.name.isEnabled = false
            ui.semester.isEnabled = false
            ui.save.isEnabled = false
            lifecycleScope.launch {
                try {
                    val profile = profileStore.data.first()
                    ui.name.setText(profile[studentNameKey].orEmpty())
                    ui.semester.setText(profile[semesterKey]?.toString().orEmpty())
                } catch (error: IOException) {
                    Toast.makeText(this@ProfileActivity, "Could not load profile", Toast.LENGTH_SHORT).show()
                } finally {
                    ui.name.isEnabled = true
                    ui.semester.isEnabled = true
                    ui.save.isEnabled = true
                }
            }
        }
        ui.save.setOnClickListener {
            val name = ui.name.text.toString().trim()
            val semester = ui.semester.text.toString().toIntOrNull()
            if (name.isEmpty()) {
                ui.name.error = "Enter your name"
                return@setOnClickListener
            }
            if (semester == null || semester < 1) {
                ui.semester.error = "Enter a positive semester number"
                return@setOnClickListener
            }
            ui.save.isEnabled = false
            lifecycleScope.launch {
                try {
                    profileStore.edit {
                        it[studentNameKey] = name
                        it[semesterKey] = semester
                    }
                    setResult(RESULT_OK)
                    finish()
                } catch (error: IOException) {
                    ui.save.isEnabled = true
                    Toast.makeText(this@ProfileActivity, "Save failed. Try again.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
