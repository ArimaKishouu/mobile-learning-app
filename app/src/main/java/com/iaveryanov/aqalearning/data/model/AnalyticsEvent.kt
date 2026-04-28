package com.iaveryanov.aqalearning.data.model

enum class AnalyticsEventType {
    APP_OPENED,
    COURSE_OPENED,
    MODULE_OPENED,
    TASK_STARTED,
    TASK_SUCCESS,
    TASK_ERROR,
    ATTEMPT_RECORDED,
    SANDBOX_USED,
    TOPIC_RETURNED,
    MODULE_COMPLETED,
}

data class AnalyticsEvent(
    val id: String,
    val type: AnalyticsEventType,
    val timestampMillis: Long,
    val courseId: String? = null,
    val moduleId: String? = null,
    val topic: String? = null,
    val attemptCount: Int? = null,
    val isFirstAttempt: Boolean? = null,
    val errorMessage: String? = null,
)

data class AnalyticsMetrics(
    val totalAttempts: Int = 0,
    val totalErrors: Int = 0,
    val successfulFirstAttemptCount: Int = 0,
    val totalSuccessCount: Int = 0,
    val topicErrorCounts: Map<String, Int> = emptyMap(),
    val topicReturnCounts: Map<String, Int> = emptyMap(),
    val sandboxUsageCount: Int = 0,
    val completedModuleCount: Int = 0,
    val activityEventCount: Int = 0,
)

