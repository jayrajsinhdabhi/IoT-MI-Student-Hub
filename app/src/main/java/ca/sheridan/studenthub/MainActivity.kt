package ca.sheridan.studenthub

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

class MainActivity : ComponentActivity() {
    private val students by lazy { StudentDataStoreManager(this) }
    private lateinit var ui: ActivityMainBinding
    private var needsProfile = true
    private var editing = false
    private val editor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        editing = false
        if (it.resultCode == RESULT_OK) loadProfile()
        else if (needsProfile) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        editing = savedInstanceState?.getBoolean("editing") ?: false
        needsProfile = savedInstanceState?.getBoolean("needsProfile") ?: true
        ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.tax.setOnClickListener { startActivity(Intent(this, TaxCalculatorActivity::class.java)) }
        ui.weather.setOnClickListener { startActivity(Intent(this, CampusWeatherActivity::class.java)) }
        ui.gpa.setOnClickListener { startActivity(Intent(this, GpaCalculatorActivity::class.java)) }
        ui.courses.setOnClickListener { startActivity(Intent(this, CoursesActivity::class.java)) }
        ui.profile.setOnClickListener { openProfile() }
        ui.studentCentre.setOnClickListener { openPage("https://campus.sheridancollege.ca/") }
        ui.slate.setOnClickListener { openPage("https://slate.sheridancollege.ca/") }
        ui.library.setOnClickListener { openPage("https://library.sheridancollege.ca/") }
        loadProfile()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("editing", editing)
        outState.putBoolean("needsProfile", needsProfile)
    }

    private fun loadProfile() = lifecycleScope.launch {
        try {
            val profile = students.profile.first()
            val name = profile.name
            val semester = profile.semester
            needsProfile = name.isNullOrBlank() || semester == null
            if (needsProfile) openProfile()
            else {
                ui.studentName.text = name
                ui.semester.text = "Semester $semester"
            }
        } catch (error: IOException) {
            Toast.makeText(this@MainActivity, "Could not read student profile", Toast.LENGTH_LONG).show()
        }
    }

    private fun openProfile() {
        if (editing) return
        editing = true
        editor.launch(Intent(this, ProfileActivity::class.java))
    }

    private fun openPage(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(this, "Install a browser to open this link", Toast.LENGTH_SHORT).show()
        }
    }
}
