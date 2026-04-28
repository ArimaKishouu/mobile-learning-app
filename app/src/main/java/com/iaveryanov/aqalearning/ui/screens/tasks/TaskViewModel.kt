package com.iaveryanov.aqalearning.ui.screens.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepository
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType
import com.iaveryanov.aqalearning.data.model.PracticeTask
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

sealed class TaskAnswerState {
    data object NotChecked : TaskAnswerState()
    data class Checked(val isCorrect: Boolean, val explanation: String) : TaskAnswerState()
}

data class TaskUiState(
    val moduleTitle: String = "Практика",
    val tasks: List<PracticeTask> = emptyList(),
    val currentTaskIndex: Int = 0,
    val singleSelectedIndex: Int? = null,
    val multipleSelectedIndices: Set<Int> = emptySet(),
    val orderedSteps: List<String> = emptyList(),
    val answerState: TaskAnswerState = TaskAnswerState.NotChecked,
) {
    val currentTask: PracticeTask?
        get() = tasks.getOrNull(currentTaskIndex)
}

class TaskViewModel(
    private val moduleId: String,
    private val repository: LearningRepository,
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState: StateFlow<TaskUiState> = _uiState.asStateFlow()
    private var currentTaskAttempts: Int = 0

    init {
        analyticsRepository.trackEvent(
            type = AnalyticsEventType.TASK_STARTED,
            moduleId = moduleId,
            topic = moduleId,
        )
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observePracticeTasks(),
            ) { courses, tasksByModule ->
                val module = courses.flatMap { it.modules }.firstOrNull { it.id == moduleId }
                val moduleTasks = tasksByModule[moduleId].orEmpty()
                val currentState = _uiState.value
                val safeIndex = currentState.currentTaskIndex.coerceIn(0, (moduleTasks.size - 1).coerceAtLeast(0))

                val updated = currentState.copy(
                    moduleTitle = module?.title ?: "Практика",
                    tasks = moduleTasks,
                    currentTaskIndex = safeIndex,
                )
                updated.resetSelectionForCurrentTask()
            }.collect {
                _uiState.value = it
            }
        }
    }

    fun selectSingle(index: Int) {
        _uiState.value = _uiState.value.copy(
            singleSelectedIndex = index,
            answerState = TaskAnswerState.NotChecked,
        )
    }

    fun toggleMultiple(index: Int) {
        val current = _uiState.value.multipleSelectedIndices.toMutableSet()
        if (index in current) current.remove(index) else current.add(index)
        _uiState.value = _uiState.value.copy(
            multipleSelectedIndices = current,
            answerState = TaskAnswerState.NotChecked,
        )
    }

    fun moveStepUp(index: Int) {
        if (index <= 0) return
        val steps = _uiState.value.orderedSteps.toMutableList()
        val temp = steps[index - 1]
        steps[index - 1] = steps[index]
        steps[index] = temp
        _uiState.value = _uiState.value.copy(
            orderedSteps = steps,
            answerState = TaskAnswerState.NotChecked,
        )
    }

    fun moveStepDown(index: Int) {
        val steps = _uiState.value.orderedSteps.toMutableList()
        if (index >= steps.lastIndex) return
        val temp = steps[index + 1]
        steps[index + 1] = steps[index]
        steps[index] = temp
        _uiState.value = _uiState.value.copy(
            orderedSteps = steps,
            answerState = TaskAnswerState.NotChecked,
        )
    }

    fun checkAnswer() {
        val state = _uiState.value
        val task = state.currentTask ?: return
        currentTaskAttempts += 1
        analyticsRepository.trackEvent(
            type = AnalyticsEventType.ATTEMPT_RECORDED,
            moduleId = moduleId,
            topic = task.topic,
            attemptCount = currentTaskAttempts,
        )

        val isCorrect = when (task) {
            is PracticeTask.SingleChoice -> state.singleSelectedIndex == task.correctOptionIndex
            is PracticeTask.LocatorChoice -> state.singleSelectedIndex == task.correctOptionIndex
            is PracticeTask.MultipleChoice -> state.multipleSelectedIndices == task.correctOptionIndices
            is PracticeTask.StepOrder -> state.orderedSteps == task.correctOrder
        }

        _uiState.value = state.copy(
            answerState = TaskAnswerState.Checked(
                isCorrect = isCorrect,
                explanation = task.explanation,
            ),
        )

        if (isCorrect) {
            analyticsRepository.trackEvent(
                type = AnalyticsEventType.TASK_SUCCESS,
                moduleId = moduleId,
                topic = task.topic,
                isFirstAttempt = currentTaskAttempts == 1,
            )
            if (state.currentTaskIndex == state.tasks.lastIndex) {
                analyticsRepository.trackEvent(
                    type = AnalyticsEventType.MODULE_COMPLETED,
                    moduleId = moduleId,
                    topic = task.topic,
                )
            }
        } else {
            analyticsRepository.trackEvent(
                type = AnalyticsEventType.TASK_ERROR,
                moduleId = moduleId,
                topic = task.topic,
                errorMessage = "Wrong answer",
            )
        }
    }

    fun retryTask() {
        _uiState.value = _uiState.value.resetSelectionForCurrentTask()
    }

    fun nextTask() {
        val state = _uiState.value
        if (state.currentTaskIndex >= state.tasks.lastIndex) return
        currentTaskAttempts = 0
        _uiState.value = state.copy(currentTaskIndex = state.currentTaskIndex + 1).resetSelectionForCurrentTask()
        val nextTaskTopic = _uiState.value.currentTask?.topic ?: moduleId
        analyticsRepository.trackEvent(
            type = AnalyticsEventType.TASK_STARTED,
            moduleId = moduleId,
            topic = nextTaskTopic,
        )
    }

    private fun TaskUiState.resetSelectionForCurrentTask(): TaskUiState {
        val current = currentTask
        val steps = if (current is PracticeTask.StepOrder) current.initialOrder else emptyList()
        return copy(
            singleSelectedIndex = null,
            multipleSelectedIndices = emptySet(),
            orderedSteps = steps,
            answerState = TaskAnswerState.NotChecked,
        )
    }
}

class TaskViewModelFactory(
    private val moduleId: String,
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
    private val analyticsRepository: AnalyticsRepository = AnalyticsRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return TaskViewModel(moduleId, repository, analyticsRepository) as T
    }
}

