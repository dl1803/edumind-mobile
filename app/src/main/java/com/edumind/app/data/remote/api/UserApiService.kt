package com.edumind.app.data.remote.api

import com.edumind.app.data.model.request.ChangePasswordRequest
import com.edumind.app.data.model.response.UserProfile
import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PUT
import retrofit2.http.Part

data class UserProfileApiResponse(
    @SerializedName("data")
    val data: UserProfile,
    @SerializedName("message")
    val message: String = "OK"
)

interface UserApiService {

    @GET("users/me")
    suspend fun getProfile(): Response<UserProfileApiResponse>

    @Multipart
    @PUT("users/me")
    suspend fun updateProfile(
        @Part fullName: MultipartBody.Part,
        @Part avatar: MultipartBody.Part?
    ): Response<UserProfileApiResponse>

    @PUT("users/me/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<Unit>
}
