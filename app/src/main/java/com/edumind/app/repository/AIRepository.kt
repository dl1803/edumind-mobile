package com.edumind.app.repository

import com.edumind.app.data.model.request.AiFeedback
import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.ChatHistoryPage

class RateLimitedException(
    val retryAfterSeconds: Int?,
    override val message: String
) : Exception(message)

interface AIRepository {
    suspend fun ask(
        lessonId: String,
        question: String,
        videoPositionSeconds: Float,
        chatHistoryIds: List<String>? = null
    ): Result<ChatAnswer>

    suspend fun getChatHistory(
        lessonId: String,
        page: Int = 1,
        pageSize: Int = 50
    ): Result<ChatHistoryPage>

    suspend fun getSuggestedQuestions(lessonId: String): Result<List<String>>

    suspend fun sendFeedback(messageId: String, feedback: AiFeedback): Result<Unit>
}
