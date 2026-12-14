package com.edumind.app.repository

import com.edumind.app.data.model.response.NotificationPage
import com.edumind.app.data.model.response.toAppNotification
import com.edumind.app.data.remote.api.NotificationApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteNotificationRepository @Inject constructor(
    private val notificationApiService: NotificationApiService
) : NotificationRepository {

    private val _unreadCount = MutableStateFlow(0)
    override val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    override suspend fun refreshUnreadCount(): Result<Int> {
        return execute { notificationApiService.getUnreadCount() }
            .map { it.resolvedCount() }
            .onSuccess { count -> _unreadCount.value = count }
    }

    override suspend fun getNotifications(page: Int, pageSize: Int): Result<NotificationPage> {
        val safePage = page.coerceAtLeast(1)
        return execute { notificationApiService.getNotifications(safePage, pageSize) }
            .mapCatching { body ->
                NotificationPage(
                    items = body.data.map { it.toAppNotification() },
                    page = safePage,
                    hasMore = safePage < body.totalPages
                )
            }
    }

    override suspend fun markRead(id: String): Result<Unit> {
        val previousCount = _unreadCount.getAndUpdate { (it - 1).coerceAtLeast(0) }
        val result = execute { notificationApiService.markRead(id) }
        if (result.isFailure && previousCount > 0) _unreadCount.update { it + 1 }
        return result.map { }
    }

    private suspend fun <T> execute(call: suspend () -> Response<T>): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
