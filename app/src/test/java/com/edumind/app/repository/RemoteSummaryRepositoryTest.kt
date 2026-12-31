package com.edumind.app.repository

import com.edumind.app.data.local.db.dao.SummaryCacheDao
import com.edumind.app.data.local.db.entity.SummaryCacheEntity
import com.edumind.app.data.model.response.SummarizeWrapperResponse
import com.edumind.app.data.model.response.SummaryKeyTimestamp
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val LESSON_ID = "lesson-1"

private const val SUMMARY_JSON = """
{
  "data": {
    "summary": "- Đệ quy là hàm gọi lại chính nó\n- Cần điều kiện dừng",
    "key_timestamps": [
      { "label": "Khái niệm đệ quy", "start_time": 412.5, "end_time": 445.0 }
    ],
    "is_cached": false,
    "generated_at": "2026-12-07T03:20:11Z"
  },
  "message": "OK"
}
"""

private const val TOO_SHORT_ERROR_JSON =
    """{"error":{"code":"TRANSCRIPT_TOO_SHORT","message":"Nội dung bài giảng quá ngắn để tóm tắt."}}"""

class RemoteSummaryRepositoryTest {

    private val api = mockk<AIApiService>()
    private val summaryCacheDao = mockk<SummaryCacheDao>(relaxed = true)
    private val repository = RemoteSummaryRepository(api, summaryCacheDao)
    private val gson = Gson()

    @Test
    fun generateSummary_withSample_mapsRawSummaryAndKeyTimestamps() = runTest {
        val wrapper = gson.fromJson(SUMMARY_JSON, SummarizeWrapperResponse::class.java)
        coEvery { api.summarize(LESSON_ID, any()) } returns Response.success(wrapper)

        val summary = repository.generateSummary(LESSON_ID).getOrThrow()

        assertEquals(LESSON_ID, summary.lessonId)
        assertEquals("- Đệ quy là hàm gọi lại chính nó\n- Cần điều kiện dừng", summary.rawSummary)
        assertTrue(summary.keyPoints.isEmpty())
        assertTrue(summary.sections.isEmpty())
        assertTrue(summary.hasContent)
        assertFalse(summary.isCached)
        assertEquals("2026-12-07T03:20:11Z", summary.generatedAt)
        assertEquals("full", summary.scope)
        assertNull(summary.chapterId)
        assertEquals(1, summary.keyTimestamps.size)
        assertEquals("Khái niệm đệ quy", summary.keyTimestamps[0].label)
        assertEquals(412_500L, summary.keyTimestamps[0].startMs)
        assertEquals(445_000L, summary.keyTimestamps[0].endMs)
    }

    @Test
    fun generateSummary_withTranscriptTooShort_keepsErrorCode() = runTest {
        coEvery { api.summarize(LESSON_ID, any()) } returns Response.error(
            400,
            TOO_SHORT_ERROR_JSON.toResponseBody("application/json".toMediaTypeOrNull())
        )

        val error = repository.generateSummary(LESSON_ID).exceptionOrNull() as AppException

        assertEquals(400, error.httpCode)
        assertEquals("TRANSCRIPT_TOO_SHORT", error.errorCode)
    }

    @Test
    fun generateSummary_onSuccess_savesToCache() = runTest {
        val wrapper = gson.fromJson(SUMMARY_JSON, SummarizeWrapperResponse::class.java)
        coEvery { api.summarize(LESSON_ID, any()) } returns Response.success(wrapper)

        repository.generateSummary(LESSON_ID).getOrThrow()

        coVerify(exactly = 1) {
            summaryCacheDao.upsert(
                match {
                    it.lessonId == LESSON_ID &&
                        it.scope == "full" &&
                        it.chapterId == "" &&
                        it.summary == "- Đệ quy là hàm gọi lại chính nó\n- Cần điều kiện dừng" &&
                        it.generatedAt == "2026-12-07T03:20:11Z"
                }
            )
        }
    }

    @Test
    fun generateSummary_onFailure_doesNotSaveToCache() = runTest {
        coEvery { api.summarize(LESSON_ID, any()) } returns Response.error(
            400,
            TOO_SHORT_ERROR_JSON.toResponseBody("application/json".toMediaTypeOrNull())
        )

        repository.generateSummary(LESSON_ID)

        coVerify(exactly = 0) { summaryCacheDao.upsert(any()) }
    }

    @Test
    fun generateSummary_withReadTimeout_returnsGatewayTimeout() = runTest {
        coEvery { api.summarize(LESSON_ID, any()) } throws SocketTimeoutException("timeout")

        val error = repository.generateSummary(LESSON_ID).exceptionOrNull() as AppException

        assertEquals(504, error.httpCode)
        assertEquals("AI_TIMEOUT", error.errorCode)
    }

    @Test
    fun generateSummary_withoutConnection_returnsNetworkException() = runTest {
        coEvery { api.summarize(LESSON_ID, any()) } throws UnknownHostException("offline")

        val error = repository.generateSummary(LESSON_ID).exceptionOrNull()

        assertTrue(error is NetworkException)
    }

    @Test
    fun getSummary_withoutCache_returnsNull() = runTest {
        coEvery { summaryCacheDao.find(LESSON_ID, "full", "") } returns null

        val result = repository.getSummary(LESSON_ID)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun getSummary_withCache_mapsEntityAndMarksCached() = runTest {
        val timestamps = listOf(SummaryKeyTimestamp("Khái niệm đệ quy", 412_500L, 445_000L))
        coEvery { summaryCacheDao.find(LESSON_ID, "full", "") } returns SummaryCacheEntity(
            lessonId = LESSON_ID,
            scope = "full",
            chapterId = "",
            summary = "- Đệ quy là hàm gọi lại chính nó",
            keyTimestampsJson = gson.toJson(timestamps),
            generatedAt = "2026-12-07T03:20:11Z"
        )

        val summary = repository.getSummary(LESSON_ID).getOrThrow()

        assertNotNull(summary)
        assertTrue(summary!!.isCached)
        assertEquals("- Đệ quy là hàm gọi lại chính nó", summary.rawSummary)
        assertNull(summary.chapterId)
        assertEquals(1, summary.keyTimestamps.size)
        assertEquals(412_500L, summary.keyTimestamps[0].startMs)
        assertEquals("Khái niệm đệ quy", summary.keyTimestamps[0].label)
    }

    @Test
    fun generateSummary_withVideoNotReady_keepsErrorCode() = runTest {
        val errorJson = """{"error":{"code":"VIDEO_NOT_READY","message":"Video bài giảng chưa xử lý xong."}}"""
        coEvery { api.summarize(LESSON_ID, any()) } returns Response.error(
            422,
            errorJson.toResponseBody("application/json".toMediaTypeOrNull())
        )

        val error = repository.generateSummary(LESSON_ID).exceptionOrNull() as AppException

        assertEquals(422, error.httpCode)
        assertEquals("VIDEO_NOT_READY", error.errorCode)
    }

    @Test
    fun summarizeResponse_withQuotaFields_parsesRemainingAndDailyLimit() {
        val json = """
            {
              "data": {
                "summary": "- Ý chính",
                "key_timestamps": [],
                "is_cached": false,
                "generated_at": "2026-12-10T10:00:00Z",
                "summaries_remaining": 9,
                "daily_limit": 10
              },
              "message": "OK"
            }
        """.trimIndent()

        val wrapper = gson.fromJson(json, SummarizeWrapperResponse::class.java)

        assertEquals(9, wrapper.data?.summariesRemaining)
        assertEquals(10, wrapper.data?.dailyLimit)
    }
}
