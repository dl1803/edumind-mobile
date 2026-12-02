package com.edumind.app.ui.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.request.AiFeedback
import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.ChatMessage
import com.edumind.app.data.model.response.ChatMessageStatus
import com.edumind.app.data.model.response.ChatRole
import com.edumind.app.repository.AIRepository
import com.edumind.app.repository.ChatHistoryRepository
import com.edumind.app.repository.RateLimitedException
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkUtils
import com.edumind.app.util.ai.QuotaTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isTyping: Boolean = false,
    val error: String? = null,
    val remaining: Int = QuotaTracker.DEFAULT_DAILY_LIMIT,
    val dailyLimit: Int = QuotaTracker.DEFAULT_DAILY_LIMIT,
    val isOffline: Boolean = false,
    val isHistoryLoading: Boolean = false,
    val historyError: String? = null,
    val suggestions: List<String> = emptyList(),
    val feedback: Map<String, AiFeedback> = emptyMap(),
    val lockedFeedbackIds: Set<String> = emptySet()
) {
    val isQuotaExceeded: Boolean
        get() = remaining <= 0

    val isInputEnabled: Boolean
        get() = !isOffline && !isQuotaExceeded && !isTyping && !isHistoryLoading

    val trimmedLength: Int
        get() = input.trim().length

    val canSend: Boolean
        get() = isInputEnabled && trimmedLength in MIN_QUESTION_LENGTH..MAX_QUESTION_LENGTH

    val canRetryLastError: Boolean
        get() = !isOffline && !isQuotaExceeded && !isTyping && !isHistoryLoading

    companion object {
        const val MIN_QUESTION_LENGTH = 5
        const val MAX_QUESTION_LENGTH = 500
    }
}

