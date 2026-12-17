package com.edumind.app.ui.payment

import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.OrderDto

sealed interface PaymentUiState {
    data object LoadingCourse : PaymentUiState
    data object CreatingOrder : PaymentUiState
    data class AwaitingPayment(
        val course: CourseDetail,
        val order: OrderDto,
        val expiresAtMillis: Long,
        val remainingSeconds: Long
    ) : PaymentUiState
    data class Expired(val course: CourseDetail, val order: OrderDto) : PaymentUiState
    data class Unavailable(val order: OrderDto, val message: String) : PaymentUiState
    data class Error(val message: String, val course: CourseDetail?) : PaymentUiState
    data class Exit(val message: String? = null, val lessonId: String? = null) : PaymentUiState
    data object Cancelling : PaymentUiState
    data class OpenResult(val orderId: String, val courseId: String) : PaymentUiState
    data object Leaving : PaymentUiState
}
