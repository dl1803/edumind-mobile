package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName
import java.util.Locale

data class AiSourceDto(
    @SerializedName("chunk_id") val chunkId: String = "",
    @SerializedName("text") val text: String = "",
    @SerializedName("start_time") val startTime: Float = 0f,
    @SerializedName("end_time") val endTime: Float = 0f,
    @SerializedName("relevance_score") val relevanceScore: Float? = null
)

data class ChatAnswerDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("answer") val answer: String = "",
    @SerializedName("sources") val sources: List<AiSourceDto> = emptyList(),
    @SerializedName("processing_time") val processingTime: Float? = null,
    @SerializedName("questions_remaining") val questionsRemaining: Int? = null,
    @SerializedName("daily_limit") val dailyLimit: Int? = null,
    @SerializedName("is_out_of_scope") val isOutOfScope: Boolean = false
)

data class ChatHistoryItemDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("role") val role: String = "",
    @SerializedName("content") val content: String = "",
    @SerializedName("sources") val sources: List<AiSourceDto>? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ChatHistoryResponse(
    @SerializedName("data") val data: List<ChatHistoryItemDto> = emptyList(),
    @SerializedName("total") val total: Int = 0
)

data class SuggestedQuestionsResponse(
    @SerializedName("data") val data: List<String> = emptyList()
)

data class FeedbackResponse(
    @SerializedName("message_id") val messageId: String = "",
    @SerializedName("feedback") val feedback: String = "",
    @SerializedName("message") val message: String = ""
)

fun ChatAnswerDto.toChatAnswer(): ChatAnswer = ChatAnswer(
    message = ChatMessage(
        id = id,
        role = ChatRole.AI,
        text = answer,
        citations = sources.map { it.toCitation() },
        status = ChatMessageStatus.SENT,
        isOutOfScope = isOutOfScope
    ),
    questionsRemaining = questionsRemaining,
    dailyLimit = dailyLimit
)

private fun AiSourceDto.toCitation(): Citation = Citation(
    timestampMs = (startTime.coerceAtLeast(0f) * 1000f).toLong(),
    label = "${formatClock(startTime)} – ${formatClock(endTime)}"
)

private fun formatClock(seconds: Float): String {
    val totalSeconds = seconds.toInt().coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
}
