package com.edumind.app.repository

import com.edumind.app.data.model.response.ChatAnswerWrapperResponse
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

private const val LESSON_ID = "lesson-1"
private const val QUESTION = "Đệ quy là gì?"

private const val IN_SCOPE_JSON = """
{
  "data": {
    "id": "3f1c8b2e-9a54-4f7d-8c31-2b6e5a0d7f19",
    "answer": "Khái niệm **đệ quy** là kỹ thuật một hàm gọi lại chính nó...",
    "sources": [
      {
        "chunk_id": "b7d2f0a1-4c63-4e0a-9f2b-6d81c4a93e57",
        "text": "Đệ quy là kỹ thuật trong đó một hàm gọi lại chính nó để giải bài toán nhỏ hơn...",
        "start_time": 412.5,
        "end_time": 445.0,
        "relevance_score": 0.86
      }
    ],
    "processing_time": 2.41,
    "questions_remaining": 47,
    "daily_limit": 50,
    "is_out_of_scope": false
  },
  "message": "OK"
}
"""

private const val OUT_OF_SCOPE_JSON = """
{
  "data": {
    "id": "9a02e1f4-77bd-4c9a-8e15-0c3d6b71aa42",
    "answer": "Nội dung này không nằm trong phạm vi bài giảng hiện tại nên mình chưa thể trả lời. Bạn hãy hỏi về nội dung bài học đang xem nhé.",
    "sources": [],
    "processing_time": 0.12,
    "questions_remaining": 46,
    "daily_limit": 50,
    "is_out_of_scope": true
  },
  "message": "OK"
}
"""

private const val QUOTA_ERROR_JSON =
    """{"error":{"code":"AI_QUOTA_EXCEEDED","message":"Bạn đã sử dụng hết lượt hỏi AI hôm nay"}}"""

private const val NOT_ENROLLED_ERROR_JSON =
    """{"error":{"code":"NOT_ENROLLED","message":"Bạn chưa đăng ký khóa học này"}}"""

private const val AI_TIMEOUT_ERROR_JSON =
    """{"error":{"code":"AI_TIMEOUT","message":"AI xử lý quá lâu"}}"""

class RemoteAIRepositoryTest {

    private val api = mockk<AIApiService>()
    private val repository = RemoteAIRepository(api)
    private val gson = Gson()

    private fun errorResponse(code: Int, json: String): Response<ChatAnswerWrapperResponse> =
        Response.error(code, json.toResponseBody("application/json".toMediaTypeOrNull()))

    @Test
    fun ask_withInScopeSample_mapsAnswerCitationAndQuota() = runTest {
        val wrapper = gson.fromJson(IN_SCOPE_JSON, ChatAnswerWrapperResponse::class.java)
        coEvery { api.ask(LESSON_ID, any()) } returns Response.success(wrapper)

        val answer = repository.ask(LESSON_ID, QUESTION, 412.5f).getOrThrow()

        assertEquals("3f1c8b2e-9a54-4f7d-8c31-2b6e5a0d7f19", answer.message.id)
        assertTrue(answer.message.text.startsWith("Khái niệm **đệ quy**"))
        assertFalse(answer.message.isOutOfScope)
        assertEquals(1, answer.message.citations.size)
        assertEquals(412_500L, answer.message.citations[0].timestampMs)
        assertEquals("06:52 – 07:25", answer.message.citations[0].label)
        assertEquals(47, answer.questionsRemaining)
        assertEquals(50, answer.dailyLimit)
    }

    @Test
    fun ask_withOutOfScopeSample_marksOutOfScopeWithoutCitations() = runTest {
        val wrapper = gson.fromJson(OUT_OF_SCOPE_JSON, ChatAnswerWrapperResponse::class.java)
        coEvery { api.ask(LESSON_ID, any()) } returns Response.success(wrapper)

        val answer = repository.ask(LESSON_ID, QUESTION, 0f).getOrThrow()

        assertTrue(answer.message.isOutOfScope)
        assertTrue(answer.message.citations.isEmpty())
        assertEquals(46, answer.questionsRemaining)
    }

    @Test
    fun ask_withQuotaExceededResponse_keepsQuotaCode() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } returns errorResponse(429, QUOTA_ERROR_JSON)

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull() as AppException

        assertEquals(429, error.httpCode)
        assertEquals("AI_QUOTA_EXCEEDED", error.errorCode)
    }

    @Test
    fun ask_withNotEnrolledResponse_keepsNotEnrolledCode() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } returns errorResponse(403, NOT_ENROLLED_ERROR_JSON)

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull() as AppException

        assertEquals(403, error.httpCode)
        assertEquals("NOT_ENROLLED", error.errorCode)
    }

    @Test
    fun ask_withGatewayTimeoutWithoutBody_returnsAiTimeoutCode() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } returns errorResponse(504, "")

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull() as AppException

        assertEquals(504, error.httpCode)
        assertEquals("AI_TIMEOUT", error.errorCode)
    }

    @Test
    fun ask_withAiTimeoutBody_keepsServerMessage() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } returns errorResponse(504, AI_TIMEOUT_ERROR_JSON)

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull() as AppException

        assertEquals("AI_TIMEOUT", error.errorCode)
        assertEquals("AI xử lý quá lâu", error.message)
    }

    @Test
    fun ask_withSocketTimeout_returnsAiTimeoutCode() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } throws SocketTimeoutException("timeout")

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull() as AppException

        assertEquals(504, error.httpCode)
        assertEquals("AI_TIMEOUT", error.errorCode)
    }

    @Test
    fun ask_withOtherIOException_returnsNetworkException() = runTest {
        coEvery { api.ask(LESSON_ID, any()) } throws IOException("down")

        val error = repository.ask(LESSON_ID, QUESTION, 0f).exceptionOrNull()

        assertTrue(error is NetworkException)
    }
}
