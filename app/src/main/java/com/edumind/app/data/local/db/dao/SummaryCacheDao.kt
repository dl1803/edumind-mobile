package com.edumind.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.edumind.app.data.local.db.entity.SummaryCacheEntity

@Dao
interface SummaryCacheDao {
    @Upsert
    suspend fun upsert(entity: SummaryCacheEntity)

    @Query(
        "SELECT * FROM summary_cache WHERE lesson_id = :lessonId AND scope = :scope AND chapter_id = :chapterId LIMIT 1"
    )
    suspend fun find(lessonId: String, scope: String, chapterId: String): SummaryCacheEntity?
}
