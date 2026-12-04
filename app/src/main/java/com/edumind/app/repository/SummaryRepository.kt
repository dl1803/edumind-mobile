package com.edumind.app.repository

import com.edumind.app.data.model.response.LectureSummary

interface SummaryRepository {
    suspend fun getSummary(
        lessonId: String,
        scope: String = "full",
        chapterId: String? = null
    ): Result<LectureSummary?>

    suspend fun generateSummary(
        lessonId: String,
        scope: String = "full",
        chapterId: String? = null,
        forceRegenerate: Boolean = false
    ): Result<LectureSummary>
}

