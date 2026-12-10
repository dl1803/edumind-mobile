package com.edumind.app.di

import com.edumind.app.repository.AuthRepository
import com.edumind.app.repository.AuthRepositoryImpl
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.CourseRepositoryImpl
import com.edumind.app.repository.ExerciseRepository
import com.edumind.app.repository.FakeExerciseRepository
import com.edumind.app.repository.FakeNotificationRepository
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
import com.edumind.app.repository.RemoteProfileRepository
import com.edumind.app.repository.SubtitleRepository
import com.edumind.app.repository.SubtitleRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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
    abstract fun bindExerciseRepository(
        fakeExerciseRepository: FakeExerciseRepository
    ): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        fakeNotificationRepository: FakeNotificationRepository
    ): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindPaymentRepository(
        fakePaymentRepository: FakePaymentRepository
    ): PaymentRepository
}
