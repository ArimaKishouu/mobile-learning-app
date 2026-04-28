package com.iaveryanov.aqalearning.data.source

import com.iaveryanov.aqalearning.data.mock.MockLearningDataSource
import com.iaveryanov.aqalearning.data.mock.MockLearningContentDataSource
import com.iaveryanov.aqalearning.data.mock.MockSandboxDataSource
import com.iaveryanov.aqalearning.data.model.Course
import com.iaveryanov.aqalearning.data.model.PracticeTask
import com.iaveryanov.aqalearning.data.model.Progress
import com.iaveryanov.aqalearning.data.model.Recommendation
import com.iaveryanov.aqalearning.data.model.SandboxScenario
import com.iaveryanov.aqalearning.data.model.SandboxValidationResult
import com.iaveryanov.aqalearning.data.model.TheoryCard
import com.iaveryanov.aqalearning.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockLocalLearningDataSource : LearningLocalDataSource {
    private val userState = MutableStateFlow(MockLearningDataSource.demoUser)
    private val coursesState = MutableStateFlow(MockLearningDataSource.courses)
    private val progressState = MutableStateFlow(MockLearningDataSource.progress)
    private val recommendationsState = MutableStateFlow(MockLearningDataSource.recommendations)
    private val theoryCardsState = MutableStateFlow(MockLearningContentDataSource.theoryCardsByModuleId)
    private val practiceTasksState = MutableStateFlow(MockLearningContentDataSource.practiceTasksByModuleId)
    private val sandboxScenariosState = MutableStateFlow(MockSandboxDataSource.scenarios)

    override fun observeUser(): StateFlow<User> = userState.asStateFlow()

    override fun observeCourses(): StateFlow<List<Course>> = coursesState.asStateFlow()

    override fun observeProgress(): StateFlow<List<Progress>> = progressState.asStateFlow()

    override fun observeRecommendations(): StateFlow<List<Recommendation>> = recommendationsState.asStateFlow()

    override fun observeTheoryCards(): StateFlow<Map<String, List<TheoryCard>>> = theoryCardsState.asStateFlow()

    override fun observePracticeTasks(): StateFlow<Map<String, List<PracticeTask>>> = practiceTasksState.asStateFlow()

    override fun observeSandboxScenarios(): StateFlow<List<SandboxScenario>> = sandboxScenariosState.asStateFlow()

    override suspend fun validateSandboxSolution(
        scenarioId: String,
        editedSnippet: String,
    ): SandboxValidationResult = MockSandboxDataSource.validate(scenarioId, editedSnippet)
}

