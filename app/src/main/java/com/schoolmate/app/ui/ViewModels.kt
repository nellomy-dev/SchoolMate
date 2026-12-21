package com.schoolmate.app.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.schoolmate.app.AppContainer
import com.schoolmate.app.SchoolMateApp
import com.schoolmate.app.data.AppSettings
import com.schoolmate.app.data.BackupFormatException
import com.schoolmate.app.data.SettingsRepository
import com.schoolmate.app.notifications.ReminderScheduler
import com.schoolmate.app.data.Homework
import com.schoolmate.app.data.HomeworkRepository
import com.schoolmate.app.data.Lesson
import com.schoolmate.app.data.LessonRepository
import com.schoolmate.app.domain.TimerLogic
import com.schoolmate.app.domain.TimerState
import com.schoolmate.app.notifications.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

open class BaseViewModel : ViewModel() {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    protected fun post(message: String) {
        _messages.tryEmit(message)
    }

    protected fun launchSafe(success: String? = null, error: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                success?.let { post(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SchoolMate", error, e)
                post(error)
            }
        }
    }
}

// ---------- Главная ----------

class HomeUiState(
    val now: LocalDateTime,
    val todayLessons: List<Lesson>,
    val timer: TimerState,
    val vacation: Boolean
)

class HomeViewModel(
    repo: LessonRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler
) : BaseViewModel() {
    private val ticker = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }

    /** Обновляется каждую секунду, пока экран виден; после возврата из фона пересчитывается по часам. */
    val state: StateFlow<HomeUiState?> = combine(repo.lessons, settingsRepository.settings, ticker) { lessons, settings, now ->
        HomeUiState(
            now = now,
            todayLessons = lessons.filter { it.dayOfWeek == now.dayOfWeek.value }.sortedBy { it.startMinute },
            timer = TimerLogic.compute(lessons, now),
            vacation = settings.vacationMode
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun endVacation() = launchSafe(error = "Не удалось выключить каникулы") {
        settingsRepository.setVacation(false)
        scheduler.rescheduleAll()
    }
}

// ---------- Расписание ----------

class ScheduleViewModel(private val repo: LessonRepository) : BaseViewModel() {
    val lessons: StateFlow<List<Lesson>?> =
        repo.lessons.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _selectedDay = MutableStateFlow(LocalDate.now().dayOfWeek.value)
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    fun selectDay(day: Int) {
        _selectedDay.value = day
    }

    fun save(lesson: Lesson) = launchSafe(
        success = "Урок сохранён", error = "Не удалось сохранить урок"
    ) { repo.save(lesson) }

    fun delete(lesson: Lesson) = launchSafe(
        success = "Урок удалён", error = "Не удалось удалить урок"
    ) { repo.delete(lesson) }
}

// ---------- Домашние задания ----------

enum class HomeworkFilter(val title: String) { ACTIVE("Активные"), DONE("Выполненные"), ALL("Все") }

class HomeworkViewModel(
    private val repo: HomeworkRepository,
    lessonRepo: LessonRepository
) : BaseViewModel() {
    private val all: StateFlow<List<Homework>?> =
        repo.homework.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _filter = MutableStateFlow(HomeworkFilter.ACTIVE)
    val filter: StateFlow<HomeworkFilter> = _filter.asStateFlow()

    val items: StateFlow<List<Homework>?> = combine(all, _filter) { list, f ->
        list?.filter {
            when (f) {
                HomeworkFilter.ACTIVE -> !it.isDone
                HomeworkFilter.DONE -> it.isDone
                HomeworkFilter.ALL -> true
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activeCount: StateFlow<Int> = all.map { list -> list?.count { !it.isDone } ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Предметы из расписания — подсказки при создании задания. */
    val subjectSuggestions: StateFlow<List<String>> = lessonRepo.lessons
        .map { l -> l.map { it.subject }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFilter(f: HomeworkFilter) {
        _filter.value = f
    }

    fun save(hw: Homework) = launchSafe(
        success = "Задание сохранено", error = "Не удалось сохранить задание"
    ) { repo.save(hw) }

    fun setDone(hw: Homework, done: Boolean) = launchSafe(
        error = "Не удалось изменить статус"
    ) { repo.setDone(hw, done) }

    fun delete(hw: Homework) = launchSafe(
        success = "Задание удалено", error = "Не удалось удалить задание"
    ) { repo.delete(hw) }
}

// ---------- Настройки ----------

class SettingsViewModel(private val container: AppContainer) : BaseViewModel() {
    private val repo = container.settingsRepository

    val settings: StateFlow<AppSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun update(block: suspend () -> Unit) = launchSafe(error = "Не удалось сохранить настройки") {
        block()
        container.scheduler.rescheduleAll()
    }

    fun setLessonReminders(enabled: Boolean) = update { repo.setLessonReminders(enabled) }
    fun setLessonLead(minutes: Int) = update { repo.setLessonLeadMinutes(minutes) }
    fun setHomeworkReminders(enabled: Boolean) = update { repo.setHomeworkReminders(enabled) }
    fun setHomeworkTime(hour: Int, minute: Int) = update { repo.setHomeworkTime(hour, minute) }
    fun setVacation(enabled: Boolean) = update { repo.setVacation(enabled) }

    fun exportBackup(uri: Uri) = launchSafe(
        success = "Данные сохранены в файл", error = "Не удалось сохранить файл"
    ) { container.backupRepository.export(uri) }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                container.backupRepository.import(uri)
                post("Данные загружены из файла")
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupFormatException) {
                post(e.message ?: "Неверный файл резервной копии")
            } catch (e: Exception) {
                Log.e("SchoolMate", "Ошибка импорта", e)
                post("Не удалось прочитать файл")
            }
        }
    }

    fun sendTestNotification() {
        val shown = NotificationHelper.show(
            container.appContext, 1, NotificationHelper.CHANNEL_LESSONS,
            "SchoolMate", "Так будут выглядеть напоминания об уроках и заданиях"
        )
        post(if (shown) "Тестовое уведомление отправлено" else "Уведомления отключены — разрешите их в настройках")
    }
}

// ---------- Фабрика ----------

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SchoolMateApp).container

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { HomeViewModel(container().lessonRepository, container().settingsRepository, container().scheduler) }
        initializer { ScheduleViewModel(container().lessonRepository) }
        initializer { HomeworkViewModel(container().homeworkRepository, container().lessonRepository) }
        initializer { SettingsViewModel(container()) }
    }
}
