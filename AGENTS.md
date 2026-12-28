# AGENTS.md — Инструкция для ИИ-ассистентов и команды SplitCheck

> ⚠️ **ПРАВИЛО ДЛЯ ЛЮБОГО ИИ (ЧИТАТЬ ПЕРВЫМ)**:
> 1. Перед любыми правками в проекте прочитайте этот файл (`AGENTS.md`) целиком и сверьтесь с зоной ответственности текущего участника команды.
> 2. Запрещено создавать дубликаты файлов или классов (никаких суффиксов New, V2, Copy, Updated, Fixed, Temp, Backup). Всегда редактируйте существующие файлы на месте.
> 3. Запрещено трогать папку `docs/`, выполнять git commit/push или подделывать git-историю.
> 4. Запрещено менять чужой слой архитектуры (data / domain / di / ui) без явного запроса.
> 5. **ОТЛОЖЕНО НА ФИНАЛ (ПУНКТ 5)**: Создание файлов `REPORT_DRAFT.md` и `DEFENSE_NOTES.md` отложено на финальную стадию. В конце каждого ответа ИИ обязан кратко напоминать о невыполненных пунктах из раздела отложенных задач. Как только пользователь скажет «все задачи закончены / делай пункт 5», выполните его полностью.
> 6. **СВЕТЛАЯ ТЕМА (ЗАЩИТА)**: Полноценное переключение Light / Dark / System (с дефолтным значением LIGHT) и встроенным переключателем в UI уже реализовано. Запрещено ломать контраст или возвращать values-night/.
> 7. **ЯЗЫКИ (kk/en/ru)**: рабочие локализации (русский, казахский, английский) и переключатель языка уже добавлены — не удалять и не ломать.

---

## 👥 РАЗДЕЛЕНИЕ РОЛЕЙ (КОМАНДА ИЗ 4 ЧЕЛОВЕК)

### Студент 1 (Room и локальные данные)
- **Пакеты и файлы**: `app/src/main/java/com/splitcheck/app/data/local/` (`AppDatabase.kt`, `Converters.kt`, `SettingsStore.kt`, `dao/`, `entity/`), `app/schemas/`, `app/src/androidTest/java/com/splitcheck/app/data/local/DaoTest.kt`.
- **Задачи**: Проектирование схемы БД, DAO, миграции Room (`Migration(1, 2)`), валидация схем JSON, защита от каскадного удаления и проверка связанных трат.

### Студент 2 (Сеть и WorkManager)
- **Пакеты и файлы**: `app/src/main/java/com/splitcheck/app/data/remote/` (`RatesApi.kt`, `RatesResponseDto.kt`), `app/src/main/java/com/splitcheck/app/data/repository/RatesRepositoryImpl.kt`, `app/src/main/java/com/splitcheck/app/data/worker/RatesRefreshWorker.kt`, `app/src/main/java/com/splitcheck/app/domain/model/RatesError.kt`, `app/src/test/java/com/splitcheck/app/data/repository/RatesRepositoryTest.kt`.
- **Задачи**: Интеграция Retrofit, офлайн-first стратегия кэширования курсов валют, обработка сетевых ошибок и фоновое обновление через WorkManager.

### Студент 3 (Расчёты, репозитории и ViewModel)
- **Пакеты и файлы**: `app/src/main/java/com/splitcheck/app/domain/` (`Money.kt`, `CurrencyConverter.kt`, `SplitCalculator.kt`, `DebtCalculator.kt`, `SpendingStats.kt`, `ShareTextBuilder.kt`, `model/`, `repository/`), `app/src/main/java/com/splitcheck/app/data/repository/` (`ExpenseRepositoryImpl.kt`, `FriendRepositoryImpl.kt`, `Mappers.kt`), все ViewModel в `ui/*`, а также Unit-тесты в `app/src/test/`.
- **Задачи**: Бизнес-логика, математика распределения долей (`BigDecimal`), алгоритмы минимизации долгов, репозитории и тесты для ViewModel.

