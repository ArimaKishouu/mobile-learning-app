package com.iaveryanov.aqalearning.data.mock

import com.iaveryanov.aqalearning.data.model.SandboxScenario
import com.iaveryanov.aqalearning.data.model.SandboxValidationResult

object MockSandboxDataSource {
    val scenarios: List<SandboxScenario> = listOf(
        SandboxScenario(
            id = "unstable_locator",
            title = "Unstable locator",
            goal = "Заменить хрупкий локатор на устойчивый `data-testid`.",
            initialSnippet = """
                // flaky: locator breaks after layout updates
                val loginButton = driver.findElement(By.xpath("//div[3]/button[2]"))
                loginButton.click()
            """.trimIndent(),
            hint = "Используй CSS по `data-testid`, например `button[data-testid='login-submit']`.",
            errorReview = "XPath по индексам привязан к структуре DOM и часто ломается при малейших изменениях верстки.",
        ),
        SandboxScenario(
            id = "wrong_wait_race",
            title = "Wrong wait / race condition",
            goal = "Убрать race condition из-за fixed sleep и дождаться нужного состояния.",
            initialSnippet = """
                click("#save-profile")
                Thread.sleep(1000)
                assertText("#toast", "Saved")
            """.trimIndent(),
            hint = "Замени sleep на ожидание видимости/текста, например `waitUntilVisible(\"#toast\")`.",
            errorReview = "Фиксированная задержка не гарантирует состояние: на медленном CI тост может появиться позже.",
        ),
        SandboxScenario(
            id = "api_assert_wrong_field",
            title = "Wrong API assertion",
            goal = "Проверять корректный статус и бизнес-поле ответа API.",
            initialSnippet = """
                val response = api.get("/orders/42")
                assertEquals(200, response.statusCode)
                assertEquals("ok", response.json["state"])
            """.trimIndent(),
            hint = "Для этого сценария ожидается `201` и проверка поля `status`.",
            errorReview = "Проверка не того поля (`state`) и неверного статуса может скрыть реальную регрессию API-контракта.",
        ),
    )

    fun validate(scenarioId: String, editedSnippet: String): SandboxValidationResult {
        val normalized = editedSnippet.lowercase()
        return when (scenarioId) {
            "unstable_locator" -> {
                val success = normalized.contains("data-testid") &&
                    (normalized.contains("cssselector") || normalized.contains("by.css"))
                if (success) {
                    SandboxValidationResult(
                        isCorrect = true,
                        message = "Отлично: локатор стал устойчивее.",
                        hint = "Можно дополнительно вынести локатор в page object.",
                        errorReview = "Решение снижает флаки из-за изменения структуры страницы.",
                    )
                } else {
                    failResult(scenarioId)
                }
            }

            "wrong_wait_race" -> {
                val success = !normalized.contains("sleep") &&
                    (normalized.contains("waituntil") || normalized.contains("waitfor") || normalized.contains("await"))
                if (success) {
                    SandboxValidationResult(
                        isCorrect = true,
                        message = "Хорошо: race condition устранена через явное ожидание.",
                        hint = "Держи таймауты в одном конфиге для переиспользования.",
                        errorReview = "Явные ожидания делают синхронизацию теста предсказуемой.",
                    )
                } else {
                    failResult(scenarioId)
                }
            }

            "api_assert_wrong_field" -> {
                val success = normalized.contains("201") &&
                    normalized.contains("status") &&
                    !normalized.contains("json[\"state\"]")
                if (success) {
                    SandboxValidationResult(
                        isCorrect = true,
                        message = "Проверка корректна: статус и поле ответа валидируются по контракту.",
                        hint = "Следующий шаг — добавить schema assertion.",
                        errorReview = "Сейчас проверяются правильные артефакты API-ответа.",
                    )
                } else {
                    failResult(scenarioId)
                }
            }

            else -> SandboxValidationResult(
                isCorrect = false,
                message = "Сценарий не найден.",
                hint = "Выбери сценарий из списка.",
                errorReview = "Невозможно проверить решение для неизвестного сценария.",
            )
        }
    }

    private fun failResult(scenarioId: String): SandboxValidationResult {
        val scenario = scenarios.firstOrNull { it.id == scenarioId }
        return SandboxValidationResult(
            isCorrect = false,
            message = "Пока не проходит проверку. Попробуй еще раз.",
            hint = scenario?.hint ?: "Сверься с целью сценария.",
            errorReview = scenario?.errorReview ?: "Проверь логику исправления и ожидаемые условия.",
        )
    }
}

