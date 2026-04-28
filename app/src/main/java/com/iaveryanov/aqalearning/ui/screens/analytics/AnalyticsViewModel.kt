package com.iaveryanov.aqalearning.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepository
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.model.AnalyticsMetrics
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class CourseProgressUi(
    val title: String,
    val progressPercent: Int,
    val completedModules: Int,
)

data class AnalyticsUiState(
    val courseProgress: List<CourseProgressUi> = emptyList(),
    val totalCompletedModules: Int = 0,
    val totalAttempts: Int = 0,
    val errorsByTopic: Map<String, Int> = emptyMap(),
    val mostReturnedTopics: List<Pair<String, Int>> = emptyList(),
    val firstAttemptSuccessRate: Int = 0,
    val activityEvents: Int = 0,
)

class AnalyticsViewModel(
    private val learningRepository: LearningRepository,
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                learningRepository.observeCourses(),
                learningRepository.observeProgress(),
                analyticsRepository.observeMetrics(),
            ) { courses, progressList, metrics ->
                buildState(courses, progressList, metrics)
            }.collect { _uiState.value = it }
        }
    }

    private fun buildState(
        courses: List<com.iaveryanov.aqalearning.data.model.Course>,
        progressList: List<com.iaveryanov.aqalearning.data.model.Progress>,
        metrics: AnalyticsMetrics,
    ): AnalyticsUiState {
        val courseItems = courses.map { course ->
            val progress = progressList.firstOrNull { it.courseId == course.id }
            val percent = if (progress == null || progress.totalLessons == 0) 0
            else ((progress.completedLessons.toFloat() / progress.totalLessons.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val completedModules = progress?.completedModuleIds?.size ?: 0
            CourseProgressUi(
                title = course.title,
                progressPercent = percent,
                completedModules = completedModules,
            )
        }

        val firstAttemptRate = if (metrics.totalSuccessCount == 0) 0
        else ((metrics.successfulFirstAttemptCount.toFloat() / metrics.totalSuccessCount.toFloat()) * 100f).toInt()

        return AnalyticsUiState(
            courseProgress = courseItems,
            totalCompletedModules = metrics.completedModuleCount,
            totalAttempts = metrics.totalAttempts,
            errorsByTopic = metrics.topicErrorCounts,
            mostReturnedTopics = metrics.topicReturnCounts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            firstAttemptSuccessRate = firstAttemptRate,
            activityEvents = metrics.activityEventCount,
        )
    }
}

class AnalyticsViewModelFactory(
    private val learningRepository: LearningRepository = LearningRepositoryProvider.provide(),
    private val analyticsRepository: AnalyticsRepository = AnalyticsRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AnalyticsViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return AnalyticsViewModel(learningRepository, analyticsRepository) as T
    }
}

