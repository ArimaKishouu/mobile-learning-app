package com.iaveryanov.aqalearning.data.analytics

import com.iaveryanov.aqalearning.data.model.AnalyticsEvent
import kotlinx.coroutines.flow.StateFlow

interface AnalyticsTelemetry {
    fun observeEvents(): StateFlow<List<AnalyticsEvent>>
    fun storeEvent(event: AnalyticsEvent)
}

