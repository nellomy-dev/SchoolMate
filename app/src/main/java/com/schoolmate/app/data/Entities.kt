package com.schoolmate.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Урок. dayOfWeek: 1 = понедельник ... 7 = воскресенье. Время хранится в минутах от начала суток. */
@Entity(tableName = "lessons", indices = [Index("dayOfWeek")])
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val subject: String,
    val startMinute: Int,
    val endMinute: Int,
    val room: String,
    val teacher: String
)

/** Домашнее задание. Срок хранится как epochDay. */
@Entity(tableName = "homework")
data class Homework(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val description: String,
    val dueEpochDay: Long,
    val isDone: Boolean = false
)
