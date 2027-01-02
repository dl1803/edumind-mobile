package com.edumind.app.di

import com.edumind.app.BuildConfig
import com.edumind.app.repository.AIRepository
import com.edumind.app.repository.FakeAIRepository
import com.edumind.app.repository.FakeSummaryRepository
import com.edumind.app.repository.RemoteAIRepository
import com.edumind.app.repository.RemoteSummaryRepository
import com.edumind.app.repository.SummaryRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AIBindingsModule {

    @Provides
    @Singleton
    fun provideAIRepository(
        fakeAIRepository: Provider<FakeAIRepository>,
        remoteAIRepository: Provider<RemoteAIRepository>
    ): AIRepository {
        return if (BuildConfig.USE_FAKE_AI) fakeAIRepository.get() else remoteAIRepository.get()
    }

    @Provides
    @Singleton
    fun provideSummaryRepository(
        fakeSummaryRepository: Provider<FakeSummaryRepository>,
        remoteSummaryRepository: Provider<RemoteSummaryRepository>
    ): SummaryRepository {
        return if (BuildConfig.USE_FAKE_AI) fakeSummaryRepository.get() else remoteSummaryRepository.get()
    }
}
