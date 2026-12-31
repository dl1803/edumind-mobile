package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName

data class OrderDto(
    @SerializedName("order_id") val orderId: String = "",
    @SerializedName("order_code") val orderCode: String = "",
    @SerializedName("amount") val amount: Long = 0L,
    @SerializedName("course_title") val courseTitle: String = "",
    @SerializedName("qr_code_url") val qrCodeUrl: String = "",
    @SerializedName("payment_url") val paymentUrl: String? = null,
    @SerializedName("expires_at") val expiresAt: String = "",
    @SerializedName("expires_in_seconds") val expiresInSeconds: Long? = null,
    @SerializedName("status") val status: String = ""
)

data class PaymentStatusDto(
    @SerializedName("order_id") val orderId: String = "",
    @SerializedName("status") val status: String = "",
    @SerializedName("paid_at") val paidAt: String? = null,
    @SerializedName("transaction_id") val transactionId: String? = null,
    @SerializedName("failure_reason") val failureReason: String? = null,
    @SerializedName("order_code") val orderCode: String? = null,
    @SerializedName("amount") val amount: Long? = null,
    @SerializedName("course_title") val courseTitle: String? = null
)

data class CancelOrderDto(
    @SerializedName("order_id") val orderId: String = "",
    @SerializedName("status") val status: String = "",
    @SerializedName("message") val message: String = ""
)
