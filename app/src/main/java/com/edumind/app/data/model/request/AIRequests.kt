package com.edumind.app.data.model.request

import com.google.gson.annotations.SerializedName

data class AskQuestionRequest(
    @SerializedName("question") val question: String,
    @SerializedName("video_position_seconds") val videoPositionSeconds: Float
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
