package com.schoolmate.app.ui.schedule

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.schoolmate.app.data.Lesson
import com.schoolmate.app.domain.LessonErrors
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.domain.Validators
import com.schoolmate.app.ui.ScheduleViewModel
import com.schoolmate.app.ui.components.CenteredLoader
import com.schoolmate.app.ui.components.ConfirmDeleteDialog
import com.schoolmate.app.ui.components.EmptyState
import com.schoolmate.app.ui.components.PickerField
import com.schoolmate.app.ui.components.SchoolCard
import com.schoolmate.app.ui.components.ScreenTitle
import com.schoolmate.app.ui.components.SnackbarCollector
import com.schoolmate.app.ui.components.showTimePicker

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel, snackbar: SnackbarHostState) {
    val lessonsOrNull by viewModel.lessons.collectAsStateWithLifecycle()
    val day by viewModel.selectedDay.collectAsStateWithLifecycle()
    SnackbarCollector(viewModel.messages, snackbar)

    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Lesson?>(null) }
    var deleting by remember { mutableStateOf<Lesson?>(null) }

    val all = lessonsOrNull
    if (all == null) {
        CenteredLoader()
        return
    }
    val dayLessons = all.filter { it.dayOfWeek == day }.sortedBy { it.startMinute }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle("Расписание", "Уроков на неделе: ${all.size}")
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (d in 1..7) {
                    val count = all.count { it.dayOfWeek == d }
                    FilterChip(
                        selected = d == day,
                        onClick = { viewModel.selectDay(d) },
                        label = { Text(if (count > 0) "${RuText.dayShort(d)} · $count" else RuText.dayShort(d)) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (dayLessons.isEmpty()) {
                EmptyState(
                    Icons.Rounded.CalendarMonth,
                    "В этот день уроков нет",
                    "Нажмите «Урок», чтобы добавить первый урок на ${RuText.dayFull(day).lowercase()}"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(dayLessons, key = { it.id }) { lesson ->
                        LessonCard(
                            lesson,
                            modifier = Modifier.animateItemPlacement(),
                            onEdit = { editing = lesson; editorOpen = true },
                            onDelete = { deleting = lesson }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editing = null; editorOpen = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Урок") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    }

    if (editorOpen) {
        LessonEditorDialog(
            initial = editing,
            defaultDay = day,
            allLessons = all,
            onDismiss = { editorOpen = false },
            onSave = { lesson ->
                viewModel.save(lesson)
                viewModel.selectDay(lesson.dayOfWeek)
                editorOpen = false
            }
        )
    }
    deleting?.let { lesson ->
        ConfirmDeleteDialog(
            title = "Удалить урок?",
            text = "«${lesson.subject}» (${RuText.dayFull(lesson.dayOfWeek)}, ${RuText.minutes(lesson.startMinute)}) будет удалён.",
            onConfirm = { viewModel.delete(lesson); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun LessonCard(lesson: Lesson, modifier: Modifier, onEdit: () -> Unit, onDelete: () -> Unit) {
    SchoolCard(modifier = modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(56.dp)) {
                Text(RuText.minutes(lesson.startMinute), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    RuText.minutes(lesson.endMinute),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                Modifier.padding(horizontal = 10.dp).width(4.dp).height(44.dp)
                    .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)
            )
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium)
                val details = listOfNotNull(
                    lesson.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
                    lesson.teacher.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (details.isNotEmpty()) {
                    Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Изменить", tint = MaterialTheme.colorScheme.secondary) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Удалить", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun LessonEditorDialog(
    initial: Lesson?,
    defaultDay: Int,
    allLessons: List<Lesson>,
    onDismiss: () -> Unit,
    onSave: (Lesson) -> Unit
) {
    val context = LocalContext.current

    // Для нового урока предлагаем время сразу после последнего урока дня.
    val suggestedStart = remember {
        val last = allLessons.filter { it.dayOfWeek == defaultDay }.maxOfOrNull { it.endMinute }
        ((last?.plus(10)) ?: 510).coerceAtMost(23 * 60)
    }

    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var dayOfWeek by remember { mutableStateOf(initial?.dayOfWeek ?: defaultDay) }
    var start by remember { mutableStateOf<Int?>(initial?.startMinute ?: suggestedStart) }
    var end by remember { mutableStateOf<Int?>(initial?.endMinute ?: (suggestedStart + 45).coerceAtMost(23 * 60 + 59)) }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var errors by remember { mutableStateOf(LessonErrors()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новый урок" else "Изменить урок") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errors = errors.copy(subject = null) },
                    label = { Text("Предмет") },
                    singleLine = true,
                    isError = errors.subject != null,
                    supportingText = errors.subject?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidthCompat()
                )
                Text("День недели", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (d in 1..7) {
                        FilterChip(
                            selected = d == dayOfWeek,
                            onClick = { dayOfWeek = d; errors = errors.copy(time = null) },
                            label = { Text(RuText.dayShort(d)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PickerField(
                        label = "Начало",
                        value = start?.let { RuText.minutes(it) } ?: "",
                        icon = Icons.Rounded.AccessTime,
                        error = null,
                        onClick = { showTimePicker(context, start) { start = it; errors = errors.copy(time = null) } },
                        modifier = Modifier.weight(1f)
                    )
                    PickerField(
                        label = "Конец",
                        value = end?.let { RuText.minutes(it) } ?: "",
                        icon = Icons.Rounded.AccessTime,
                        error = null,
                        onClick = { showTimePicker(context, end) { end = it; errors = errors.copy(time = null) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                errors.time?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it; errors = errors.copy(room = null) },
                    label = { Text("Кабинет") },
                    singleLine = true,
                    isError = errors.room != null,
                    supportingText = errors.room?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidthCompat()
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it; errors = errors.copy(teacher = null) },
                    label = { Text("Учитель") },
                    singleLine = true,
                    isError = errors.teacher != null,
                    supportingText = errors.teacher?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidthCompat()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val e = Validators.lesson(subject, room, teacher, dayOfWeek, start, end, initial?.id ?: 0L, allLessons)
                errors = e
                if (!e.hasErrors) {
                    onSave(
                        Lesson(
                            id = initial?.id ?: 0L,
                            dayOfWeek = dayOfWeek,
                            subject = subject.trim(),
                            startMinute = start!!,
                            endMinute = end!!,
                            room = room.trim(),
                            teacher = teacher.trim()
                        )
                    )
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun Modifier.fillMaxWidthCompat(): Modifier = this.then(Modifier.fillMaxWidth())
