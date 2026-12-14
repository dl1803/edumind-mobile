package com.edumind.app.repository

import com.edumind.app.data.model.response.MarkReadResponse
import com.edumind.app.data.model.response.NotificationDto
import com.edumind.app.data.model.response.NotificationTargetType
import com.edumind.app.data.model.response.NotificationType
import com.edumind.app.data.model.response.PagedResponse
import com.edumind.app.data.model.response.UnreadCountDto
import com.edumind.app.data.model.response.UnreadCountResponse
import com.edumind.app.data.model.response.toAppNotification
import com.edumind.app.data.remote.api.NotificationApiService
import com.edumind.app.util.NetworkException
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class NotificationRepositoryTest {

    private val api = mockk<NotificationApiService>()
    private val repository = RemoteNotificationRepository(api)

    private fun dto(
        id: String,
        type: String = "system",
        actionUrl: String? = null,
        createdAt: String = "2026-12-14T08:00:00Z"
    ) = NotificationDto(
        id = id,
        title = "Tiêu đề $id",
        body = "Nội dung $id",
        type = type,
        isRead = false,
        actionUrl = actionUrl,
        createdAt = createdAt
    )

    private fun pageOf(items: List<NotificationDto>, page: Int, totalPages: Int) = PagedResponse(
        data = items,
        total = items.size,
        page = page,
        pageSize = 2,
        totalPages = totalPages
    )

    private suspend fun seedUnread(count: Int) {
        coEvery { api.getUnreadCount() } returns Response.success(UnreadCountResponse(count = count))
        repository.refreshUnreadCount()
    }

    @Test
    fun getNotifications_twoPages_keepServerOrderAndHasMore() = runTest {
        coEvery { api.getNotifications(1, 2) } returns
            Response.success(pageOf(listOf(dto("n3"), dto("n2")), page = 1, totalPages = 2))
        coEvery { api.getNotifications(2, 2) } returns
            Response.success(pageOf(listOf(dto("n1")), page = 2, totalPages = 2))

        val first = repository.getNotifications(page = 1, pageSize = 2).getOrThrow()
        val second = repository.getNotifications(page = 2, pageSize = 2).getOrThrow()

        assertEquals(listOf("n3", "n2", "n1"), (first.items + second.items).map { it.id })
        assertTrue(first.hasMore)
        assertEquals(1, first.page)
        assertFalse(second.hasMore)
        assertEquals(2, second.page)
    }

    @Test
    fun getNotifications_emptyPage_hasMoreIsFalse() = runTest {
        coEvery { api.getNotifications(1, 2) } returns
            Response.success(pageOf(emptyList(), page = 1, totalPages = 0))

        val result = repository.getNotifications(page = 1, pageSize = 2).getOrThrow()

        assertTrue(result.items.isEmpty())
        assertFalse(result.hasMore)
    }

    @Test
    fun getNotifications_networkError_returnsFailureAndKeepsUnreadCount() = runTest {
        seedUnread(3)
        coEvery { api.getNotifications(any(), any()) } throws IOException("offline")

        val error = repository.getNotifications(page = 1, pageSize = 2).exceptionOrNull()

        assertTrue(error is NetworkException)
        assertEquals(3, repository.unreadCount.value)
    }

    @Test
    fun refreshUnreadCount_acceptsFlatCount() = runTest {
        coEvery { api.getUnreadCount() } returns Response.success(UnreadCountResponse(count = 4))

        val result = repository.refreshUnreadCount().getOrThrow()

        assertEquals(4, result)
        assertEquals(4, repository.unreadCount.value)
    }

    @Test
    fun refreshUnreadCount_acceptsWrappedCount() = runTest {
        coEvery { api.getUnreadCount() } returns
            Response.success(UnreadCountResponse(data = UnreadCountDto(count = 5)))

        val result = repository.refreshUnreadCount().getOrThrow()

        assertEquals(5, result)
        assertEquals(5, repository.unreadCount.value)
    }

    @Test
    fun markRead_success_decrementsUnreadCount() = runTest {
        seedUnread(3)
        coEvery { api.markRead("n1") } returns Response.success(MarkReadResponse(message = "OK"))

        val result = repository.markRead("n1")

        assertTrue(result.isSuccess)
        assertEquals(2, repository.unreadCount.value)
    }

    @Test
    fun markRead_failure_restoresUnreadCount() = runTest {
        seedUnread(3)
        coEvery { api.markRead("n1") } returns Response.error<MarkReadResponse>(
            500,
            "{}".toResponseBody("application/json".toMediaTypeOrNull())
        )

        val result = repository.markRead("n1")

        assertTrue(result.isFailure)
        assertEquals(3, repository.unreadCount.value)
    }

    @Test
    fun toAppNotification_mapsTypeAndActionUrl() {
        val course = dto("a", type = "course", actionUrl = "edumind://course/c-1").toAppNotification()
        assertEquals(NotificationType.COURSE, course.type)
        assertEquals(NotificationTargetType.COURSE, course.targetType)
        assertEquals("c-1", course.targetId)

        val lesson = dto("b", type = "exercise", actionUrl = "/lessons/l-9?from=push").toAppNotification()
        assertEquals(NotificationType.EXERCISE, lesson.type)
        assertEquals(NotificationTargetType.LESSON, lesson.targetType)
        assertEquals("l-9", lesson.targetId)

        val web = dto("c", actionUrl = "https://app.edumind.vn/courses/c-2#top").toAppNotification()
        assertEquals(NotificationTargetType.COURSE, web.targetType)
        assertEquals("c-2", web.targetId)

        val payment = dto("d", type = "payment", actionUrl = "edumind://payment/result?order_id=1").toAppNotification()
        assertEquals(NotificationType.PAYMENT, payment.type)
        assertNull(payment.targetType)
        assertNull(payment.targetId)

        val missingId = dto("e", actionUrl = "/courses/").toAppNotification()
        assertNull(missingId.targetType)

        val none = dto("f", type = "promo", actionUrl = null, createdAt = "không hợp lệ").toAppNotification()
        assertEquals(NotificationType.SYSTEM, none.type)
        assertNull(none.targetId)
        assertEquals(0L, none.createdAtMillis)
    }
}
