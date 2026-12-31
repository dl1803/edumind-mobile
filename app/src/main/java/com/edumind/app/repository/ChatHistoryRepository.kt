package com.edumind.app.repository

import com.edumind.app.BuildConfig
import com.edumind.app.data.local.db.dao.ChatHistoryDao
import com.edumind.app.data.local.db.entity.ChatHistoryEntity
import com.edumind.app.data.model.response.ChatMessage
import com.edumind.app.data.model.response.toChatMessage
import com.edumind.app.data.model.response.toHistoryEntity
import com.edumind.app.util.ClockProvider
import com.edumind.app.util.NetworkUtils
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

data class ChatHistoryLoadResult(
    val messages: List<ChatMessage>,
    val questionsRemaining: Int? = null,
    val dailyLimit: Int? = null
)

@Singleton
class ChatHistoryRepository @Inject constructor(
    private val aiRepository: AIRepository,
    private val chatHistoryDao: ChatHistoryDao,
    private val networkUtils: NetworkUtils,
    private val clockProvider: ClockProvider
) {

    suspend fun load(lessonId: String): Result<ChatHistoryLoadResult> {
        if (lessonId.isBlank()) {
            return Result.success(ChatHistoryLoadResult(emptyList()))
        }
        val cached = readCachedMessages(lessonId)
        if (!networkUtils.isConnectedNow()) {
            return if (cached.isNotEmpty()) {
                Result.success(ChatHistoryLoadResult(cached))
            } else {
                Result.failure(IllegalStateException("Không có kết nối internet và chưa có lịch sử đã lưu."))
            }
        }
        return try {
            val remoteResult = aiRepository.getChatHistory(lessonId, page = 1, pageSize = DEFAULT_PAGE_SIZE)
            remoteResult.fold(
                onSuccess = { page ->
                    val resolvedMessages = if (BuildConfig.USE_FAKE_AI && cached.isNotEmpty()) {
                        (cached + page.messages).distinctBy { it.id }
                    } else {
                        page.messages.keepingOutOfScopeFrom(cached)
                    }
                    if (!BuildConfig.USE_FAKE_AI || resolvedMessages.size != cached.size) {
                        saveHistorySnapshot(lessonId, resolvedMessages)
                    }
                    Result.success(
                        ChatHistoryLoadResult(
                            messages = resolvedMessages,
                            questionsRemaining = page.questionsRemaining,
                            dailyLimit = page.dailyLimit
                        )
                    )
                },
                onFailure = { error ->
                    if (cached.isNotEmpty()) {
                        Result.success(ChatHistoryLoadResult(cached))
                    } else {
                        Result.failure(error)
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cached.isNotEmpty()) {
                Result.success(ChatHistoryLoadResult(cached))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun appendTurn(lessonId: String, userMessage: ChatMessage, aiMessage: ChatMessage) {
        if (lessonId.isBlank()) return
        val baseTime = clockProvider.currentTimeMillis()
        val lastTimestamp = chatHistoryDao.getHistoryListByLesson(lessonId).lastOrNull()?.createdAt ?: 0L
        val userTime = maxOf(baseTime, lastTimestamp + 1L)
        val aiTime = userTime + 1L
        chatHistoryDao.insertMessages(
            listOf(
                userMessage.toHistoryEntity(lessonId = lessonId, createdAtMillis = userTime),
                aiMessage.toHistoryEntity(lessonId = lessonId, createdAtMillis = aiTime)
            )
        )
    }

    suspend fun clearAll() {
        chatHistoryDao.clearAll()
    }

    private suspend fun readCachedMessages(lessonId: String): List<ChatMessage> {
        return chatHistoryDao.getHistoryListByLesson(lessonId).map { it.toChatMessage() }
    }

    private fun List<ChatMessage>.keepingOutOfScopeFrom(cached: List<ChatMessage>): List<ChatMessage> {
        val outOfScopeIds = cached.filter { it.isOutOfScope }.map { it.id }.toSet()
        if (outOfScopeIds.isEmpty()) return this
        return map { if (it.id in outOfScopeIds) it.copy(isOutOfScope = true) else it }
    }

    private suspend fun saveHistorySnapshot(lessonId: String, messages: List<ChatMessage>) {
        var cursor = clockProvider.currentTimeMillis() - messages.size.toLong()
        val entities: List<ChatHistoryEntity> = messages.map { message ->
            cursor += 1L
            message.toHistoryEntity(lessonId = lessonId, createdAtMillis = cursor)
        }
        chatHistoryDao.replaceHistory(lessonId, entities)
    }

    companion object {
        private const val DEFAULT_PAGE_SIZE = 50
    }
}
