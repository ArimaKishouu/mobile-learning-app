package com.iaveryanov.aqalearning.data.analytics

import com.iaveryanov.aqalearning.data.model.AnalyticsEvent
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType
import com.iaveryanov.aqalearning.data.model.AnalyticsMetrics
import kotlinx.coroutines.flow.StateFlow

interface AnalyticsRepository {
    fun observeEvents(): StateFlow<List<AnalyticsEvent>>
    fun observeMetrics(): StateFlow<AnalyticsMetrics>

    fun trackEvent(
        type: AnalyticsEventType,
        courseId: String? = null,
        moduleId: String? = null,
        topic: String? = null,
        attemptCount: Int? = null,
        isFirstAttempt: Boolean? = null,
        errorMessage: String? = null,
    )
}

