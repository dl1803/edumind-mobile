package com.edumind.app.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.AppNotification
import com.edumind.app.repository.NotificationRateLimit
import com.edumind.app.repository.NotificationRepository
import com.edumind.app.util.AppException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val FIRST_PAGE = 1
private const val PAGE_SIZE = 10
private const val LOAD_ERROR_MESSAGE = "Không thể tải thông báo. Vui lòng thử lại."

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val repository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private var nextPage = FIRST_PAGE
    private var loadJob: Job? = null

    init {
        observeUnreadCount()
        loadPages(isRefresh = false)
    }

    fun retry() = loadPages(isRefresh = false)

    fun refresh() = loadPages(isRefresh = true)

    fun onForeground() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing) return
        loadPages(isRefresh = state.items.isNotEmpty(), throughPage = maxOf(FIRST_PAGE, nextPage - 1))
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore || state.retryAfterSeconds > 0) return
        _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        loadJob = viewModelScope.launch {
            repository.getNotifications(page = nextPage, pageSize = PAGE_SIZE).fold(
                onSuccess = { page ->
                    nextPage = page.page + 1
                    _uiState.update { current ->
                        val knownIds = current.items.mapTo(HashSet()) { it.id }
                        current.copy(
                            isLoadingMore = false,
                            items = current.items + page.items.filterNot { it.id in knownIds },
                            hasMore = page.hasMore
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
                    waitForRetry(error)
                }
            )
        }
    }

    fun markRead(id: String) {
        val target = _uiState.value.items.firstOrNull { it.id == id } ?: return
        if (target.isRead) return
        setItemRead(id, isRead = true)
        viewModelScope.launch {
            repository.markRead(id).onFailure { error ->
                setItemRead(id, isRead = false)
                val message = when ((error as? AppException)?.httpCode) {
                    401 -> return@onFailure
                    403 -> "Bạn không có quyền đánh dấu thông báo này là đã đọc."
                    else -> "Không thể đánh dấu đã đọc. Vui lòng thử lại."
                }
                _uiState.update { it.copy(feedback = message) }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    private suspend fun waitForRetry(error: Throwable) {
        if (error !is NotificationRateLimit) return
        while (true) {
            val seconds = error.remainingSeconds
            _uiState.update { it.copy(retryAfterSeconds = seconds) }
            if (seconds == 0) return
            delay(1_000)
        }
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            repository.unreadCount.collect { count ->
                _uiState.update { it.copy(unreadCount = count) }
            }
        }
    }

    private fun loadPages(isRefresh: Boolean, throughPage: Int = FIRST_PAGE) {
        if (_uiState.value.retryAfterSeconds > 0) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh,
                    isRefreshing = isRefresh,
                    isLoadingMore = false,
                    errorMessage = null
                )
            }
            val refreshed = mutableListOf<AppNotification>()
            for (number in FIRST_PAGE..throughPage) {
                val page = repository.getNotifications(number, PAGE_SIZE).getOrElse { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = if (it.items.isEmpty()) error.localizedMessage ?: LOAD_ERROR_MESSAGE else null
                        )
                    }
                    waitForRetry(error)
                    return@launch
                }
                refreshed.addAll(page.items)
                if (page.hasMore && number < throughPage) continue
                nextPage = page.page + 1
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        loadMoreFailed = false,
                        items = refreshed.distinctBy { item -> item.id },
                        hasMore = page.hasMore
                    )
                }
                break
            }
            repository.refreshUnreadCount()
        }
    }

    private fun setItemRead(id: String, isRead: Boolean) {
        _uiState.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(isRead = isRead) else it })
        }
    }
}
