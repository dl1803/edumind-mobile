package com.edumind.app.data.model.response

import com.edumind.app.data.local.db.entity.ChatHistoryEntity
import com.edumind.app.data.local.db.entity.SummaryCacheEntity
import com.edumind.app.data.model.request.AiFeedback
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID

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

data class ChatAnswerWrapperResponse(
    @SerializedName("data") val data: ChatAnswerDto? = null,
    @SerializedName("message") val message: String? = null
)

data class ChatHistoryItemDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("role") val role: String = "",
    @SerializedName("content") val content: String = "",
    @SerializedName("sources") val sources: List<AiSourceDto>? = null,
    @SerializedName("is_out_of_scope") val isOutOfScope: Boolean? = null,
    @SerializedName("feedback") val feedback: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ChatHistoryResponse(
    @SerializedName("data") val data: List<ChatHistoryItemDto> = emptyList(),
    @SerializedName("total") val total: Int = 0,
    @SerializedName("questions_remaining") val questionsRemaining: Int? = null,
    @SerializedName("daily_limit") val dailyLimit: Int? = null
)

data class SuggestedQuestionsResponse(
    @SerializedName("data") val data: List<String> = emptyList()
)

data class FeedbackResponse(
    @SerializedName("message_id") val messageId: String = "",
    @SerializedName("feedback") val feedback: String = "",
    @SerializedName("message") val message: String = ""
)

data class KeyTimestampDto(
    @SerializedName("label") val label: String = "",
    @SerializedName("start_time") val startTime: Float = 0f,
    @SerializedName("end_time") val endTime: Float = 0f
)

data class SummarizeResponse(
    @SerializedName("summary") val summary: String = "",
    @SerializedName("key_timestamps") val keyTimestamps: List<KeyTimestampDto> = emptyList(),
    @SerializedName("is_cached") val isCached: Boolean = false,
    @SerializedName("generated_at") val generatedAt: String = "",
    @SerializedName("summaries_remaining") val summariesRemaining: Int? = null,
    @SerializedName("daily_limit") val dailyLimit: Int? = null
)

data class SummarizeWrapperResponse(
    @SerializedName("data") val data: SummarizeResponse? = null,
    @SerializedName("message") val message: String? = null
)

data class ChatHistoryPage(
    val messages: List<ChatMessage>,
    val total: Int,
    val questionsRemaining: Int? = null,
    val dailyLimit: Int? = null
)

fun ChatAnswerDto.toChatAnswer(): ChatAnswer = ChatAnswer(
    message = ChatMessage(
        id = id.ifBlank { UUID.randomUUID().toString() },
        role = ChatRole.AI,
        text = answer,
        citations = sources.map { it.toCitation() },
        status = ChatMessageStatus.SENT,
        isOutOfScope = isOutOfScope
    ),
    questionsRemaining = questionsRemaining,
    dailyLimit = dailyLimit
)

fun SummarizeResponse.toLectureSummary(
    lessonId: String,
    scope: String,
    chapterId: String?
): LectureSummary = LectureSummary(
    lessonId = lessonId,
    keyPoints = emptyList(),
    sections = emptyList(),
    rawSummary = summary,
    isCached = isCached,
    generatedAt = generatedAt,
    scope = scope,
    chapterId = chapterId,
    keyTimestamps = keyTimestamps.map { it.toSummaryKeyTimestamp() },
    summariesRemaining = summariesRemaining,
    dailyLimit = dailyLimit
)

fun ChatHistoryItemDto.toChatMessage(): ChatMessage {
    val parsedRole = if (role.equals("user", ignoreCase = true)) ChatRole.USER else ChatRole.AI
    val parsedFeedback = when (feedback?.trim()?.lowercase(Locale.US)) {
        "up" -> AiFeedback.UP
        "down" -> AiFeedback.DOWN
        else -> null
    }
    return ChatMessage(
        id = id.ifBlank { UUID.randomUUID().toString() },
        role = parsedRole,
        text = content,
        citations = if (parsedRole == ChatRole.AI) {
            sources.orEmpty().map { it.toCitation() }
        } else {
            emptyList()
        },
        status = ChatMessageStatus.SENT,
        isOutOfScope = parsedRole == ChatRole.AI && isOutOfScope == true,
        feedback = if (parsedRole == ChatRole.AI) parsedFeedback else null
    )
}

