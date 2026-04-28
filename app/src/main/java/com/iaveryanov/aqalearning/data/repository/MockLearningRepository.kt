package com.iaveryanov.aqalearning.data.repository

import com.iaveryanov.aqalearning.data.model.Course
import com.iaveryanov.aqalearning.data.model.PracticeTask
import com.iaveryanov.aqalearning.data.model.Progress
import com.iaveryanov.aqalearning.data.model.Recommendation
import com.iaveryanov.aqalearning.data.model.SandboxScenario
import com.iaveryanov.aqalearning.data.model.SandboxValidationResult
import com.iaveryanov.aqalearning.data.model.TheoryCard
import com.iaveryanov.aqalearning.data.model.User
import com.iaveryanov.aqalearning.data.source.LearningLocalDataSource
import com.iaveryanov.aqalearning.data.source.LearningRemoteDataSource
import com.iaveryanov.aqalearning.data.source.MockLocalLearningDataSource
import com.iaveryanov.aqalearning.data.source.NoOpLearningRemoteDataSource
import kotlinx.coroutines.flow.StateFlow

class LearningRepositoryImpl(
    private val localDataSource: LearningLocalDataSource,
    @Suppress("unused")
    private val remoteDataSource: LearningRemoteDataSource,
) : LearningRepository {

    override fun observeUser(): StateFlow<User> = localDataSource.observeUser()

    override fun observeCourses(): StateFlow<List<Course>> = localDataSource.observeCourses()

    override fun observeProgress(): StateFlow<List<Progress>> = localDataSource.observeProgress()

    override fun observeRecommendations(): StateFlow<List<Recommendation>> = localDataSource.observeRecommendations()

    override fun observeTheoryCards(): StateFlow<Map<String, List<TheoryCard>>> = localDataSource.observeTheoryCards()

    override fun observePracticeTasks(): StateFlow<Map<String, List<PracticeTask>>> = localDataSource.observePracticeTasks()

    override fun observeSandboxScenarios(): StateFlow<List<SandboxScenario>> = localDataSource.observeSandboxScenarios()

    override suspend fun validateSandboxSolution(
        scenarioId: String,
        editedSnippet: String,
    ): SandboxValidationResult = localDataSource.validateSandboxSolution(scenarioId, editedSnippet)
}

/**
 * Compatibility wrapper for existing UI code.
 * Internally uses abstraction-based repository implementation.
 */
class MockLearningRepository : LearningRepository by LearningRepositoryImpl(
    localDataSource = MockLocalLearningDataSource(),
    remoteDataSource = NoOpLearningRemoteDataSource(),
)

