package com.edumind.app.data.model.response

enum class PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    CANCELLED,
    EXPIRED,
    UNKNOWN
}

fun mapStatus(raw: String): PaymentStatus = when (raw.trim().lowercase()) {
    "pending" -> PaymentStatus.PENDING
    "paid" -> PaymentStatus.PAID
    "failed" -> PaymentStatus.FAILED
    "cancelled" -> PaymentStatus.CANCELLED
    "expired" -> PaymentStatus.EXPIRED
    else -> PaymentStatus.UNKNOWN
}

data class PaymentHistoryItem(
    val orderId: String,
    val orderCode: String,
    val courseTitle: String,
    val amount: Long,
    val status: PaymentStatus,
    val createdAt: String,
    val transactionId: String? = null
)

data class PaymentHistoryPage(
    val items: List<PaymentHistoryItem>,
    val page: Int,
    val hasMore: Boolean
)
