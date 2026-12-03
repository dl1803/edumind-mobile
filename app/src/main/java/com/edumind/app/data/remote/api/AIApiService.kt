package com.edumind.app.data.remote.api

import com.edumind.app.data.model.request.AskQuestionRequest
import com.edumind.app.data.model.request.FeedbackRequest
import com.edumind.app.data.model.request.SummarizeRequest
import com.edumind.app.data.model.response.ChatAnswerWrapperResponse
import com.edumind.app.data.model.response.ChatHistoryResponse
import com.edumind.app.data.model.response.FeedbackResponse
import com.edumind.app.data.model.response.SuggestedQuestionsResponse
import com.edumind.app.data.model.response.SummarizeWrapperResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AIApiService {

    @POST("lessons/{lesson_id}/ask")
    suspend fun ask(
        @Path("lesson_id") lessonId: String,
        @Body request: AskQuestionRequest
    ): Response<ChatAnswerWrapperResponse>

    @GET("lessons/{lesson_id}/chat-history")
    suspend fun getChatHistory(
        @Path("lesson_id") lessonId: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 50,
        @Query("order") order: String = "desc"
    ): Response<ChatHistoryResponse>

    @GET("lessons/{lesson_id}/suggested-questions")
    suspend fun getSuggestedQuestions(
        @Path("lesson_id") lessonId: String
    ): Response<SuggestedQuestionsResponse>

    @POST("ai-messages/{message_id}/feedback")
    suspend fun sendFeedback(
        @Path("message_id") messageId: String,
        @Body request: FeedbackRequest
    ): Response<FeedbackResponse>

    @POST("lessons/{lesson_id}/summarize")
    suspend fun summarize(
        @Path("lesson_id") lessonId: String,
        @Body request: SummarizeRequest
    ): Response<SummarizeWrapperResponse>
}
