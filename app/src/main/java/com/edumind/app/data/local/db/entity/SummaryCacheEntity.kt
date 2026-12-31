package com.edumind.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "summary_cache",
    primaryKeys = ["lesson_id", "scope", "chapter_id"]
)
data class SummaryCacheEntity(
    @ColumnInfo(name = "lesson_id")
    val lessonId: String,

    @ColumnInfo(name = "scope")
    val scope: String,

    @ColumnInfo(name = "chapter_id")
    val chapterId: String,

    @ColumnInfo(name = "summary")
    val summary: String,

    @ColumnInfo(name = "key_timestamps_json")
    val keyTimestampsJson: String,

    @ColumnInfo(name = "generated_at")
    val generatedAt: String
)
