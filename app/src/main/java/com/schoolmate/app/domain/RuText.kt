package com.schoolmate.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Форматирование дат, времени и названий на русском языке. */
object RuText {
    private val daysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val daysFull = listOf(
        "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    )
    private val monthsGenitive = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )

    fun dayShort(dayOfWeek: Int): String = daysShort[(dayOfWeek - 1).coerceIn(0, 6)]
    fun dayFull(dayOfWeek: Int): String = daysFull[(dayOfWeek - 1).coerceIn(0, 6)]

    fun date(d: LocalDate): String = "${d.dayOfMonth} ${monthsGenitive[d.monthValue - 1]}"
    fun dateWithYear(d: LocalDate): String = "${date(d)} ${d.year}"

    fun minutes(minuteOfDay: Int): String =
        "%02d:%02d".format(Locale.ROOT, minuteOfDay / 60, minuteOfDay % 60)

    fun countdown(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(Locale.ROOT, h, m, sec)
        else "%02d:%02d".format(Locale.ROOT, m, sec)
    }

    fun dueLabel(due: LocalDate, today: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, due)
        return when {
            diff == 0L -> "Сегодня"
            diff == 1L -> "Завтра"
            diff < 0L -> "Просрочено: ${-diff} дн."
            else -> date(due)
        }
    }

    fun relativeDay(offset: Int, dayOfWeek: Int): String = when (offset) {
        0 -> "Сегодня"
        1 -> "Завтра"
        else -> dayFull(dayOfWeek)
    }
}
