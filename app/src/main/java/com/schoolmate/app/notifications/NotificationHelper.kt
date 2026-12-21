package com.schoolmate.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.schoolmate.app.MainActivity
import com.schoolmate.app.R

object NotificationHelper {
    const val CHANNEL_LESSONS = "lessons"
    const val CHANNEL_HOMEWORK = "homework"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_LESSONS, "Уроки", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Напоминания о начале уроков"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_HOMEWORK, "Домашние задания", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Напоминания о сроках домашних заданий"
            }
        )
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Возвращает true, если уведомление было отправлено. */
    fun show(context: Context, id: Int, channel: String, title: String, text: String): Boolean {
        if (!canNotify(context)) return false
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setColor(0xFF9B7BFF.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
