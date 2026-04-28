package com.iaveryanov.aqalearning.data.analytics

import com.iaveryanov.aqalearning.data.model.AnalyticsEvent
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType
import com.iaveryanov.aqalearning.data.model.AnalyticsMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class AnalyticsRepositoryImpl(
    private val telemetry: AnalyticsTelemetry,
) : AnalyticsRepository {

    private val metricsState = MutableStateFlow(AnalyticsMetrics())

    init {
        recomputeMetrics(telemetry.observeEvents().value)
    }

    override fun observeEvents(): StateFlow<List<AnalyticsEvent>> = telemetry.observeEvents()

    override fun observeMetrics(): StateFlow<AnalyticsMetrics> = metricsState.asStateFlow()

    override fun trackEvent(
        type: AnalyticsEventType,
        courseId: String?,
        moduleId: String?,
        topic: String?,
        attemptCount: Int?,
        isFirstAttempt: Boolean?,
        errorMessage: String?,
    ) {
        val event = AnalyticsEvent(
            id = UUID.randomUUID().toString(),
            type = type,
            timestampMillis = System.currentTimeMillis(),
            courseId = courseId,
            moduleId = moduleId,
            topic = topic,
            attemptCount = attemptCount,
            isFirstAttempt = isFirstAttempt,
            errorMessage = errorMessage,
        )
        telemetry.storeEvent(event)
        recomputeMetrics(telemetry.observeEvents().value)
    }

    private fun recomputeMetrics(events: List<AnalyticsEvent>) {
        val attempts = events.filter { it.type == AnalyticsEventType.ATTEMPT_RECORDED }
        val errors = events.filter { it.type == AnalyticsEventType.TASK_ERROR }
        val successes = events.filter { it.type == AnalyticsEventType.TASK_SUCCESS }
        val firstAttemptSuccesses = successes.filter { it.isFirstAttempt == true }
        val topicErrorCounts = errors
            .mapNotNull { it.topic }
            .groupingBy { it }
            .eachCount()
        val topicReturnCounts = events
            .filter { it.type == AnalyticsEventType.TOPIC_RETURNED }
            .mapNotNull { it.topic }
            .groupingBy { it }
            .eachCount()

        metricsState.value = AnalyticsMetrics(
            totalAttempts = attempts.sumOf { it.attemptCount ?: 1 },
            totalErrors = errors.size,
            successfulFirstAttemptCount = firstAttemptSuccesses.size,
            totalSuccessCount = successes.size,
            topicErrorCounts = topicErrorCounts,
            topicReturnCounts = topicReturnCounts,
            sandboxUsageCount = events.count { it.type == AnalyticsEventType.SANDBOX_USED },
            completedModuleCount = events.count { it.type == AnalyticsEventType.MODULE_COMPLETED },
            activityEventCount = events.size,
        )
    }
}

