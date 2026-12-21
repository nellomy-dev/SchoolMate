package com.schoolmate.app.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.schoolmate.app.data.Lesson
import com.schoolmate.app.domain.DayPhase
import com.schoolmate.app.domain.RuText
import com.schoolmate.app.domain.TimerState
import com.schoolmate.app.ui.HomeUiState
import com.schoolmate.app.ui.HomeViewModel
import com.schoolmate.app.ui.components.CenteredLoader
import com.schoolmate.app.ui.components.EmptyState
import com.schoolmate.app.ui.components.SchoolCard
import com.schoolmate.app.ui.components.SectionTitle
import com.schoolmate.app.ui.components.SnackbarCollector
import java.time.LocalDateTime

@Composable
fun HomeScreen(viewModel: HomeViewModel, snackbar: SnackbarHostState) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SnackbarCollector(viewModel.messages, snackbar)
    val s = state
    if (s == null) {
        CenteredLoader()
        return
    }
    val nowSec = s.now.toLocalTime().toSecondOfDay()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header(s.now) }
        if (s.vacation) {
            item { VacationCard(onEnd = { viewModel.endVacation() }) }
            return@LazyColumn
        }
        item { TimerCard(s.timer) }
        item { NextLessonCard(s.timer) }
        item { SectionTitle("Уроки на сегодня") }
        if (s.todayLessons.isEmpty()) {
            item {
                EmptyState(
                    Icons.Rounded.School,
                    "Сегодня уроков нет",
                    "Добавьте уроки на вкладке «Расписание»"
                )
            }
        } else {
            itemsIndexed(s.todayLessons, key = { _, l -> l.id }) { index, lesson ->
                TodayLessonRow(
                    number = index + 1,
                    lesson = lesson,
                    isCurrent = s.timer.current?.id == lesson.id,
                    isPast = lesson.endMinute * 60 <= nowSec
                )
            }
        }
    }
}

@Composable
private fun VacationCard(onEnd: () -> Unit) {
    SchoolCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            "Каникулы",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Таймер и уведомления отключены. Расписание и задания остаются доступны на других вкладках.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = onEnd) { Text("Выключить каникулы") }
    }
}

@Composable
private fun Header(now: LocalDateTime) {
    Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
        Text(
            RuText.dayFull(now.dayOfWeek.value),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.CalendarMonth, null,
                Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                RuText.dateWithYear(now.toLocalDate()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimerCard(t: TimerState) {
    val progress by animateFloatAsState(t.progress, tween(900), label = "lessonProgress")
    SchoolCard(
        modifier = Modifier.animateContentSize(),
        containerColor = MaterialTheme.colorScheme.primaryContainer
    ) {
        Crossfade(targetState = t.phase, label = "phaseTitle") { phase ->
            Text(
                phaseTitle(phase),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(8.dp))

        when (t.phase) {
            DayPhase.IN_LESSON -> {
                val cur = t.current
                if (cur != null) {
                    Text(cur.subject, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${RuText.minutes(cur.startMinute)} – ${RuText.minutes(cur.endMinute)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                BigCountdown(t.secondsToEvent, "до конца урока")
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round
                )
            }
            DayPhase.BREAK, DayPhase.BEFORE_START -> {
                BigCountdown(
                    t.secondsToEvent,
                    if (t.phase == DayPhase.BREAK) "до начала урока" else "до начала занятий"
                )
            }
            DayPhase.DAY_ENDED, DayPhase.NO_LESSONS_TODAY -> {
                Text(
                    if (t.phase == DayPhase.DAY_ENDED) "Отдыхайте и делайте домашку!" else "Сегодня занятий нет",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (t.next != null) {
                    Spacer(Modifier.height(8.dp))
                    BigCountdown(t.secondsToEvent, "до следующего урока")
                }
            }
        }

        if (t.secondsToDayEnd != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                "До конца учебного дня: ${RuText.countdown(t.secondsToDayEnd)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
        }
    }
}

private fun phaseTitle(phase: DayPhase) = when (phase) {
    DayPhase.IN_LESSON -> "Сейчас идёт урок"
    DayPhase.BREAK -> "Перемена"
    DayPhase.BEFORE_START -> "Занятия ещё не начались"
    DayPhase.DAY_ENDED -> "Учебный день окончен"
    DayPhase.NO_LESSONS_TODAY -> "Выходной"
}

@Composable
private fun BigCountdown(seconds: Long, caption: String) {
    Column {
        Text(
            RuText.countdown(seconds),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun NextLessonCard(t: TimerState) {
    SchoolCard {
        Text("Следующий урок", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        val next = t.next
        if (next == null) {
            Text(
                "Нет предстоящих уроков. Заполните расписание — и здесь появится информация.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SchoolCard
        }
        val dow = ((next.dayOfWeek - 1) % 7) + 1
        Text(next.subject, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        InfoLine(Icons.Rounded.AccessTime, "${RuText.relativeDay(t.nextDayOffset, dow)}, ${RuText.minutes(next.startMinute)}–${RuText.minutes(next.endMinute)}")
        InfoLine(Icons.Rounded.Place, if (next.room.isBlank()) "Кабинет не указан" else "Кабинет ${next.room}")
        InfoLine(Icons.Rounded.Person, if (next.teacher.isBlank()) "Учитель не указан" else next.teacher)
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TodayLessonRow(number: Int, lesson: Lesson, isCurrent: Boolean, isPast: Boolean) {
    val container = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
    SchoolCard(
        modifier = Modifier.alpha(if (isPast) 0.55f else 1f).animateContentSize(),
        containerColor = container
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(
                    if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(12.dp))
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
            Text(
                "${RuText.minutes(lesson.startMinute)}\n${RuText.minutes(lesson.endMinute)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
