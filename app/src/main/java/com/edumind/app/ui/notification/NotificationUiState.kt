package com.edumind.app.ui.notification

import com.edumind.app.data.model.response.AppNotification

data class NotificationUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val items: List<AppNotification> = emptyList(),
    val hasMore: Boolean = false,
    val unreadCount: Int = 0,
    val retryAfterSeconds: Int = 0,
    val feedback: String? = null,
    val errorMessage: String? = null
) {
    val isEmpty: Boolean
        get() = !isLoading && errorMessage == null && items.isEmpty()
}
