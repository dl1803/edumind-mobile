package com.edumind.app.data.model

import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.StudentOrderItemDto
import com.edumind.app.data.model.response.StudentOrdersResponseDto
import com.edumind.app.data.model.response.mapStatus
import com.edumind.app.data.model.response.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentStatusMapperTest {

    @Test
    fun mapsContractValuesAndUnknown() {
        assertEquals(PaymentStatus.PENDING, mapStatus("pending"))
        assertEquals(PaymentStatus.PAID, mapStatus("paid"))
        assertEquals(PaymentStatus.FAILED, mapStatus("failed"))
        assertEquals(PaymentStatus.CANCELLED, mapStatus("cancelled"))
        assertEquals(PaymentStatus.EXPIRED, mapStatus("expired"))
        assertEquals(PaymentStatus.UNKNOWN, mapStatus("refunded"))
    }

    @Test
    fun mapsStudentOrdersResponseToDomainPage() {
        val item = StudentOrderItemDto(
            orderId = "ord-1",
            orderCode = "EM-001",
            courseId = "course-1",
            courseTitle = "FastAPI & SQLAlchemy",
            amount = 299000L,
            status = "paid",
            transactionId = "txn-1",
            expiresAt = "2026-12-22T12:00:00Z",
            createdAt = "2026-12-22T11:45:00Z"
        )
        val firstPage = StudentOrdersResponseDto(
            data = listOf(item),
            total = 25,
            page = 1,
            pageSize = 20,
            totalPages = 2
        ).toDomain()

        assertEquals(1, firstPage.page)
        assertTrue(firstPage.hasMore)
        assertEquals(1, firstPage.items.size)
        assertEquals("ord-1", firstPage.items[0].orderId)
        assertEquals("EM-001", firstPage.items[0].orderCode)
        assertEquals("FastAPI & SQLAlchemy", firstPage.items[0].courseTitle)
        assertEquals(299000L, firstPage.items[0].amount)
        assertEquals(PaymentStatus.PAID, firstPage.items[0].status)
        assertEquals("txn-1", firstPage.items[0].transactionId)

        val lastPage = StudentOrdersResponseDto(
            data = listOf(item),
            total = 25,
            page = 2,
            pageSize = 20,
            totalPages = 2
        ).toDomain()

        assertFalse(lastPage.hasMore)
    }
}
