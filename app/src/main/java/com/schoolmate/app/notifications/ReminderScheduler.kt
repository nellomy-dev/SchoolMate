package com.schoolmate.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.schoolmate.app.data.AppSettings
import com.schoolmate.app.data.HomeworkDao
import com.schoolmate.app.data.LessonDao
import com.schoolmate.app.data.SettingsRepository
import com.schoolmate.app.domain.ReminderLogic
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Держит не более двух активных будильников: ближайшее напоминание об уроке
 * и ближайшее напоминание о домашнем задании. После срабатывания планируется следующее.
 * Используются неточные будильники — разрешение SCHEDULE_EXACT_ALARM не требуется.
 */
class ReminderScheduler(
    private val context: Context,
    private val lessonDao: LessonDao,
    private val homeworkDao: HomeworkDao,
    private val settings: SettingsRepository,
    private val widgets: WidgetUpdater
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        try {
            val s = settings.settings.first()
            val now = LocalDateTime.now()
            scheduleLesson(s, now)
            scheduleHomework(s, now)
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось перепланировать напоминания", e)
        }
        // Виджеты обновляются после любого изменения данных или настроек.
        widgets.updateAll()
    }

    private suspend fun scheduleLesson(s: AppSettings, now: LocalDateTime) {
        if (s.vacationMode || !s.lessonRemindersEnabled) return cancel(REQ_LESSON)
        val next = ReminderLogic.nextLessonReminder(lessonDao.getAll(), s.lessonLeadMinutes, now)
            ?: return cancel(REQ_LESSON)
        val (at, lesson) = next
        val details = buildList {
            add("Начало в ${RuText.minutes(lesson.startMinute)}")
            if (lesson.room.isNotBlank()) add("каб. ${lesson.room}")
            if (lesson.teacher.isNotBlank()) add(lesson.teacher)
        }.joinToString(" · ")
        schedule(REQ_LESSON, at, 1000 + lesson.id.toInt(), NotificationHelper.CHANNEL_LESSONS,
            "Скоро урок: ${lesson.subject}", details)
    }

    private suspend fun scheduleHomework(s: AppSettings, now: LocalDateTime) {
        if (s.vacationMode || !s.homeworkRemindersEnabled) return cancel(REQ_HOMEWORK)
        val next = ReminderLogic.nextHomeworkReminder(homeworkDao.getPending(), s.homeworkHour, s.homeworkMinute, now)
            ?: return cancel(REQ_HOMEWORK)
        val (at, hw) = next
        val due = LocalDate.ofEpochDay(hw.dueEpochDay)
        val whenText = if (at.toLocalDate() == due) "срок сегодня" else "срок завтра (${RuText.date(due)})"
        val desc = hw.description.let { if (it.length > 100) it.take(100) + "…" else it }
        schedule(REQ_HOMEWORK, at, 2000 + hw.id.toInt(), NotificationHelper.CHANNEL_HOMEWORK,
            "Домашнее задание: ${hw.subject}", "$desc — $whenText")
    }

    private fun schedule(req: Int, at: LocalDateTime, notifId: Int, channel: String, title: String, text: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ID, notifId)
            putExtra(ReminderReceiver.EXTRA_CHANNEL, channel)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_TEXT, text)
        }
        val pi = PendingIntent.getBroadcast(
            context, req, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    private fun cancel(req: Int) {
        val pi = PendingIntent.getBroadcast(
            context, req, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private companion object {
        const val TAG = "ReminderScheduler"
        const val REQ_LESSON = 1
        const val REQ_HOMEWORK = 2
    }
}
