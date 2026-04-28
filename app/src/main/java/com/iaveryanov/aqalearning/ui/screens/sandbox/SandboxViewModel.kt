package com.iaveryanov.aqalearning.ui.screens.sandbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepository
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType
import com.iaveryanov.aqalearning.data.model.SandboxScenario
import com.iaveryanov.aqalearning.data.model.SandboxValidationResult
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SandboxUiState(
    val scenarios: List<SandboxScenario> = emptyList(),
    val selectedScenarioId: String? = null,
    val editedSnippet: String = "",
    val validationResult: SandboxValidationResult? = null,
    val isChecking: Boolean = false,
) {
    val selectedScenario: SandboxScenario?
        get() = scenarios.firstOrNull { it.id == selectedScenarioId }
}

class SandboxViewModel(
    private val repository: LearningRepository,
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SandboxUiState())
    val uiState: StateFlow<SandboxUiState> = _uiState.asStateFlow()

    init {
        analyticsRepository.trackEvent(
            type = AnalyticsEventType.SANDBOX_USED,
        )
        observeScenarios()
    }

    private fun observeScenarios() {
        viewModelScope.launch {
            repository.observeSandboxScenarios().collect { scenarios ->
                val currentScenario = scenarios.firstOrNull { it.id == _uiState.value.selectedScenarioId } ?: scenarios.firstOrNull()
                _uiState.value = _uiState.value.copy(
                    scenarios = scenarios,
                    selectedScenarioId = currentScenario?.id,
                    editedSnippet = if (_uiState.value.editedSnippet.isBlank()) {
                        currentScenario?.initialSnippet.orEmpty()
                    } else {
                        _uiState.value.editedSnippet
                    },
                )
            }
        }
    }

    fun selectScenario(scenarioId: String) {
        val scenario = _uiState.value.scenarios.firstOrNull { it.id == scenarioId } ?: return
        _uiState.value = _uiState.value.copy(
            selectedScenarioId = scenario.id,
            editedSnippet = scenario.initialSnippet,
            validationResult = null,
        )
    }

    fun onSnippetChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            editedSnippet = value,
            validationResult = null,
        )
    }

    fun checkSolution() {
        val state = _uiState.value
        val scenarioId = state.selectedScenarioId ?: return
        val scenarioTopic = state.selectedScenario?.title ?: scenarioId
        analyticsRepository.trackEvent(
            type = AnalyticsEventType.ATTEMPT_RECORDED,
            topic = scenarioTopic,
            attemptCount = 1,
        )
        viewModelScope.launch {
            _uiState.value = state.copy(isChecking = true)
            val result = repository.validateSandboxSolution(
                scenarioId = scenarioId,
                editedSnippet = _uiState.value.editedSnippet,
            )
            _uiState.value = _uiState.value.copy(
                isChecking = false,
                validationResult = result,
            )
            analyticsRepository.trackEvent(
                type = if (result.isCorrect) AnalyticsEventType.TASK_SUCCESS else AnalyticsEventType.TASK_ERROR,
                topic = scenarioTopic,
                errorMessage = if (result.isCorrect) null else "Sandbox validation failed",
            )
        }
    }
}

class SandboxViewModelFactory(
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
    private val analyticsRepository: AnalyticsRepository = AnalyticsRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(SandboxViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return SandboxViewModel(repository, analyticsRepository) as T
    }
}

