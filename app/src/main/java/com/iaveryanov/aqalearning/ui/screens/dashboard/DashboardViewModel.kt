package com.iaveryanov.aqalearning.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.model.Course
import com.iaveryanov.aqalearning.data.model.LearningModule
import com.iaveryanov.aqalearning.data.model.ModuleStatus
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class DashboardUiState(
    val greeting: String = "Welcome",
    val currentCourseTitle: String = "",
    val currentModuleTitle: String = "",
    val progressPercent: Int = 0,
    val progressLabel: String = "0%",
    val recommendationTitles: List<String> = emptyList(),
    val completedModules: Int = 0,
    val completedTasks: Int = 0,
    val revisitsToHardTopics: Int = 0,
    val firstAttemptAccuracyPercent: Int = 0,
)

class DashboardViewModel(
    private val repository: LearningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observeDashboardData()
    }

    private fun observeDashboardData() {
        viewModelScope.launch {
            combine(
                repository.observeUser(),
                repository.observeCourses(),
                repository.observeProgress(),
                repository.observeRecommendations(),
            ) { user, courses, progress, recommendations ->
                val userProgress = progress.firstOrNull { it.userId == user.id }
                val currentCourse = findCurrentCourse(courses = courses, progressCourseId = userProgress?.courseId)
                val currentModule = findCurrentModule(currentCourse = currentCourse, currentModuleId = userProgress?.currentModuleId)

                val lessonsInCompletedModules = currentCourse?.modules
                    ?.filter { it.id in (userProgress?.completedModuleIds ?: emptyList()) }
                    ?.sumOf { it.lessons.size }
                    ?: 0

                val completedTasks = currentCourse?.modules
                    ?.filter { it.id in (userProgress?.completedModuleIds ?: emptyList()) }
                    ?.sumOf { module -> module.lessons.sumOf { lesson -> lesson.tasks.size } }
                    ?: 0

                val completedModules = currentCourse?.modules?.count { it.status == ModuleStatus.COMPLETED } ?: 0
                val progressPercent = calculateProgressPercent(
                    completedLessons = userProgress?.completedLessons ?: 0,
                    totalLessons = userProgress?.totalLessons ?: 0,
                )

                DashboardUiState(
                    greeting = "Привет, ${user.name}",
                    currentCourseTitle = currentCourse?.title ?: "Курс не выбран",
                    currentModuleTitle = currentModule?.title ?: "Модуль не выбран",
                    progressPercent = progressPercent,
                    progressLabel = "$progressPercent%",
                    recommendationTitles = recommendations
                        .filter { it.userId == user.id }
                        .map { it.title },
                    completedModules = completedModules,
                    completedTasks = completedTasks,
                    revisitsToHardTopics = (lessonsInCompletedModules * 0.4f).roundToInt().coerceAtLeast(1),
                    firstAttemptAccuracyPercent = (62 + progressPercent / 2).coerceAtMost(96),
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun findCurrentCourse(courses: List<Course>, progressCourseId: String?): Course? {
        if (courses.isEmpty()) return null
        return courses.firstOrNull { it.id == progressCourseId } ?: courses.first()
    }

    private fun findCurrentModule(currentCourse: Course?, currentModuleId: String?): LearningModule? {
        return currentCourse?.modules?.firstOrNull { it.id == currentModuleId }
            ?: currentCourse?.modules?.firstOrNull { it.status == ModuleStatus.IN_PROGRESS }
    }

    private fun calculateProgressPercent(completedLessons: Int, totalLessons: Int): Int {
        if (totalLessons <= 0) return 0
        return ((completedLessons.toFloat() / totalLessons.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
}

class DashboardViewModelFactory(
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return DashboardViewModel(repository) as T
    }
}

