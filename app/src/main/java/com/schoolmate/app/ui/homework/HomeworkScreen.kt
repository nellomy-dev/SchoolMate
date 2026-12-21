package com.schoolmate.app.ui.homework

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.schoolmate.app.data.Homework
import com.schoolmate.app.domain.HomeworkErrors
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.domain.Validators
import com.schoolmate.app.ui.HomeworkFilter
import com.schoolmate.app.ui.HomeworkViewModel
import com.schoolmate.app.ui.components.CenteredLoader
import com.schoolmate.app.ui.components.ConfirmDeleteDialog
import com.schoolmate.app.ui.components.EmptyState
import com.schoolmate.app.ui.components.PickerField
import com.schoolmate.app.ui.components.Pill
import com.schoolmate.app.ui.components.SchoolCard
import com.schoolmate.app.ui.components.ScreenTitle
import com.schoolmate.app.ui.components.SnackbarCollector
import com.schoolmate.app.ui.components.showDatePicker
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeworkScreen(viewModel: HomeworkViewModel, snackbar: SnackbarHostState) {
    val itemsOrNull by viewModel.items.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeCount.collectAsStateWithLifecycle()
    val suggestions by viewModel.subjectSuggestions.collectAsStateWithLifecycle()
    SnackbarCollector(viewModel.messages, snackbar)

    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Homework?>(null) }
    var deleting by remember { mutableStateOf<Homework?>(null) }

    val list = itemsOrNull
    if (list == null) {
        CenteredLoader()
        return
    }
    val today = LocalDate.now()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle("Домашние задания", "Активных заданий: $activeCount")
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeworkFilter.entries.forEach { f ->
                    FilterChip(selected = f == filter, onClick = { viewModel.setFilter(f) }, label = { Text(f.title) })
                }
            }
            Spacer(Modifier.height(8.dp))

            if (list.isEmpty()) {
                EmptyState(
                    Icons.Rounded.Checklist,
                    when (filter) {
                        HomeworkFilter.ACTIVE -> "Активных заданий нет"
                        HomeworkFilter.DONE -> "Выполненных заданий пока нет"
                        HomeworkFilter.ALL -> "Заданий пока нет"
                    },
                    "Нажмите «Задание», чтобы добавить новое"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { hw ->
                        HomeworkCard(
                            hw = hw,
                            today = today,
                            modifier = Modifier.animateItemPlacement(),
                            onToggle = { viewModel.setDone(hw, it) },
                            onEdit = { editing = hw; editorOpen = true },
                            onDelete = { deleting = hw }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editing = null; editorOpen = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Задание") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    }

    if (editorOpen) {
        HomeworkEditorDialog(
            initial = editing,
            suggestions = suggestions,
            onDismiss = { editorOpen = false },
            onSave = { viewModel.save(it); editorOpen = false }
        )
    }
    deleting?.let { hw ->
        ConfirmDeleteDialog(
            title = "Удалить задание?",
            text = "Задание по предмету «${hw.subject}» будет удалено.",
            onConfirm = { viewModel.delete(hw); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun HomeworkCard(
    hw: Homework,
    today: LocalDate,
    modifier: Modifier,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val due = LocalDate.ofEpochDay(hw.dueEpochDay)
    val overdue = !hw.isDone && due.isBefore(today)
    val pillColor: Color = when {
        hw.isDone -> MaterialTheme.colorScheme.tertiary
        overdue -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    SchoolCard(modifier = modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(checked = hw.isDone, onCheckedChange = onToggle)
            Column(Modifier.weight(1f).alpha(if (hw.isDone) 0.6f else 1f).padding(top = 2.dp)) {
                Text(
                    hw.subject,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (hw.isDone) TextDecoration.LineThrough else null
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    hw.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Pill(
                    text = if (hw.isDone) "Выполнено" else RuText.dueLabel(due, today),
                    color = pillColor,
                    icon = Icons.Rounded.Event
                )
            }
            Column {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Изменить", tint = MaterialTheme.colorScheme.secondary) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Удалить", tint = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun HomeworkEditorDialog(
    initial: Homework?,
    suggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (Homework) -> Unit
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var due by remember { mutableStateOf(initial?.let { LocalDate.ofEpochDay(it.dueEpochDay) }) }
    var done by remember { mutableStateOf(initial?.isDone ?: false) }
    var errors by remember { mutableStateOf(HomeworkErrors()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новое задание" else "Изменить задание") },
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
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestions.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { s ->
                            AssistChip(onClick = { subject = s; errors = errors.copy(subject = null) }, label = { Text(s) })
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errors = errors.copy(description = null) },
                    label = { Text("Описание") },
                    minLines = 3,
                    maxLines = 6,
                    isError = errors.description != null,
                    supportingText = {
                        Text(errors.description ?: "${description.length}/${Validators.MAX_DESCRIPTION}")
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                PickerField(
                    label = "Срок выполнения",
                    value = due?.let { RuText.dateWithYear(it) } ?: "",
                    icon = Icons.Rounded.Event,
                    error = errors.due,
                    onClick = { showDatePicker(context, due) { due = it; errors = errors.copy(due = null) } }
                )
                if (initial != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = done, onCheckedChange = { done = it })
                        Spacer(Modifier.width(4.dp))
                        Text("Выполнено")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val e = Validators.homework(subject, description, due, initial == null, LocalDate.now())
                errors = e
                if (!e.hasErrors) {
                    onSave(
                        Homework(
                            id = initial?.id ?: 0L,
                            subject = subject.trim(),
                            description = description.trim(),
                            dueEpochDay = due!!.toEpochDay(),
                            isDone = done
                        )
                    )
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
