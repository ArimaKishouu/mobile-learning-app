package com.iaveryanov.aqalearning.ui.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AnalyticsRepositoryProvider.provide().trackEvent(
            type = AnalyticsEventType.APP_OPENED,
        )
        setContent {
            App()
        }
    }
}

