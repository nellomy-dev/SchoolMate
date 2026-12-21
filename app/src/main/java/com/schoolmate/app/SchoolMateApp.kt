package com.schoolmate.app

import android.app.Application
import android.content.Context
import com.schoolmate.app.data.AppDatabase
import com.schoolmate.app.data.BackupRepository
import com.schoolmate.app.data.HomeworkRepository
import com.schoolmate.app.data.LessonRepository
import com.schoolmate.app.data.SettingsRepository
import com.schoolmate.app.notifications.NotificationHelper
import com.schoolmate.app.notifications.ReminderScheduler
import com.schoolmate.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Ручной контейнер зависимостей. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = AppDatabase.get(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val widgetUpdater = WidgetUpdater(appContext, database.lessonDao(), settingsRepository)
    val scheduler = ReminderScheduler(
        appContext, database.lessonDao(), database.homeworkDao(), settingsRepository, widgetUpdater
    )
    val lessonRepository = LessonRepository(database.lessonDao(), scheduler)
    val homeworkRepository = HomeworkRepository(database.homeworkDao(), scheduler)
    val backupRepository = BackupRepository(appContext, database, settingsRepository, scheduler)
}

class SchoolMateApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.appScope.launch { container.scheduler.rescheduleAll() }
    }
}
