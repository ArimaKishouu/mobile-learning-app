package com.iaveryanov.aqalearning.data.source

import com.iaveryanov.aqalearning.data.model.Course
import com.iaveryanov.aqalearning.data.model.PracticeTask
import com.iaveryanov.aqalearning.data.model.Progress
import com.iaveryanov.aqalearning.data.model.Recommendation
import com.iaveryanov.aqalearning.data.model.SandboxScenario
import com.iaveryanov.aqalearning.data.model.SandboxValidationResult
import com.iaveryanov.aqalearning.data.model.TheoryCard
import com.iaveryanov.aqalearning.data.model.User
import kotlinx.coroutines.flow.StateFlow

interface LearningLocalDataSource {
    fun observeUser(): StateFlow<User>
    fun observeCourses(): StateFlow<List<Course>>
    fun observeProgress(): StateFlow<List<Progress>>
    fun observeRecommendations(): StateFlow<List<Recommendation>>
    fun observeTheoryCards(): StateFlow<Map<String, List<TheoryCard>>>
    fun observePracticeTasks(): StateFlow<Map<String, List<PracticeTask>>>
    fun observeSandboxScenarios(): StateFlow<List<SandboxScenario>>
    suspend fun validateSandboxSolution(scenarioId: String, editedSnippet: String): SandboxValidationResult
}

