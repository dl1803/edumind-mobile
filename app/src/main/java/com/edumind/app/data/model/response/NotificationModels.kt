package com.edumind.app.data.model.response

enum class NotificationType { COURSE, PAYMENT, EXERCISE, SYSTEM }

enum class NotificationTargetType { COURSE, LESSON, PAYMENT }

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: NotificationType,
    val isRead: Boolean,
    val createdAtMillis: Long,
    val targetType: NotificationTargetType? = null,
    val targetId: String? = null
)

data class NotificationPage(
    val items: List<AppNotification>,
    val page: Int,
    val hasMore: Boolean
)
