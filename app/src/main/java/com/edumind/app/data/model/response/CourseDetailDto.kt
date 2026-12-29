package com.edumind.app.data.model.response

import com.google.gson.annotations.SerializedName

data class CourseDetailResponse(
    @SerializedName("id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("description")
    val description: String? = null,
    @SerializedName("thumbnail_url")
    val thumbnailUrl: String? = null,
    @SerializedName("price")
    val price: Long = 0L,
    @SerializedName("original_price")
    val originalPrice: Long? = null,
    @SerializedName("rating_avg")
    val ratingAvg: Float? = null,
    @SerializedName("rating_count")
    val ratingCount: Int? = null,
    @SerializedName("enrolled_count")
    val enrolledCount: Int = 0,
    @SerializedName("category")
    val category: CategoryDto? = null,
    @SerializedName("instructor")
    val instructor: InstructorProfileDto? = null,
    @SerializedName("is_enrolled")
    val isEnrolled: Boolean = false,
    @SerializedName("progress_percent")
    val progressPercent: Float? = null,
    @SerializedName("chapters")
    val chapters: List<ChapterDto> = emptyList(),
    @SerializedName("total_lessons")
    val totalLessons: Int = 0,
    @SerializedName("total_duration")
    val totalDuration: Int = 0,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null
)

data class CategoryDto(
    @SerializedName("id")
    val id: String = "",
    @SerializedName("name")
    val name: String = ""
)

data class InstructorProfileDto(
    @SerializedName("id")
    val id: String = "",
    @SerializedName("name")
    val name: String = "",
    @SerializedName("title")
    val title: String = "",
    @SerializedName("bio")
    val bio: String? = null,
    @SerializedName("avatar_url")
    val avatarUrl: String? = null
)

data class ChapterDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("order")
    val order: Int = 0,
    @SerializedName("lessons")
    val lessons: List<LessonSummaryDto> = emptyList()
)

data class LessonSummaryDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("order")
    val order: Int = 0,
    @SerializedName("duration")
    val duration: Int = 0,
    @SerializedName("is_locked")
    val isLocked: Boolean = false,
    @SerializedName("is_trial_allowed")
    val isTrialAllowed: Boolean? = null,
    @SerializedName("is_completed")
    val isCompleted: Boolean? = null,
    @SerializedName("has_quiz")
    val hasQuiz: Boolean = false,
    @SerializedName("has_exercise")
    val hasExercise: Boolean = false,
    @SerializedName("exercise_id")
    val exerciseId: String? = null,
    @SerializedName("video_status")
    val videoStatus: String? = null
)

fun stripHtmlText(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|div|li|h[1-6])>"), "\n")
        .replace(Regex("(?i)<li[^>]*>"), "• ")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("[ \t]+"), " ")
        .replace(Regex(" *\n *"), "\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

fun CourseDetailResponse.toDomain(): CourseDetail {
    val durationHours = totalDuration / 3600
    return CourseDetail(
        id = id,
        title = title,
        categoryName = category?.name.orEmpty(),
        thumbnailUrl = thumbnailUrl.orEmpty(),
        priceVnd = price,
        originalPriceVnd = originalPrice,
        rating = ratingAvg ?: 0f,
        reviewCount = ratingCount ?: 0,
        studentCount = enrolledCount,
        totalHours = durationHours,
        totalDurationSeconds = totalDuration,
        description = stripHtmlText(description),
        keyFeatures = emptyList(),
        learningObjectives = emptyList(),
        requirements = emptyList(),
        instructor = InstructorSummary(
            id = instructor?.id.orEmpty(),
            name = instructor?.name.orEmpty(),
            title = instructor?.title.orEmpty(),
            avatarUrl = instructor?.avatarUrl,
            bio = instructor?.bio
        ),
        sections = if (chapters.isNotEmpty()) {
            val allLessons = chapters.flatMap { it.lessons }
            val activeLesson = if (isEnrolled) {
                allLessons.firstOrNull { it.isCompleted != true } ?: allLessons.lastOrNull()
            } else null
            chapters.map { ch ->
                CourseSection(
                    id = ch.id,
                    title = ch.title,
                    durationSummary = "${ch.lessons.size} bài học",
                    lessons = ch.lessons.map { l ->
                        val mins = l.duration / 60
                        val secs = l.duration % 60
                        CourseLesson(
                            id = l.id,
                            title = l.title,
                            durationText = if (l.duration > 0) String.format("%02d:%02d", mins, secs) else "",
                            type = LessonType.VIDEO,
                            isFreePreview = l.isTrialAllowed ?: (!isEnrolled && !l.isLocked),
                            isCompleted = l.isCompleted ?: false,
                            isCurrent = isEnrolled && (activeLesson?.id == l.id),
                            isLocked = l.isLocked
                        )
                    }
                )
            }
        } else {
            emptyList()
        },
        isEnrolled = isEnrolled,
        progressPercent = progressPercent?.toInt() ?: 0,
        lastLessonId = if (isEnrolled) {
            val allLessons = chapters.flatMap { it.lessons }
            (allLessons.firstOrNull { it.isCompleted != true } ?: allLessons.lastOrNull())?.id
        } else null,
        lastLessonTitle = if (isEnrolled) {
            val allLessons = chapters.flatMap { it.lessons }
            (allLessons.firstOrNull { it.isCompleted != true } ?: allLessons.lastOrNull())?.title
        } else null,
        status = status
    )
}
