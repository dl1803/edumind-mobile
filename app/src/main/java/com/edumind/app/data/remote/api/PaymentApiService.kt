package com.edumind.app.data.remote.api

import com.edumind.app.data.model.request.CreateOrderRequest
import com.edumind.app.data.model.response.CancelOrderDto
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentStatusDto
import com.edumind.app.data.model.response.StudentOrdersResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PaymentApiService {

    @POST("orders")
    suspend fun createOrder(
        @Body request: CreateOrderRequest
    ): Response<OrderDto>

    @GET("orders")
    suspend fun getOrders(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int = 20,
        @Query("status") status: String? = null
    ): Response<StudentOrdersResponseDto>

    @GET("orders/{order_id}/status")
    suspend fun getOrderStatus(
        @Path("order_id") orderId: String
    ): Response<PaymentStatusDto>

    @PUT("orders/{order_id}/cancel")
    suspend fun cancelOrder(
        @Path("order_id") orderId: String
    ): Response<CancelOrderDto>
}
