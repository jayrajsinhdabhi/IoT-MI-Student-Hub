package ca.sheridan.studenthub

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.profileStore by preferencesDataStore(name = "student_profile")

data class StudentProfile(val name: String?, val semester: Int?)
data class GradeBook(val degree: Boolean, val records: List<Grade>)

class StudentDataStoreManager(context: Context) {
    private val store = context.applicationContext.profileStore
    private val nameKey = stringPreferencesKey("student_name")
    private val semesterKey = intPreferencesKey("semester")
    private val profilesKey = stringPreferencesKey("ontario_tax_profiles_2026")

    val profile = store.data.map { StudentProfile(it[nameKey], it[semesterKey]) }
    val grades = store.data.map { GradeBook(it[degreeKey] ?: false, readGrades(it[gradeKey])) }

    suspend fun saveProfile(name: String, semester: Int) {
        store.edit { it[nameKey] = name; it[semesterKey] = semester }
    }

    suspend fun setDegree(degree: Boolean) { store.edit { it[degreeKey] = degree } }

    suspend fun saveGrade(grade: Grade) {
        store.edit {
            val records = readGrades(it[gradeKey])
            val index = records.indexOfFirst { row -> row.id == grade.id }
            if (index >= 0) records[index] = grade else records.add(grade)
            it[gradeKey] = encodeGrades(records)
        }
    }

    suspend fun deleteGrade(id: String) {
        store.edit { it[gradeKey] = encodeGrades(readGrades(it[gradeKey]).filterNot { row -> row.id == id }) }
    }

    suspend fun taxProfiles() = JSONObject(store.data.first()[profilesKey] ?: "{}")

    suspend fun writeTaxProfile(name: String, profile: JSONObject?) {
        store.edit {
            val profiles = JSONObject(it[profilesKey] ?: "{}")
            if (profile == null) profiles.remove(name) else profiles.put(name, profile)
            it[profilesKey] = profiles.toString()
        }
    }
}
