package com.iaveryanov.aqalearning.data.analytics

import com.iaveryanov.aqalearning.data.model.AnalyticsEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocalAnalyticsTelemetry : AnalyticsTelemetry {
    private val eventsState = MutableStateFlow<List<AnalyticsEvent>>(emptyList())

    override fun observeEvents(): StateFlow<List<AnalyticsEvent>> = eventsState.asStateFlow()

    override fun storeEvent(event: AnalyticsEvent) {
        eventsState.value = eventsState.value + event
    }
}

