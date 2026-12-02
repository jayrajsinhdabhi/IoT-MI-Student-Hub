package ca.sheridan.studenthub

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import org.json.JSONArray
import org.json.JSONObject

val gradeKey = stringPreferencesKey("grade_attempts")
val degreeKey = booleanPreferencesKey("degree_program")

fun readGrades(json: String?): MutableList<Grade> {
    val items = JSONArray(json ?: "[]")
    return MutableList(items.length()) { index ->
        val item = items.getJSONObject(index)
        Grade(item.getString("id"), item.getString("code"), item.getString("credits").toBigDecimal(),
            item.getString("mark"), item.getBoolean("pending"))
    }
}

fun encodeGrades(records: List<Grade>): String {
    val array = JSONArray()
    records.forEach { record ->
        array.put(JSONObject().put("id", record.id).put("code", record.code)
            .put("credits", record.credits.toPlainString()).put("mark", record.mark)
            .put("pending", record.pending))
    }
    return array.toString()
}
