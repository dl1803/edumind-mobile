package com.edumind.app.di

import com.edumind.app.data.remote.api.CachingLessonApiService
import com.edumind.app.data.remote.api.LessonApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LessonServiceModule {

    @Provides
    @Singleton
    fun provideLessonApiService(retrofit: Retrofit): LessonApiService {
        return CachingLessonApiService(retrofit.create(LessonApiService::class.java))
    }
}
