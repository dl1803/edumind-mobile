package com.edumind.app.di

import com.edumind.app.BuildConfig
import com.edumind.app.repository.ExerciseRepository
import com.edumind.app.repository.FakeExerciseRepository
import com.edumind.app.repository.RemoteExerciseRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ExerciseRepositoryModule {

    @Provides
    @Singleton
    fun provideExerciseRepository(
        fakeExerciseRepository: Provider<FakeExerciseRepository>,
        remoteExerciseRepository: Provider<RemoteExerciseRepository>
    ): ExerciseRepository {
        return if (BuildConfig.USE_FAKE_EXERCISE_API) {
            fakeExerciseRepository.get()
        } else {
            remoteExerciseRepository.get()
        }
    }
}
