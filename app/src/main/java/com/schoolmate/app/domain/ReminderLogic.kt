package com.schoolmate.app.domain

import com.schoolmate.app.data.Homework
import com.schoolmate.app.data.Lesson
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Чистая логика выбора ближайшего напоминания (легко тестировать). */
object ReminderLogic {

    fun nextLessonReminder(
        lessons: List<Lesson>,
        leadMinutes: Int,
        now: LocalDateTime
    ): Pair<LocalDateTime, Lesson>? {
        var best: Pair<LocalDateTime, Lesson>? = null
        for (offset in 0..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val dow = date.dayOfWeek.value
            for (lesson in lessons) {
                if (lesson.dayOfWeek != dow) continue
                val at = date.atStartOfDay().plusMinutes((lesson.startMinute - leadMinutes).toLong())
                if (at.isAfter(now) && (best == null || at.isBefore(best.first))) {
                    best = at to lesson
                }
            }
        }
        return best
    }

    /** Напоминание за день до срока и в день срока в заданное время. */
    fun nextHomeworkReminder(
        pending: List<Homework>,
        hour: Int,
        minute: Int,
        now: LocalDateTime
    ): Pair<LocalDateTime, Homework>? {
        var best: Pair<LocalDateTime, Homework>? = null
        val time = LocalTime.of(hour, minute)
        for (hw in pending) {
            val due = LocalDate.ofEpochDay(hw.dueEpochDay)
            for (day in listOf(due.minusDays(1), due)) {
                val at = LocalDateTime.of(day, time)
                if (at.isAfter(now) && (best == null || at.isBefore(best.first))) {
                    best = at to hw
                }
            }
        }
        return best
    }
}
