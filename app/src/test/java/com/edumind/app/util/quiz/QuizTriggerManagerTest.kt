package com.edumind.app.util.quiz

import com.edumind.app.data.model.response.QuizMarker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class QuizTriggerManagerTest {

    private val firstMarker = QuizMarker(quizId = "quiz-1", timestampSec = 1f, isAnswered = false)
    private val secondMarker = QuizMarker(quizId = "quiz-2", timestampSec = 3f, isAnswered = false)

    private lateinit var manager: QuizTriggerManager

    @Before
    fun setUp() {
        manager = QuizTriggerManager()
    }

    @Test
    fun crossingMarker_returnsQuizOnlyOnce() {
        manager.load(listOf(firstMarker))

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(500L))
        assertEquals(firstMarker, manager.onPositionChanged(1_000L))
        assertNull(manager.onPositionChanged(1_500L))
    }

    @Test
    fun seekingOverSeveralMarkers_returnsNullAndMarksThemSkipped() {
        manager.load(listOf(firstMarker, secondMarker))

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(5_000L))
        assertEquals(setOf("quiz-1", "quiz-2"), manager.skippedQuizIds)
    }

    @Test
    fun seekingBackBeforeAnswering_triggersMarkerAgain() {
        manager.load(listOf(firstMarker))

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(500L))
        assertEquals(firstMarker, manager.onPositionChanged(1_000L))
        assertNull(manager.onPositionChanged(500L))
        assertEquals(firstMarker, manager.onPositionChanged(1_000L))
    }

    @Test
    fun answeredMarker_isNeverTriggered() {
        manager.load(listOf(firstMarker))
        manager.markAnswered("quiz-1")

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(500L))
        assertNull(manager.onPositionChanged(1_000L))
    }

    @Test
    fun markerAnsweredBeforeLoading_isNeverTriggered() {
        manager.load(listOf(firstMarker.copy(isAnswered = true)))

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(500L))
        assertNull(manager.onPositionChanged(1_000L))
    }

    @Test
    fun answeredMarker_staysSilentAfterSeekingBack() {
        manager.load(listOf(firstMarker))

        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(500L))
        assertEquals(firstMarker, manager.onPositionChanged(1_000L))
        manager.markAnswered("quiz-1")

        assertNull(manager.onPositionChanged(500L))
        assertNull(manager.onPositionChanged(1_000L))
    }

    @Test
    fun markSkipped_addsUnansweredAndIgnoresAnswered() {
        manager.load(listOf(firstMarker, secondMarker))
        manager.markAnswered("quiz-2")

        manager.markSkipped("quiz-1")
        manager.markSkipped("quiz-2")

        assertEquals(setOf("quiz-1"), manager.skippedQuizIds)
    }

    @Test
    fun reset_clearsSkippedStateAndMarkers() {
        manager.load(listOf(firstMarker, secondMarker))
        manager.onPositionChanged(0L)
        manager.onPositionChanged(5_000L)
        manager.markAnswered("quiz-1")

        manager.reset()

        assertTrue(manager.skippedQuizIds.isEmpty())
        assertNull(manager.onPositionChanged(0L))
        assertNull(manager.onPositionChanged(1_000L))
        assertNull(manager.onPositionChanged(2_000L))
    }
}
