package com.iaveryanov.aqalearning.ui.screens.module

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

data class ModuleDetailsUiState(
    val title: String = "",
    val description: String = "",
    val lessons: List<String> = emptyList(),
    val progressPercent: Int = 0,
    val actionLabel: String = "Начать",
)

class ModuleDetailsViewModel(
    private val courseId: String,
    private val moduleId: String,
    private val repository: LearningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModuleDetailsUiState())
    val uiState: StateFlow<ModuleDetailsUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observeProgress(),
            ) { courses, progressList ->
                val course = courses.firstOrNull { it.id == courseId }
                val module = course?.modules?.firstOrNull { it.id == moduleId }
                val courseProgress = progressList.firstOrNull { it.courseId == courseId }

                val progressPercent = when (module?.status) {
                    ModuleStatus.COMPLETED -> 100
                    ModuleStatus.IN_PROGRESS -> {
                        val totalLessons = module.lessons.size.coerceAtLeast(1)
                        val completedLessons = (courseProgress?.completedLessons ?: 0).coerceAtMost(totalLessons)
                        ((completedLessons.toFloat() / totalLessons.toFloat()) * 100f).toInt().coerceIn(5, 95)
                    }
                    ModuleStatus.AVAILABLE -> 0
                    ModuleStatus.LOCKED -> 0
                    null -> 0
                }

                val actionLabel = when (module?.status) {
                    ModuleStatus.IN_PROGRESS -> "Продолжить"
                    ModuleStatus.COMPLETED -> "Повторить"
                    ModuleStatus.LOCKED -> "Недоступно"
                    ModuleStatus.AVAILABLE, null -> "Начать"
                }

                ModuleDetailsUiState(
                    title = module?.title ?: "Модуль не найден",
                    description = module?.description ?: "Описание недоступно.",
                    lessons = module?.lessons?.map { it.title }.orEmpty(),
                    progressPercent = progressPercent,
                    actionLabel = actionLabel,
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}

class ModuleDetailsViewModelFactory(
    private val courseId: String,
    private val moduleId: String,
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ModuleDetailsViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return ModuleDetailsViewModel(courseId, moduleId, repository) as T
    }
}

