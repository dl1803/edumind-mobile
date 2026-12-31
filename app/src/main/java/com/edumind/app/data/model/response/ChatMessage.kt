package com.edumind.app.data.model.response

import com.edumind.app.data.model.request.AiFeedback

enum class ChatRole { USER, AI }

enum class ChatMessageStatus { SENDING, SENT, ERROR }

data class Citation(
    val timestampMs: Long,
    val label: String
)

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val citations: List<Citation> = emptyList(),
    val status: ChatMessageStatus = ChatMessageStatus.SENT,
    val isOutOfScope: Boolean = false,
    val feedback: AiFeedback? = null
)

data class ChatAnswer(
    val message: ChatMessage,
    val questionsRemaining: Int? = null,
    val dailyLimit: Int? = null
)

