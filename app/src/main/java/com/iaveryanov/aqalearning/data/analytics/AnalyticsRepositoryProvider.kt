package com.iaveryanov.aqalearning.data.analytics

object AnalyticsRepositoryProvider {
    private val repository: AnalyticsRepository by lazy {
        AnalyticsRepositoryImpl(
            telemetry = LocalAnalyticsTelemetry(),
        )
    }

    fun provide(): AnalyticsRepository = repository
}

