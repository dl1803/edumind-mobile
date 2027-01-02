package com.edumind.app.di

import com.edumind.app.repository.AIRepository
import com.edumind.app.repository.RemoteAIRepository
import com.edumind.app.repository.RemoteSummaryRepository
import com.edumind.app.repository.SummaryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AIBindingsModule {

    @Binds
    @Singleton
    abstract fun bindAIRepository(
        remoteAIRepository: RemoteAIRepository
    ): AIRepository

    @Binds
    @Singleton
    abstract fun bindSummaryRepository(
        remoteSummaryRepository: RemoteSummaryRepository
    ): SummaryRepository
}
