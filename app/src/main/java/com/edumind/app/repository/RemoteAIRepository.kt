package com.edumind.app.repository

import com.edumind.app.data.model.request.AskQuestionRequest
import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.toChatAnswer
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAIRepository @Inject constructor(
    private val aiApiService: AIApiService
) : AIRepository {

    override suspend fun ask(
        lessonId: String,
        question: String,
        videoPositionSeconds: Float
    ): Result<ChatAnswer> {
        return execute("Không thể gửi câu hỏi tới AI.") {
            aiApiService.ask(
                lessonId = lessonId,
                request = AskQuestionRequest(
                    question = question,
                    videoPositionSeconds = videoPositionSeconds
                )
            )
        }.map { it.toChatAnswer() }
    }

    private suspend fun <T> execute(
        defaultMessage: String,
        call: suspend () -> Response<T>
    ): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> Result.success(body)
                response.isSuccessful -> Result.failure(Exception(defaultMessage))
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
