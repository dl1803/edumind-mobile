package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName

/**
 * Model khóa học nổi bật trên Banner
 */
data class FeaturedCourse(
    @SerializedName("id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("subtitle")
    val subtitle: String = "",
    @SerializedName("banner_url")
    val bannerUrl: String,
    @SerializedName("price")
    val priceVnd: Long = 0L,
    @SerializedName("original_price")
    val originalPriceVnd: Long? = null,
    @SerializedName("rating_avg")
    val rating: Float = 0f,
    @SerializedName("rating_count")
    val reviewCount: Int = 0,
    val badgeText: String = "",
    val hasAiAssistant: Boolean = false
)

/**
 * Model mục học đang tiến hành
 */
data class ContinueLearningItem(
    @SerializedName("course_id")
    val courseId: String,
    @SerializedName("next_lesson_id")
    val lessonId: String,
    @SerializedName("course_title")
    val courseTitle: String,
    @SerializedName("next_lesson_title")
    val currentLessonTitle: String,
    @SerializedName("course_thumbnail_url")
    val thumbnailUrl: String,
    @SerializedName("progress_percent")
    val progressPercent: Int = 0,
    val remainingTimeText: String = ""
)

/**
 * Model tóm tắt khóa học cho lưới hiển thị
 */
data class CourseSummary(
    @SerializedName("id")
    val id: String = "",
    @SerializedName("title")
    val title: String = "",
    @SerializedName("thumbnail_url")
    val thumbnailUrl: String? = null,
    @SerializedName("instructor_name")
    val instructorName: String? = null,
    @SerializedName("instructor_avatar_url")
    val instructorAvatarUrl: String? = null,
    @SerializedName("rating_avg")
    val rating: Float = 0f,
    @SerializedName("rating_count")
    val reviewCount: Int = 0,
    @SerializedName("price")
    val priceVnd: Long = 0L
)

data class FeaturedCourseDto(
    @SerializedName("id")
    val id: String = "",
    @SerializedName("title")
    val title: String = "",
    @SerializedName("thumbnail_url")
    val thumbnailUrl: String? = null,
    @SerializedName("price")
    val price: Long = 0L,
    @SerializedName("original_price")
    val originalPrice: Long? = null,
    @SerializedName("rating_avg")
    val ratingAvg: Float? = null,
    @SerializedName("banner_url")
    val bannerUrl: String? = null,
    @SerializedName("instructor_name")
    val instructorName: String? = null
)

fun FeaturedCourseDto.toDomain(rank: Int = 0): FeaturedCourse {
    return FeaturedCourse(
        id = id,
        title = title,
        subtitle = instructorName.orEmpty(),
        bannerUrl = bannerUrl?.takeIf { it.isNotBlank() } ?: thumbnailUrl.orEmpty(),
        priceVnd = price,
        originalPriceVnd = originalPrice,
        rating = ratingAvg ?: 0f,
        badgeText = if (rank == 0) "Nổi bật nhất tuần" else "Khóa học nổi bật",
        hasAiAssistant = true
    )
}
