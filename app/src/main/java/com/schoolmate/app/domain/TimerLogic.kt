package com.schoolmate.app.domain

import com.schoolmate.app.data.Lesson
import java.time.LocalDateTime

enum class DayPhase { NO_LESSONS_TODAY, BEFORE_START, IN_LESSON, BREAK, DAY_ENDED }

data class TimerState(
    val phase: DayPhase,
    val current: Lesson?,
    val next: Lesson?,
    /** 0 — следующий урок сегодня, 1 — завтра и т.д. */
    val nextDayOffset: Int,
    /** Секунд до конца текущего урока либо до начала следующего. */
    val secondsToEvent: Long,
    /** Секунд до конца последнего урока сегодня (null, если день не идёт или закончился). */
    val secondsToDayEnd: Long?,
    /** Доля прошедшего времени текущего урока (0..1). */
    val progress: Float
)

/**
 * Чистая функция: состояние вычисляется только из расписания и текущего времени,
 * поэтому корректно переживает сворачивание приложения и перезапуск.
 */
object TimerLogic {
    fun compute(lessons: List<Lesson>, now: LocalDateTime): TimerState {
        val today = now.toLocalDate()
        val nowSec = now.toLocalTime().toSecondOfDay()
        val dayLessons = lessons.filter { it.dayOfWeek == today.dayOfWeek.value }.sortedBy { it.startMinute }

        val current = dayLessons.firstOrNull { nowSec >= it.startMinute * 60 && nowSec < it.endMinute * 60 }
        val nextToday = dayLessons.firstOrNull { it.startMinute * 60 > nowSec }

        var next: Lesson? = nextToday
        var offset = 0
        if (next == null) {
            for (o in 1..7) {
                val dow = today.plusDays(o.toLong()).dayOfWeek.value
                val candidate = lessons.filter { it.dayOfWeek == dow }.minByOrNull { it.startMinute }
                if (candidate != null) {
                    next = candidate
                    offset = o
                    break
                }
            }
        }

        val secondsToNext: Long = next?.let { offset * 86_400L + it.startMinute * 60L - nowSec } ?: 0L

        val phase = when {
            dayLessons.isEmpty() -> DayPhase.NO_LESSONS_TODAY
            current != null -> DayPhase.IN_LESSON
            nextToday != null -> if (nowSec < dayLessons.first().startMinute * 60) DayPhase.BEFORE_START else DayPhase.BREAK
            else -> DayPhase.DAY_ENDED
        }

        val lastEndSec = dayLessons.lastOrNull()?.let { it.endMinute * 60 }
        val toDayEnd = if (lastEndSec != null && nowSec < lastEndSec && nowSec >= dayLessons.first().startMinute * 60) {
            (lastEndSec - nowSec).toLong()
        } else null

        val secondsToEvent = if (current != null) (current.endMinute * 60L - nowSec) else secondsToNext
        val progress = current?.let {
            val total = (it.endMinute - it.startMinute) * 60f
            if (total <= 0f) 0f else ((nowSec - it.startMinute * 60) / total).coerceIn(0f, 1f)
        } ?: 0f

        return TimerState(phase, current, next, offset, secondsToEvent, toDayEnd, progress)
    }
}
