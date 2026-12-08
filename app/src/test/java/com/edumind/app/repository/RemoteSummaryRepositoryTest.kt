package com.edumind.app.repository

import com.edumind.app.data.local.db.dao.SummaryCacheDao
import com.edumind.app.data.model.response.SummarizeWrapperResponse
import com.edumind.app.data.remote.api.AIApiService
import com.edumind.app.util.AppException
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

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
}
