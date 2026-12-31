package com.edumind.app.data.model.response

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseDetailDtoTest {

    @Test
    fun stripHtmlTextRemovesParagraphTagsAndEntities() {
        assertEquals(
            "Khóa học kiểm thử thanh toán PayOS.",
            stripHtmlText("<p>Khóa học kiểm thử thanh toán PayOS.</p>")
        )
        assertEquals(
            "Dòng 1\nDòng 2 & 3",
            stripHtmlText("<p>Dòng 1<br/>Dòng 2 &amp; 3</p>")
        )
        assertEquals("", stripHtmlText("   "))
    }

    @Test
    fun toDomainStrictlyFollowsBackendLockedAndOmitsFakeDefaults() {
        val response = CourseDetailResponse(
            id = "c1",
            title = "Test",
            description = "<p>Mô tả thật.</p>",
            price = 2000L,
            totalLessons = 1,
            totalDuration = 0,
            isEnrolled = false,
            chapters = listOf(
                ChapterDto(
                    id = "ch1",
                    title = "Chương 1",
                    order = 0,
                    lessons = listOf(
                        LessonSummaryDto(
                            id = "l1",
                            title = "Bài 1",
                            order = 0,
                            duration = 0,
                            isLocked = true
                        ),
                        LessonSummaryDto(
                            id = "l2",
                            title = "Bài 2",
                            order = 1,
                            duration = 125,
                            isLocked = false
                        )
                    )
                )
            )
        )

        val domain = response.toDomain()

        assertEquals("Mô tả thật.", domain.description)
        assertEquals(0, domain.totalHours)
        assertTrue(domain.keyFeatures.isEmpty())
        assertTrue(domain.learningObjectives.isEmpty())
        assertTrue(domain.requirements.isEmpty())

        val first = domain.sections[0].lessons[0]
        val second = domain.sections[0].lessons[1]
        assertFalse(first.isFreePreview)
        assertEquals("", first.durationText)
        assertTrue(second.isFreePreview)
        assertEquals("02:05", second.durationText)
    }

    @Test
    fun toDomainKeepsVideoTypeWhenHasQuizAndRespectsIsTrialAllowed() {
        val response = CourseDetailResponse(
            id = "c2",
            title = "Quiz In Video",
            isEnrolled = false,
            chapters = listOf(
                ChapterDto(
                    id = "ch1",
                    title = "Chương 1",
                    lessons = listOf(
                        LessonSummaryDto(
                            id = "l1",
                            title = "Video có quiz",
                            duration = 300,
                            isLocked = false,
                            isTrialAllowed = false,
                            hasQuiz = true
                        ),
                        LessonSummaryDto(
                            id = "l2",
                            title = "Bài học thử",
                            duration = 120,
                            isLocked = false,
                            isTrialAllowed = true,
                            hasQuiz = false
                        )
                    )
                )
            )
        )

        val domain = response.toDomain()
        val first = domain.sections[0].lessons[0]
        val second = domain.sections[0].lessons[1]

        assertEquals(LessonType.VIDEO, first.type)
        assertFalse(first.isFreePreview)
        assertTrue(second.isFreePreview)
    }
}
