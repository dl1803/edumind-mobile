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
        }.mapCatching { (wrapper, headers) ->
            val dto = wrapper.data ?: throw IllegalStateException("Phản hồi tóm tắt không hợp lệ.")
            val summary = dto.toLectureSummary(lessonId = lessonId, scope = scope, chapterId = chapterId)
            summary.copy(
                summariesRemaining = headers["X-AI-Summary-Remaining"]?.toIntOrNull() ?: summary.summariesRemaining,
                dailyLimit = headers["X-AI-Summary-Daily-Limit"]?.toIntOrNull() ?: summary.dailyLimit
            )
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

    private suspend fun <T> execute(call: suspend () -> Response<T>): Result<Pair<T, okhttp3.Headers>> {
        return try {
            val response = call()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> Result.success(body to response.headers())
                response.isSuccessful -> Result.failure(IllegalStateException("Phản hồi tóm tắt không hợp lệ."))
                else -> {
                    val parsed = ApiErrorParser.parseError(response.code(), response.errorBody())
                    val retryAfter = response.headers()["Retry-After"]?.toIntOrNull()
                    if (response.code() == 429 && retryAfter != null && retryAfter > 0 && parsed.errorCode != "AI_QUOTA_EXCEEDED") {
                        Result.failure(RateLimitedException(retryAfter, "Bạn thao tác quá nhanh. Vui lòng thử lại sau $retryAfter giây."))
                    } else if (response.code() == 503 && retryAfter != null && retryAfter > 0) {
                        Result.failure(AppException(503, parsed.errorCode, "AI đang quá tải. Vui lòng thử lại sau $retryAfter giây."))
                    } else {
                        Result.failure(parsed)
                    }
                }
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
