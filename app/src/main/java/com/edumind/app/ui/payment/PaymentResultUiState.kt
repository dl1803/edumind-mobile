package com.edumind.app.ui.payment

import com.edumind.app.data.model.response.PaymentStatus

sealed interface PaymentResultUiState {
    data object Loading : PaymentResultUiState
    data class Error(val message: String) : PaymentResultUiState
    data class Loaded(
        val status: PaymentStatus,
        val orderCode: String? = null,
        val courseTitle: String? = null,
        val amount: Long? = null,
        val transactionId: String? = null,
        val paidAt: String? = null,
        val failureReason: String? = null,
        val isChecking: Boolean = false
    ) : PaymentResultUiState
}
