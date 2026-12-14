package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName

data class NotificationDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("body") val body: String = "",
    @SerializedName("type") val type: String = "",
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("action_url") val actionUrl: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
)

data class UnreadCountDto(
    @SerializedName("count") val count: Int = 0
)

data class UnreadCountResponse(
    @SerializedName("data") val data: UnreadCountDto? = null,
    @SerializedName("count") val count: Int? = null,
    @SerializedName("message") val message: String? = null
) {
    fun resolvedCount(): Int = (data?.count ?: count ?: 0).coerceAtLeast(0)
}

data class MarkReadResponse(
    @SerializedName("message") val message: String? = null
)

private val NotificationCourseSegments = setOf("course", "courses")
private val NotificationLessonSegments = setOf("lesson", "lessons")
private val NotificationSchemePrefix = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")

fun NotificationDto.toAppNotification(): AppNotification {
    val target = parseNotificationTarget(actionUrl)
    return AppNotification(
        id = id,
        title = title,
        body = body,
        type = type.toNotificationType(),
        isRead = isRead,
        createdAtMillis = parseAiIsoTimestampMillis(createdAt, fallback = 0L),
        targetType = target?.first,
        targetId = target?.second
    )
}

private fun String.toNotificationType(): NotificationType = when (trim().lowercase()) {
    "course" -> NotificationType.COURSE
    "payment" -> NotificationType.PAYMENT
    "exercise" -> NotificationType.EXERCISE
    else -> NotificationType.SYSTEM
}

internal fun parseNotificationTarget(actionUrl: String?): Pair<NotificationTargetType, String>? {
    val raw = actionUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val segments = raw
        .substringBefore('#')
        .substringBefore('?')
        .replace(NotificationSchemePrefix, "")
        .split('/')
        .filter { it.isNotBlank() }
    val index = segments.indexOfFirst {
        val key = it.lowercase()
        key in NotificationCourseSegments || key in NotificationLessonSegments
    }
    if (index < 0) return null
    val id = segments.getOrNull(index + 1) ?: return null
    val targetType = if (segments[index].lowercase() in NotificationCourseSegments) {
        NotificationTargetType.COURSE
    } else {
        NotificationTargetType.LESSON
    }
    return targetType to id
}
