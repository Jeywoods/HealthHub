# Health Hub

Android-приложение для просмотра и редактирования шагов и веса из **Health Connect**. Написано на Kotlin и Jetpack Compose (Material 3), архитектура MVVM, ручной DI.

## Возможности

- Список записей шагов и веса за выбранный период (по умолчанию — последние 7 дней).
- Выбор периода одним календарём (диапазон дат).
- Добавление, редактирование и удаление собственных записей.
- Записи других приложений открываются только для просмотра — редактировать и удалять их нельзя.
- Шаги показываются с интервалом времени, вес — с датой и временем.
- Светлая и тёмная темы, цвета системных панелей подстраиваются под тему.
- Данные никуда не отправляются: приложение работает только с Health Connect на устройстве.

## Стек

| Что | Версия / технология |
|---|---|
| Язык | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Архитектура | MVVM, слои `ui` / `domain` / `data` / `di` |
| Health Connect | `androidx.health.connect:connect-client:1.1.0` |
| Compose BOM | 2026.09.00 |
| AGP / Kotlin Compose | 9.2.1 / 2.4.21 |
| Gradle | 9.8.1, JDK 21 |
| minSdk / targetSdk / compileSdk | 28 / 36 / 37 |

## Требования

- Android 9+ (API 28). На Android 14+ Health Connect встроен, на Android 9–13 нужно установить приложение **Health Connect** из Play Store.
- Android Studio (или JDK 21 + Android SDK 37).
- Для сборки из консоли — Gradle 9.8.1.

## Сборка и запуск

```bash
# один раз: в проекте нет gradle-wrapper.jar
gradle wrapper

# сборка debug APK
./gradlew :app:assembleDebug

# на Windows
gradlew.bat :app:assembleDebug

# юнит-тесты
./gradlew :app:testDebugUnitTest
```

APK появится в `app/build/outputs/apk/debug/app-debug.apk`. Установить на подключённое устройство:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Если `local.properties` отсутствует, Android Studio создаст его сама; для консольной сборки укажите `sdk.dir` вручную или задайте `ANDROID_HOME`.

## Разрешения

Приложение запрашивает в Health Connect:

- `READ_STEPS`, `WRITE_STEPS` — чтение и изменение шагов;
- `READ_WEIGHT`, `WRITE_WEIGHT` — чтение и изменение веса.

Также в манифесте объявлены activity для политики конфиденциальности (`ACTION_SHOW_PERMISSIONS_RATIONALE`) и экрана использования разрешений (`PermissionUsage`), как требуют правила Health Connect.

## Структура проекта

```
app/src/main/java/com/example/healthhub/
├── MainActivity.kt
├── ui/
│   ├── theme/        Color.kt, Theme.kt, Type.kt
│   ├── components/   Formatters.kt, EntryCard.kt, DateRangeButton.kt, DateButton.kt
│   └── screens/
│       ├── main/     MainScreen.kt, MainViewModel.kt
│       ├── editor/   Editor.kt, EntryDialog.kt, EntryEditorViewModel.kt
│       └── privacy/  PrivacyScreen.kt
├── domain/           Model.kt, Repository.kt, SaveEntry.kt
├── data/             HealthConnectRepository.kt, Repositories.kt
└── di/               HealthApp.kt (HealthApp + AppContainer)
```

- `domain` — модели (`EntryType`, `EntryDraft`, `HealthEntry`), интерфейсы репозитория и валидация `SaveEntry`; не зависит от Android и Health Connect.
- `data` — чтение/запись записей через Health Connect.
- `ui` — экраны, компоненты, темы и ViewModel.
- `di` — `AppContainer`: создание клиента Health Connect, репозиториев, разрешений и `SaveEntry`.

## Как это работает

- `HealthConnectRepository.read()` читает все записи нужного типа за период (постранично, новые сверху) и для каждой проверяет `metadata.dataOrigin.packageName == packageName`: свои записи можно редактировать, чужие — нет.
- Приложение показывает **сырые записи** Health Connect и не агрегирует их. Поэтому шаги могут отображаться множеством небольших записей (например, по ~100 шагов): так их пишет источник (счётчик телефона, часы, фитнес-приложение), обычно пачками при синхронизации.
- Вес не вычисляется автоматически: его либо вводят вручную в Health Hub, либо он появляется из другого приложения Health Connect (умные весы и т.п.) и доступен только для просмотра.
- Список перечитывается при возврате в приложение и после любых изменений. Фоновой синхронизации нет.

## Ограничения

- Поддерживаются только шаги и вес.
- Нет суммирования и дедупликации записей из разных источников и группировки по дням.
- Время в диалоге вводится текстом в формате `ЧЧ:ММ`.

## Добавить новый тип данных

1. Добавить значение в `EntryType` (`domain/Model.kt`) и при необходимости поля в модель/диалог.
2. Создать наследника `HealthConnectRepository` в `data/Repositories.kt`.
3. Зарегистрировать репозиторий и разрешения в `AppContainer` (`di/HealthApp.kt`).
4. Добавить разрешения в `AndroidManifest.xml`.
5. Если у типа особые поля (как длительность у шагов) — поправить `EntryDialog`, `EntryEditorViewModel` и `SaveEntry`.
