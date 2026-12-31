package com.edumind.app.di

import com.edumind.app.BuildConfig
import com.edumind.app.repository.AuthRepository
import com.edumind.app.repository.AuthRepositoryImpl
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.CourseRepositoryImpl
import com.edumind.app.repository.FakePaymentRepository
import com.edumind.app.repository.HomeRepository
import com.edumind.app.repository.HomeRepositoryImpl
import com.edumind.app.repository.LessonRepository
import com.edumind.app.repository.LessonRepositoryImpl
import com.edumind.app.repository.NoteRepository
import com.edumind.app.repository.NoteRepositoryImpl
import com.edumind.app.repository.NotificationRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.repository.ProfileRepository
import com.edumind.app.repository.ProgressRepository
import com.edumind.app.repository.ProgressRepositoryImpl
import com.edumind.app.repository.RemoteNotificationRepository
import com.edumind.app.repository.RemotePaymentRepository
import com.edumind.app.repository.RemoteProfileRepository
import com.edumind.app.repository.SubtitleRepository
import com.edumind.app.repository.SubtitleRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindHomeRepository(
        homeRepositoryImpl: HomeRepositoryImpl
    ): HomeRepository

    @Binds
    @Singleton
    abstract fun bindCourseRepository(
        courseRepositoryImpl: CourseRepositoryImpl
    ): CourseRepository

    @Binds
    @Singleton
    abstract fun bindProgressRepository(
        progressRepositoryImpl: ProgressRepositoryImpl
    ): ProgressRepository

    @Binds
    @Singleton
    abstract fun bindLessonRepository(
        lessonRepositoryImpl: LessonRepositoryImpl
    ): LessonRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(
        remoteProfileRepository: RemoteProfileRepository
    ): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindNoteRepository(
        noteRepositoryImpl: NoteRepositoryImpl
    ): NoteRepository

    @Binds
    @Singleton
    abstract fun bindSubtitleRepository(
        subtitleRepositoryImpl: SubtitleRepositoryImpl
    ): SubtitleRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        remoteNotificationRepository: RemoteNotificationRepository
    ): NotificationRepository

    companion object {
        @Provides
        @Singleton
        fun providePaymentRepository(
            fake: Provider<FakePaymentRepository>,
            remote: Provider<RemotePaymentRepository>
        ): PaymentRepository = if (BuildConfig.USE_FAKE_PAYMENT) fake.get() else remote.get()
    }
}
