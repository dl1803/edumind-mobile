package com.edumind.app.ui.exercise

import androidx.lifecycle.SavedStateHandle
import com.edumind.app.data.model.response.ExerciseDto
import com.edumind.app.data.model.response.ExerciseQuestionDto
import com.edumind.app.data.model.response.ExerciseQuestionType
import com.edumind.app.data.model.response.ExerciseResultDto
import com.edumind.app.data.model.response.ExerciseSubmitStatus
import com.edumind.app.data.model.response.QuizOptionDto
import com.edumind.app.repository.ExerciseRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.ClockProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val exerciseRepository: ExerciseRepository = mockk()
    private lateinit var viewModel: ExerciseViewModel

    private val exercise = ExerciseDto(
        id = EXERCISE_ID,
        title = "Bài tập cuối bài",
        lessonId = "lesson-1",
        timeLimit = 600,
        passingScore = 70,
        maxAttempts = 3,
        attemptsUsed = 0,
        totalQuestions = 3,
        questions = listOf(
            ExerciseQuestionDto(
                id = "q1",
                type = ExerciseQuestionType.SINGLE_CHOICE,
                content = "Kiểu dữ liệu nào là bất biến trong Python?",
                options = options(),
                order = 1
            ),
            ExerciseQuestionDto(
                id = "q2",
                type = ExerciseQuestionType.MULTIPLE_CHOICE,
                content = "Chọn các kiểu dữ liệu có thể thay đổi sau khi tạo.",
                options = options(),
                order = 2
            ),
            ExerciseQuestionDto(
                id = "q3",
                type = ExerciseQuestionType.ESSAY,
                content = "Trình bày sự khác nhau giữa list và tuple.",
                options = null,
                order = 3
            )
        )
    )

    private val result = ExerciseResultDto(
        submissionId = "submission-1",
        score = 100f,
        passed = true,
        status = ExerciseSubmitStatus.GRADED,
        attemptsRemaining = 2
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { exerciseRepository.getExercise(EXERCISE_ID) } returns Result.success(exercise)
        coEvery { exerciseRepository.submitExercise(EXERCISE_ID, any()) } returns Result.success(result)
        viewModel = ExerciseViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_EXERCISE_ID to EXERCISE_ID)),
            exerciseRepository = exerciseRepository,
            clockProvider = ClockProvider { BASE_MILLIS + testDispatcher.scheduler.currentTime },
            resultStore = ExerciseResultStore()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun options() = listOf("A", "B", "C", "D").map {
        QuizOptionDto(key = it, content = "Phương án $it")
    }

    private fun TestScope.startAttempt() {
        advanceUntilIdle()
        viewModel.start()
        runCurrent()
    }

    private fun TestScope.advanceClock(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private fun inProgress(): ExerciseUiState.InProgress =
        viewModel.uiState.value as ExerciseUiState.InProgress

    private fun currentTimerLevel(): ExerciseTimerLevel =
        exerciseTimerLevel(checkNotNull(viewModel.remainingSeconds.value))

    @Test
    fun timer_countsDownFromExpiresAt() = runTest(testDispatcher) {
        startAttempt()
        assertEquals(600, viewModel.remainingSeconds.value)

        advanceClock(1_000L)
        assertEquals(599, viewModel.remainingSeconds.value)

        advanceClock(59_000L)
        assertEquals(540, viewModel.remainingSeconds.value)
    }

    @Test
    fun timer_levelChangesAtFiveMinutesAndOneMinute() = runTest(testDispatcher) {
        startAttempt()
        assertEquals(ExerciseTimerLevel.Normal, currentTimerLevel())

        advanceClock(299_000L)
        assertEquals(301, viewModel.remainingSeconds.value)
        assertEquals(ExerciseTimerLevel.Normal, currentTimerLevel())

        advanceClock(1_000L)
        assertEquals(300, viewModel.remainingSeconds.value)
        assertEquals(ExerciseTimerLevel.Warning, currentTimerLevel())

        advanceClock(239_000L)
        assertEquals(61, viewModel.remainingSeconds.value)
        assertEquals(ExerciseTimerLevel.Warning, currentTimerLevel())

        advanceClock(1_000L)
        assertEquals(60, viewModel.remainingSeconds.value)
        assertEquals(ExerciseTimerLevel.Critical, currentTimerLevel())
    }

    @Test
    fun timeUp_submitsAutomaticallyExactlyOnce() = runTest(testDispatcher) {
        startAttempt()

        advanceClock(600_000L)
        advanceClock(10_000L)

        coVerify(exactly = 1) { exerciseRepository.submitExercise(EXERCISE_ID, any()) }
        val state = inProgress()
        assertTrue(state.isTimeUp)
        assertEquals(ExerciseSubmitPhase.Submitted(EXERCISE_ID, true), state.submitPhase)
        assertEquals(0, viewModel.remainingSeconds.value)
    }

    @Test
    fun submitTwice_sendsOnlyOneRequest() = runTest(testDispatcher) {
        startAttempt()

        viewModel.submit()
        viewModel.submit()
        runCurrent()

        coVerify(exactly = 1) { exerciseRepository.submitExercise(EXERCISE_ID, any()) }
        assertEquals(ExerciseSubmitPhase.Submitted(EXERCISE_ID, false), inProgress().submitPhase)
    }

    @Test
    fun goTo_keepsAnswersOfEveryQuestion() = runTest(testDispatcher) {
        startAttempt()

        viewModel.selectSingle("q1", "B")
        viewModel.goTo(1)
        viewModel.toggleMultiple("q2", "A")
        viewModel.toggleMultiple("q2", "C")
        viewModel.goTo(2)
        viewModel.updateEssay("q3", "Câu trả lời tự luận đủ dài")
        viewModel.goTo(0)

        val state = inProgress()
        assertEquals(0, state.currentIndex)
        assertEquals(setOf("B"), state.answers.getValue("q1").selectedKeys)
        assertEquals(setOf("A", "C"), state.answers.getValue("q2").selectedKeys)
        assertEquals("Câu trả lời tự luận đủ dài", state.answers.getValue("q3").essayText)
        assertEquals(3, state.answeredCount)
    }

    private companion object {
        const val EXERCISE_ID = "exercise-1"
        const val BASE_MILLIS = 1_800_000_000_000L
    }
}
