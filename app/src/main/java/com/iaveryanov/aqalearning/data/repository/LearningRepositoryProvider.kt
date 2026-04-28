package com.iaveryanov.aqalearning.data.repository

import com.iaveryanov.aqalearning.data.source.MockLocalLearningDataSource
import com.iaveryanov.aqalearning.data.source.NoOpLearningRemoteDataSource

object LearningRepositoryProvider {
    fun provide(): LearningRepository {
        return LearningRepositoryImpl(
            localDataSource = MockLocalLearningDataSource(),
            remoteDataSource = NoOpLearningRemoteDataSource(),
        )
    }
}

