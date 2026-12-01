package com.edumind.app.repository

import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.ChatMessage
import com.edumind.app.data.model.response.ChatRole
import com.edumind.app.data.model.response.Citation
import com.edumind.app.util.AppException
import com.edumind.app.util.ai.QuotaTracker
import kotlinx.coroutines.delay
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeAIRepository @Inject constructor() : AIRepository {

    private val usedCount = AtomicInteger(0)

    override suspend fun ask(
        lessonId: String,
        question: String,
        videoPositionSeconds: Float
    ): Result<ChatAnswer> {
        delay(REPLY_DELAY_MS)
        failureFor(question)?.let { return Result.failure(it) }
        val remaining = (QuotaTracker.DEFAULT_DAILY_LIMIT - usedCount.incrementAndGet()).coerceAtLeast(0)
        val isOutOfScope = OUT_OF_SCOPE_KEYWORDS.any { question.contains(it, ignoreCase = true) }
        val message = if (isOutOfScope) {
            ChatMessage(
                id = UUID.randomUUID().toString(),
                role = ChatRole.AI,
                text = OUT_OF_SCOPE_TEXT,
                isOutOfScope = true
            )
        } else {
            ChatMessage(
                id = UUID.randomUUID().toString(),
                role = ChatRole.AI,
                text = REPLY_TEXT,
                citations = buildList {
                    add(Citation(timestampMs = 83_000L, label = "01:23 – 01:45"))
                    if (question.length >= LONG_QUESTION_LENGTH) {
                        add(Citation(timestampMs = 290_000L, label = "04:50 – 05:12"))
                    }
                }
            )
        }
        return Result.success(
            ChatAnswer(
                message = message,
                questionsRemaining = remaining,
                dailyLimit = QuotaTracker.DEFAULT_DAILY_LIMIT
            )
        )
    }

    private fun failureFor(question: String): Throwable? = when {
        ERROR_KEYWORDS.any { question.contains(it, ignoreCase = true) } ->
            IOException("Mock AI failure")
        TIMEOUT_KEYWORDS.any { question.contains(it, ignoreCase = true) } ->
            AppException(504, "AI_TIMEOUT", "AI phản hồi quá lâu")
        QUOTA_KEYWORDS.any { question.contains(it, ignoreCase = true) } ||
            usedCount.get() >= QuotaTracker.DEFAULT_DAILY_LIMIT ->
            AppException(429, "AI_QUOTA_EXCEEDED", "Bạn đã dùng hết lượt hỏi AI hôm nay")
        else -> null
    }

    companion object {
        private const val REPLY_DELAY_MS = 1_200L
        private const val LONG_QUESTION_LENGTH = 20
        private val ERROR_KEYWORDS = listOf("lỗi", "error")
        private val TIMEOUT_KEYWORDS = listOf("timeout")
        private val QUOTA_KEYWORDS = listOf("hết lượt")
        private val OUT_OF_SCOPE_KEYWORDS = listOf("ngoài phạm vi")
        private const val OUT_OF_SCOPE_TEXT =
            "Nội dung này không nằm trong phạm vi bài giảng hiện tại nên mình chưa thể trả lời. Bạn hãy hỏi về nội dung bài học đang xem nhé."
        private const val REPLY_TEXT =
            "Trong Python, kiểu dữ liệu của biến được xác định tự động khi bạn gán giá trị nên không cần khai báo kiểu trước. Đây là câu trả lời mẫu dùng để kiểm thử giao diện."
    }
}
