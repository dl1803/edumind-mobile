package com.edumind.app.util

import com.edumind.app.data.model.response.ApiErrorWrapper
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.ResponseBody
import java.io.IOException

class AppException(
    val httpCode: Int,
    val errorCode: String,
    override val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
) : Exception(message)

class NetworkException(
    override val message: String = "Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng."
) : IOException(message)

object ApiErrorParser {
    private val gson = Gson()

    fun parseError(httpCode: Int, errorBody: ResponseBody?): AppException {
        val jsonString = try {
            errorBody?.string()
        } catch (_: Exception) {
            null
        }

        if (jsonString.isNullOrBlank()) {
            return defaultException(httpCode)
        }

        return try {
            val errorWrapper = gson.fromJson(jsonString, ApiErrorWrapper::class.java)
            val errorDetail = errorWrapper?.error
            if (errorDetail != null && errorDetail.code.isNotBlank() && errorDetail.message.isNotBlank()) {
                AppException(
                    httpCode = httpCode,
                    errorCode = errorDetail.code,
                    message = errorDetail.message,
                    fieldErrors = parseFieldErrors(errorDetail.details)
                )
            } else {
                parseFallback(httpCode, jsonString)
            }
        } catch (_: Exception) {
            parseFallback(httpCode, jsonString)
        }
    }

    private fun parseFieldErrors(details: Map<String, Any>?): Map<String, String> {
        if (details == null) return emptyMap()
        val result = mutableMapOf<String, String>()
        for ((field, value) in details) {
            val message = when (value) {
                is List<*> -> value.firstOrNull()?.toString()
                is String -> value
                else -> null
            }
            if (!message.isNullOrBlank()) result[field] = message
        }
        return result
    }

    private fun parseFallback(httpCode: Int, jsonString: String): AppException {
        return try {
            val element = JsonParser.parseString(jsonString)
            if (element.isJsonObject) {
                val jsonObject = element.asJsonObject
                val detail = when {
                    jsonObject.has("detail") && jsonObject.get("detail").isJsonPrimitive ->
                        jsonObject.get("detail").asString
                    jsonObject.has("message") && jsonObject.get("message").isJsonPrimitive ->
                        jsonObject.get("message").asString
                    else -> null
                }
                val code = when {
                    jsonObject.has("code") && jsonObject.get("code").isJsonPrimitive ->
                        jsonObject.get("code").asString
                    else -> getDefaultErrorCode(httpCode)
                }
                AppException(
                    httpCode = httpCode,
                    errorCode = code,
                    message = detail?.takeIf { it.isNotBlank() && httpCode < 500 && httpCode != 404 }
                        ?: getDefaultErrorMessage(httpCode)
                )
            } else {
                defaultException(httpCode)
            }
        } catch (_: Exception) {
            defaultException(httpCode)
        }
    }

    private fun getDefaultErrorCode(httpCode: Int): String {
        return when (httpCode) {
            400 -> "VALIDATION_ERROR"
            401 -> "INVALID_CREDENTIALS"
            403 -> "FORBIDDEN"
            404 -> "NOT_FOUND"
            409 -> "EMAIL_ALREADY_EXISTS"
            429 -> "RATE_LIMITED"
            else -> "INTERNAL_ERROR"
        }
    }

    private fun getDefaultErrorMessage(httpCode: Int): String {
        return when (httpCode) {
            400 -> "Yêu cầu không hợp lệ. Vui lòng kiểm tra lại thông tin."
            401 -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            403 -> "Bạn không có quyền thực hiện thao tác này."
            404 -> "Không tìm thấy tài nguyên yêu cầu."
            409 -> "Dữ liệu bị xung đột hoặc đã tồn tại. Vui lòng thử lại."
            413 -> "Tệp tải lên quá lớn."
            429 -> "Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau 15 phút."
            500, 502, 503, 504 -> "Hệ thống máy chủ đang bận. Vui lòng thử lại sau."
            else -> "Đã xảy ra lỗi hệ thống (Mã: $httpCode)"
        }
    }

    private fun defaultException(httpCode: Int): AppException {
        return AppException(
            httpCode = httpCode,
            errorCode = getDefaultErrorCode(httpCode),
            message = getDefaultErrorMessage(httpCode)
        )
    }
}
