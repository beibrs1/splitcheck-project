# SplitCheck 💸

> 📌 **Важно для команды и ИИ-ассистентов**: перед началом работы обязательно ознакомьтесь с [AGENTS.md](AGENTS.md) и регламентом отложенных задач (Пункт 5).

**SplitCheck** — современное Android-приложение для совместного учета расходов, автоматического разделения чеков, конвертации валют, оптимизации долгов и расчетов между друзьями.

---

## 🛠 Технологический стек (Tech Stack)
- **Язык**: Kotlin
- **UI**: Jetpack Compose, Material 3, Adaptive Layouts
- **Архитектура**: Clean Architecture (Data / Domain / UI / DI)
- **Асинхронность**: Kotlin Coroutines & Flows (`StateFlow`, `collectAsStateWithLifecycle`)
- **База данных**: Room (Entity, DAO, TypeConverters, Migration 1→2, Export Schema)
- **Сеть**: Retrofit, Kotlinx Serialization, OkHttp (с таймаутами и обработкой ошибок)
- **Фоновые задачи**: WorkManager (`RatesRefreshWorker` с экспоненциальным backoff)
- **Тестирование**: JUnit 4, Coroutines Test, MockWebServer

---

## 🏛 Архитектура проекта
Проект разделен на изолированные пакеты в `com.splitcheck.app`:
- `data/` — локальная БД (Room DAO, Entities), репозитории, сетевые клиенты (Retrofit), WorkManager.
- `domain/` — бизнес-логика (`DebtCalculator`, `SplitCalculator`, `CurrencyConverter`, `Money`, модели).
- `di/` — ручное внедрение зависимостей (`AppContainer`).
- `ui/` — экраны на Jetpack Compose (`home`, `addexpense`, `friends`, `summary`, `assistant`, `components`, `theme`, `navigation`).

---

## ✨ Уникальные особенности (Production-ready)
1. **Многовалютность и офлайн-режим**: Автоматическое обновление курсов валют через Open Exchange Rates API с кэшированием в Room и фоновой синхронизацией через WorkManager. Поддержка ручного ввода курса при отсутствии сети.
2. **Умная оптимизация долгов**: Алгоритм минимизации транзакций с наглядным сравнением «До оптимизации vs После оптимизации».
3. **Расширенные режимы сплита**: Разделение поровну, по точным суммам, процентам, долям с учетом чаевых и сервисного сбора.
4. **Учет возврата долгов (Settle Up)**: Фиксация возвратов без искажения общей статистики трат (`SpendingStats`).
5. **Экспорт и шаринг**: Генерация текста отчета и чеков с реквизитами для перевода.
6. **Локализация**: Полная поддержка казахского (`values-kk`), русского и английского (`values-en`) языков.
7. **Помощник и руководство**: офлайн-помощник на правилах понимает фразы вроде «Такси 4500 с Тимуром», отвечает на вопросы о долгах и тратах; трата сохраняется только после подтверждения.

---

## 🚀 Сборка и запуск
1. Клонируйте репозиторий и откройте в Android Studio (Ladybug / Jellyfish или новее).
2. Выполните синхронизацию Gradle (`Sync Project with Gradle Files`).
3. Запустите сборку:
   ```bash
   ./gradlew assembleDebug
   ```
4. Установите приложение на устройство или эмулятор.

---

## 🧪 Запуск тестов
Для запуска всех модульных тестов:
```bash
./gradlew testDebugUnitTest
```

---

## 👥 Распределение ролей (Курсовой проект)
1. **Студент 1 (База данных и Room)**:
   - Проектирование схемы БД, Entities, DAO.
   - Миграции Room (`Migration(1, 2)`) и валидация через schema JSON.
   - Защита от каскадного удаления и проверка связанных трат.
2. **Студент 2 (Сеть и WorkManager)**:
   - Интеграция Retrofit и Kotlinx Serialization для загрузки актуальных курсов валют.
   - Офлайн-first стратегия кэширования и обработка сетевых ошибок (`RatesError`).
   - Фоновое обновление курсов через `RatesRefreshWorker` с ограничениями сети.
3. **Студент 3 (Расчеты, репозитории и ViewModel)** — [bazarbajalizan27](https://github.com/bazarbajalizan27):
   - Зона ответственности: `domain/` (`Money`, `CurrencyConverter`, `SplitCalculator`, `DebtCalculator`, `SpendingStats`, `ShareTextBuilder`, `model/`, `repository/`), `data/repository/` (`ExpenseRepositoryImpl`, `FriendRepositoryImpl`, `Mappers`), ViewModel экранов в `ui/*/` и их тесты.
   - Разработка математических алгоритмов расчета долей (`SplitCalculator`) и минимизации долгов (`DebtCalculator`).
   - Работа с `BigDecimal` для исключения ошибок округления денежных сумм.
   - Написание комплексных Unit-тестов для бизнес-логики и ViewModels.
4. **Студент 4 (Дизайн, UI и адаптивность)**:
   - Реализация интерфейса на Jetpack Compose (Material 3, Material You, кастомные карточки и анимации).
   - Адаптивная навигация (`AppNavHost`, `NavigationRail` для планшетов, поддержка Edge-to-Edge и клавиатуры).
   - Локализация на казахский язык (`values-kk`), шаринг итогов и UX-улучшения (Undo-снэкбар, поиск).
