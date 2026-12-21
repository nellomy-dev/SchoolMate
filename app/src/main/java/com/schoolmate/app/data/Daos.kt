package com.schoolmate.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, startMinute ASC")
    fun observeAll(): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, startMinute ASC")
    suspend fun getAll(): List<Lesson>

    @Insert
    suspend fun insert(lesson: Lesson): Long

    @Update
    suspend fun update(lesson: Lesson)

    @Delete
    suspend fun delete(lesson: Lesson)

    @Query("DELETE FROM lessons")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(lessons: List<Lesson>)
}

@Dao
interface HomeworkDao {
    @Query("SELECT * FROM homework ORDER BY isDone ASC, dueEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<Homework>>

    @Query("SELECT * FROM homework WHERE isDone = 0")
    suspend fun getPending(): List<Homework>

    @Insert
    suspend fun insert(homework: Homework): Long

    @Update
    suspend fun update(homework: Homework)

    @Delete
    suspend fun delete(homework: Homework)

    @Query("DELETE FROM homework")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(items: List<Homework>)
}
