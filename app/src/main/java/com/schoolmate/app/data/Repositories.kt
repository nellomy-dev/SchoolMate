package com.schoolmate.app.data

import com.schoolmate.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow

class LessonRepository(
    private val dao: LessonDao,
    private val scheduler: ReminderScheduler
) {
    val lessons: Flow<List<Lesson>> = dao.observeAll()

    suspend fun save(lesson: Lesson) {
        if (lesson.id == 0L) dao.insert(lesson) else dao.update(lesson)
        scheduler.rescheduleAll()
    }

    suspend fun delete(lesson: Lesson) {
        dao.delete(lesson)
        scheduler.rescheduleAll()
    }
}

class HomeworkRepository(
    private val dao: HomeworkDao,
    private val scheduler: ReminderScheduler
) {
    val homework: Flow<List<Homework>> = dao.observeAll()

    suspend fun save(homework: Homework) {
        if (homework.id == 0L) dao.insert(homework) else dao.update(homework)
        scheduler.rescheduleAll()
    }

    suspend fun setDone(homework: Homework, done: Boolean) {
        dao.update(homework.copy(isDone = done))
        scheduler.rescheduleAll()
    }

    suspend fun delete(homework: Homework) {
        dao.delete(homework)
        scheduler.rescheduleAll()
    }
}
