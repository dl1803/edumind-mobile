package com.edumind.app.repository

import com.edumind.app.data.model.request.CreateOrderRequest
import com.edumind.app.data.model.response.CancelOrderDto
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentHistoryPage
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.PaymentStatusDto
import com.edumind.app.data.model.response.toDomain
import com.edumind.app.data.remote.api.PaymentApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemotePaymentRepository @Inject constructor(
    private val paymentApiService: PaymentApiService
) : PaymentRepository {

    override suspend fun createOrder(courseId: String): Result<OrderDto> =
        execute { paymentApiService.createOrder(CreateOrderRequest(courseId)) }

    override suspend fun getOrderStatus(orderId: String): Result<PaymentStatusDto> =
        execute { paymentApiService.getOrderStatus(orderId) }

    override suspend fun cancelOrder(orderId: String): Result<CancelOrderDto> =
        execute { paymentApiService.cancelOrder(orderId) }

    override suspend fun getHistory(page: Int, status: PaymentStatus?): Result<PaymentHistoryPage> {
        val statusQuery = status
            ?.takeUnless { it == PaymentStatus.UNKNOWN }
            ?.name
            ?.lowercase()
        return execute { paymentApiService.getOrders(page = page, status = statusQuery) }
            .map { it.toDomain() }
    }

    private suspend fun <T> execute(call: suspend () -> Response<T>): Result<T> = try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body != null) {
            Result.success(body)
        } else {
            Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: IOException) {
        Result.failure(NetworkException())
    } catch (_: Exception) {
        Result.failure(AppException(0, "INTERNAL_ERROR", "Phản hồi thanh toán không hợp lệ."))
    }
}