### Студент 4 (Дизайн, Compose UI и UX)
- **Пакеты и файлы**: `app/src/main/java/com/splitcheck/app/ui/home/HomeScreen.kt`, `app/src/main/java/com/splitcheck/app/ui/addexpense/AddExpenseScreen.kt`, `app/src/main/java/com/splitcheck/app/ui/friends/FriendsScreen.kt`, `app/src/main/java/com/splitcheck/app/ui/summary/SummaryScreen.kt`, `ShareIntent.kt`, `AppNavHost.kt`, `ui/components/`, `ui/theme/Theme.kt`, `res/values/strings.xml`, `res/values-kk/strings.xml`, `res/xml/file_paths.xml`.
- **Задачи**: Интерфейс на Jetpack Compose, Material 3, адаптивные макеты, навигация, локализация на казахский язык (`values-kk`), шаринг чеков и UX.

### Общие файлы (Требуют согласования и аккуратности)
- `di/AppContainer.kt`, `SplitCheckApp.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `README.md`.

---

## 📊 ТЕКУЩИЙ СТАТУС ЗАДАЧ
- [x] Этап 1: Аудит БД (Room Migration 1→2), сетевой слой, WorkManager, lifecycle, UI адаптивность, валидация `SplitCalculator`.
- [x] Этап 2: Уникальные фишки (чаевые, поиск, оптимизация долгов до/после, Settle Up, реквизиты, ручной курс, казахская локализация).
- [x] Этап 3: Unit-тесты (112 тестов успешно пройдены: Domain, Repositories, ViewModels, помощник); `DaoTest` на эмуляторе — 9 тестов.
- [x] Этап 4: Реактивное переключение языка (Системный / Русский / Қазақша) с локальной конфигурацией в `MainActivity` и чипом в `HomeScreen`.
- [x] Помощник и руководство внутри приложения (`ui/assistant/`), индиго-дизайн.
- [ ] **Этап 5 (Отложено на финал)**: черновики `REPORT_DRAFT.md` и `DEFENSE_NOTES.md` созданы; осталось вписать ФИО, ИИ-инструменты и ссылку на APK.

---

## ⏳ ОТЛОЖЕНО НА ФИНАЛ (ПУНКТ 5) — НЕ УДАЛЯТЬ И НЕ ПРОПУСКАТЬ
Ниже приведены задачи, которые **необходимо выполнить перед защитой**, когда пользователь даст команду «все задачи закончены / делай пункт 5»:

1. **Создать `REPORT_DRAFT.md`**:
   - Структура итогового PDF-отчёта курсового проекта.
   - Распределение ролей участников по материалам из `docs/`.
   - Таблица итоговых изменений и архитектурных компонентов.
   - **Обязательный раздел декларации использования ИИ по регламенту ПМУА 007-26**: подробный перечень использованных ИИ-ассистентов и характера их задач (написание бойлерплейта, рефакторинг, отладка тестов).
   - Поля для ссылок на GitHub, готовый APK и скриншоты Memory Profiler / LeakCanary.

2. **Создать `DEFENSE_NOTES.md`**:
   - Объяснение ключевых проектных решений по всем 4 слоям (Data, Domain, DI, UI).
   - Ответы на 3 вероятных теоретических вопроса для защиты курсовой (например: почему `BigDecimal` вместо `Double`, как работают Room-миграции, стратегия офлайн-first и WorkManager).

3. **Ручные задачи команды (выполняют студенты)**:
   - Регулярные коммиты в репозиторий GitHub от всех 4 участников в течение 3–4 недель разработки.
   - Прогон приложения на реальном устройстве / эмуляторе с LeakCanary / Android Studio Memory Profiler, снятие скриншотов об отсутствии утечек памяти.
   - Запуск `androidTest` (`DaoTest`) на эмуляторе.
   - Проверка вёрстки на узких экранах (320–360 dp), в альбомной ориентации, в тёмной теме и на казахском языке.
   - Компиляция финального PDF-отчёта и сборка релизного/отладочного APK.
