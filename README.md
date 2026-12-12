<div align="center">

<img src="docs/assets/logo.svg" alt="WeekFlow logo" width="96" height="96" />

# WeekFlow

**Офлайн-расписание, умные задачи, календарь событий и фокус-таймер для Android**  
*Offline-first timetable, smart homework & task manager, recurring calendar, and focus/workout planner built with Jetpack Compose.*

[![Android CI](https://github.com/arch-revan-dev/WeekFlow/actions/workflows/android-ci.yml/badge.svg)](https://github.com/arch-revan-dev/WeekFlow/actions/workflows/android-ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/arch-revan-dev/WeekFlow?color=0A84FF&label=Release)](https://github.com/arch-revan-dev/WeekFlow/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/arch-revan-dev/WeekFlow/total?color=2563EB&label=Downloads)](https://github.com/arch-revan-dev/WeekFlow/releases)
[![Android API](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-34C759?logo=android&logoColor=white)](https://github.com/arch-revan-dev/WeekFlow/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License](https://img.shields.io/badge/License-Apache_2.0-5856D6)](LICENSE)
[![Offline First](https://img.shields.io/badge/Privacy-Offline--First%20%E2%80%A2%20No%20Trackers-10B981)](#-приватность-и-разрешения)

<br/>

[Скачать APK](#-установка) · [Скриншоты](#-скриншоты) · [Возможности](#-ключевые-возможности) · [Архитектура](#-архитектура-и-структура-проекта) · [Приватность](#-приватность-и-разрешения) · [Сборка](#-сборка-и-тестирование) · [Changelog](CHANGELOG.md)

### [⬇️ Скачать последнюю версию APK (GitHub Releases)](https://github.com/arch-revan-dev/WeekFlow/releases/latest)

</div>

---

## 📱 О проекте

Большинство планировщиков делятся на два лагеря: либо простое учебное расписание без полноценного задачника, либо перегруженный таск-менеджер без понимания пар, перемен и циклов недель.

**WeekFlow** объединяет наглядную сетку расписания, гибкий задачник с чек-листами и приоритетами, календарь повторяющихся событий и фокус-таймер в одном быстром нативном Android-приложении на **Jetpack Compose** и **Room**.

> **English TL;DR:** WeekFlow is a privacy-respecting, offline-first Android planner combining a customizable weekly timetable (Day / Table / Grid views, biweekly cycle, preset profiles, per-subject grades), a smart task & homework manager (auto-linking to the next class date, checklists, attachments with in-app viewer & clipboard copy), a recurring calendar, focus/workout timers, customizable navigation & glassmorphism surfaces (`Haze`), exact-alarm reminders, a configurable notification & user-activity log center, optional GitHub Releases auto-updates with micro-changelog, and Jetpack Glance home-screen widgets.

---

## 📸 Скриншоты

*На скриншотах показаны демонстрационные данные интерфейса `v4.7.0`.*

| Расписание: «День» (`Стекло` + `Капсула`) | Расписание: «Таблица» (Zoom) | Календарь: «Таблица» (Светлая тема) | Задачи и чек-листы (`Капсула +`) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/schedule-day.png" width="210" alt="Расписание: режим День с оценками и парящей капсулой" /> | <img src="docs/screenshots/schedule-table.png" width="210" alt="Расписание: недельная таблица с масштабированием" /> | <img src="docs/screenshots/calendar-table.png" width="210" alt="Календарь: недельная таблица в светлой теме" /> | <img src="docs/screenshots/tasks-list.png" width="210" alt="Умный список задач с чек-листами и Капсула +" /> |

---

## ✨ Ключевые возможности

### 📅 Расписание и Календарь
- **3 режима просмотра в обоих разделах**:
  - **День** — карточки занятий с длительностью, аудиторией, преподавателем, динамическими переменами и живым прогрессом текущего урока.
  - **Таблица** — масштабируемая матрица всей недели (`Zoom`) для обзора всех пар или событий на одном экране.
  - **Сетка** — наглядная часовая шкала с позиционированием параллельных событий.
- **Пресеты расписания** — отдельные профили под учёбу (семестры, числитель/знаменатель), работу или тренировки с автопереключением по датам и импортом/экспортом в JSON.
- **Повторяющиеся события и быстрый возврат к «Сегодня»** — настройка регулярных блоков по дням недели и мгновенный переход к текущей дате.
- **Оценки по предметам** — выставление оценок с привязкой к учебным неделям.

### 🎨 Гибкое оформление (`v4.7.0`)
- **3 стиля нижней навигации**: классическая **Полоса**, парящая **Капсула** и **Капсула +** с отдельной быстрой кнопкой `+`.
- **3 режима поверхностей**: **Плотная**, **Дымка** и **Стекло** с органичным полупрозрачным размытием на GPU через библиотеку `Haze`.
- **4 стиля карточек**: `Обводка`, `Полоса`, `Заливка`, `Минимал`, выбор плотности сетки, скругления углов, светлая и тёмная темы.

### ✅ Умный задачник и Вложения
- **Привязка к расписанию** — домашнее задание или задача привязывается к предмету и автоматически подставляет дату ближайшего занятия.
- **Структура и фильтрация** — приоритеты, чек-листы с прогрессом, заметки, фильтры (*Актуальные / По дням / По предметам / Готовые*) и меню быстрых действий по долгому нажатию.
- **Вложения** — прикреплённые фото открываются во встроенном lightbox-просмотрщике с копированием изображения в буфер обмена.

### ⏱ Таймеры, Тренировки и Уведомления
- **Фокус-таймер и режим тренировок** — поддержка подходов и интервалов отдыха для учебных и спортивных пресетов.
- **Регулярные напоминания** — плавный барабан выбора интервала (минуты/часы) или точного времени, расписание по дням недели и активному окну часов.
- **Точные уведомления** — срабатывание до начала пары/события через `AlarmManager` + утренние и вечерние сводки.
- **Центр уведомлений и журнал изменений** — единая история всех отправленных уведомлений и действий пользователя с фильтрами, отметкой прочтения и гибкими настройками хранения (`7 / 30 / 90 дней / Всегда`).
- **Автообновления с GitHub Releases** — опциональная автоматическая проверка новых релизов с уведомлением, микро-ченжлогом и прямой загрузкой/установкой APK из приложения (с белым списком доменов GitHub).

### 📲 Виджеты рабочего стола
- **Два виджета на Jetpack Glance** — ближайшие занятия и актуальные задачи на сегодня с кнопкой принудительного обновления.

---

## ⬇️ Установка

### Прямой APK из GitHub Releases
1. Откройте раздел [**Releases**](https://github.com/arch-revan-dev/WeekFlow/releases/latest) и скачайте **`WeekFlow-v*-release.apk`** (или `debug.apk`).
2. Откройте файл на Android-устройстве и при необходимости разрешите установку из браузера/файлового менеджера.

### Автообновления через Obtainium
Если вы используете open-source менеджер обновлений **[Obtainium](https://github.com/ImranR98/Obtainium)**:
1. Нажмите **Добавить приложение** и вставьте URL репозитория:  
   `https://github.com/arch-revan-dev/WeekFlow`
2. Obtainium будет автоматически отслеживать новые релизы и предлагать обновление в один тап.

---

## 🏗 Архитектура и структура проекта

Проект построен по принципам **Clean Architecture + MVVM (UDF)** с однонаправленным потоком состояния через Kotlin `StateFlow` и локальным источником истины в **Room**:

```mermaid
flowchart LR
    UI["Presentation (Jetpack Compose + Haze + Glance)"] --> VM["ViewModels (StateFlow / UDF)"]
    VM --> UC["Domain UseCases & Models"]
    UC --> REPO["Repositories"]
    REPO --> ROOM["Room SQLite"]
    REPO --> DS["DataStore Preferences"]
    REPO --> JSON["JSON Import/Export"]
    VM --> ALARM["AlarmManager & Notifications"]
```

```text
app/src/main/java/com/weekflow/app/
├── core/
│   ├── designsystem/   # Тема, токены, стили поверхностей (Haze), общие UI-компоненты
│   ├── focus/          # Менеджер фокус-таймера и тренировочных сессий
│   ├── localization/   # Профили и локализованные подписи
│   ├── notifications/  # AlarmManager, BootCompletedReceiver, каналы уведомлений
│   └── util/           # Утилиты дат, парсер цветов, работа с вложениями
├── data/
│   ├── local/          # Room Database (DAO/Entities), DataStore, производственный календарь
│   ├── repository/     # Реализация репозиториев
│   └── serialization/  # Импорт/экспорт пресетов в JSON
├── domain/
│   ├── model/          # Доменные модели, DTO и перечисления
│   ├── repository/     # Контракты репозиториев
│   └── usecase/        # Бизнес-логика (расчёт дня, цикла недель, следующей пары)
├── presentation/       # Экраны (Schedule, Calendar, Tasks, Settings, Editors, Navigation)
├── di/                 # Граф зависимостей Koin
└── widget/             # Виджеты рабочего стола на Jetpack Glance
```

---

## 🔒 Приватность и разрешения

WeekFlow спроектирован по принципу **privacy-by-design** и готов к независимым аудитам и открытым каталогам:

- **Offline-first, без телеметрии и облаков** — все расписания, задачи и журнал хранятся исключительно локально в Room SQLite. Разрешение `INTERNET` используется **только** для опциональной проверки и загрузки новых релизов с официального `api.github.com` / `github.com` (полностью отключается в Настройках → Обновления).
- **Нет трекеров, рекламы и закрытых SDK** — в проекте нет Firebase, Analytics, Crashlytics или рекламных модулей (полный список зависимостей открыт в [`gradle/libs.versions.toml`](gradle/libs.versions.toml)).
- Все данные хранятся локально в базе Room SQLite на устройстве и доступны для ручного экспорта в JSON.

### Используемые разрешения ([`AndroidManifest.xml`](app/src/main/AndroidManifest.xml))

| Разрешение | Назначение |
| :--- | :--- |
| `INTERNET` | Опциональная проверка новых версий и скачивание APK с официального GitHub Releases (`api.github.com` / `github.com` / `*.githubusercontent.com`). Пользовательские данные никогда не отправляются в сеть. |
| `REQUEST_INSTALL_PACKAGES` | Запуск системного установщика Android после скачивания нового APK-обновления через встроенный центр обновлений. |
| `POST_NOTIFICATIONS` | Показ локальных уведомлений о парах, событиях, задачах, регулярных напоминаниях и доступных обновлениях (Android 13+). |
| `SCHEDULE_EXACT_ALARM` | Планирование точных локальных будильников напоминаний через `AlarmManager`. |
| `USE_EXACT_ALARM` | Гарантированная доставка напоминаний расписания и календаря точно по времени. |
| `RECEIVE_BOOT_COMPLETED` | Автоматическое восстановление запланированных уведомлений и виджетов после перезагрузки телефона. |
| `VIBRATE` | Тактильный отклик для уведомлений и завершения фокус-таймера. |

---

## 🛠 Технологический стек

| Слой | Технологии |
| :--- | :--- |
| **Язык и асинхронность** | Kotlin `2.1.0`, Coroutines & `StateFlow` |
| **UI и эффекты** | Jetpack Compose (`BOM 2026.03.01`), Material 3, Haze `1.6.10` (GPU blur) |
| **Навигация** | Jetpack Navigation 3 (`navigation3-ui`, `navigation3-runtime`) |
| **Хранение и сериализация** | Room `2.7` (SQLite), DataStore `1.1.2`, Kotlinx Serialization `1.8.0` |
| **Внедрение зависимостей** | Koin `4.0.0` |
| **Виджеты и фон** | Jetpack Glance `1.1.1`, `AlarmManager`, `BootCompletedReceiver` |
| **Сборка и платформа** | AGP `9.0.1`, KSP `2.1.0-1.0.29`, JVM `17`, `minSdk 26`, `targetSdk 36` |

---

## 🚀 Сборка и тестирование

Требования: **JDK 17** и **Android SDK (API 36)**.

```bash
git clone https://github.com/arch-revan-dev/WeekFlow.git
cd WeekFlow

# Запуск JVM unit-тестов
./gradlew testDebugUnitTest

# Сборка Debug APK
./gradlew assembleDebug

# Сборка Release APK
./gradlew assembleRelease
```

Каждый push и pull request автоматически проверяется в [**GitHub Actions**](.github/workflows/android-ci.yml) (unit-тесты + сборка debug APK).

---

## 🤝 Участие в проекте и документы

- [**История изменений (CHANGELOG.md)**](CHANGELOG.md) — подробный список релизов по формату *Keep a Changelog*.
- [**Руководство для контрибьюторов (CONTRIBUTING.md)**](CONTRIBUTING.md) — правила веток, проверки и PR.
- [**Кодекс поведения (CODE_OF_CONDUCT.md)**](CODE_OF_CONDUCT.md) — стандарты общения в сообществе.
- [**Политика безопасности (SECURITY.md)**](SECURITY.md) — приватное сообщение об уязвимостях.

---

## 💛 Поддержка проекта и выход в магазины

**WeekFlow** полностью бесплатен и открыт под свободной лицензией.

Сейчас у проекта пока нет официальных публикаций в магазинах приложений из-за платных аккаунтов разработчика (**\$25** разово за **Google Play** и **\$99/год** за **Apple App Store**). Поддержать проект можно уже сейчас:

- Поставьте ⭐ **Star** репозиторию — это помогает другим пользователям находить WeekFlow.
- Делитесь баг-репортами и идеями в [**Issues**](https://github.com/arch-revan-dev/WeekFlow/issues).
- Для публикации нового личного аккаунта в Google Play требуется закрытый тест минимум с **12 тестировщиками в течение 14 дней подряд** — следите за набором в **Releases** / **Issues**, если готовы поучаствовать.

---

## 📄 Лицензия и права на бренд

Исходный код **WeekFlow** распространяется по лицензии **[Apache License 2.0](LICENSE)**.

**Важно о названии и иконках (см. [`NOTICE`](NOTICE)):**
- Свободная лицензия Apache 2.0 распространяется **только на исходный код** (раздел 6 лицензии не передаёт права на товарные знаки и фирменный стиль).
- Название **WeekFlow**, логотип и иконки приложения остаются за оригинальным автором (`arch-revan-dev`). При публикации форков или собственных сборок в магазинах приложений необходимо использовать собственное название, `applicationId` и иконку.
