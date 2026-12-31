package com.edumind.app.repository

import com.edumind.app.data.local.datastore.AppPreferences
import com.edumind.app.data.local.db.AppDatabase
import com.edumind.app.data.model.request.ChangePasswordRequest
import com.edumind.app.data.model.response.UserProfile
import com.edumind.app.data.remote.VideoUrlManager
import com.edumind.app.data.remote.api.UserApiService
import com.edumind.app.ui.exercise.ExerciseResultStore
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.AvatarImageProcessor
import com.edumind.app.util.NetworkException
import com.edumind.app.util.ai.QuotaTracker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteProfileRepository @Inject constructor(
    private val userApiService: UserApiService,
    private val authRepository: AuthRepository,
    private val appPreferences: AppPreferences,
    private val appDatabase: AppDatabase,
    private val avatarImageProcessor: AvatarImageProcessor,
    private val quotaTracker: QuotaTracker,
    private val exerciseResultStore: ExerciseResultStore,
    private val notificationRepository: NotificationRepository,
    private val videoUrlManager: VideoUrlManager
) : ProfileRepository {

    override suspend fun getProfile(): Result<UserProfile> {
        return execute { userApiService.getProfile() }
            .map { it.data }
            .onSuccess { cacheProfile(it) }
    }

    override suspend fun updateProfile(fullName: String, avatarUri: String?): Result<UserProfile> {
        val avatarPart = if (avatarUri == null) {
            null
        } else {
            val upload = avatarImageProcessor.prepare(avatarUri).getOrElse { return Result.failure(it) }
            MultipartBody.Part.createFormData(
                "avatar",
                upload.fileName,
                upload.bytes.toRequestBody(upload.mimeType.toMediaType())
            )
        }
        val namePart = MultipartBody.Part.createFormData("full_name", fullName.trim())
        return execute { userApiService.updateProfile(namePart, avatarPart) }
            .map { it.data }
            .onSuccess { cacheProfile(it) }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val response = userApiService.changePassword(
                ChangePasswordRequest(currentPassword, newPassword)
            )
            if (response.isSuccessful) {
                Result.success(Unit)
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

    override suspend fun logout(): Result<Unit> {
        authRepository.logout()
        runCatching {
            withContext(Dispatchers.IO) { appDatabase.clearAllTables() }
            appPreferences.clearUserProfile()
            quotaTracker.clear()
            exerciseResultStore.clear()
            notificationRepository.clear()
            videoUrlManager.clearCache()
        }
        return Result.success(Unit)
    }

    private suspend fun cacheProfile(user: UserProfile) {
        appPreferences.saveUserProfile(user.fullName, user.avatarUrl)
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
