package com.iaveryanov.aqalearning.data.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val enrolledCourseIds: List<String> = emptyList(),
)

data class Course(
    val id: String,
    val title: String,
    val description: String,
    val modules: List<LearningModule>,
)

data class LearningModule(
    val id: String,
    val courseId: String,
    val title: String,
    val description: String,
    val status: ModuleStatus,
    val order: Int,
    val lessons: List<Lesson>,
)

data class Lesson(
    val id: String,
    val moduleId: String,
    val title: String,
    val content: String,
    val tasks: List<Task> = emptyList(),
)

data class Task(
    val id: String,
    val lessonId: String,
    val question: String,
    val options: List<TaskOption>,
    val correctOptionId: String,
    val explanation: String,
)

data class TaskOption(
    val id: String,
    val text: String,
)

data class Progress(
    val userId: String,
    val courseId: String,
    val completedModuleIds: List<String>,
    val currentModuleId: String?,
    val completedLessons: Int,
    val totalLessons: Int,
)

data class Recommendation(
    val id: String,
    val userId: String,
    val title: String,
    val reason: String,
    val courseId: String,
    val moduleId: String?,
)

enum class ModuleStatus {
    AVAILABLE,
    IN_PROGRESS,
    COMPLETED,
    LOCKED,
}

