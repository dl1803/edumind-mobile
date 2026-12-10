package com.edumind.app.data.model.request

import com.google.gson.annotations.SerializedName

data class CreateOrderRequest(
    @SerializedName("course_id") val courseId: String
)
