package com.edumind.app.repository

import com.edumind.app.data.model.response.LectureSummary
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteSummaryRepository @Inject constructor() : SummaryRepository {

    override suspend fun getSummary(
        lessonId: String,
        scope: String,
        chapterId: String?
    ): Result<LectureSummary?> =
        Result.failure(UnsupportedOperationException(NOT_IMPLEMENTED_MESSAGE))

    override suspend fun generateSummary(
        lessonId: String,
        scope: String,
        chapterId: String?,
        forceRegenerate: Boolean
    ): Result<LectureSummary> =
        Result.failure(UnsupportedOperationException(NOT_IMPLEMENTED_MESSAGE))

    private companion object {
        const val NOT_IMPLEMENTED_MESSAGE = "RemoteSummaryRepository chưa được triển khai."
    }
}
