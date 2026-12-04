package com.edumind.app.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
        loadFirstPage(isRefresh = false)
    }

    fun retry() = loadFirstPage(isRefresh = false)

    fun refresh() = loadFirstPage(isRefresh = true)

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return
        _uiState.update { it.copy(isLoadingMore = true) }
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
                onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
            )
        }
    }

    fun markRead(id: String) {
        val target = _uiState.value.items.firstOrNull { it.id == id } ?: return
        if (target.isRead) return
        setItemRead(id, isRead = true)
        viewModelScope.launch {
            repository.markRead(id).onFailure { setItemRead(id, isRead = false) }
        }
    }

    fun markAllRead() {
        val snapshot = _uiState.value.items.associate { it.id to it.isRead }
        if (snapshot.values.all { it } && _uiState.value.unreadCount == 0) return
        _uiState.update { state -> state.copy(items = state.items.map { it.copy(isRead = true) }) }
        viewModelScope.launch {
            repository.markAllRead().onFailure {
                _uiState.update { state ->
                    state.copy(items = state.items.map { it.copy(isRead = snapshot[it.id] ?: it.isRead) })
                }
            }
        }
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            repository.unreadCount.collect { count ->
                _uiState.update { it.copy(unreadCount = count) }
            }
        }
    }

    private fun loadFirstPage(isRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else it.copy(isLoading = true, errorMessage = null)
            }
            val result = repository.getNotifications(page = FIRST_PAGE, pageSize = PAGE_SIZE)
            result.fold(
                onSuccess = { page ->
                    nextPage = page.page + 1
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            items = page.items,
                            hasMore = page.hasMore,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = if (it.items.isEmpty()) error.localizedMessage ?: LOAD_ERROR_MESSAGE else null
                        )
                    }
                }
            )
            if (result.isSuccess) repository.refreshUnreadCount()
        }
    }

    private fun setItemRead(id: String, isRead: Boolean) {
        _uiState.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(isRead = isRead) else it })
        }
    }
}
