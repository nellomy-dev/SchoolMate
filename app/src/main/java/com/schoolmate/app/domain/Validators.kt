package com.schoolmate.app.domain

import com.schoolmate.app.data.Lesson
import java.time.LocalDate

data class LessonErrors(
    val subject: String? = null,
    val time: String? = null,
    val room: String? = null,
    val teacher: String? = null
) {
    val hasErrors: Boolean get() = subject != null || time != null || room != null || teacher != null
}

data class HomeworkErrors(
    val subject: String? = null,
    val description: String? = null,
    val due: String? = null
) {
    val hasErrors: Boolean get() = subject != null || description != null || due != null
}

object Validators {
    const val MAX_SUBJECT = 60
    const val MAX_ROOM = 10
    const val MAX_TEACHER = 60
    const val MAX_DESCRIPTION = 500

    fun lesson(
        subject: String,
        room: String,
        teacher: String,
        day: Int,
        start: Int?,
        end: Int?,
        editingId: Long,
        existing: List<Lesson>
    ): LessonErrors {
        val subj = subject.trim()
        val subjectError = when {
            subj.isEmpty() -> "Введите название предмета"
            subj.length > MAX_SUBJECT -> "Не более $MAX_SUBJECT символов"
            else -> null
        }
        val timeError = when {
            start == null || end == null -> "Укажите время начала и окончания"
            end <= start -> "Окончание должно быть позже начала"
            else -> {
                val clash = existing.firstOrNull {
                    it.id != editingId && it.dayOfWeek == day && start < it.endMinute && it.startMinute < end
                }
                clash?.let {
                    "Пересекается с уроком «${it.subject}» (${RuText.minutes(it.startMinute)}–${RuText.minutes(it.endMinute)})"
                }
            }
        }
        return LessonErrors(
            subject = subjectError,
            time = timeError,
            room = if (room.trim().length > MAX_ROOM) "Не более $MAX_ROOM символов" else null,
            teacher = if (teacher.trim().length > MAX_TEACHER) "Не более $MAX_TEACHER символов" else null
        )
    }

    fun homework(
        subject: String,
        description: String,
        due: LocalDate?,
        isNew: Boolean,
        today: LocalDate
    ): HomeworkErrors {
        val subj = subject.trim()
        val desc = description.trim()
        return HomeworkErrors(
            subject = when {
                subj.isEmpty() -> "Введите предмет"
                subj.length > MAX_SUBJECT -> "Не более $MAX_SUBJECT символов"
                else -> null
            },
            description = when {
                desc.isEmpty() -> "Введите описание задания"
                desc.length > MAX_DESCRIPTION -> "Не более $MAX_DESCRIPTION символов"
                else -> null
            },
            due = when {
                due == null -> "Выберите срок выполнения"
                isNew && due.isBefore(today) -> "Срок не может быть в прошлом"
                else -> null
            }
        )
    }
}