@HiltViewModel
class ChatAIViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val aiRepository: AIRepository,
    private val chatHistoryRepository: ChatHistoryRepository,
    private val quotaTracker: QuotaTracker,
    private val networkUtils: NetworkUtils
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState(isOffline = !networkUtils.isConnectedNow()))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var currentLessonId = savedStateHandle.get<String>(Screen.ARG_LESSON_ID).orEmpty()
    private var loadedLessonId: String? = null
    private var sendJob: Job? = null
    private var openJob: Job? = null

    init {
        viewModelScope.launch {
            networkUtils.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
            }
        }
    }

    fun initLessonId(lessonId: String) {
        if (lessonId.isBlank() || lessonId == currentLessonId) return
        currentLessonId = lessonId
        loadedLessonId = null
        sendJob?.cancel()
        openJob?.cancel()
        _uiState.update { current ->
            ChatUiState(
                remaining = current.remaining,
                dailyLimit = current.dailyLimit,
                isOffline = current.isOffline
            )
        }
    }

    fun onOpen(forceReload: Boolean = false) {
        val lessonId = currentLessonId
        if (lessonId.isBlank()) return
        openJob?.cancel()
        openJob = viewModelScope.launch {
            val quota = quotaTracker.snapshot()
            _uiState.update {
                it.copy(
                    remaining = quota.remaining,
                    dailyLimit = quota.dailyLimit
                )
            }
            if (!forceReload && loadedLessonId == lessonId) {
                return@launch
            }
            _uiState.update { it.copy(isHistoryLoading = true, historyError = null) }
            chatHistoryRepository.load(lessonId).fold(
                onSuccess = { loaded ->
                    if (loaded.questionsRemaining != null) {
                        quotaTracker.sync(loaded.questionsRemaining, loaded.dailyLimit)
                    }
                    val updatedQuota = quotaTracker.snapshot()
                    loadedLessonId = lessonId
                    _uiState.update {
                        it.copy(
                            messages = loaded.messages,
                            remaining = updatedQuota.remaining,
                            dailyLimit = updatedQuota.dailyLimit,
                            isHistoryLoading = false,
                            historyError = null
                        )
                    }
                    if (loaded.messages.isEmpty() && !_uiState.value.isOffline) {
                        loadSuggestions(lessonId)
                    } else {
                        _uiState.update { it.copy(suggestions = emptyList()) }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isHistoryLoading = false,
                            historyError = err.message ?: HISTORY_ERROR_MESSAGE
                        )
                    }
                }
            )
        }
    }

    fun onInputChange(value: String) {
        val clipped = if (value.length > ChatUiState.MAX_QUESTION_LENGTH) {
            value.take(ChatUiState.MAX_QUESTION_LENGTH)
        } else {
            value
        }
        _uiState.update { it.copy(input = clipped) }
    }

    fun onSuggestionClick(suggestion: String, videoPositionMs: Long) {
        if (!_uiState.value.isInputEnabled) return
        onInputChange(suggestion)
        onSendInternal(videoPositionMs)
    }

    fun onSend(videoPositionMs: Long) {
        onSendInternal(videoPositionMs)
    }

    private fun onSendInternal(videoPositionMs: Long) {
        val state = _uiState.value
        if (!state.canSend || currentLessonId.isBlank()) return
        val question = state.input.trim()
        val historyIds = recentAiMessageIds(state.messages)
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            text = question,
            status = ChatMessageStatus.SENDING
        )
        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                input = "",
                isTyping = true,
                error = null
            )
        }
        ask(userMessage, videoPositionMs, historyIds)
    }

    fun onRetry(videoPositionMs: Long) {
        val state = _uiState.value
        if (!state.canRetryLastError || currentLessonId.isBlank()) return
        val failed = state.messages.lastOrNull {
            it.role == ChatRole.USER && it.status == ChatMessageStatus.ERROR
        } ?: return
        val historyIds = recentAiMessageIds(state.messages)
        _uiState.update {
            it.copy(
                messages = it.messages.withStatus(failed.id, ChatMessageStatus.SENDING),
                isTyping = true,
                error = null
            )
        }
        ask(failed, videoPositionMs, historyIds)
    }

    fun onFeedback(messageId: String, selected: AiFeedback) {
        if (messageId.isBlank() || _uiState.value.isOffline) return
        val state = _uiState.value
        if (messageId in state.lockedFeedbackIds) return
        val previous = state.feedback[messageId]
        if (previous == selected) return
        val lockAfterChange = previous != null
        _uiState.update {
            it.copy(
                feedback = it.feedback + (messageId to selected),
                lockedFeedbackIds = if (lockAfterChange) it.lockedFeedbackIds + messageId else it.lockedFeedbackIds
            )
        }
        viewModelScope.launch {
            aiRepository.sendFeedback(messageId, selected).onFailure {
                _uiState.update { current ->
                    val revertedFeedback = if (previous == null) {
                        current.feedback - messageId
                    } else {
                        current.feedback + (messageId to previous)
                    }
                    current.copy(
                        feedback = revertedFeedback,
                        lockedFeedbackIds = if (lockAfterChange) current.lockedFeedbackIds - messageId else current.lockedFeedbackIds
                    )
                }
            }
        }
    }

    private suspend fun loadSuggestions(lessonId: String) {
        aiRepository.getSuggestedQuestions(lessonId).onSuccess { list ->
            if (currentLessonId == lessonId && _uiState.value.messages.isEmpty()) {
                _uiState.update { it.copy(suggestions = list) }
            }
        }
    }

    private fun ask(userMessage: ChatMessage, videoPositionMs: Long, chatHistoryIds: List<String>) {
        val lessonId = currentLessonId
        sendJob?.cancel()
        sendJob = viewModelScope.launch {
            aiRepository.ask(
                lessonId = lessonId,
                question = userMessage.text,
                videoPositionSeconds = videoPositionMs.coerceAtLeast(0L) / 1000f,
                chatHistoryIds = chatHistoryIds
            ).fold(
                onSuccess = { answer ->
                    syncQuota(answer)
                    val updatedQuota = quotaTracker.snapshot()
                    val sentUser = userMessage.copy(status = ChatMessageStatus.SENT)
                    chatHistoryRepository.appendTurn(lessonId, sentUser, answer.message)
                    loadedLessonId = lessonId
                    _uiState.update {
                        it.copy(
                            messages = it.messages.withStatus(userMessage.id, ChatMessageStatus.SENT) + answer.message,
                            suggestions = emptyList(),
                            remaining = updatedQuota.remaining,
                            dailyLimit = updatedQuota.dailyLimit,
                            isTyping = false,
                            error = null
                        )
                    }
                },
                onFailure = { error ->
                    if (error is AppException && error.errorCode == QUOTA_EXCEEDED_CODE) {
                        quotaTracker.sync(remaining = 0)
                        val updatedQuota = quotaTracker.snapshot()
                        _uiState.update {
                            it.copy(
                                messages = it.messages.filterNot { msg -> msg.id == userMessage.id },
                                remaining = updatedQuota.remaining,
                                dailyLimit = updatedQuota.dailyLimit,
                                isTyping = false,
                                error = null
                            )
                        }
                    } else {
                        val message = when (error) {
                            is RateLimitedException -> error.message
                            is IOException -> NETWORK_ERROR_MESSAGE
                            else -> ERROR_MESSAGE
                        }
                        _uiState.update {
                            it.copy(
                                messages = it.messages.withStatus(userMessage.id, ChatMessageStatus.ERROR),
                                isTyping = false,
                                error = message
                            )
                        }
                    }
                }
            )
        }
    }

    private fun recentAiMessageIds(messages: List<ChatMessage>): List<String> =
        messages
            .filter { it.role == ChatRole.AI && it.status == ChatMessageStatus.SENT && it.id.isNotBlank() }
            .takeLast(MAX_CHAT_HISTORY_IDS)
            .map { it.id }

    private suspend fun syncQuota(answer: ChatAnswer) {
        val remaining = answer.questionsRemaining
        if (remaining != null) {
            quotaTracker.sync(remaining, answer.dailyLimit)
        } else {
            quotaTracker.consume()
        }
    }

    private fun List<ChatMessage>.withStatus(id: String, status: ChatMessageStatus): List<ChatMessage> =
        map { if (it.id == id) it.copy(status = status) else it }

    companion object {
        private const val MAX_CHAT_HISTORY_IDS = 5
        private const val ERROR_MESSAGE = "AI đang gặp sự cố"
        private const val NETWORK_ERROR_MESSAGE = "Không thể kết nối tới AI. Vui lòng kiểm tra mạng rồi thử lại."
        private const val HISTORY_ERROR_MESSAGE = "Không thể tải lịch sử chat. Vui lòng thử lại."
        private const val QUOTA_EXCEEDED_CODE = "AI_QUOTA_EXCEEDED"
    }
}
