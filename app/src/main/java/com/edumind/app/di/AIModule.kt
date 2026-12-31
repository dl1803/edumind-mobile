package com.edumind.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.edumind.app.BuildConfig
import com.edumind.app.repository.AIRepository
import com.edumind.app.repository.FakeAIRepository
import com.edumind.app.repository.FakeSummaryRepository
import com.edumind.app.repository.RemoteAIRepository
import com.edumind.app.repository.RemoteSummaryRepository
import com.edumind.app.repository.SummaryRepository
import com.edumind.app.util.ai.QuotaTracker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AIModule {

    @Provides
    @Singleton
    @Named(QuotaTracker.STORE_NAME)
    fun provideAiQuotaDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile(QuotaTracker.STORE_NAME)
        }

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
