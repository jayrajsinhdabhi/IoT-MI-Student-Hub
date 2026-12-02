package ca.sheridan.studenthub

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.profileStore by preferencesDataStore(name = "student_profile")
val studentNameKey = stringPreferencesKey("student_name")
val semesterKey = intPreferencesKey("semester")
