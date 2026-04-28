package com.iaveryanov.aqalearning.data.mock

import com.iaveryanov.aqalearning.data.model.Course
import com.iaveryanov.aqalearning.data.model.LearningModule
import com.iaveryanov.aqalearning.data.model.Lesson
import com.iaveryanov.aqalearning.data.model.ModuleStatus
import com.iaveryanov.aqalearning.data.model.Progress
import com.iaveryanov.aqalearning.data.model.Recommendation
import com.iaveryanov.aqalearning.data.model.Task
import com.iaveryanov.aqalearning.data.model.TaskOption
import com.iaveryanov.aqalearning.data.model.User

object MockLearningDataSource {

    val demoUser: User =
        User(
            id = "user_demo_001",
            name = "Demo User",
            email = "demo.user@example.com",
            enrolledCourseIds = listOf("course_automation_testing"),
        )

    private val moduleBasicsTesting = LearningModule(
        id = "module_testing_basics",
        courseId = "course_automation_testing",
        title = "Основы тестирования",
        description = "Типы тестов, уровни тестирования и роль QA в продуктовой команде.",
        status = ModuleStatus.COMPLETED,
        order = 1,
        lessons = listOf(
            Lesson(
                id = "lesson_testing_basics_1",
                moduleId = "module_testing_basics",
                title = "Что такое тестирование",
                content = "Введение в цель тестирования и жизненный цикл дефектов.",
                tasks = listOf(
                    Task(
                        id = "task_testing_basics_1",
                        lessonId = "lesson_testing_basics_1",
                        question = "Какова основная цель тестирования?",
                        options = listOf(
                            TaskOption("opt_tb_1", "Подтвердить отсутствие ошибок"),
                            TaskOption("opt_tb_2", "Снизить риски качества продукта"),
                            TaskOption("opt_tb_3", "Только автоматизировать регрессию"),
                        ),
                        correctOptionId = "opt_tb_2",
                        explanation = "Тестирование снижает риски, но не доказывает абсолютное отсутствие дефектов.",
                    ),
                ),
            ),
        ),
    )

    private val moduleIntroAutomation = LearningModule(
        id = "module_intro_automation",
        courseId = "course_automation_testing",
        title = "Введение в автоматизацию",
        description = "Когда и что стоит автоматизировать, базовые подходы и ограничения.",
        status = ModuleStatus.IN_PROGRESS,
        order = 2,
        lessons = listOf(
            Lesson(
                id = "lesson_intro_automation_1",
                moduleId = "module_intro_automation",
                title = "Пирамида тестирования",
                content = "Юнит, интеграционные и UI-тесты: баланс покрытия и скорости.",
            ),
        ),
    )

    private val moduleLocatorsAndWaits = LearningModule(
        id = "module_locators_waits",
        courseId = "course_automation_testing",
        title = "Локаторы и ожидания",
        description = "Надежные селекторы, синхронизация и работа с динамическим UI.",
        status = ModuleStatus.AVAILABLE,
        order = 3,
        lessons = listOf(
            Lesson(
                id = "lesson_locators_waits_1",
                moduleId = "module_locators_waits",
                title = "Стратегии локаторов",
                content = "ID, CSS, XPath и критерии устойчивых локаторов.",
            ),
        ),
    )

    private val moduleAssertionsChecks = LearningModule(
        id = "module_assertions_checks",
        courseId = "course_automation_testing",
        title = "Assertions и проверки",
        description = "Типы проверок, читаемые ассерты и диагностика падений.",
        status = ModuleStatus.AVAILABLE,
        order = 4,
        lessons = listOf(
            Lesson(
                id = "lesson_assertions_checks_1",
                moduleId = "module_assertions_checks",
                title = "Хорошие assertions",
                content = "Как формулировать ассерты, чтобы ускорять разбор падений.",
            ),
        ),
    )

    private val moduleApiTestingBasics = LearningModule(
        id = "module_api_testing_basics",
        courseId = "course_automation_testing",
        title = "Основы API-тестирования",
        description = "HTTP-методы, коды ответов, контрактные и негативные проверки.",
        status = ModuleStatus.LOCKED,
        order = 5,
        lessons = listOf(
            Lesson(
                id = "lesson_api_testing_basics_1",
                moduleId = "module_api_testing_basics",
                title = "Проверка API-ответов",
                content = "Валидация статус-кодов, схемы и бизнес-правил в ответах.",
            ),
        ),
    )

    private val moduleErrorsLogs = LearningModule(
        id = "module_errors_logs",
        courseId = "course_automation_testing",
        title = "Работа с ошибками и логами",
        description = "Сбор артефактов, разбор стеков и построение полезных логов.",
        status = ModuleStatus.LOCKED,
        order = 6,
        lessons = listOf(
            Lesson(
                id = "lesson_errors_logs_1",
                moduleId = "module_errors_logs",
                title = "Логи и артефакты",
                content = "Как ускорить диагностику с помощью логов, скриншотов и trace.",
            ),
        ),
    )

    val courses: List<Course> =
        listOf(
            Course(
                id = "course_automation_testing",
                title = "Автоматизированное тестирование",
                description = "Базовый практический курс для старта в автоматизации тестирования.",
                modules = listOf(
                    moduleBasicsTesting,
                    moduleIntroAutomation,
                    moduleLocatorsAndWaits,
                    moduleAssertionsChecks,
                    moduleApiTestingBasics,
                    moduleErrorsLogs,
                ),
            ),
        )

    val progress: List<Progress> =
        listOf(
            Progress(
                userId = demoUser.id,
                courseId = "course_automation_testing",
                completedModuleIds = listOf("module_testing_basics"),
                currentModuleId = "module_intro_automation",
                completedLessons = 2,
                totalLessons = courses.first().modules.sumOf { it.lessons.size },
            ),
        )

    val recommendations: List<Recommendation> =
        listOf(
            Recommendation(
                id = "rec_001",
                userId = demoUser.id,
                title = "Продолжить модуль по автоматизации",
                reason = "Вы уже начали этот модуль — завершение закрепит базовые концепции.",
                courseId = "course_automation_testing",
                moduleId = "module_intro_automation",
            ),
            Recommendation(
                id = "rec_002",
                userId = demoUser.id,
                title = "Открыть модуль по локаторам",
                reason = "После введения в автоматизацию логично перейти к стабильным селекторам.",
                courseId = "course_automation_testing",
                moduleId = "module_locators_waits",
            ),
        )
}

