package com.edumind.app.di

import com.edumind.app.BuildConfig
import com.edumind.app.data.remote.api.CachingLessonApiService
import com.edumind.app.data.remote.api.FakeLessonApiService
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
        val service = if (BuildConfig.USE_FAKE_LESSON_API) {
            FakeLessonApiService()
        } else {
            retrofit.create(LessonApiService::class.java)
        }
        return CachingLessonApiService(service)
    }
}
