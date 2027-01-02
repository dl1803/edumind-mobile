package com.edumind.app.di

import com.edumind.app.repository.QuizRepository
import com.edumind.app.repository.RemoteQuizRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class QuizRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindQuizRepository(
        remoteQuizRepository: RemoteQuizRepository
    ): QuizRepository
}
