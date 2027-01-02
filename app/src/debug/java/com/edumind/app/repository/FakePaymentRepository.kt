package com.edumind.app.repository

import com.edumind.app.data.model.response.CancelOrderDto
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentHistoryItem
import com.edumind.app.data.model.response.PaymentHistoryPage
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.PaymentStatusDto
import com.edumind.app.data.model.response.mapStatus
import com.edumind.app.util.AppException
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

enum class FakePaymentScenario {
    SUCCESS,
    PAYMENT_FAILED,
    EXPIRED,
    GATEWAY_ERROR,
    ALREADY_ENROLLED
}

@Singleton
class FakePaymentRepository @Inject constructor() : PaymentRepository {

    @Volatile
    var scenario: FakePaymentScenario = FakePaymentScenario.SUCCESS

    private val orders = ConcurrentHashMap<String, FakeOrder>()
    private val orderCounter = AtomicInteger(0)

    override suspend fun createOrder(courseId: String): Result<OrderDto> {
        delay(NETWORK_DELAY_MS)
        if (scenario == FakePaymentScenario.ALREADY_ENROLLED) {
            return Result.failure(
                AppException(400, "ALREADY_ENROLLED", "Bạn đã sở hữu khóa học này.")
            )
        }
        if (scenario == FakePaymentScenario.GATEWAY_ERROR) {
            return Result.failure(
                AppException(502, "PAYMENT_GATEWAY_ERROR", "Không thể tạo mã thanh toán. Vui lòng thử lại.")
            )
        }
        val nextNumber = orderCounter.incrementAndGet()
        val now = System.currentTimeMillis()
        val lifetimeMs = if (scenario == FakePaymentScenario.EXPIRED) SHORT_EXPIRY_MS else ORDER_LIFETIME_MS
        val order = FakeOrder(
            orderId = "order-mock-$nextNumber",
            orderCode = "EDU${100000 + nextNumber}",
            scenario = scenario,
            createdAtMillis = now,
            expiresAtMillis = now + lifetimeMs
        )
        orders[order.orderId] = order
        return Result.success(
            OrderDto(
                orderId = order.orderId,
                orderCode = order.orderCode,
                amount = MOCK_AMOUNT,
                courseTitle = MOCK_COURSE_TITLE,
                qrCodeUrl = MOCK_QR_URL,
                paymentUrl = null,
                expiresAt = Instant.ofEpochMilli(order.expiresAtMillis).toString(),
                status = "pending"
            )
        )
    }

    override suspend fun getOrderStatus(orderId: String): Result<PaymentStatusDto> {
        delay(NETWORK_DELAY_MS)
        val order = orders[orderId]
        if (order != null) {
            return Result.success(resolveStatus(order, System.currentTimeMillis()).withOrderInfo(order))
        }
        val seed = HISTORY_SEED.firstOrNull { it.orderId == orderId }
            ?: return Result.failure(orderNotFound())
        return Result.success(seed.toStatusDto())
    }

    override suspend fun cancelOrder(orderId: String): Result<CancelOrderDto> {
        delay(NETWORK_DELAY_MS)
        val order = orders[orderId] ?: return Result.failure(orderNotFound())
        return when (mapStatus(resolveStatus(order, System.currentTimeMillis()).status)) {
            PaymentStatus.PAID -> Result.failure(
                AppException(400, "ORDER_ALREADY_PAID", "Đơn hàng đã được thanh toán.")
            )
            PaymentStatus.CANCELLED -> Result.failure(
                AppException(400, "ORDER_ALREADY_CANCELLED", "Đơn hàng đã được hủy.")
            )
            PaymentStatus.EXPIRED, PaymentStatus.FAILED -> Result.failure(
                AppException(400, "ORDER_CANNOT_CANCEL", "Đơn hàng không ở trạng thái có thể hủy.")
            )
            else -> {
                order.cancelled = true
                Result.success(
                    CancelOrderDto(orderId = orderId, status = "cancelled", message = "Đơn hàng đã được hủy.")
                )
            }
        }
    }

