package com.edumind.app.di

import com.edumind.app.repository.PaymentRepository
import com.edumind.app.repository.RemotePaymentRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PaymentRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPaymentRepository(
        remote: RemotePaymentRepository
    ): PaymentRepository
}
