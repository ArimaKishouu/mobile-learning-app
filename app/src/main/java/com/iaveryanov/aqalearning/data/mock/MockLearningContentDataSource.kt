package com.iaveryanov.aqalearning.data.mock

import com.iaveryanov.aqalearning.data.model.PracticeTask
import com.iaveryanov.aqalearning.data.model.TheoryCard

object MockLearningContentDataSource {

    val theoryCardsByModuleId: Map<String, List<TheoryCard>> = mapOf(
        "module_testing_basics" to listOf(
            TheoryCard(
                id = "theory_tb_1",
                title = "Зачем нужны тесты",
                summary = "Тестирование снижает риски, но не доказывает абсолютное отсутствие дефектов.",
                importantNote = "Фокус на бизнес-рисках, а не на количестве тест-кейсов.",
                example = "Критичный платежный сценарий тестируется раньше второстепенных настроек профиля.",
                commonMistake = "Пытаться покрыть 100% всего функционала одинаковой глубиной.",
            ),
            TheoryCard(
                id = "theory_tb_2",
                title = "Пирамида тестирования",
                summary = "Больше быстрых юнит-тестов, меньше дорогих UI-тестов.",
                importantNote = "Чем выше уровень теста, тем выше стоимость и нестабильность.",
                example = "Валидацию полей проверяем юнитом, а не только через UI e2e.",
                commonMistake = "Строить стратегию только на e2e-автотестах.",
            ),
        ),
        "module_locators_waits" to listOf(
            TheoryCard(
                id = "theory_lw_1",
                title = "Устойчивые локаторы",
                summary = "Используй атрибуты, не зависящие от верстки и визуальных изменений.",
                importantNote = "Предпочитай data-testid/id перед хрупкими XPath по индексу.",
                example = "button[data-testid='login-submit'] стабильнее, чем //div[3]/button[2].",
                commonMistake = "Привязываться к тексту кнопки, который часто локализуется.",
            ),
            TheoryCard(
                id = "theory_lw_2",
                title = "Ожидания",
                summary = "Явные ожидания делают тесты стабильнее, чем фиксированные sleep.",
                importantNote = "Ожидай состояние элемента, а не время.",
                example = "waitUntil(visible('#cart-badge')) вместо sleep(3000).",
                commonMistake = "Добавлять большие sleep после каждого шага.",
            ),
        ),
        "module_api_testing_basics" to listOf(
            TheoryCard(
                id = "theory_api_1",
                title = "Проверки API",
                summary = "Проверяй не только статус-код, но и структуру/смысл ответа.",
                importantNote = "200 не гарантирует корректную бизнес-логику.",
                example = "Проверка JSON schema + бизнес-правила (валюта, сумма, статус).",
                commonMistake = "Ограничиваться assert status == 200.",
            ),
        ),
    )

    val practiceTasksByModuleId: Map<String, List<PracticeTask>> = mapOf(
        "module_testing_basics" to listOf(
            PracticeTask.SingleChoice(
                id = "task_sc_1",
                moduleId = "module_testing_basics",
                topic = "Основы тестирования",
                question = "Какая цель тестирования наиболее корректна?",
                options = listOf(
                    "Доказать, что дефектов нет",
                    "Снизить риски качества релиза",
                    "Сделать только UI e2e тесты",
                ),
                correctOptionIndex = 1,
                explanation = "Тестирование управляет рисками и повышает доверие к качеству, но не доказывает его абсолютность.",
            ),
            PracticeTask.MultipleChoice(
                id = "task_mc_1",
                moduleId = "module_testing_basics",
                topic = "Структура автотеста",
                question = "Выбери хорошие практики для автотеста.",
                options = listOf(
                    "Одна проверка на один бизнес-смысл",
                    "Фиксированный sleep после каждого шага",
                    "Понятные сообщения в assertions",
                    "Жесткая привязка к индексам в XPath",
                ),
                correctOptionIndices = setOf(0, 2),
                explanation = "Хороший тест изолирован по смыслу и дает понятную диагностику, sleep и хрупкие локаторы снижают стабильность.",
            ),
        ),
        "module_locators_waits" to listOf(
            PracticeTask.LocatorChoice(
                id = "task_lc_1",
                moduleId = "module_locators_waits",
                topic = "Локаторы",
                question = "Какой локатор наиболее устойчив для кнопки логина?",
                options = listOf(
                    "//div[2]/form/button[1]",
                    "button[data-testid='login-submit']",
                    "//button[text()='Login']",
                    ".btn.btn-primary:nth-child(3)",
                ),
                correctOptionIndex = 1,
                explanation = "data-testid обычно контролируется командой и меньше зависит от верстки/локализации.",
            ),
            PracticeTask.SingleChoice(
                id = "task_sc_2",
                moduleId = "module_locators_waits",
                topic = "Ожидания",
                question = "Что лучше использовать для нестабильной загрузки списка товаров?",
                options = listOf(
                    "sleep(5000)",
                    "Явное ожидание видимости элемента списка",
                    "Повторный клик по кнопке обновить",
                ),
                correctOptionIndex = 1,
                explanation = "Явные ожидания синхронизируют тест с реальным состоянием интерфейса.",
            ),
            PracticeTask.StepOrder(
                id = "task_so_1",
                moduleId = "module_locators_waits",
                topic = "Ожидания",
                question = "Расположи шаги стабильного UI-теста в правильном порядке.",
                initialOrder = listOf(
                    "Проверить ожидаемый результат",
                    "Открыть страницу",
                    "Подождать нужное состояние элемента",
                    "Выполнить действие пользователя",
                ),
                correctOrder = listOf(
                    "Открыть страницу",
                    "Подождать нужное состояние элемента",
                    "Выполнить действие пользователя",
                    "Проверить ожидаемый результат",
                ),
                explanation = "Сначала входное состояние, затем синхронизация, действие и только после этого проверка.",
            ),
        ),
        "module_api_testing_basics" to listOf(
            PracticeTask.MultipleChoice(
                id = "task_mc_2",
                moduleId = "module_api_testing_basics",
                topic = "API",
                question = "Какие проверки важны для API-ответа заказа?",
                options = listOf(
                    "Статус-код",
                    "Схема JSON",
                    "Бизнес-правило: total >= 0",
                    "Цвет кнопки в UI",
                ),
                correctOptionIndices = setOf(0, 1, 2),
                explanation = "Для API важны транспорт, контракт и бизнес-валидность данных.",
            ),
        ),
        "module_intro_automation" to listOf(
            PracticeTask.StepOrder(
                id = "task_so_2",
                moduleId = "module_intro_automation",
                topic = "Структура автотеста",
                question = "Упорядочи этапы разработки нового автотеста.",
                initialOrder = listOf(
                    "Написать тест",
                    "Определить критичный сценарий",
                    "Проверить стабильность и добавить в CI",
                    "Подготовить тестовые данные",
                ),
                correctOrder = listOf(
                    "Определить критичный сценарий",
                    "Подготовить тестовые данные",
                    "Написать тест",
                    "Проверить стабильность и добавить в CI",
                ),
                explanation = "Сначала выбирается цель, затем контекст данных, реализация и интеграция в pipeline.",
            ),
        ),
    )
}

