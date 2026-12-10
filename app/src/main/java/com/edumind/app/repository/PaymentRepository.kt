package com.edumind.app.repository

import com.edumind.app.data.model.response.CancelOrderDto
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentHistoryPage
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.PaymentStatusDto

interface PaymentRepository {
    suspend fun createOrder(courseId: String): Result<OrderDto>
    suspend fun getOrderStatus(orderId: String): Result<PaymentStatusDto>
    suspend fun cancelOrder(orderId: String): Result<CancelOrderDto>
    suspend fun getHistory(page: Int, status: PaymentStatus? = null): Result<PaymentHistoryPage>
}
