package com.edumind.app.data.remote.api

import com.edumind.app.data.model.response.LessonDetailResponseDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response
import java.util.concurrent.ConcurrentHashMap

class CachingLessonApiService(
    private val delegate: LessonApiService,
    private val ttlMs: Long = DEFAULT_TTL_MS,
    private val nowMs: () -> Long = System::currentTimeMillis
) : LessonApiService {

    private data class CacheEntry(
        val response: Response<LessonDetailResponseDto>,
        val cachedAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    override suspend fun getLessonDetail(lessonId: String): Response<LessonDetailResponseDto> {
        val now = nowMs()
        cache[lessonId]?.takeIf { now - it.cachedAtMs < ttlMs }?.let { return it.response }

        val lock = locks.computeIfAbsent(lessonId) { Mutex() }
        return lock.withLock {
            val freshNow = nowMs()
            cache[lessonId]?.takeIf { freshNow - it.cachedAtMs < ttlMs }?.let { return@withLock it.response }

            val response = delegate.getLessonDetail(lessonId)
            if (response.isSuccessful && response.body() != null) {
                pruneExpired(freshNow)
                cache[lessonId] = CacheEntry(response, freshNow)
            }
            response
        }
    }

    fun invalidate(lessonId: String) {
        cache.remove(lessonId)
    }

    private fun pruneExpired(now: Long) {
        cache.entries.removeIf { (_, entry) -> now - entry.cachedAtMs >= ttlMs }
    }

    companion object {
        const val DEFAULT_TTL_MS = 5_000L
    }
}
