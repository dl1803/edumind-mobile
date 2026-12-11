package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.parseAiIsoTimestampMillis
import com.edumind.app.di.ApplicationScope
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import com.edumind.app.util.ClockProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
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
    private val clockProvider: ClockProvider,
    @ApplicationScope private val applicationScope: CoroutineScope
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
                    when {
                        course.isEnrolled -> state.value = owned(course)
                        course.priceVnd <= 0 -> state.value = PaymentUiState.Exit("Khóa học này hiện miễn phí.")
                        else -> createOrder(course)
                    }
                },
                onFailure = { state.value = PaymentUiState.Error(it.message ?: "Không tải được khóa học.", null) }
            )
        }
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

    private fun awaitOrder(course: CourseDetail, order: OrderDto) {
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
            state.value = PaymentUiState.AwaitingPayment(course, order, deadline, seconds)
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

    fun onCancelConfirmed(orderId: String, onMessage: (String) -> Unit) {
        val pending = state.value as? PaymentUiState.AwaitingPayment ?: return
        if (pending.order.orderId != orderId) return
        timer?.cancel()
        if (clockProvider.currentTimeMillis() >= pending.expiresAtMillis) {
            state.value = PaymentUiState.Expired(pending.course, pending.order)
            return
        }
        state.value = PaymentUiState.Exit()
        applicationScope.launch {
            paymentRepository.cancelOrder(orderId).onFailure { error ->
                when ((error as? AppException)?.errorCode) {
                    "ORDER_ALREADY_CANCELLED" -> Unit
                    "ORDER_ALREADY_PAID" -> onMessage("Đơn hàng đã được thanh toán.")
                    else -> onMessage(error.message ?: "Chưa hủy được đơn hàng.")
                }
            }
        }
    }

    fun consumeExit(exit: PaymentUiState.Exit): Boolean =
        state.compareAndSet(exit, PaymentUiState.Leaving)
}
