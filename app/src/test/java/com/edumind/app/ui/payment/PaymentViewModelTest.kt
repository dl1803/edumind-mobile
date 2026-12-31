package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import com.edumind.app.data.model.response.CancelOrderDto
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.InstructorSummary
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.data.model.response.PaymentStatusDto
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.PaymentRepository
import com.edumind.app.util.AppException
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val courseRepository: CourseRepository = mockk()
    private val paymentRepository: PaymentRepository = mockk()
    private val start = Instant.parse("2026-12-17T00:00:00Z")
    private val order = OrderDto(
        orderId = "o1",
        amount = 499_000L,
        expiresAt = start.plusSeconds(900).toString(),
        status = "pending"
    )
    private val course = CourseDetail(
        id = "c1",
        title = "Khóa thử",
        categoryName = "",
        thumbnailUrl = "",
        priceVnd = 499_000L,
        description = "",
        instructor = InstructorSummary(id = "i1", name = "GV", title = "")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { courseRepository.getCourseDetail("c1") } returns Result.success(course)
        coEvery { paymentRepository.createOrder("c1") } returns Result.success(order)
        coEvery { paymentRepository.getOrderStatus(any()) } returns
            Result.success(PaymentStatusDto(orderId = "o1", status = "pending"))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle(mapOf("courseId" to "c1"))) =
        PaymentViewModel(handle, courseRepository, paymentRepository) {
            start.toEpochMilli() + dispatcher.scheduler.currentTime
        }

    @Test
    fun createsOrderThenExpires() = runTest(dispatcher) {
        val viewModel = viewModel()
        runCurrent()
        assertTrue(viewModel.uiState.value is PaymentUiState.AwaitingPayment)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is PaymentUiState.Expired)
    }

    @Test
    fun restoresSavedOrderWithoutCreatingAnother() = runTest(dispatcher) {
        val handle = SavedStateHandle(mapOf("courseId" to "c1", "pending_order" to Gson().toJson(order)))
        val viewModel = viewModel(handle)
        runCurrent()
        assertEquals("o1", (viewModel.uiState.value as PaymentUiState.AwaitingPayment).order.orderId)
        coVerify(exactly = 0) { paymentRepository.createOrder(any()) }
    }

    @Test
    fun doubleRetrySendsOneRequest() = runTest(dispatcher) {
        coEvery { paymentRepository.createOrder("c1") } returnsMany listOf(
            Result.failure(AppException(502, "PAYMENT_GATEWAY_ERROR", "Lỗi")),
            Result.success(order)
        )
        val viewModel = viewModel()
        runCurrent()
        viewModel.retry()
        viewModel.retry()
        runCurrent()
        coVerify(exactly = 2) { paymentRepository.createOrder("c1") }
    }

    @Test
    fun alreadyEnrolledExits() = runTest(dispatcher) {
        coEvery { paymentRepository.createOrder("c1") } returns
            Result.failure(AppException(400, "ALREADY_ENROLLED", "Đã mua"))
        val viewModel = viewModel()
        runCurrent()
        assertTrue(viewModel.uiState.value is PaymentUiState.Exit)
    }

    @Test
    fun cancelOpensResult() = runTest(dispatcher) {
        coEvery { paymentRepository.cancelOrder("o1") } returns
            Result.success(CancelOrderDto(orderId = "o1", status = "cancelled"))
        val viewModel = viewModel()
        runCurrent()
        viewModel.onCancelConfirmed("o1") {}
        runCurrent()
        assertEquals(PaymentUiState.OpenResult("o1", "c1"), viewModel.uiState.value)
    }

    @Test
    fun autoPollingOpensResultWhenOrderPaid() = runTest(dispatcher) {
        coEvery { paymentRepository.getOrderStatus("o1") } returnsMany listOf(
            Result.success(PaymentStatusDto(orderId = "o1", status = "pending")),
            Result.success(PaymentStatusDto(orderId = "o1", status = "paid"))
        )
        val viewModel = viewModel()
        runCurrent()
        assertTrue(viewModel.uiState.value is PaymentUiState.AwaitingPayment)
        dispatcher.scheduler.advanceTimeBy(3_000L)
        runCurrent()
        assertTrue(viewModel.uiState.value is PaymentUiState.AwaitingPayment)
        dispatcher.scheduler.advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(PaymentUiState.OpenResult("o1", "c1"), viewModel.uiState.value)
    }

    @Test
    fun autoPollingTransitionsToExpiredWhenServerReportsExpired() = runTest(dispatcher) {
        coEvery { paymentRepository.getOrderStatus("o1") } returns
            Result.success(PaymentStatusDto(orderId = "o1", status = "expired"))
        val viewModel = viewModel()
        runCurrent()
        dispatcher.scheduler.advanceTimeBy(3_000L)
        runCurrent()
        assertTrue(viewModel.uiState.value is PaymentUiState.Expired)
    }

    @Test
    fun usesExpiresInSecondsOverSkewedDeviceClock() = runTest(dispatcher) {
        val skewedOrder = order.copy(
            expiresAt = start.plusSeconds(220).toString(),
            expiresInSeconds = 60L
        )
        coEvery { paymentRepository.createOrder("c1") } returns Result.success(skewedOrder)
        val viewModel = viewModel()
        runCurrent()
        val awaiting = viewModel.uiState.value as PaymentUiState.AwaitingPayment
        assertEquals(60L, awaiting.remainingSeconds)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is PaymentUiState.Expired)
    }
}
