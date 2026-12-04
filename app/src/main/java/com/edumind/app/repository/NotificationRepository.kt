package com.edumind.app.repository

import com.edumind.app.data.model.response.NotificationPage
import kotlinx.coroutines.flow.StateFlow

interface NotificationRepository {
    val unreadCount: StateFlow<Int>
    suspend fun refreshUnreadCount(): Result<Int>
    suspend fun getNotifications(page: Int, pageSize: Int): Result<NotificationPage>
    suspend fun markRead(id: String): Result<Unit>
    suspend fun markAllRead(): Result<Unit>
}
