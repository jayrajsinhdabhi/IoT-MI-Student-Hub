package ca.sheridan.studenthub

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ca.sheridan.studenthub.databinding.CourseCardBinding

class CoursesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val list = RecyclerView(this)
        list.id = R.id.course_list
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = CourseAdapter(curriculum) { course ->
            startActivity(Intent(this, CourseDetailActivity::class.java).putExtra(COURSE_EXTRA, course))
        }
        setContentView(list)
    }
}

class CourseAdapter(
    private val courses: List<Course>,
    private val onClick: (Course) -> Unit
) : RecyclerView.Adapter<CourseAdapter.ViewHolder>() {
    class ViewHolder(val ui: CourseCardBinding) : RecyclerView.ViewHolder(ui.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return ViewHolder(CourseCardBinding.inflate(inflater, parent, false))
    }

    override fun getItemCount() = courses.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val course = courses[position]
        with(holder.ui) {
            courseTitle.text = course.title
            courseCode.text = course.code ?: "Open elective"
            standing.text = course.standing
            root.setOnClickListener { onClick(course) }
        }
    }
}
