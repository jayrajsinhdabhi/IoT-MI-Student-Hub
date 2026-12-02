package ca.sheridan.studenthub

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import ca.sheridan.studenthub.databinding.ActivityCourseDetailBinding

class CourseDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        val course = intent.getSerializableExtra(COURSE_EXTRA) as? Course
        if (course == null) {
            finish()
            return
        }
        val ui = ActivityCourseDetailBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.courseTitle.text = course.title
        ui.courseCode.text = course.code ?: "Open elective"
        ui.standing.text = course.standing
        ui.description.text = course.description
        ui.prerequisites.text = course.prerequisites
        ui.program.setOnClickListener { openLink("https://www.sheridancollege.ca/programs/computer-engineering-technology") }
        ui.outline.setOnClickListener {
            val code = course.code
            val url = if (code == null) "https://www.sheridancollege.ca/programs/courses/course-outline-search"
                else "https://ulysses.sheridanc.on.ca/coutline/coutlineview.jsp?hide=true&term=1999&subjectCode=${code.take(4)}&courseCode=${code.drop(4)}"
            openLink(url)
        }
    }

    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(this, "A browser is required to open this link", Toast.LENGTH_SHORT).show()
        }
    }
}
