package com.schoolmate.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

data class AppSettings(
    val lessonRemindersEnabled: Boolean = true,
    val lessonLeadMinutes: Int = 10,
    val homeworkRemindersEnabled: Boolean = true,
    val homeworkHour: Int = 18,
    val homeworkMinute: Int = 0,
    /** Режим каникул: нет уведомлений, таймера и расписания в виджетах. */
    val vacationMode: Boolean = false
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val lessonEnabled = booleanPreferencesKey("lesson_reminders_enabled")
        val lessonLead = intPreferencesKey("lesson_lead_minutes")
        val hwEnabled = booleanPreferencesKey("homework_reminders_enabled")
        val hwHour = intPreferencesKey("homework_hour")
        val hwMinute = intPreferencesKey("homework_minute")
        val vacation = booleanPreferencesKey("vacation_mode")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val d = AppSettings()
            AppSettings(
                lessonRemindersEnabled = p[Keys.lessonEnabled] ?: d.lessonRemindersEnabled,
                lessonLeadMinutes = p[Keys.lessonLead] ?: d.lessonLeadMinutes,
                homeworkRemindersEnabled = p[Keys.hwEnabled] ?: d.homeworkRemindersEnabled,
                homeworkHour = p[Keys.hwHour] ?: d.homeworkHour,
                homeworkMinute = p[Keys.hwMinute] ?: d.homeworkMinute,
                vacationMode = p[Keys.vacation] ?: d.vacationMode
            )
        }

    suspend fun setLessonReminders(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.lessonEnabled] = enabled }
    }

    suspend fun setLessonLeadMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.lessonLead] = minutes }
    }

    suspend fun setHomeworkReminders(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.hwEnabled] = enabled }
    }

    suspend fun setHomeworkTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[Keys.hwHour] = hour
            it[Keys.hwMinute] = minute
        }
    }

    suspend fun setVacation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.vacation] = enabled }
    }

    /** Полная замена настроек (импорт резервной копии). */
    suspend fun restore(s: AppSettings) {
        context.settingsDataStore.edit {
            it[Keys.lessonEnabled] = s.lessonRemindersEnabled
            it[Keys.lessonLead] = s.lessonLeadMinutes
            it[Keys.hwEnabled] = s.homeworkRemindersEnabled
            it[Keys.hwHour] = s.homeworkHour
            it[Keys.hwMinute] = s.homeworkMinute
            it[Keys.vacation] = s.vacationMode
        }
    }
}
