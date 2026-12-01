package com.edumind.app.repository

import com.edumind.app.data.model.response.ChatAnswer

interface AIRepository {
    suspend fun ask(
        lessonId: String,
        question: String,
        videoPositionSeconds: Float
    ): Result<ChatAnswer>
}

