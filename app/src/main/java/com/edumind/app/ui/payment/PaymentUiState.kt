package com.edumind.app.ui.payment

import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.OrderDto

sealed interface PaymentUiState {
    data object LoadingCourse : PaymentUiState
    data class Idle(val course: CourseDetail) : PaymentUiState
    data class CreatingOrder(val course: CourseDetail) : PaymentUiState
    data class AwaitingPayment(
        val course: CourseDetail,
        val order: OrderDto,
        val expiresAtMillis: Long,
        val remainingSeconds: Long,
        val message: String? = null
    ) : PaymentUiState
    data class Cancelling(val order: OrderDto) : PaymentUiState
    data class Expired(val course: CourseDetail, val order: OrderDto) : PaymentUiState
    data class Unavailable(val order: OrderDto, val message: String) : PaymentUiState
    data class Error(val message: String, val course: CourseDetail?) : PaymentUiState
    data class Exit(val message: String? = null, val lessonId: String? = null) : PaymentUiState
    data object Leaving : PaymentUiState
}
