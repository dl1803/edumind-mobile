package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.parseAiIsoTimestampMillis
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import com.edumind.app.util.ClockProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val courseRepository: CourseRepository,
    private val paymentRepository: PaymentRepository,
    private val clockProvider: ClockProvider
) : ViewModel() {
    private val courseId = savedStateHandle.get<String>(Screen.ARG_COURSE_ID).orEmpty()
    private val state = MutableStateFlow<PaymentUiState>(PaymentUiState.LoadingCourse)
    val uiState = state.asStateFlow()
    private var timer: Job? = null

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
                    state.value = when {
                        course.isEnrolled -> owned(course)
                        course.priceVnd <= 0 -> PaymentUiState.Exit("Khóa học này hiện miễn phí.")
                        else -> PaymentUiState.Idle(course)
                    }
                },
                onFailure = { state.value = PaymentUiState.Error(it.message ?: "Không tải được khóa học.", null) }
            )
        }
    }

    fun retry() {
        val error = state.value as? PaymentUiState.Error ?: return
        if (error.course == null) loadCourse() else onPayClick()
    }

    fun onPayClick() {
        val course = when (val current = state.value) {
            is PaymentUiState.Idle -> current.course
            is PaymentUiState.Expired -> current.course
            is PaymentUiState.Error -> current.course
            else -> null
        } ?: return
        state.value = PaymentUiState.CreatingOrder(course)
        viewModelScope.launch {
            paymentRepository.createOrder(courseId).fold(
                onSuccess = { order -> awaitOrder(course, order) },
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

    private fun awaitOrder(course: CourseDetail, order: OrderDto, message: String? = null) {
        timer?.cancel()
        val deadline = parseAiIsoTimestampMillis(order.expiresAt, Long.MIN_VALUE)
        if (deadline == Long.MIN_VALUE) {
            state.value = PaymentUiState.Unavailable(order, "Không xác định được thời hạn mã QR.")
            return
        }
        fun updateTime(): Boolean {
            val now = clockProvider.currentTimeMillis()
            if (deadline <= now) {
                state.value = PaymentUiState.Expired(course, order)
                return false
            }
            val seconds = (deadline - now - 1) / 1000 + 1
            state.value = PaymentUiState.AwaitingPayment(course, order, deadline, seconds, message)
            return true
        }
        if (!updateTime()) return
        timer = viewModelScope.launch {
            while (true) {
                delay((deadline - clockProvider.currentTimeMillis()).coerceIn(1L, 1000L))
                if (!updateTime()) break
            }
        }
    }

    fun onCancelConfirmed(orderId: String) {
        val pending = state.value as? PaymentUiState.AwaitingPayment ?: return
        if (pending.order.orderId != orderId) return
        timer?.cancel()
        if (clockProvider.currentTimeMillis() >= pending.expiresAtMillis) {
            state.value = PaymentUiState.Expired(pending.course, pending.order)
            return
        }
        state.value = PaymentUiState.Cancelling(pending.order)
        viewModelScope.launch {
            val result = paymentRepository.cancelOrder(orderId)
            val active = state.value as? PaymentUiState.Cancelling ?: return@launch
            if (active.order.orderId != orderId) return@launch
            val error = result.exceptionOrNull()
            val code = (error as? AppException)?.errorCode
            when {
                error == null || code == "ORDER_ALREADY_CANCELLED" -> state.value = PaymentUiState.Exit()
                code == "ORDER_ALREADY_PAID" -> state.value = PaymentUiState.Exit("Đơn hàng đã được thanh toán.")
                code == "ORDER_CANNOT_CANCEL" -> state.value = PaymentUiState.Unavailable(
                    pending.order, error.message.ifBlank { "Đơn hàng hiện không thể hủy." }
                )
                else -> awaitOrder(pending.course, pending.order, error.message ?: "Chưa hủy được đơn.")
            }
        }
    }

    fun consumeExit(exit: PaymentUiState.Exit): Boolean =
        state.compareAndSet(exit, PaymentUiState.Leaving)
}
