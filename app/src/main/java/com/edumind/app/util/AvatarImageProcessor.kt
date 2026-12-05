package com.edumind.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

class AvatarUpload(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String
)

@Singleton
class AvatarImageProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun prepare(uriString: String): Result<AvatarUpload> = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val resolver = context.contentResolver

            val mimeType = resolver.getType(uri)
            if (mimeType == null || mimeType !in ALLOWED_MIME_TYPES) {
                return@withContext Result.failure(IllegalArgumentException(MSG_INVALID_FORMAT))
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException(MSG_UNREADABLE))
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(minOf(bounds.outWidth, bounds.outHeight))
            }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return@withContext Result.failure(IllegalArgumentException(MSG_UNREADABLE))

            val degrees = resolver.openInputStream(uri)?.use { readRotationDegrees(it) } ?: 0
            val rotated = if (degrees == 0) {
                decoded
            } else {
                Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    Matrix().apply { postRotate(degrees.toFloat()) },
                    true
                )
            }

            val side = minOf(rotated.width, rotated.height)
            val cropped = Bitmap.createBitmap(
                rotated,
                (rotated.width - side) / 2,
                (rotated.height - side) / 2,
                side,
                side
            )
            val target = minOf(side, AVATAR_SIZE_PX)
            val scaled = Bitmap.createScaledBitmap(cropped, target, target, true)

            val canvasBitmap = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
            Canvas(canvasBitmap).apply {
                drawColor(Color.WHITE)
                drawBitmap(scaled, 0f, 0f, null)
            }

            val output = ByteArrayOutputStream()
            canvasBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            val bytes = output.toByteArray()
            if (bytes.size > MAX_AVATAR_BYTES) {
                Result.failure(IllegalArgumentException(MSG_TOO_LARGE))
            } else {
                Result.success(AvatarUpload(bytes, "image/jpeg", "avatar.jpg"))
            }
        } catch (e: IOException) {
            Result.failure(IllegalArgumentException(MSG_UNREADABLE))
        } catch (e: SecurityException) {
            Result.failure(IllegalArgumentException(MSG_UNREADABLE))
        }
    }

    private fun sampleSizeFor(shortSide: Int): Int {
        var sample = 1
        while (shortSide / (sample * 2) >= AVATAR_SIZE_PX) sample *= 2
        return sample
    }

    private fun readRotationDegrees(stream: InputStream): Int {
        val orientation = ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private companion object {
        val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp")
        const val AVATAR_SIZE_PX = 512
        const val JPEG_QUALITY = 85
        const val MAX_AVATAR_BYTES = 2 * 1024 * 1024
        const val MSG_INVALID_FORMAT = "Ảnh đại diện chỉ hỗ trợ định dạng JPEG, PNG hoặc WebP."
        const val MSG_UNREADABLE = "Không đọc được ảnh đã chọn. Vui lòng chọn ảnh khác."
        const val MSG_TOO_LARGE = "Ảnh đại diện vượt quá 2MB. Vui lòng chọn ảnh khác."
    }
}
