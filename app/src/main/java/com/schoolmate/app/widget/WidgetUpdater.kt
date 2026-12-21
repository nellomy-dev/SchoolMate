package com.schoolmate.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.schoolmate.app.MainActivity
import com.schoolmate.app.R
import com.schoolmate.app.data.Lesson
import com.schoolmate.app.data.LessonDao
import com.schoolmate.app.data.SettingsRepository
import com.schoolmate.app.domain.DayPhase
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.domain.TimerLogic
import com.schoolmate.app.notifications.RefreshReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Обновляет оба виджета. Обратный отсчёт в виджете «Следующий урок» тикает сам (Chronometer),
 * а на границах уроков срабатывает будильник, который обновляет содержимое.
 */
class WidgetUpdater(
    private val context: Context,
    private val lessonDao: LessonDao,
    private val settings: SettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun updateAll() = withContext(Dispatchers.IO) {
        try {
            doUpdate()
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось обновить виджеты", e)
        }
    }

    private suspend fun doUpdate() {
        val manager = AppWidgetManager.getInstance(context)
        val nextIds = manager.getAppWidgetIds(ComponentName(context, NextLessonWidget::class.java))
        val todayIds = manager.getAppWidgetIds(ComponentName(context, TodayLessonsWidget::class.java))
        if (nextIds.isEmpty() && todayIds.isEmpty()) {
            cancelTick()
            return
        }
        val vacation = settings.settings.first().vacationMode
        val lessons = lessonDao.getAll()
        val now = LocalDateTime.now()

        if (nextIds.isNotEmpty()) manager.updateAppWidget(nextIds, buildNext(vacation, lessons, now))
        if (todayIds.isNotEmpty()) manager.updateAppWidget(todayIds, buildToday(vacation, lessons, now))

        if (vacation) cancelTick() else scheduleTick(lessons, now)
    }

    // ---------- «Следующий урок» ----------

    private fun buildNext(vacation: Boolean, lessons: List<Lesson>, now: LocalDateTime): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_next)
        v.setOnClickPendingIntent(R.id.w_root, openAppIntent())
        v.setViewVisibility(R.id.w_chrono_row, View.GONE)

        if (vacation) {
            v.setTextViewText(R.id.w_title, "КАНИКУЛЫ")
            v.setTextViewText(R.id.w_subject, "Отдыхайте!")
            v.setTextViewText(R.id.w_details, "Уведомления отключены")
            return v
        }

        val t = TimerLogic.compute(lessons, now)
        val cur = t.current
        val next = t.next
        when {
            t.phase == DayPhase.IN_LESSON && cur != null -> {
                v.setTextViewText(R.id.w_title, "СЕЙЧАС УРОК")
                v.setTextViewText(R.id.w_subject, cur.subject)
                v.setTextViewText(R.id.w_details, "до ${RuText.minutes(cur.endMinute)}${extra(cur)}")
                showCountdown(v, t.secondsToEvent, "до конца урока")
            }
            (t.phase == DayPhase.BREAK || t.phase == DayPhase.BEFORE_START) && next != null -> {
                v.setTextViewText(R.id.w_title, if (t.phase == DayPhase.BREAK) "ПЕРЕМЕНА · СЛЕДУЮЩИЙ УРОК" else "СЛЕДУЮЩИЙ УРОК")
                v.setTextViewText(R.id.w_subject, next.subject)
                v.setTextViewText(R.id.w_details, "${RuText.minutes(next.startMinute)}–${RuText.minutes(next.endMinute)}${extra(next)}")
                showCountdown(v, t.secondsToEvent, "до начала")
            }
            next != null -> {
                v.setTextViewText(R.id.w_title, "СЛЕДУЮЩИЙ УРОК")
                v.setTextViewText(R.id.w_subject, next.subject)
                v.setTextViewText(
                    R.id.w_details,
                    "${RuText.relativeDay(t.nextDayOffset, next.dayOfWeek)}, ${RuText.minutes(next.startMinute)}–${RuText.minutes(next.endMinute)}${extra(next)}"
                )
            }
            else -> {
                v.setTextViewText(R.id.w_title, "СЛЕДУЮЩИЙ УРОК")
                v.setTextViewText(R.id.w_subject, "Уроков нет")
                v.setTextViewText(R.id.w_details, "Добавьте расписание в приложении")
            }
        }
        return v
    }

    private fun extra(l: Lesson): String {
        val parts = listOfNotNull(
            l.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
            l.teacher.takeIf { it.isNotBlank() }
        )
        return if (parts.isEmpty()) "" else " · " + parts.joinToString(" · ")
    }

    private fun showCountdown(v: RemoteViews, seconds: Long, label: String) {
        v.setViewVisibility(R.id.w_chrono_row, View.VISIBLE)
        v.setChronometerCountDown(R.id.w_chrono, true)
        v.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + seconds.coerceAtLeast(0) * 1000L, null, true)
        v.setTextViewText(R.id.w_chrono_label, label)
    }

    // ---------- «Уроки сегодня» ----------

    private fun buildToday(vacation: Boolean, lessons: List<Lesson>, now: LocalDateTime): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_today)
        v.setOnClickPendingIntent(R.id.w_root, openAppIntent())
        val rows = intArrayOf(
            R.id.w_row0, R.id.w_row1, R.id.w_row2, R.id.w_row3,
            R.id.w_row4, R.id.w_row5, R.id.w_row6, R.id.w_row7
        )
        rows.forEach { v.setViewVisibility(it, View.GONE) }

        val date = now.toLocalDate()
        v.setTextViewText(R.id.w_today_title, "${RuText.dayFull(date.dayOfWeek.value)}, ${RuText.date(date)}")

        if (vacation) {
            showRow(v, rows[0], "Каникулы — отдыхайте!", COLOR_TEXT)
            return v
        }
        val today = lessons.filter { it.dayOfWeek == date.dayOfWeek.value }.sortedBy { it.startMinute }
        if (today.isEmpty()) {
            showRow(v, rows[0], "Сегодня уроков нет", COLOR_TEXT)
            return v
        }

        val nowSec = now.toLocalTime().toSecondOfDay()
        val shown = if (today.size > rows.size) rows.size - 1 else today.size
        for (i in 0 until shown) {
            val l = today[i]
            val isCurrent = nowSec >= l.startMinute * 60 && nowSec < l.endMinute * 60
            val isPast = l.endMinute * 60 <= nowSec
            val room = if (l.room.isBlank()) "" else " · каб. ${l.room}"
            val text = "${if (isCurrent) "▶ " else ""}${RuText.minutes(l.startMinute)}  ${l.subject}$room"
            showRow(v, rows[i], text, if (isCurrent) COLOR_ACCENT else if (isPast) COLOR_MUTED else COLOR_TEXT)
        }
        if (today.size > rows.size) {
            showRow(v, rows[rows.size - 1], "+ ещё ${today.size - shown}", COLOR_MUTED)
        }
        return v
    }

    private fun showRow(v: RemoteViews, id: Int, text: String, color: Int) {
        v.setViewVisibility(id, View.VISIBLE)
        v.setTextViewText(id, text)
        v.setTextColor(id, color)
    }

    // ---------- Служебное ----------

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    /** Ближайшая граница (начало/конец урока) сегодня либо полночь. */
    private fun scheduleTick(lessons: List<Lesson>, now: LocalDateTime) {
        val nowSec = now.toLocalTime().toSecondOfDay()
        val nextSec = lessons
            .filter { it.dayOfWeek == now.dayOfWeek.value }
            .flatMap { listOf(it.startMinute * 60, it.endMinute * 60) }
            .filter { it > nowSec }
            .minOrNull() ?: 86_400
        val at = now.toLocalDate().atStartOfDay().plusSeconds(nextSec + 2L)
        val pi = PendingIntent.getBroadcast(
            context, REQ_TICK, Intent(context, RefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    private fun cancelTick() {
        val pi = PendingIntent.getBroadcast(
            context, REQ_TICK, Intent(context, RefreshReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private companion object {
        const val TAG = "WidgetUpdater"
        const val REQ_TICK = 3
        val COLOR_TEXT = 0xFFE8EAF6.toInt()
        val COLOR_ACCENT = 0xFF9B7BFF.toInt()
        val COLOR_MUTED = 0xFF6C7197.toInt()
    }
}
