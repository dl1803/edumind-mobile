package com.edumind.app.ui.payment

import androidx.lifecycle.SavedStateHandle
import com.edumind.app.data.model.response.PaymentStatusDto
import com.edumind.app.repository.PaymentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentResultViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun stopsPollingOnFinalStatus() = runTest(dispatcher) {
        listOf("paid", "failed", "cancelled", "expired").forEach { final ->
            val repository: PaymentRepository = mockk()
            coEvery { repository.getOrderStatus("o1") } returnsMany listOf(
                Result.success(PaymentStatusDto(orderId = "o1", status = "pending")),
                Result.success(PaymentStatusDto(orderId = "o1", status = final))
            )
            PaymentResultViewModel(SavedStateHandle(mapOf("orderId" to "o1")), repository).startPolling()
            advanceUntilIdle()
            coVerify(exactly = 2) { repository.getOrderStatus("o1") }
        }
    }

    @Test
    fun stopPollingCancelsRequests() = runTest(dispatcher) {
        val repository: PaymentRepository = mockk()
        coEvery { repository.getOrderStatus("o1") } returns
            Result.success(PaymentStatusDto(orderId = "o1", status = "pending"))
        val viewModel = PaymentResultViewModel(SavedStateHandle(mapOf("orderId" to "o1")), repository)
        viewModel.startPolling()
        runCurrent()
        viewModel.stopPolling()
        advanceTimeBy(10_000)
        coVerify(exactly = 1) { repository.getOrderStatus("o1") }
    }

    @Test
    fun stopsPollingAfterMaxConsecutiveFailures() = runTest(dispatcher) {
        val repository: PaymentRepository = mockk()
        coEvery { repository.getOrderStatus("o1") } returnsMany listOf(
            Result.success(PaymentStatusDto(orderId = "o1", status = "pending")),
            Result.failure(RuntimeException("offline")),
            Result.failure(RuntimeException("offline")),
            Result.failure(RuntimeException("offline")),
            Result.failure(RuntimeException("offline")),
            Result.failure(RuntimeException("offline"))
        )
        val viewModel = PaymentResultViewModel(SavedStateHandle(mapOf("orderId" to "o1")), repository)
        viewModel.startPolling()
        advanceUntilIdle()
        coVerify(exactly = 6) { repository.getOrderStatus("o1") }
        org.junit.Assert.assertTrue(viewModel.uiState.value is PaymentResultUiState.Error)
    }
}
