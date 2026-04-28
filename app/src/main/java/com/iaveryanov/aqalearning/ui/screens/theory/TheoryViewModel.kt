package com.iaveryanov.aqalearning.ui.screens.theory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iaveryanov.aqalearning.data.model.TheoryCard
import com.iaveryanov.aqalearning.data.repository.LearningRepository
import com.iaveryanov.aqalearning.data.repository.LearningRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class TheoryUiState(
    val moduleTitle: String = "Теория",
    val cards: List<TheoryCard> = emptyList(),
)

class TheoryViewModel(
    private val moduleId: String,
    private val repository: LearningRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TheoryUiState())
    val uiState: StateFlow<TheoryUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observeTheoryCards(),
            ) { courses, theoryByModule ->
                val module = courses.flatMap { it.modules }.firstOrNull { it.id == moduleId }
                TheoryUiState(
                    moduleTitle = module?.title ?: "Теория",
                    cards = theoryByModule[moduleId].orEmpty(),
                )
            }.collect { _uiState.value = it }
        }
    }
}

class TheoryViewModelFactory(
    private val moduleId: String,
    private val repository: LearningRepository = LearningRepositoryProvider.provide(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TheoryViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return TheoryViewModel(moduleId, repository) as T
    }
}

