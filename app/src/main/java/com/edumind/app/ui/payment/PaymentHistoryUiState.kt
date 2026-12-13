package com.edumind.app.ui.payment

import com.edumind.app.data.model.response.PaymentHistoryItem
import com.edumind.app.data.model.response.PaymentStatus

enum class PaymentHistoryFilter(val label: String, val status: PaymentStatus?) {
    ALL("Tất cả", null),
    PAID("Đã thanh toán", PaymentStatus.PAID),
    PENDING("Đang chờ", PaymentStatus.PENDING),
    FAILED("Thất bại", PaymentStatus.FAILED)
}

data class PaymentHistoryUiState(
    val filter: PaymentHistoryFilter = PaymentHistoryFilter.ALL,
    val items: List<PaymentHistoryItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val errorMessage: String? = null
)
