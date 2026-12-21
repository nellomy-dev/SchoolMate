package com.schoolmate.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.schoolmate.app.SchoolMateApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Показывает уведомление и планирует следующее напоминание. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE)
        val text = intent.getStringExtra(EXTRA_TEXT)
        if (title != null && text != null) {
            NotificationHelper.show(
                context,
                intent.getIntExtra(EXTRA_ID, 0),
                intent.getStringExtra(EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_LESSONS,
                title,
                text
            )
        }
        val app = context.applicationContext as SchoolMateApp
        val pending = goAsync()
        app.container.appScope.launch(Dispatchers.IO) {
            try {
                app.container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_CHANNEL = "channel"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
    }
}

/** Восстанавливает напоминания после перезагрузки, смены времени/пояса и обновления приложения. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SchoolMateApp
        val pending = goAsync()
        app.container.appScope.launch(Dispatchers.IO) {
            try {
                app.container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}

/** Срабатывает на границах уроков, чтобы обновить виджеты. */
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SchoolMateApp
        val pending = goAsync()
        app.container.appScope.launch(Dispatchers.IO) {
            try {
                app.container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}
