package com.edumind.app.data.model

import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.data.model.response.mapStatus
import org.junit.Assert.assertEquals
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
}
