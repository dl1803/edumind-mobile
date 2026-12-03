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
    @SerializedName("message") val message: String? = null
)

data class MarkReadResponse(
    @SerializedName("message") val message: String? = null
)
