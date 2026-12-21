package com.schoolmate.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.schoolmate.app.SchoolMateApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseLessonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        refresh(context)
    }

    private fun refresh(context: Context) {
        val app = context.applicationContext as SchoolMateApp
        val pending = goAsync()
        app.container.appScope.launch(Dispatchers.IO) {
            try {
                app.container.widgetUpdater.updateAll()
            } finally {
                pending.finish()
            }
        }
    }
}

/** Виджет «Следующий урок». */
class NextLessonWidget : BaseLessonWidget()

/** Виджет «Уроки сегодня». */
class TodayLessonsWidget : BaseLessonWidget()
