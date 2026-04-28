package com.iaveryanov.aqalearning.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iaveryanov.aqalearning.ui.components.AppInfoCard
import com.iaveryanov.aqalearning.ui.components.AppSectionTitle
import com.iaveryanov.aqalearning.ui.components.KeyValueRow
import com.iaveryanov.aqalearning.ui.components.ScreenBottomSpacer

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModelFactory()),
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            Text(
                text = "Прогресс и аналитика",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        item {
            StatOverviewCard(
                totalCompletedModules = state.totalCompletedModules,
                totalAttempts = state.totalAttempts,
                firstAttemptSuccessRate = state.firstAttemptSuccessRate,
                activityEvents = state.activityEvents,
            )
        }

        item {
            SectionTitle("Прогресс по курсам")
        }
        items(state.courseProgress) { course ->
            CourseProgressCard(course)
        }

        item {
            SectionTitle("Ошибки по темам")
        }
        items(state.errorsByTopic.entries.toList()) { (topic, count) ->
            KeyValueCard(title = topic, value = "$count")
        }

        item {
            SectionTitle("Темы, к которым чаще возвращаются")
        }
        items(state.mostReturnedTopics) { (topic, count) ->
            KeyValueCard(title = topic, value = "$count")
        }

        item { ScreenBottomSpacer() }
    }
}

@Composable
private fun StatOverviewCard(
    totalCompletedModules: Int,
    totalAttempts: Int,
    firstAttemptSuccessRate: Int,
    activityEvents: Int,
) {
    AppInfoCard(title = "Сводка обучения") {
        KeyValueRow("Завершенные модули", "$totalCompletedModules")
        KeyValueRow("Количество попыток", "$totalAttempts")
        KeyValueRow("Успешность с первой попытки", "$firstAttemptSuccessRate%")
        KeyValueRow("Учебная активность", "$activityEvents событий")
    }
}

@Composable
private fun CourseProgressCard(course: CourseProgressUi) {
    AppInfoCard(title = course.title) {
        LinearProgressIndicator(progress = { course.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
        KeyValueRow("Прогресс", "${course.progressPercent}%")
        KeyValueRow("Завершенные модули", "${course.completedModules}")
    }
}

@Composable
private fun KeyValueCard(title: String, value: String) {
    AppInfoCard(title = title) {
        KeyValueRow("Значение", value)
    }
}

@Composable
private fun SectionTitle(text: String) {
    AppSectionTitle(text)
}

