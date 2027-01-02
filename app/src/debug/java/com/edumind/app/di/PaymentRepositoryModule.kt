package com.edumind.app.di

import com.edumind.app.BuildConfig
import com.edumind.app.repository.FakePaymentRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.repository.RemotePaymentRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PaymentRepositoryModule {

    @Provides
    @Singleton
    fun providePaymentRepository(
        fake: Provider<FakePaymentRepository>,
        remote: Provider<RemotePaymentRepository>
    ): PaymentRepository = if (BuildConfig.USE_FAKE_PAYMENT) fake.get() else remote.get()
}
