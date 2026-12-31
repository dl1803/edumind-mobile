package com.edumind.app.data.remote.api

import com.edumind.app.data.model.response.LessonDetailResponseDto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.util.concurrent.atomic.AtomicInteger

class CachingLessonApiServiceTest {

    private fun sampleLesson(id: String) = LessonDetailResponseDto(
        id = id,
        title = "Bài học $id",
        courseId = "course-1",
        hlsStreamUrl = "https://example.com/$id.m3u8",
        duration = 120
    )

    @Test
    fun concurrentCallsForSameLesson_hitDelegateOnlyOnce() = runTest {
        val calls = AtomicInteger(0)
        val delegate = object : LessonApiService {
            override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
                calls.incrementAndGet()
                delay(20)
                return Response.success(sampleLesson(lessonId))
            }
        }
        var currentTime = 1_000L
        val service = CachingLessonApiService(delegate, ttlMs = 5_000L, nowMs = { currentTime })

        val results = (1..4).map {
            async { service.getLessonDetail("lesson-1") }
        }.awaitAll()

        assertEquals(1, calls.get())
        assertTrue(results.all { it.isSuccessful && it.body()?.id == "lesson-1" })
    }

    @Test
    fun callAfterTtlExpires_refetchesFromDelegate() = runTest {
        val calls = AtomicInteger(0)
        val delegate = object : LessonApiService {
            override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
                calls.incrementAndGet()
                return Response.success(sampleLesson(lessonId))
            }
        }
        var currentTime = 1_000L
        val service = CachingLessonApiService(delegate, ttlMs = 5_000L, nowMs = { currentTime })

        service.getLessonDetail("lesson-1")
        currentTime += 4_999L
        service.getLessonDetail("lesson-1")
        assertEquals(1, calls.get())

        currentTime += 1L
        service.getLessonDetail("lesson-1")
        assertEquals(2, calls.get())
    }

    @Test
    fun failedResponse_isNotCached() = runTest {
        val calls = AtomicInteger(0)
        val delegate = object : LessonApiService {
            override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
                return if (calls.incrementAndGet() == 1) {
                    Response.error(500, "err".toResponseBody("text/plain".toMediaType()))
                } else {
                    Response.success(sampleLesson(lessonId))
                }
            }
        }
        val service = CachingLessonApiService(delegate, ttlMs = 5_000L, nowMs = { 1_000L })

        val first = service.getLessonDetail("lesson-1")
        val second = service.getLessonDetail("lesson-1")

        assertFalse(first.isSuccessful)
        assertTrue(second.isSuccessful)
        assertEquals(2, calls.get())
    }

    @Test
    fun differentLessonIds_areCachedSeparately() = runTest {
        val calls = AtomicInteger(0)
        val delegate = object : LessonApiService {
            override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
                calls.incrementAndGet()
                return Response.success(sampleLesson(lessonId))
            }
        }
        val service = CachingLessonApiService(delegate, ttlMs = 5_000L, nowMs = { 1_000L })

        service.getLessonDetail("lesson-1")
        service.getLessonDetail("lesson-2")
        service.getLessonDetail("lesson-1")

        assertEquals(2, calls.get())
    }

    @Test
    fun invalidate_forcesNextCallToRefetch() = runTest {
        val calls = AtomicInteger(0)
        val delegate = object : LessonApiService {
            override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
                calls.incrementAndGet()
                return Response.success(sampleLesson(lessonId))
            }
        }
        val service = CachingLessonApiService(delegate, ttlMs = 5_000L, nowMs = { 1_000L })

        service.getLessonDetail("lesson-1")
        service.invalidate("lesson-1")
        service.getLessonDetail("lesson-1")

        assertEquals(2, calls.get())
    }
}
