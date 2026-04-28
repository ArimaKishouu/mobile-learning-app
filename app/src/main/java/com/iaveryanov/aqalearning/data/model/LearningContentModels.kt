package com.iaveryanov.aqalearning.data.model

data class TheoryCard(
    val id: String,
    val title: String,
    val summary: String,
    val importantNote: String,
    val example: String,
    val commonMistake: String,
)

sealed class PracticeTask {
    abstract val id: String
    abstract val moduleId: String
    abstract val topic: String
    abstract val question: String
    abstract val explanation: String

    data class SingleChoice(
        override val id: String,
        override val moduleId: String,
        override val topic: String,
        override val question: String,
        val options: List<String>,
        val correctOptionIndex: Int,
        override val explanation: String,
    ) : PracticeTask()

    data class MultipleChoice(
        override val id: String,
        override val moduleId: String,
        override val topic: String,
        override val question: String,
        val options: List<String>,
        val correctOptionIndices: Set<Int>,
        override val explanation: String,
    ) : PracticeTask()

    data class StepOrder(
        override val id: String,
        override val moduleId: String,
        override val topic: String,
        override val question: String,
        val initialOrder: List<String>,
        val correctOrder: List<String>,
        override val explanation: String,
    ) : PracticeTask()

    data class LocatorChoice(
        override val id: String,
        override val moduleId: String,
        override val topic: String,
        override val question: String,
        val options: List<String>,
        val correctOptionIndex: Int,
        override val explanation: String,
    ) : PracticeTask()
}

data class SandboxScenario(
    val id: String,
    val title: String,
    val goal: String,
    val initialSnippet: String,
    val hint: String,
    val errorReview: String,
)

data class SandboxValidationResult(
    val isCorrect: Boolean,
    val message: String,
    val hint: String,
    val errorReview: String,
)