fun ChatMessage.toHistoryEntity(
    lessonId: String,
    createdAtMillis: Long,
    gson: Gson = aiGson
): ChatHistoryEntity {
    val serializedCitations = if (citations.isNotEmpty()) gson.toJson(citations) else null
    return ChatHistoryEntity(
        id = id.ifBlank { UUID.randomUUID().toString() },
        lessonId = lessonId,
        role = if (role == ChatRole.USER) "user" else "ai",
        message = text,
        citationsJson = serializedCitations,
        createdAt = createdAtMillis,
        isOutOfScope = role == ChatRole.AI && isOutOfScope
    )
}

fun ChatHistoryEntity.toChatMessage(gson: Gson = aiGson): ChatMessage {
    val parsedRole = if (role.equals("user", ignoreCase = true)) ChatRole.USER else ChatRole.AI
    val parsedCitations = if (parsedRole == ChatRole.AI && !citationsJson.isNullOrBlank()) {
        runCatching {
            gson.fromJson<List<Citation>>(citationsJson, citationListType) ?: emptyList()
        }.getOrDefault(emptyList())
    } else {
        emptyList()
    }
    return ChatMessage(
        id = id.ifBlank { UUID.randomUUID().toString() },
        role = parsedRole,
        text = message,
        citations = parsedCitations,
        status = ChatMessageStatus.SENT,
        isOutOfScope = parsedRole == ChatRole.AI && isOutOfScope
    )
}

fun LectureSummary.toCacheEntity(): SummaryCacheEntity = SummaryCacheEntity(
    lessonId = lessonId,
    scope = scope,
    chapterId = chapterId.orEmpty(),
    summary = rawSummary,
    keyTimestampsJson = aiGson.toJson(keyTimestamps),
    generatedAt = generatedAt
)

fun SummaryCacheEntity.toLectureSummary(): LectureSummary {
    val parsedTimestamps = runCatching {
        aiGson.fromJson<List<SummaryKeyTimestamp>>(keyTimestampsJson, summaryKeyTimestampListType)
            ?: emptyList()
    }.getOrDefault(emptyList())
    return LectureSummary(
        lessonId = lessonId,
        keyPoints = emptyList(),
        sections = emptyList(),
        rawSummary = summary,
        isCached = true,
        generatedAt = generatedAt,
        scope = scope,
        chapterId = chapterId.ifEmpty { null },
        keyTimestamps = parsedTimestamps
    )
}

fun parseAiIsoTimestampMillis(raw: String?, fallback: Long): Long {
    if (raw.isNullOrBlank()) return fallback
    val trimmed = raw.trim()
    return runCatching { Instant.parse(trimmed).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
        .recoverCatching { LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC).toEpochMilli() }
        .getOrDefault(fallback)
}

private val aiGson = Gson()
private val citationListType = object : TypeToken<List<Citation>>() {}.type
private val summaryKeyTimestampListType = object : TypeToken<List<SummaryKeyTimestamp>>() {}.type

private fun AiSourceDto.toCitation(): Citation = Citation(
    timestampMs = (startTime.coerceAtLeast(0f) * 1000f).toLong(),
    label = "${formatClock(startTime)} – ${formatClock(endTime)}"
)

private fun KeyTimestampDto.toSummaryKeyTimestamp(): SummaryKeyTimestamp = SummaryKeyTimestamp(
    label = label,
    startMs = (startTime.coerceAtLeast(0f) * 1000f).toLong(),
    endMs = (endTime.coerceAtLeast(0f) * 1000f).toLong()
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
