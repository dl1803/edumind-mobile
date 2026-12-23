package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName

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

data class StudentOrderItemDto(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("order_code") val orderCode: String,
    @SerializedName("course_id") val courseId: String,
    @SerializedName("course_title") val courseTitle: String,
    @SerializedName("course_thumbnail_url") val courseThumbnailUrl: String? = null,
    @SerializedName("amount") val amount: Long,
    @SerializedName("status") val status: String,
    @SerializedName("transaction_id") val transactionId: String? = null,
    @SerializedName("failure_reason") val failureReason: String? = null,
    @SerializedName("paid_at") val paidAt: String? = null,
    @SerializedName("expires_at") val expiresAt: String,
    @SerializedName("created_at") val createdAt: String
)

data class StudentOrdersResponseDto(
    @SerializedName("data") val data: List<StudentOrderItemDto> = emptyList(),
    @SerializedName("total") val total: Int = 0,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("page_size") val pageSize: Int = 20,
    @SerializedName("total_pages") val totalPages: Int = 0
)

fun StudentOrderItemDto.toDomain(): PaymentHistoryItem = PaymentHistoryItem(
    orderId = orderId,
    orderCode = orderCode,
    courseTitle = courseTitle,
    amount = amount,
    status = mapStatus(status),
    createdAt = createdAt,
    transactionId = transactionId
)

fun StudentOrdersResponseDto.toDomain(): PaymentHistoryPage = PaymentHistoryPage(
    items = data.map(StudentOrderItemDto::toDomain),
    page = page,
    hasMore = page < totalPages
)
