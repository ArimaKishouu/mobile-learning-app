package com.iaveryanov.aqalearning.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepository
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.min

data class ProfileUiState(
    val userName: String = "",
    val level: String = "QA Trainee",
    val activeTrack: String = "Автоматизированное тестирование",
    val achievements: List<String> = emptyList(),
    val overallProgressPercent: Int = 0,
    val settings: List<String> = listOf("Уведомления", "Тема приложения", "Язык", "Экспорт прогресса"),
)

class ProfileViewModel(
    private val learningRepository: LearningRepository,
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                learningRepository.observeUser(),
                learningRepository.observeCourses(),
                learningRepository.observeProgress(),
                analyticsRepository.observeMetrics(),
            ) { user, courses, progressList, metrics ->
                val currentCourse = courses.firstOrNull()
                val progress = progressList.firstOrNull { it.userId == user.id }
                val progressPercent = if (progress == null || progress.totalLessons == 0) {
                    0
                } else {
                    ((progress.completedLessons.toFloat() / progress.totalLessons.toFloat()) * 100f).toInt().coerceIn(0, 100)
                }

                val achievements = buildList {
                    if ((progress?.completedModuleIds?.size ?: 0) >= 1) add("Первый модуль завершен")
                    if (metrics.sandboxUsageCount >= 1) add("Sandbox explorer")
                    if (metrics.totalSuccessCount >= 3) add("Стабильные решения")
                    if (metrics.successfulFirstAttemptCount >= 2) add("Точный старт")
                }.ifEmpty { listOf("Начало пути в автоматизации") }

                val levelScore = progressPercent + metrics.successfulFirstAttemptCount * 5 + metrics.sandboxUsageCount * 3
                val level = when {
                    levelScore >= 80 -> "QA Engineer I"
                    levelScore >= 45 -> "QA Junior+"
                    else -> "QA Trainee"
                }

                ProfileUiState(
                    userName = user.name,
                    level = level,
                    activeTrack = currentCourse?.title ?: "Трек не выбран",
                    achievements = achievements.take(4),
                    overallProgressPercent = min(progressPercent, 100),
                )
            }.collect { _uiState.value = it }
        }
    }
}

class ProfileViewModelFactory(
    private val learningRepository: LearningRepository = LearningRepositoryProvider.provide(),
    private val analyticsRepository: AnalyticsRepository = AnalyticsRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return ProfileViewModel(learningRepository, analyticsRepository) as T
    }
}

