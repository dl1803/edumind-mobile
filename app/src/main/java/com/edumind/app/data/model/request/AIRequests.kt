package com.edumind.app.data.model.request

import com.google.gson.annotations.SerializedName

data class AskQuestionRequest(
    @SerializedName("question") val question: String,
    @SerializedName("video_position_seconds") val videoPositionSeconds: Float,
    @SerializedName("chat_history_ids") val chatHistoryIds: List<String>? = null
)

enum class AiFeedback {
    @SerializedName("up")
    UP,

    @SerializedName("down")
    DOWN
}

data class FeedbackRequest(
    @SerializedName("feedback") val feedback: AiFeedback
)
