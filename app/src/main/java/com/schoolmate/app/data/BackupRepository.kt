package com.schoolmate.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.schoolmate.app.domain.Validators
import com.schoolmate.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDateTime

/** Понятная пользователю ошибка неверного файла резервной копии. */
class BackupFormatException(message: String) : Exception(message)

/** Экспорт и импорт уроков, заданий и настроек в один JSON-файл. */
class BackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler
) {
    private class Parsed(val lessons: List<Lesson>, val homework: List<Homework>, val settings: AppSettings)

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val json = buildJson()
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Не удалось открыть файл для записи")
        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }

    suspend fun import(uri: Uri) = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Не удалось открыть файл")
        val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
        val data = parse(text)
        db.withTransaction {
            db.lessonDao().deleteAll()
            db.homeworkDao().deleteAll()
            db.lessonDao().insertAll(data.lessons)
            db.homeworkDao().insertAll(data.homework)
        }
        settingsRepository.restore(data.settings)
        scheduler.rescheduleAll()
    }

    private suspend fun buildJson(): String {
        val lessons = JSONArray()
        db.lessonDao().getAll().forEach { l ->
            lessons.put(
                JSONObject()
                    .put("dayOfWeek", l.dayOfWeek)
                    .put("subject", l.subject)
                    .put("startMinute", l.startMinute)
                    .put("endMinute", l.endMinute)
                    .put("room", l.room)
                    .put("teacher", l.teacher)
            )
        }
        val homework = JSONArray()
        db.homeworkDao().observeAll().first().forEach { h ->
            homework.put(
                JSONObject()
                    .put("subject", h.subject)
                    .put("description", h.description)
                    .put("dueEpochDay", h.dueEpochDay)
                    .put("isDone", h.isDone)
            )
        }
        val s = settingsRepository.settings.first()
        val settings = JSONObject()
            .put("lessonRemindersEnabled", s.lessonRemindersEnabled)
            .put("lessonLeadMinutes", s.lessonLeadMinutes)
            .put("homeworkRemindersEnabled", s.homeworkRemindersEnabled)
            .put("homeworkHour", s.homeworkHour)
            .put("homeworkMinute", s.homeworkMinute)
            .put("vacationMode", s.vacationMode)
        return JSONObject()
            .put("app", APP_ID)
            .put("version", FORMAT_VERSION)
            .put("exportedAt", LocalDateTime.now().toString())
            .put("lessons", lessons)
            .put("homework", homework)
            .put("settings", settings)
            .toString(2)
    }

    private fun parse(text: String): Parsed {
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) {
                throw BackupFormatException("Это не резервная копия SchoolMate")
            }
            if (root.optInt("version", 0) !in 1..FORMAT_VERSION) {
                throw BackupFormatException("Файл создан в более новой версии приложения")
            }
            val lessonsJson = root.getJSONArray("lessons")
            val homeworkJson = root.getJSONArray("homework")
            if (lessonsJson.length() > MAX_ITEMS || homeworkJson.length() > MAX_ITEMS) {
                throw BackupFormatException("В файле слишком много записей")
            }

            val lessons = (0 until lessonsJson.length()).map { i ->
                val o = lessonsJson.getJSONObject(i)
                val lesson = Lesson(
                    dayOfWeek = o.getInt("dayOfWeek"),
                    subject = o.getString("subject").trim(),
                    startMinute = o.getInt("startMinute"),
                    endMinute = o.getInt("endMinute"),
                    room = o.optString("room", "").trim(),
                    teacher = o.optString("teacher", "").trim()
                )
                val ok = lesson.dayOfWeek in 1..7 &&
                    lesson.subject.isNotEmpty() && lesson.subject.length <= Validators.MAX_SUBJECT &&
                    lesson.startMinute in 0..1439 && lesson.endMinute in 1..1439 &&
                    lesson.endMinute > lesson.startMinute &&
                    lesson.room.length <= Validators.MAX_ROOM &&
                    lesson.teacher.length <= Validators.MAX_TEACHER
                if (!ok) throw BackupFormatException("Урок №${i + 1} содержит неверные данные")
                lesson
            }

            val homework = (0 until homeworkJson.length()).map { i ->
                val o = homeworkJson.getJSONObject(i)
                val hw = Homework(
                    subject = o.getString("subject").trim(),
                    description = o.getString("description").trim(),
                    dueEpochDay = o.getLong("dueEpochDay"),
                    isDone = o.optBoolean("isDone", false)
                )
                val ok = hw.subject.isNotEmpty() && hw.subject.length <= Validators.MAX_SUBJECT &&
                    hw.description.isNotEmpty() && hw.description.length <= Validators.MAX_DESCRIPTION
                if (!ok) throw BackupFormatException("Задание №${i + 1} содержит неверные данные")
                hw
            }

            val so = root.getJSONObject("settings")
            val d = AppSettings()
            val settings = AppSettings(
                lessonRemindersEnabled = so.optBoolean("lessonRemindersEnabled", d.lessonRemindersEnabled),
                lessonLeadMinutes = so.optInt("lessonLeadMinutes", d.lessonLeadMinutes).coerceIn(1, 180),
                homeworkRemindersEnabled = so.optBoolean("homeworkRemindersEnabled", d.homeworkRemindersEnabled),
                homeworkHour = so.optInt("homeworkHour", d.homeworkHour).coerceIn(0, 23),
                homeworkMinute = so.optInt("homeworkMinute", d.homeworkMinute).coerceIn(0, 59),
                vacationMode = so.optBoolean("vacationMode", d.vacationMode)
            )
            return Parsed(lessons, homework, settings)
        } catch (e: JSONException) {
            throw BackupFormatException("Файл повреждён или имеет неверный формат")
        }
    }

    private companion object {
        const val APP_ID = "SchoolMate"
        const val FORMAT_VERSION = 1
        const val MAX_ITEMS = 5000
    }
}
