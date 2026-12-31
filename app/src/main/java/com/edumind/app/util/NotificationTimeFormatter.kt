package com.edumind.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class NotificationDayGroup(val label: String) {
    TODAY("Hôm nay"),
    YESTERDAY("Hôm qua"),
    EARLIER("Trước đó")
}

object NotificationTimeFormatter {

    private const val MINUTE_MS = 60_000L
    private val TimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val DateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun dayGroup(
        createdAtMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): NotificationDayGroup {
        val created = Instant.ofEpochMilli(createdAtMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return when {
            !created.isBefore(today) -> NotificationDayGroup.TODAY
            created == today.minusDays(1) -> NotificationDayGroup.YESTERDAY
            else -> NotificationDayGroup.EARLIER
        }
    }

    fun relativeTime(
        createdAtMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val minutes = (nowMillis - createdAtMillis) / MINUTE_MS
        val created = Instant.ofEpochMilli(createdAtMillis).atZone(zone)
        val group = dayGroup(createdAtMillis, nowMillis, zone)
        return when {
            minutes < 1 -> "Vừa xong"
            minutes < 60 -> "$minutes phút trước"
            group == NotificationDayGroup.TODAY -> "${minutes / 60} giờ trước"
            group == NotificationDayGroup.YESTERDAY -> "Hôm qua ${TimeFormatter.format(created)}"
            else -> DateFormatter.format(created)
        }
    }
}
