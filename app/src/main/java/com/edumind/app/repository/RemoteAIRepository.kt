package com.edumind.app.repository

import com.edumind.app.data.model.request.AiFeedback
import com.edumind.app.data.model.request.AskQuestionRequest
import com.edumind.app.data.model.request.FeedbackRequest
import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.ChatHistoryPage
import com.edumind.app.data.model.response.parseAiIsoTimestampMillis
import com.edumind.app.data.model.response.toChatAnswer
import com.edumind.app.data.model.response.toChatMessage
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

private const val AI_TIMEOUT_CODE = "AI_TIMEOUT"
private const val AI_TIMEOUT_MESSAGE = "AI phản hồi quá lâu"

@Singleton
class RemoteAIRepository @Inject constructor(
    private val aiApiService: AIApiService
) : AIRepository {

    override suspend fun ask(
        lessonId: String,
        question: String,
        videoPositionSeconds: Float,
        chatHistoryIds: List<String>?
    ): Result<ChatAnswer> {
        return execute("Không thể gửi câu hỏi tới AI.") {
            aiApiService.ask(
                lessonId = lessonId,
                request = AskQuestionRequest(
                    question = question,
                    videoPositionSeconds = videoPositionSeconds,
                    chatHistoryIds = chatHistoryIds?.takeIf { it.isNotEmpty() }
                )
            )
        }.mapCatching { (wrapper, headers) ->
            val dto = wrapper.data ?: throw IllegalStateException("Phản hồi AI không hợp lệ.")
            val headerRemaining = headers["X-AI-Questions-Remaining"]?.toIntOrNull()
            val headerLimit = headers["X-AI-Daily-Limit"]?.toIntOrNull()
            val answer = dto.toChatAnswer()
            answer.copy(
                questionsRemaining = headerRemaining ?: answer.questionsRemaining,
                dailyLimit = headerLimit ?: answer.dailyLimit
            )
        }
    }

    override suspend fun getChatHistory(
        lessonId: String,
        page: Int,
        pageSize: Int
    ): Result<ChatHistoryPage> {
        return execute("Không thể tải lịch sử chat.") {
            aiApiService.getChatHistory(
                lessonId = lessonId,
                page = page,
                pageSize = pageSize
            )
        }.map { (dto, headers) ->
            val orderedMessages = dto.data
                .sortedWith(
                    compareBy<com.edumind.app.data.model.response.ChatHistoryItemDto>(
                        { parseAiIsoTimestampMillis(it.createdAt, Long.MAX_VALUE) },
                        { if (it.role.equals("user", ignoreCase = true)) 0 else 1 }
                    )
                )
                .map { it.toChatMessage() }
            ChatHistoryPage(
                messages = orderedMessages,
                total = dto.total,
                questionsRemaining = headers["X-AI-Questions-Remaining"]?.toIntOrNull() ?: dto.questionsRemaining,
                dailyLimit = headers["X-AI-Daily-Limit"]?.toIntOrNull() ?: dto.dailyLimit
            )
        }
    }

    override suspend fun getSuggestedQuestions(lessonId: String): Result<List<String>> {
        return execute("Không thể tải gợi ý câu hỏi.") {
            aiApiService.getSuggestedQuestions(lessonId)
        }.map { (body, _) -> body.data }
    }

    override suspend fun sendFeedback(messageId: String, feedback: AiFeedback): Result<Unit> {
        return execute("Không thể gửi phản hồi.") {
            aiApiService.sendFeedback(messageId, FeedbackRequest(feedback))
        }.map { Unit }
    }

    private suspend fun <T> execute(
        defaultMessage: String,
        call: suspend () -> Response<T>
    ): Result<Pair<T, okhttp3.Headers>> {
        return try {
            val response = call()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> Result.success(body to response.headers())
                response.isSuccessful -> Result.failure(Exception(defaultMessage))
                else -> {
                    val parsed = ApiErrorParser.parseError(response.code(), response.errorBody())
                    val retryAfter = response.headers()["Retry-After"]?.toIntOrNull()
                    if (response.code() == 429 && parsed.errorCode != "AI_QUOTA_EXCEEDED") {
                        val msg = if (retryAfter != null && retryAfter > 0) {
                            "Bạn đang hỏi quá nhanh. Vui lòng thử lại sau $retryAfter giây."
                        } else {
                            "Bạn đang hỏi quá nhanh. Vui lòng chờ một lát rồi thử lại."
                        }
                        Result.failure(RateLimitedException(retryAfter, msg))
                    } else if (response.code() == 503 && retryAfter != null && retryAfter > 0) {
                        Result.failure(
                            AppException(
                                503,
                                parsed.errorCode,
                                "AI đang quá tải. Vui lòng thử lại sau $retryAfter giây."
                            )
                        )
                    } else if (response.code() == 504 && parsed.errorCode != AI_TIMEOUT_CODE) {
                        Result.failure(AppException(504, AI_TIMEOUT_CODE, parsed.message))
                    } else {
                        Result.failure(parsed)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            Result.failure(AppException(504, AI_TIMEOUT_CODE, AI_TIMEOUT_MESSAGE))
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
