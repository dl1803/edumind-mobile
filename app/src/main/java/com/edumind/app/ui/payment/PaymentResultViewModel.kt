package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.mapStatus
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val paymentRepository: PaymentRepository
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>(Screen.ARG_ORDER_ID).orEmpty()

    val courseId: String? = savedStateHandle.get<String>(Screen.ARG_COURSE_ID)?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow<PaymentResultUiState>(PaymentResultUiState.Loading)
    val uiState: StateFlow<PaymentResultUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null
    private var consecutiveFailures: Int = 0

    init {
        if (orderId.isBlank()) {
            _uiState.value = PaymentResultUiState.Error(INVALID_ORDER_MESSAGE)
        }
    }

    fun startPolling() {
        if (orderId.isBlank() || pollJob?.isActive == true) return
        val current = _uiState.value
        if (current is PaymentResultUiState.Loaded && current.status != PaymentStatus.PENDING) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                if (fetchOnce()) break
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun checkNow() {
        val current = _uiState.value as? PaymentResultUiState.Loaded ?: return
        if (current.isChecking) return
        _uiState.value = current.copy(isChecking = true)
        viewModelScope.launch {
            val finished = fetchOnce()
            (_uiState.value as? PaymentResultUiState.Loaded)?.let {
                _uiState.value = it.copy(isChecking = false)
            }
            if (!finished) startPolling()
        }
    }

    fun retry() {
        if (orderId.isBlank()) return
        stopPolling()
        consecutiveFailures = 0
        _uiState.value = PaymentResultUiState.Loading
        startPolling()
    }

    private suspend fun fetchOnce(): Boolean {
        return paymentRepository.getOrderStatus(orderId).fold(
            onSuccess = { dto ->
                consecutiveFailures = 0
                val status = mapStatus(dto.status)
                if (status == PaymentStatus.UNKNOWN) {
                    _uiState.value = PaymentResultUiState.Error(UNKNOWN_STATUS_MESSAGE)
                    true
                } else {
                    _uiState.value = PaymentResultUiState.Loaded(
                        status = status,
                        orderCode = dto.orderCode,
                        courseTitle = dto.courseTitle,
                        amount = dto.amount,
                        transactionId = dto.transactionId,
                        paidAt = dto.paidAt,
                        failureReason = dto.failureReason
                    )
                    status != PaymentStatus.PENDING
                }
            },
            onFailure = { error ->
                consecutiveFailures += 1
                if (_uiState.value is PaymentResultUiState.Loaded && consecutiveFailures < MAX_CONSECUTIVE_FAILURES) {
                    false
                } else {
                    _uiState.value = PaymentResultUiState.Error(
                        error.message?.takeIf { it.isNotBlank() } ?: LOAD_ERROR_MESSAGE
                    )
                    true
                }
            }
        )
    }

    private companion object {
        const val POLL_INTERVAL_MS = 3_000L
        const val MAX_CONSECUTIVE_FAILURES = 5
        const val INVALID_ORDER_MESSAGE = "Không tìm thấy thông tin đơn hàng."
        const val UNKNOWN_STATUS_MESSAGE = "Không xác định được trạng thái đơn hàng."
        const val LOAD_ERROR_MESSAGE = "Không thể kiểm tra trạng thái thanh toán. Vui lòng thử lại."
    }
}
