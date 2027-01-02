package com.edumind.app.di

import com.edumind.app.repository.ExerciseRepository
import com.edumind.app.repository.RemoteExerciseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ExerciseRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(
        remoteExerciseRepository: RemoteExerciseRepository
    ): ExerciseRepository
}
