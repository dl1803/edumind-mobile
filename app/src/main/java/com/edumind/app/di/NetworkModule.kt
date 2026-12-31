package com.edumind.app.di

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.edumind.app.BuildConfig
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.data.remote.api.AuthApiService
import com.edumind.app.data.remote.api.CourseApiService
import com.edumind.app.data.remote.api.ExerciseApiService
import com.edumind.app.data.remote.api.CachingLessonApiService
import com.edumind.app.data.remote.api.FakeLessonApiService
import com.edumind.app.data.remote.api.LessonApiService
import com.edumind.app.data.remote.api.NoteApiService
import com.edumind.app.data.remote.api.NotificationApiService
import com.edumind.app.data.remote.api.PaymentApiService
import com.edumind.app.data.remote.api.ProgressApiService
import com.edumind.app.data.remote.api.QuizApiService
import com.edumind.app.data.remote.api.UserApiService
import com.edumind.app.data.remote.interceptor.AuthInterceptor
import com.edumind.app.data.remote.interceptor.TokenAuthenticator
import com.edumind.app.util.ClockProvider
import com.edumind.app.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            Constants.PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }
    }

    // Client dành riêng cho request refresh token
    @Provides
    @Singleton
    @Named("refresh")
    fun provideRefreshOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @Named("refresh")
    fun provideRefreshAuthApiService(
        @Named("refresh") okHttpClient: OkHttpClient
    ): AuthApiService {
        val baseUrl = if (Constants.BASE_URL.endsWith("/")) Constants.BASE_URL else "${Constants.BASE_URL}/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApiService::class.java)
    }

    // OkHttpClient chính của toàn app
    @Provides
    @Singleton
    @Named("main")
    fun provideMainOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        @Named("main") okHttpClient: OkHttpClient
    ): Retrofit {
        val baseUrl = if (Constants.BASE_URL.endsWith("/")) Constants.BASE_URL else "${Constants.BASE_URL}/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService {
        return retrofit.create(AuthApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideUserApiService(retrofit: Retrofit): UserApiService {
        return retrofit.create(UserApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideCourseApiService(retrofit: Retrofit): CourseApiService {
        return retrofit.create(CourseApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideProgressApiService(retrofit: Retrofit): ProgressApiService {
        return retrofit.create(ProgressApiService::class.java)
    }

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

    @Provides
    @Singleton
    fun provideNoteApiService(retrofit: Retrofit): NoteApiService {
        return retrofit.create(NoteApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideNotificationApiService(retrofit: Retrofit): NotificationApiService {
        return retrofit.create(NotificationApiService::class.java)
    }

    @Provides
    @Singleton
    fun providePaymentApiService(retrofit: Retrofit): PaymentApiService {
        return retrofit.create(PaymentApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideQuizApiService(retrofit: Retrofit): QuizApiService {
        return retrofit.create(QuizApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideExerciseApiService(retrofit: Retrofit): ExerciseApiService {
        return retrofit.create(ExerciseApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("ai")
    fun provideAiOkHttpClient(
        @Named("main") mainClient: OkHttpClient
    ): OkHttpClient {
        return mainClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideAIApiService(
        retrofit: Retrofit,
        @Named("ai") aiClient: OkHttpClient
    ): AIApiService {
        return retrofit.newBuilder()
            .client(aiClient)
            .build()
            .create(AIApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideClockProvider(): ClockProvider {
        return ClockProvider { System.currentTimeMillis() }
    }
}
