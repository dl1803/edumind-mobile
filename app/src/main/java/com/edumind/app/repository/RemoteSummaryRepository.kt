package com.edumind.app.repository

import com.edumind.app.data.model.request.SummarizeRequest
import com.edumind.app.data.model.response.LectureSummary
import com.edumind.app.data.model.response.toLectureSummary
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteSummaryRepository @Inject constructor(
    private val aiApiService: AIApiService
) : SummaryRepository {

    override suspend fun getSummary(
        lessonId: String,
        scope: String,
        chapterId: String?
    ): Result<LectureSummary?> = Result.success(null)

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
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