    override suspend fun getHistory(page: Int, status: PaymentStatus?): Result<PaymentHistoryPage> {
        delay(NETWORK_DELAY_MS)
        val safePage = page.coerceAtLeast(1)
        val filtered = HISTORY_SEED.filter { status == null || it.status == status }
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        return Result.success(
            PaymentHistoryPage(
                items = filtered.drop(from).take(HISTORY_PAGE_SIZE),
                page = safePage,
                hasMore = from + HISTORY_PAGE_SIZE < filtered.size
            )
        )
    }

    private fun resolveStatus(order: FakeOrder, nowMillis: Long): PaymentStatusDto {
        val elapsedMs = nowMillis - order.createdAtMillis
        return when {
            order.cancelled -> PaymentStatusDto(orderId = order.orderId, status = "cancelled")
            order.scenario == FakePaymentScenario.SUCCESS && elapsedMs >= PAYMENT_DELAY_MS ->
                PaymentStatusDto(
                    orderId = order.orderId,
                    status = "paid",
                    paidAt = Instant.ofEpochMilli(order.createdAtMillis + PAYMENT_DELAY_MS).toString(),
                    transactionId = "FT-MOCK-${order.orderCode}"
                )
            order.scenario == FakePaymentScenario.PAYMENT_FAILED && elapsedMs >= PAYMENT_DELAY_MS ->
                PaymentStatusDto(
                    orderId = order.orderId,
                    status = "failed",
                    failureReason = "Giao dịch bị ngân hàng từ chối."
                )
            nowMillis >= order.expiresAtMillis -> PaymentStatusDto(orderId = order.orderId, status = "expired")
            else -> PaymentStatusDto(orderId = order.orderId, status = "pending")
        }
    }

    private fun PaymentStatusDto.withOrderInfo(order: FakeOrder): PaymentStatusDto = copy(
        orderCode = order.orderCode,
        amount = MOCK_AMOUNT,
        courseTitle = MOCK_COURSE_TITLE
    )

    private fun PaymentHistoryItem.toStatusDto(): PaymentStatusDto = PaymentStatusDto(
        orderId = orderId,
        status = status.name.lowercase(),
        paidAt = if (status == PaymentStatus.PAID) createdAt else null,
        transactionId = transactionId,
        failureReason = if (status == PaymentStatus.FAILED) SEED_FAILURE_REASON else null,
        orderCode = orderCode,
        amount = amount,
        courseTitle = courseTitle
    )

    private fun orderNotFound() = AppException(404, "NOT_FOUND", "Không tìm thấy đơn hàng.")

    private class FakeOrder(
        val orderId: String,
        val orderCode: String,
        val scenario: FakePaymentScenario,
        val createdAtMillis: Long,
        val expiresAtMillis: Long,
        var cancelled: Boolean = false
    )

    private companion object {
        const val NETWORK_DELAY_MS = 400L
        const val PAYMENT_DELAY_MS = 10_000L
        const val ORDER_LIFETIME_MS = 900_000L
        const val SHORT_EXPIRY_MS = 20_000L
        const val MOCK_AMOUNT = 499_000L
        const val MOCK_COURSE_TITLE = "Khóa học mô phỏng"
        const val MOCK_QR_URL = "android.resource://com.edumind.app/drawable/payment_preview_vietqr"
        const val HISTORY_PAGE_SIZE = 3
        const val SEED_FAILURE_REASON = "Giao dịch bị ngân hàng từ chối."

        val HISTORY_SEED = listOf(
            PaymentHistoryItem("order-seed-1", "EDU000001", "Khóa học mô phỏng A", 499_000L, PaymentStatus.PAID, "2026-12-01T09:30:00Z", "FT-SEED-1"),
            PaymentHistoryItem("order-seed-2", "EDU000002", "Khóa học mô phỏng B", 299_000L, PaymentStatus.PENDING, "2026-12-03T14:05:00Z"),
            PaymentHistoryItem("order-seed-3", "EDU000003", "Khóa học mô phỏng C", 699_000L, PaymentStatus.FAILED, "2026-12-04T10:15:00Z"),
            PaymentHistoryItem("order-seed-4", "EDU000004", "Khóa học mô phỏng D", 399_000L, PaymentStatus.CANCELLED, "2026-12-05T16:40:00Z"),
            PaymentHistoryItem("order-seed-5", "EDU000005", "Khóa học mô phỏng E", 199_000L, PaymentStatus.EXPIRED, "2026-12-06T08:00:00Z")
        )
    }
}
