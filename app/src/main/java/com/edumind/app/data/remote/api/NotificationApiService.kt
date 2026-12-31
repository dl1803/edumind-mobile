package com.edumind.app.data.remote.api

import com.edumind.app.data.model.response.MarkReadResponse
import com.edumind.app.data.model.response.NotificationDto
import com.edumind.app.data.model.response.PagedResponse
import com.edumind.app.data.model.response.UnreadCountResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApiService {

    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): Response<PagedResponse<NotificationDto>>

    @PUT("notifications/{notification_id}/read")
    suspend fun markRead(
        @Path("notification_id") notificationId: String
    ): Response<MarkReadResponse>
}
