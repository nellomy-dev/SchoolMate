package com.schoolmate.app.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.ui.SettingsViewModel
import com.schoolmate.app.ui.components.CenteredLoader
import com.schoolmate.app.ui.components.PickerField
import com.schoolmate.app.ui.components.SchoolCard
import com.schoolmate.app.ui.components.ScreenTitle
import com.schoolmate.app.ui.components.SnackbarCollector
import com.schoolmate.app.ui.components.showTimePicker
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SnackbarCollector(viewModel.messages, snackbar)

    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!granted) {
            scope.launch { snackbar.showSnackbar("Без разрешения уведомления не будут показываться") }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }

    fun requestPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    val s = settings
    if (s == null) {
        CenteredLoader()
        return
    }

    pendingImport?.let { uri ->
        ImportConfirmDialog(
            onConfirm = { viewModel.importBackup(uri); pendingImport = null },
            onDismiss = { pendingImport = null }
        )
    }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        ScreenTitle("Настройки", "Уведомления и напоминания")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

            SchoolCard {
                SwitchRow(
                    title = "Каникулы",
                    subtitle = "Отключает напоминания и таймер, виджеты показывают «Каникулы»",
                    checked = s.vacationMode,
                    onChange = { viewModel.setVacation(it) }
                )
            }

            if (!notificationsOn) {
                SchoolCard(containerColor = MaterialTheme.colorScheme.errorContainerSafe()) {
                    Text("Уведомления отключены", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Разрешите показ уведомлений, чтобы получать напоминания об уроках и заданиях.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { requestPermission() }) { Text("Разрешить") }
                        TextButton(onClick = { openNotificationSettings(context) }) { Text("Открыть настройки") }
                    }
                }
            }

            SchoolCard {
                SwitchRow(
                    title = "Напоминать об уроках",
                    subtitle = "Уведомление перед началом каждого урока",
                    checked = s.lessonRemindersEnabled,
                    onChange = {
                        viewModel.setLessonReminders(it)
                        if (it && !notificationsOn) requestPermission()
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "За сколько минут до урока",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { m ->
                        FilterChip(
                            selected = s.lessonLeadMinutes == m,
                            enabled = s.lessonRemindersEnabled,
                            onClick = { viewModel.setLessonLead(m) },
                            label = { Text("$m мин") }
                        )
                    }
                }
            }

            SchoolCard {
                SwitchRow(
                    title = "Напоминать о заданиях",
                    subtitle = "За день до срока и в день срока",
                    checked = s.homeworkRemindersEnabled,
                    onChange = {
                        viewModel.setHomeworkReminders(it)
                        if (it && !notificationsOn) requestPermission()
                    }
                )
                Spacer(Modifier.height(8.dp))
                PickerField(
                    label = "Время напоминания",
                    value = RuText.minutes(s.homeworkHour * 60 + s.homeworkMinute),
                    icon = Icons.Rounded.AccessTime,
                    error = null,
                    onClick = {
                        if (s.homeworkRemindersEnabled) {
                            showTimePicker(context, s.homeworkHour * 60 + s.homeworkMinute) { min ->
                                viewModel.setHomeworkTime(min / 60, min % 60)
                            }
                        }
                    }
                )
            }

            SchoolCard {
                Text("Резервная копия", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Расписание, задания и настройки сохраняются в один файл. Его можно загрузить на другом телефоне.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("schoolmate-backup-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FileUpload, null)
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        Text("Экспорт")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FileDownload, null)
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        Text("Импорт")
                    }
                }
            }

            OutlinedButton(onClick = { viewModel.sendTestNotification() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.NotificationsActive, null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Отправить тестовое уведомление")
            }

            Text(
                "SchoolMate 1.1.0\nВсе данные хранятся только на этом устройстве.\n" +
                    "Напоминания приходят приблизительно в указанное время: в режиме экономии заряда Android может сдвигать их на несколько минут.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun ImportConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Загрузить данные из файла?") },
        text = { Text("Текущие уроки и задания будут заменены данными из файла. Это действие нельзя отменить.") },
        confirmButton = { Button(onClick = onConfirm) { Text("Заменить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun androidx.compose.material3.ColorScheme.errorContainerSafe() = this.errorContainer.copy(alpha = 0.35f)

private fun openNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Нечего открывать — пользователь может включить уведомления вручную в настройках системы.
    }
}
