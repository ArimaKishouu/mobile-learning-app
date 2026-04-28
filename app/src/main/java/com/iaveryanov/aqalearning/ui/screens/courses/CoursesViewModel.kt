package com.iaveryanov.aqalearning.ui.screens.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.model.ModuleStatus
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class CourseModuleUi(
    val courseId: String,
    val moduleId: String,
    val title: String,
    val status: ModuleStatus,
    val statusLabel: String,
)

data class CourseItemUi(
    val id: String,
    val title: String,
    val description: String,
    val progressPercent: Int,
    val modules: List<CourseModuleUi>,
)

data class CoursesUiState(
    val courses: List<CourseItemUi> = emptyList(),
)

class CoursesViewModel(
    private val repository: LearningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CoursesUiState())
    val uiState: StateFlow<CoursesUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observeProgress(),
            ) { courses, progressList ->
                val courseItems = courses.map { course ->
                    val progress = progressList.firstOrNull { it.courseId == course.id }
                    val percent = if (progress == null || progress.totalLessons == 0) {
                        0
                    } else {
                        ((progress.completedLessons.toFloat() / progress.totalLessons.toFloat()) * 100f)
                            .roundToInt()
                            .coerceIn(0, 100)
                    }

                    CourseItemUi(
                        id = course.id,
                        title = course.title,
                        description = course.description,
                        progressPercent = percent,
                        modules = course.modules.sortedBy { it.order }.map { module ->
                            CourseModuleUi(
                                courseId = course.id,
                                moduleId = module.id,
                                title = module.title,
                                status = module.status,
                                statusLabel = module.status.toLabel(),
                            )
                        },
                    )
                }

                CoursesUiState(courses = courseItems)
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}

class CoursesViewModelFactory(
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CoursesViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return CoursesViewModel(repository) as T
    }
}

private fun ModuleStatus.toLabel(): String {
    return when (this) {
        ModuleStatus.AVAILABLE -> "доступен"
        ModuleStatus.IN_PROGRESS -> "в процессе"
        ModuleStatus.COMPLETED -> "завершен"
        ModuleStatus.LOCKED -> "заблокирован"
    }
}

