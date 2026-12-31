package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.mapStatus
import com.edumind.app.data.model.response.parseAiIsoTimestampMillis
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import com.edumind.app.util.ClockProvider
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val KEY_PENDING_ORDER = "pending_order"
private const val KEY_PAGE_OPENED = "payment_page_opened"
private const val ORDER_POLL_INTERVAL_MS = 3_000L

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val courseRepository: CourseRepository,
    private val paymentRepository: PaymentRepository,
    private val clockProvider: ClockProvider
) : ViewModel() {
    private val courseId = savedStateHandle.get<String>(Screen.ARG_COURSE_ID).orEmpty()
    private val gson = Gson()
    private val state = MutableStateFlow<PaymentUiState>(PaymentUiState.LoadingCourse)
    val uiState = state.asStateFlow()
    private var timer: Job? = null
    private var pollJob: Job? = null

    init {
        loadCourse()
    }

    private fun loadCourse() {
        if (courseId.isBlank()) {
            state.value = PaymentUiState.Exit("Không tìm thấy khóa học.")
            return
        }
        state.value = PaymentUiState.LoadingCourse
        viewModelScope.launch {
            courseRepository.getCourseDetail(courseId).fold(
                onSuccess = { course ->
                    val saved = savedOrder()
                    when {
                        course.isEnrolled -> state.value = owned(course)
                        course.priceVnd <= 0 -> state.value = PaymentUiState.Exit("Khóa học này hiện miễn phí.")
                        saved == null -> createOrder(course)
                        savedStateHandle.get<Boolean>(KEY_PAGE_OPENED) == true ->
                            state.value = PaymentUiState.OpenResult(saved.orderId, courseId)
                        else -> awaitOrder(course, saved)
                    }
                },
                onFailure = { state.value = PaymentUiState.Error(it.message ?: "Không tải được khóa học.", null) }
            )
        }
    }

    private fun savedOrder(): OrderDto? =
        savedStateHandle.get<String>(KEY_PENDING_ORDER)?.let {
            runCatching { gson.fromJson(it, OrderDto::class.java) }.getOrNull()
        }

    fun retry() {
        val error = state.value as? PaymentUiState.Error ?: return
        if (error.course == null) loadCourse() else createOrder(error.course)
    }

    fun renewQr() {
        val expired = state.value as? PaymentUiState.Expired ?: return
        createOrder(expired.course)
    }

    private fun createOrder(course: CourseDetail) {
        state.value = PaymentUiState.CreatingOrder
        savedStateHandle.remove<String>(KEY_PENDING_ORDER)
        savedStateHandle.remove<Boolean>(KEY_PAGE_OPENED)
        viewModelScope.launch {
            paymentRepository.createOrder(courseId).fold(
                onSuccess = { order ->
                    savedStateHandle[KEY_PENDING_ORDER] = gson.toJson(order)
                    awaitOrder(course, order)
                },
                onFailure = { error ->
                    state.value = if ((error as? AppException)?.errorCode == "ALREADY_ENROLLED") {
                        owned(courseRepository.getCourseDetail(courseId).getOrNull() ?: course)
                    } else {
                        PaymentUiState.Error(error.message ?: "Không thể tạo mã thanh toán.", course)
                    }
                }
            )
        }
    }

    private fun owned(course: CourseDetail): PaymentUiState.Exit {
        val lessonId = course.lastLessonId?.takeIf { it.isNotBlank() }
            ?: course.sections.asSequence().flatMap { it.lessons.asSequence() }
                .firstOrNull { it.id.isNotBlank() }?.id
        return PaymentUiState.Exit("Bạn đã sở hữu khóa học này", lessonId)
    }

    private fun stopTimers() {
        timer?.cancel()
        timer = null
        pollJob?.cancel()
        pollJob = null
    }

    private fun awaitOrder(course: CourseDetail, order: OrderDto) {
        stopTimers()
        val nowAtStart = clockProvider.currentTimeMillis()
        val serverSeconds = order.expiresInSeconds
        val deadline = when {
            serverSeconds != null -> nowAtStart + serverSeconds.coerceAtLeast(0L) * 1000L
            else -> parseAiIsoTimestampMillis(order.expiresAt, Long.MIN_VALUE)
        }
        if (deadline == Long.MIN_VALUE) {
            state.value = PaymentUiState.Unavailable(order, "Không xác định được thời hạn mã QR.")
            return
        }
        fun updateTime(): Boolean {
            val now = clockProvider.currentTimeMillis()
            if (deadline <= now) {
                pollJob?.cancel()
                pollJob = null
                state.value = PaymentUiState.Expired(course, order)
                return false
            }
            val seconds = (deadline - now - 1) / 1000 + 1
            state.value = PaymentUiState.AwaitingPayment(course, order, deadline, seconds)
            return true
        }
        if (!updateTime()) return
        timer = viewModelScope.launch {
            while (isActive) {
                delay((deadline - clockProvider.currentTimeMillis()).coerceIn(1L, 1000L))
                if (!updateTime()) break
            }
        }
        startPolling(course, order, deadline)
    }

    private fun startPolling(course: CourseDetail, order: OrderDto, deadline: Long) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                val remaining = deadline - clockProvider.currentTimeMillis()
                if (remaining <= 0L) break
                delay(ORDER_POLL_INTERVAL_MS)
                if (state.value !is PaymentUiState.AwaitingPayment) break
                val statusDto = paymentRepository.getOrderStatus(order.orderId).getOrNull() ?: continue
                when (mapStatus(statusDto.status)) {
                    PaymentStatus.PAID,
                    PaymentStatus.FAILED,
                    PaymentStatus.CANCELLED -> {
                        stopTimers()
                        state.value = PaymentUiState.OpenResult(order.orderId, courseId)
                        return@launch
                    }
                    PaymentStatus.EXPIRED -> {
                        stopTimers()
                        state.value = PaymentUiState.Expired(course, order)
                        return@launch
                    }
                    else -> Unit
                }
            }
        }
    }

    fun onPaymentPageOpened() {
        savedStateHandle[KEY_PAGE_OPENED] = true
    }

    fun onResume() {
        if (savedStateHandle.get<Boolean>(KEY_PAGE_OPENED) == true) {
            openResult()
            return
        }
        val current = state.value as? PaymentUiState.AwaitingPayment ?: return
        if (pollJob?.isActive != true) {
            startPolling(current.course, current.order, current.expiresAtMillis)
        }
    }

    fun onPause() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun onCleared() {
        stopTimers()
        super.onCleared()
    }

    fun openResult() {
        val orderId = when (val current = state.value) {
            is PaymentUiState.AwaitingPayment -> current.order.orderId
            is PaymentUiState.Expired -> current.order.orderId
            else -> return
        }
        stopTimers()
        state.value = PaymentUiState.OpenResult(orderId, courseId)
    }

    fun onCancelConfirmed(orderId: String, onMessage: (String) -> Unit) {
        val pending = state.value as? PaymentUiState.AwaitingPayment ?: return
        if (pending.order.orderId != orderId) return
        stopTimers()
        state.value = PaymentUiState.Cancelling
        viewModelScope.launch {
            paymentRepository.cancelOrder(orderId).fold(
                onSuccess = {
                    state.value = PaymentUiState.OpenResult(orderId, courseId)
                },
                onFailure = { error ->
                    val code = (error as? AppException)?.errorCode
                    if (code == "ORDER_ALREADY_CANCELLED" || code == "ORDER_ALREADY_PAID") {
                        state.value = PaymentUiState.OpenResult(orderId, courseId)
                    } else {
                        onMessage(error.message ?: "Chưa hủy được đơn hàng.")
                        awaitOrder(pending.course, pending.order)
                    }
                }
            )
        }
    }

    fun consume(current: PaymentUiState): Boolean =
        state.compareAndSet(current, PaymentUiState.Leaving)
}
