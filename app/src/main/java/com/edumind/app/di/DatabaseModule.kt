package com.edumind.app.di

import android.content.Context
import androidx.room.Room
import com.edumind.app.data.local.db.AppDatabase
import com.edumind.app.data.local.db.dao.ChatHistoryDao
import com.edumind.app.data.local.db.dao.CourseCacheDao
import com.edumind.app.data.local.db.dao.NoteDao
import com.edumind.app.data.local.db.dao.PlaybackPositionDao
import com.edumind.app.data.local.db.dao.SubtitleCacheDao
import com.edumind.app.data.local.db.dao.SummaryCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6
            )
            .build()
    }

    @Provides
    fun provideNoteDao(database: AppDatabase): NoteDao {
        return database.noteDao()
    }

    @Provides
    fun provideCourseCacheDao(database: AppDatabase): CourseCacheDao {
        return database.courseCacheDao()
    }

    @Provides
    fun provideChatHistoryDao(database: AppDatabase): ChatHistoryDao {
        return database.chatHistoryDao()
    }

    @Provides
    fun providePlaybackPositionDao(database: AppDatabase): PlaybackPositionDao {
        return database.playbackPositionDao()
    }

    @Provides
    fun provideSubtitleCacheDao(database: AppDatabase): SubtitleCacheDao {
        return database.subtitleCacheDao()
    }

    @Provides
    fun provideSummaryCacheDao(database: AppDatabase): SummaryCacheDao {
        return database.summaryCacheDao()
    }
}
