package com.edumind.app.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentHistoryViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentHistoryUiState())
    val uiState: StateFlow<PaymentHistoryUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadFirstPage(PaymentHistoryFilter.ALL)
    }

    fun selectFilter(filter: PaymentHistoryFilter) {
        if (filter == _uiState.value.filter) return
        loadFirstPage(filter)
    }

    fun retry() {
        loadFirstPage(_uiState.value.filter)
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        _uiState.value = current.copy(isLoadingMore = true, loadMoreFailed = false)
        loadJob = viewModelScope.launch {
            paymentRepository.getHistory(current.page + 1, current.filter.status).fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            items = it.items + page.items,
                            page = page.page,
                            hasMore = page.hasMore,
                            isLoadingMore = false
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
                }
            )
        }
    }

    private fun loadFirstPage(filter: PaymentHistoryFilter) {
        loadJob?.cancel()
        _uiState.value = PaymentHistoryUiState(filter = filter, isLoading = true)
        loadJob = viewModelScope.launch {
            paymentRepository.getHistory(1, filter.status).fold(
                onSuccess = { page ->
                    _uiState.value = PaymentHistoryUiState(
                        filter = filter,
                        items = page.items,
                        page = page.page,
                        hasMore = page.hasMore,
                        isLoading = false
                    )
                },
                onFailure = { error ->
                    _uiState.value = PaymentHistoryUiState(
                        filter = filter,
                        isLoading = false,
                        errorMessage = error.message?.takeIf { it.isNotBlank() } ?: LOAD_ERROR_MESSAGE
                    )
                }
            )
        }
    }

    private companion object {
        const val LOAD_ERROR_MESSAGE = "Không thể tải lịch sử thanh toán. Vui lòng thử lại."
    }
}
