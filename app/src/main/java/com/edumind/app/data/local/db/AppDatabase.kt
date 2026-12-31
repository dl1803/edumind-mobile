package com.edumind.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.edumind.app.data.local.db.dao.ChatHistoryDao
import com.edumind.app.data.local.db.dao.CourseCacheDao
import com.edumind.app.data.local.db.dao.NoteDao
import com.edumind.app.data.local.db.dao.PlaybackPositionDao
import com.edumind.app.data.local.db.dao.SubtitleCacheDao
import com.edumind.app.data.local.db.dao.SummaryCacheDao
import com.edumind.app.data.local.db.entity.ChatHistoryEntity
import com.edumind.app.data.local.db.entity.CourseCache
import com.edumind.app.data.local.db.entity.NoteEntity
import com.edumind.app.data.local.db.entity.PlaybackPositionEntity
import com.edumind.app.data.local.db.entity.SubtitleCacheEntity
import com.edumind.app.data.local.db.entity.SummaryCacheEntity

@Database(
    entities = [
        NoteEntity::class,
        CourseCache::class,
        ChatHistoryEntity::class,
        PlaybackPositionEntity::class,
        SubtitleCacheEntity::class,
        SummaryCacheEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun courseCacheDao(): CourseCacheDao
    abstract fun chatHistoryDao(): ChatHistoryDao
    abstract fun playbackPositionDao(): PlaybackPositionDao
    abstract fun subtitleCacheDao(): SubtitleCacheDao
    abstract fun summaryCacheDao(): SummaryCacheDao

    companion object {
        const val DATABASE_NAME = "edumind.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playback_positions` (
                        `lessonId` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `synced` INTEGER NOT NULL,
                        PRIMARY KEY(`lessonId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `server_id` TEXT")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `is_deleted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `notes` SET `server_id` = `id` WHERE `is_synced` = 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subtitle_cache` (
                        `lesson_id` TEXT NOT NULL,
                        `segments_json` TEXT NOT NULL,
                        PRIMARY KEY(`lesson_id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `chat_history` ADD COLUMN `is_out_of_scope` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `summary_cache` (`lesson_id` TEXT NOT NULL, `scope` TEXT NOT NULL, `chapter_id` TEXT NOT NULL, `summary` TEXT NOT NULL, `key_timestamps_json` TEXT NOT NULL, `generated_at` TEXT NOT NULL, PRIMARY KEY(`lesson_id`, `scope`, `chapter_id`))"
                )
            }
        }
    }
}
