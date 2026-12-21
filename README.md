# SchoolMate 1.1.0

[Русский](#русский) · [English](#english)

---

## Русский

**SchoolMate** — школьный помощник для учеников: показывает расписание, следующий урок, время до звонка и домашние задания. Работает полностью офлайн, без регистрации и платных сервисов.

### Возможности

- **Главная**: текущая дата и день недели, следующий урок (кабинет, учитель), обратный отсчёт, список уроков на сегодня с подсветкой текущего.
- **Расписание** на всю неделю: добавление, редактирование и удаление уроков (предмет, начало, окончание, кабинет, учитель). Проверка ввода, включая запрет пересечения уроков.
- **Таймер**: определяет текущий урок, перемену, время до следующего урока и до конца учебного дня. Обновляется каждую секунду; состояние вычисляется по системным часам, поэтому корректно после сворачивания и перезапуска.
- **Домашние задания**: добавление, изменение, удаление; предмет, описание, срок, статус «выполнено»; фильтры «Активные / Выполненные / Все»; подсветка просроченных.
- **Уведомления**: напоминание за 5/10/15/30 минут до урока; напоминание о заданиях за день до срока и в день срока в выбранное время; запрос разрешения `POST_NOTIFICATIONS` (Android 13+); восстановление после перезагрузки; тестовое уведомление.
- **Четвертная оценка**: калькулятор — вводите оценки 2–5, получаете среднее и итоговую оценку (от x,5 и выше — вверх).
- **Каникулы**: переключатель в настройках отключает напоминания, таймер и показывает «Каникулы» в виджетах.
- **Виджеты**: «Следующий урок» (с живым обратным отсчётом) и «Уроки сегодня».
- **Экспорт и импорт**: расписание, задания и настройки в один JSON-файл.
- **Хранение**: Room (уроки, задания) и DataStore (настройки) — всё локально.

### Технологии

Kotlin, Jetpack Compose, Material 3, Room, DataStore, MVVM (ViewModel + StateFlow), Navigation Compose, Gradle Kotlin DSL (AGP 8.5.2, Kotlin 1.9.24, KSP). minSdk 26, targetSdk 34.

### Архитектура

```
data/           Room-сущности, DAO, репозитории, DataStore
domain/         чистая логика: TimerLogic, ReminderLogic, Validators, RuText
notifications/  NotificationHelper, ReminderScheduler (AlarmManager), receivers
ui/             ViewModel'и, экраны Compose, тема, общие компоненты
```

### Сборка

Требования: JDK 17, Android SDK (platform 34), доступ к интернету для загрузки зависимостей Gradle.

```bash
export ANDROID_HOME=/путь/к/Android/Sdk   # либо создайте local.properties с sdk.dir=...
./gradlew assembleDebug
```

Готовый APK: `app/build/outputs/apk/debug/app-debug.apk`

Либо откройте проект в Android Studio (Koala или новее) и нажмите Run.

### Замечания

- Напоминания используют неточные будильники (`setAndAllowWhileIdle`), чтобы не требовать разрешение на точные будильники; в режиме энергосбережения они могут сдвигаться на несколько минут.

---

## English

**SchoolMate** is a student's school companion: weekly timetable, next lesson, countdown to the bell and homework tracking. Fully offline — no account, no paid services.

### Features

- **Home**: current date and weekday, next lesson (room, teacher), live countdown, today's lessons with the current one highlighted.
- **Timetable** for the whole week: add, edit and delete lessons (subject, start, end, room, teacher). Input validation, including overlap detection.
- **Timer**: detects the current lesson, break, time to the next lesson and to the end of the school day. Ticks every second; state is derived from the system clock, so it stays correct after backgrounding and restarts.
- **Homework**: add, edit, delete; subject, description, due date, done status; Active / Done / All filters; overdue highlighting.
- **Notifications**: reminders 5/10/15/30 min before lessons; homework reminders the day before and on the due date at a chosen time; `POST_NOTIFICATIONS` runtime permission handling (Android 13+); rescheduling after reboot; test notification.
- **Quarter grade**: a calculator — enter grades 2–5 and get the average and the final grade (x.5 and above rounds up).
- **Vacation mode**: a switch in settings turns off reminders and the timer, and widgets show "Vacation".
- **Widgets**: "Next lesson" (with a live countdown) and "Today's lessons".
- **Export / import**: timetable, homework and settings in a single JSON file.
- **Storage**: Room (lessons, homework) and DataStore (settings) — everything is local.

### Tech stack

Kotlin, Jetpack Compose, Material 3, Room, DataStore, MVVM (ViewModel + StateFlow), Navigation Compose, Gradle Kotlin DSL (AGP 8.5.2, Kotlin 1.9.24, KSP). minSdk 26, targetSdk 34.

### Build

Requirements: JDK 17, Android SDK (platform 34), internet access to download Gradle dependencies.

```bash
export ANDROID_HOME=/path/to/Android/Sdk   # or create local.properties with sdk.dir=...
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

Or open the project in Android Studio (Koala or newer) and press Run.

### Notes

- Reminders use inexact alarms (`setAndAllowWhileIdle`) so no exact-alarm permission is needed; under battery saver they may be delayed by a few minutes.
