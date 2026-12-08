package com.edumind.app.repository

import com.edumind.app.data.local.db.dao.SummaryCacheDao
import com.edumind.app.data.model.request.SummarizeRequest
import com.edumind.app.data.model.response.LectureSummary
import com.edumind.app.data.model.response.toCacheEntity
import com.edumind.app.data.model.response.toLectureSummary
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

private const val GATEWAY_TIMEOUT_HTTP_CODE = 504
private const val SUMMARY_TIMEOUT_ERROR_CODE = "AI_TIMEOUT"
private const val SUMMARY_TIMEOUT_MESSAGE = "Tạo bản tóm tắt mất quá nhiều thời gian. Vui lòng thử lại."

@Singleton
class RemoteSummaryRepository @Inject constructor(
    private val aiApiService: AIApiService,
    private val summaryCacheDao: SummaryCacheDao
) : SummaryRepository {

    override suspend fun getSummary(
        lessonId: String,
        scope: String,
        chapterId: String?
    ): Result<LectureSummary?> {
        return try {
            Result.success(
                summaryCacheDao.find(lessonId, scope, chapterId.orEmpty())?.toLectureSummary()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateSummary(
        lessonId: String,
        scope: String,
        chapterId: String?,
        forceRegenerate: Boolean
    ): Result<LectureSummary> {
        return execute {
            aiApiService.summarize(
                lessonId = lessonId,
                request = SummarizeRequest(
                    scope = scope,
                    chapterId = chapterId,
                    forceRegenerate = forceRegenerate
                )
            )
        }.mapCatching { wrapper ->
            val dto = wrapper.data ?: throw IllegalStateException("Phản hồi tóm tắt không hợp lệ.")
            dto.toLectureSummary(lessonId = lessonId, scope = scope, chapterId = chapterId)
        }.onSuccess { summary ->
            saveToCache(summary)
        }
    }

    private suspend fun saveToCache(summary: LectureSummary) {
        if (!summary.hasContent) return
        try {
            summaryCacheDao.upsert(summary.toCacheEntity())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
    }

    private suspend fun <T> execute(call: suspend () -> Response<T>): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> Result.success(body)
                response.isSuccessful -> Result.failure(IllegalStateException("Phản hồi tóm tắt không hợp lệ."))
                else -> Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            Result.failure(
                AppException(
                    httpCode = GATEWAY_TIMEOUT_HTTP_CODE,
                    errorCode = SUMMARY_TIMEOUT_ERROR_CODE,
                    message = SUMMARY_TIMEOUT_MESSAGE
                )
            )
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
