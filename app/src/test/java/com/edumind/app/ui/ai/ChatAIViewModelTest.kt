package com.edumind.app.ui.ai

import androidx.lifecycle.SavedStateHandle
import com.edumind.app.data.model.request.AiFeedback
import com.edumind.app.data.model.response.ChatAnswer
import com.edumind.app.data.model.response.ChatMessage
import com.edumind.app.data.model.response.ChatMessageStatus
import com.edumind.app.data.model.response.ChatRole
import com.edumind.app.repository.AIRepository
import com.edumind.app.repository.ChatHistoryLoadResult
import com.edumind.app.repository.ChatHistoryRepository
import com.edumind.app.repository.FakeAIRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.ClockProvider
import com.edumind.app.util.NetworkUtils
import com.edumind.app.util.ai.InMemoryPreferencesDataStore
import com.edumind.app.util.ai.QuotaTracker
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.IOException
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatAIViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val chatHistoryRepository: ChatHistoryRepository = mockk()
    private val networkUtils: NetworkUtils = mockk()
    private val quotaTracker = QuotaTracker(
        InMemoryPreferencesDataStore(),
        ClockProvider { CLOCK_MILLIS }
    )
    private lateinit var viewModel: ChatAIViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { networkUtils.isConnectedNow() } returns true
        every { networkUtils.isOnline } returns MutableStateFlow(true)
        coEvery { chatHistoryRepository.load(any()) } returns
            Result.success(ChatHistoryLoadResult(messages = emptyList()))
        coEvery { chatHistoryRepository.appendTurn(any(), any(), any()) } just Runs
        viewModel = ChatAIViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to LESSON_ID)),
            aiRepository = FakeAIRepository(),
            chatHistoryRepository = chatHistoryRepository,
            quotaTracker = quotaTracker,
            networkUtils = networkUtils
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.openChat() {
        viewModel.onOpen()
        advanceUntilIdle()
    }

    private fun sendQuestion(question: String) {
        viewModel.onInputChange(question)
        viewModel.onSend(videoPositionMs = VIDEO_POSITION_MS)
    }

    @Test
    fun sendQuestion_success_movesFromSendingToAnswered() = runTest(testDispatcher) {
        openChat()

        sendQuestion("Biến trong Python là gì?")

        val sending = viewModel.uiState.value
        assertTrue(sending.isTyping)
        assertEquals("", sending.input)
        assertEquals(1, sending.messages.size)
        assertEquals(ChatMessageStatus.SENDING, sending.messages.single().status)

        advanceUntilIdle()

        val done = viewModel.uiState.value
        assertFalse(done.isTyping)
        assertNull(done.error)
        assertEquals(2, done.messages.size)
        assertEquals(ChatRole.USER, done.messages[0].role)
        assertEquals(ChatMessageStatus.SENT, done.messages[0].status)
        assertEquals(ChatRole.AI, done.messages[1].role)
        assertFalse(done.messages[1].isOutOfScope)
        assertEquals(49, done.remaining)
        assertEquals(50, done.dailyLimit)
        coVerify(exactly = 1) { chatHistoryRepository.appendTurn(LESSON_ID, any(), any()) }
    }

    @Test
    fun sendQuestion_outOfScope_marksAiMessageAsOutOfScope() = runTest(testDispatcher) {
        openChat()

        sendQuestion("Hôm nay thời tiết thế nào, câu này ngoài phạm vi bài học?")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.messages.size)
        assertEquals(ChatRole.AI, state.messages.last().role)
        assertTrue(state.messages.last().isOutOfScope)
    }

    @Test
    fun sendQuestion_networkError_keepsQuestionWithErrorStatus() = runTest(testDispatcher) {
        val question = "Giải thích lỗi cú pháp trong Python"
        openChat()

        sendQuestion(question)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTyping)
        assertEquals("Không thể kết nối tới AI. Vui lòng kiểm tra mạng rồi thử lại.", state.error)
        assertEquals(1, state.messages.size)
        assertEquals(question, state.messages.single().text)
        assertEquals(ChatMessageStatus.ERROR, state.messages.single().status)
        assertEquals(50, state.remaining)
        coVerify(exactly = 0) { chatHistoryRepository.appendTurn(any(), any(), any()) }
    }

    @Test
    fun retry_afterNetworkError_resendsSameQuestion() = runTest(testDispatcher) {
        val question = "Giải thích lỗi cú pháp trong Python"
        openChat()
        sendQuestion(question)
        advanceUntilIdle()

        viewModel.onRetry(videoPositionMs = VIDEO_POSITION_MS)

        val retrying = viewModel.uiState.value
        assertTrue(retrying.isTyping)
        assertNull(retrying.error)
        assertEquals(1, retrying.messages.size)
        assertEquals(ChatMessageStatus.SENDING, retrying.messages.single().status)

        advanceUntilIdle()

        val failedAgain = viewModel.uiState.value
        assertEquals(1, failedAgain.messages.size)
        assertEquals(question, failedAgain.messages.single().text)
        assertEquals(ChatMessageStatus.ERROR, failedAgain.messages.single().status)
    }

    @Test
    fun retry_afterNetworkError_succeedsWhenNetworkRecovers() = runTest(testDispatcher) {
        val mockAiRepository: AIRepository = mockk()
        val answer = ChatAnswer(
            message = ChatMessage(
                id = "ai-retry-1",
                role = ChatRole.AI,
                text = "Biến trong Python dùng để gán giá trị."
            ),
            questionsRemaining = 49,
            dailyLimit = 50
        )
        coEvery { mockAiRepository.getSuggestedQuestions(LESSON_ID) } returns Result.success(emptyList())
        coEvery { mockAiRepository.ask(LESSON_ID, any(), any(), any()) } returnsMany listOf(
            Result.failure(IOException("Network error")),
            Result.success(answer)
        )
        val retryViewModel = ChatAIViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to LESSON_ID)),
            aiRepository = mockAiRepository,
            chatHistoryRepository = chatHistoryRepository,
            quotaTracker = QuotaTracker(InMemoryPreferencesDataStore(), ClockProvider { CLOCK_MILLIS }),
            networkUtils = networkUtils
        )
        retryViewModel.onOpen()
        advanceUntilIdle()

        val question = "Biến trong Python là gì?"
        retryViewModel.onInputChange(question)
        retryViewModel.onSend(videoPositionMs = VIDEO_POSITION_MS)
        advanceUntilIdle()
        assertEquals(ChatMessageStatus.ERROR, retryViewModel.uiState.value.messages.single().status)

        retryViewModel.onRetry(videoPositionMs = VIDEO_POSITION_MS)
        advanceUntilIdle()

        val recovered = retryViewModel.uiState.value
        assertNull(recovered.error)
        assertFalse(recovered.isTyping)
        assertEquals(2, recovered.messages.size)
        assertEquals(ChatMessageStatus.SENT, recovered.messages[0].status)
        assertEquals(ChatRole.AI, recovered.messages[1].role)
        assertEquals(49, recovered.remaining)
        coVerify(exactly = 1) { chatHistoryRepository.appendTurn(LESSON_ID, any(), answer.message) }
    }

    @Test
    fun exhaustedQuota_blocksSending() = runTest(testDispatcher) {
        quotaTracker.sync(remaining = 0)
        openChat()

        viewModel.onInputChange("Biến trong Python là gì?")

        val beforeSend = viewModel.uiState.value
        assertTrue(beforeSend.isQuotaExceeded)
        assertFalse(beforeSend.canSend)

        viewModel.onSend(videoPositionMs = VIDEO_POSITION_MS)
        advanceUntilIdle()

        val afterSend = viewModel.uiState.value
        assertTrue(afterSend.messages.isEmpty())
        assertFalse(afterSend.isTyping)
    }

    @Test
    fun serverQuotaExceeded_dropsQuestionAndLocksInput() = runTest(testDispatcher) {
        openChat()

        sendQuestion("Hôm nay mình hết lượt hỏi chưa?")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isQuotaExceeded)
        assertEquals(0, state.remaining)
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isTyping)
        assertNull(state.error)
        assertFalse(quotaTracker.canAsk())
    }

    @Test
    fun feedback_updatesStateForMessage() = runTest(testDispatcher) {
        openChat()

        viewModel.onFeedback("ai-message-1", AiFeedback.UP)
        advanceUntilIdle()
        assertEquals(AiFeedback.UP, viewModel.uiState.value.feedback["ai-message-1"])

        viewModel.onFeedback("ai-message-1", AiFeedback.DOWN)
        advanceUntilIdle()
        assertEquals(AiFeedback.DOWN, viewModel.uiState.value.feedback["ai-message-1"])
    }

    private companion object {
        const val LESSON_ID = "lesson-1"
        const val CLOCK_MILLIS = 1_800_000_000_000L
        const val VIDEO_POSITION_MS = 83_000L
    }
}
