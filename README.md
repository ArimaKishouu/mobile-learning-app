# AQA Learning MVP (Android)

## Что реализовано

- Android-клиент на Kotlin + Jetpack Compose + Navigation Compose + MVVM (`ViewModel` + `StateFlow`).
- Основные экраны MVP:
  - `DashboardScreen`
  - `CoursesScreen`
  - `ModuleDetailsScreen`
  - `TheoryScreen`
  - `TaskScreen`
  - `SandboxScreen`
  - `ProfileScreen`
  - `AnalyticsScreen`
- Базовая учебная логика:
  - теория в микроформате;
  - практические задания (single choice, multiple choice, порядок шагов, выбор локатора);
  - sandbox-сценарии с rule-based проверкой;
  - клиентская аналитика и агрегированные метрики прогресса.

## Какие данные пока mock

- Пользователь, курсы, модули, уроки, рекомендации, прогресс.
- Набор задач и теоретических карточек.
- Sandbox-сценарии и проверка решений.
- Analytics/telemetry события хранятся локально в памяти.

## Что уже готово для интеграции с API

- `LearningRepository` и `LearningLocalDataSource`/`LearningRemoteDataSource` разделены по абстракциям.
- `LearningRepositoryImpl` уже принимает `remote` источник (сейчас `NoOp`).
- Analytics отделена через:
  - `AnalyticsTelemetry` (хранилище/транспорт событий),
  - `AnalyticsRepository` (трекер + метрики).
- Для перехода на backend достаточно:
  - добавить remote-реализации источников;
  - заменить `NoOpLearningRemoteDataSource`;
  - заменить `LocalAnalyticsTelemetry` на отправку событий в API.

