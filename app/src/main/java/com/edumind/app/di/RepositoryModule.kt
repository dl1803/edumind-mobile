package com.edumind.app.di

import com.edumind.app.repository.AuthRepository
import com.edumind.app.repository.AuthRepositoryImpl
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.CourseRepositoryImpl
import com.edumind.app.repository.ExerciseRepository
import com.edumind.app.repository.FakeExerciseRepository
import com.edumind.app.repository.FakeHomeRepository
import com.edumind.app.repository.FakeNotificationRepository
import com.edumind.app.repository.FakeProfileRepository
import com.edumind.app.repository.FakeSummaryRepository
import com.edumind.app.repository.HomeRepository
import com.edumind.app.repository.LessonRepository
import com.edumind.app.repository.LessonRepositoryImpl
import com.edumind.app.repository.NoteRepository
import com.edumind.app.repository.NoteRepositoryImpl
import com.edumind.app.repository.NotificationRepository
import com.edumind.app.repository.ProfileRepository
import com.edumind.app.repository.ProgressRepository
import com.edumind.app.repository.ProgressRepositoryImpl
import com.edumind.app.repository.SubtitleRepository
import com.edumind.app.repository.SubtitleRepositoryImpl
import com.edumind.app.repository.SummaryRepository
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
        fakeHomeRepository: FakeHomeRepository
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
        fakeProfileRepository: FakeProfileRepository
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
    abstract fun bindSummaryRepository(
        fakeSummaryRepository: FakeSummaryRepository
    ): SummaryRepository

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
}
