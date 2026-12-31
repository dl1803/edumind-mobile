package com.edumind.app.ui.player

import android.content.Context
import android.net.Uri
import android.os.Looper
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.CourseLesson
import com.edumind.app.data.model.response.CourseSection
import com.edumind.app.data.model.response.LessonDetail
import com.edumind.app.data.model.response.LessonType
import com.edumind.app.data.model.response.PlayerChapter
import com.edumind.app.data.model.response.VideoChapter
import com.edumind.app.data.model.response.VideoPlaybackInfo
import com.edumind.app.data.model.response.toPlayerChapters
import com.edumind.app.data.remote.VideoUrlManager
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.LessonRepository
import com.edumind.app.repository.ProgressRepository
import com.edumind.app.repository.QuizRepository
import com.edumind.app.ui.navigation.Screen
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkConstructor
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import io.mockk.Runs
import io.mockk.just
import io.mockk.slot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Method

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    private val context: Context = mockk(relaxed = true)
    private val lessonRepository: LessonRepository = mockk(relaxed = true)
    private val progressRepository: ProgressRepository = mockk(relaxed = true)
    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val videoUrlManager: VideoUrlManager = mockk()
    private val quizRepository: QuizRepository = mockk()
    private val mockExoPlayer: ExoPlayer = mockk(relaxed = true)

    private val testDispatcher = StandardTestDispatcher()

    private val sampleLessonId = "lesson_01"
    private val sampleCourseId = "course_python_01"

    private val sampleVideoChapters = listOf(
        VideoChapter(title = "1. Giới thiệu tổng quan", startTimeSec = 0f),
        VideoChapter(title = "2. Khái niệm biến và kiểu dữ liệu", startTimeSec = 135f), // 02:15 = 135_000L
        VideoChapter(title = "3. Kiểu số nguyên int & float", startTimeSec = 255f),     // 04:15 = 255_000L
        VideoChapter(title = "4. Chuỗi ký tự (str) & Logic (bool)", startTimeSec = 380f) // 06:20 = 380_000L
    )

    private val sampleLessonDetail = LessonDetail(
        id = sampleLessonId,
        title = "Bài 01: Nhập môn Python",
        description = "Mô tả bài học",
        courseId = sampleCourseId,
        chapterId = "chap_01",
        hlsStreamUrl = "https://example.com/video.m3u8",
        durationSec = 600,
        lastPositionSec = 0f,
        transcript = emptyList(),
        chapters = sampleVideoChapters,
        quizMarkers = emptyList(),
        nextLessonId = "lesson_02",
        prevLessonId = null
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        mockkStatic(Looper::class)
        val mockLooper = mockk<Looper>(relaxed = true)
        every { Looper.myLooper() } returns mockLooper
        every { Looper.getMainLooper() } returns mockLooper

        mockkStatic(Uri::class)
        val mockUri = mockk<Uri>(relaxed = true)
        every { Uri.parse(any()) } returns mockUri

        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0

        mockkConstructor(ExoPlayer.Builder::class)
        every { anyConstructed<ExoPlayer.Builder>().setMediaSourceFactory(any()) } answers { self as ExoPlayer.Builder }
        every { anyConstructed<ExoPlayer.Builder>().build() } returns mockExoPlayer

        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.duration } returns 600_000L
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.playerError } returns null

        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(sampleLessonDetail)
        val courseDetail = mockk<CourseDetail> {
            every { sections } returns emptyList()
        }
        coEvery { courseRepository.getCourseDetail(sampleCourseId) } returns Result.success(courseDetail)
        coEvery { videoUrlManager.getPlaybackUrl(any()) } returns Result.success(
            VideoPlaybackInfo(
                lessonId = sampleLessonId,
                hlsUrl = sampleLessonDetail.hlsStreamUrl,
                expiresAt = Long.MAX_VALUE
            )
        )
        coEvery { progressRepository.getPlaybackPosition(any()) } returns null
        coEvery { quizRepository.getLessonQuizMarkers(any()) } returns Result.success(emptyList())
        coEvery { progressRepository.saveProgress(any(), any(), any(), any()) } returns Result.success(10f)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic(Looper::class)
        unmockkConstructor(ExoPlayer.Builder::class)
        unmockkStatic(Uri::class)
        unmockkStatic(Log::class)
    }

    private fun callUpdateCurrentChapterIndex(viewModel: PlayerViewModel, positionMs: Long) {
        val method: Method = PlayerViewModel::class.java.getDeclaredMethod("updateCurrentChapterIndex", Long::class.java)
        method.isAccessible = true
        method.invoke(viewModel, positionMs)
    }

    @Test
    fun `init without lessonId loads sample fallback chapters`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )

        val chapters = viewModel.chapters.value
        assertEquals(4, chapters.size)
        assertEquals(0, viewModel.currentChapterIndex.value)
        assertEquals("1. Giới thiệu tổng quan bài học", chapters[0].title)
    }

    @Test
    fun `fetchLesson populates chapters and sets currentChapterIndex based on position`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )

        advanceUntilIdle()

        val chapters = viewModel.chapters.value
        assertEquals(4, chapters.size)
        assertEquals(0L, chapters[0].startMs)
        assertEquals(135_000L, chapters[1].startMs)
        assertEquals(255_000L, chapters[2].startMs)
        assertEquals(380_000L, chapters[3].startMs)
    }

    @Test
    fun `updateCurrentChapterIndex correctly selects chapter across time boundaries`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        // Mốc 150s (giữa 135s và 255s) -> Chapter 1
        callUpdateCurrentChapterIndex(viewModel, 150_000L)
        assertEquals(1, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[1].isCurrent)
        assertFalse(viewModel.chapters.value[0].isCurrent)

        // Mốc 260s (giữa 255s và 380s) -> Chapter 2
        callUpdateCurrentChapterIndex(viewModel, 260_000L)
        assertEquals(2, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[2].isCurrent)

        // Mốc 400s (sau 380s) -> Chapter 3
        callUpdateCurrentChapterIndex(viewModel, 400_000L)
        assertEquals(3, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[3].isCurrent)
    }

    @Test
    fun `onChapterSelected with timestamp marker seeks exoPlayer and starts playback`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        val targetChapter = viewModel.chapters.value[1] // Mốc 135_000L
        viewModel.onChapterSelected(targetChapter)

        verify { mockExoPlayer.seekTo(135_000L) }
        verify { mockExoPlayer.play() }
    }

    @Test
    fun `onChapterSelected with locked chapter emits user message and blocks seeking`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        val lockedChapter = PlayerChapter(
            id = "lesson_locked",
            title = "Bài học nâng cao có phí",
            startMs = null,
            durationText = "15:00",
            lessonId = "lesson_locked",
            isLocked = true
        )

        viewModel.onChapterSelected(lockedChapter)

        assertNotNull(viewModel.userMessage.value)
        assertTrue(viewModel.userMessage.value!!.contains("đăng ký khóa học"))
        verify(exactly = 0) { mockExoPlayer.seekTo(any()) }
    }

    @Test
    fun `onChapterSelected with unlocked different lesson saves progress and opens new lesson`() = runTest {
        val newLessonId = "lesson_02"
        val newLessonDetail = sampleLessonDetail.copy(id = newLessonId, title = "Bài 02")
        coEvery { lessonRepository.getLessonDetail(newLessonId) } returns Result.success(newLessonDetail)

        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        val nextLessonChapter = PlayerChapter(
            id = newLessonId,
            title = "Bài 02: Cú pháp nâng cao",
            startMs = null,
            durationText = "20:00",
            lessonId = newLessonId,
            isLocked = false
        )

        viewModel.onChapterSelected(nextLessonChapter)
        advanceUntilIdle()

        coVerify { lessonRepository.getLessonDetail(newLessonId) }
    }

    @Test
    fun `clearUserMessage resets message state to null`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        val lockedChapter = PlayerChapter(
            id = "l_lock",
            title = "Khóa",
            startMs = null,
            durationText = "10p",
            lessonId = "l_lock",
            isLocked = true
        )
        viewModel.onChapterSelected(lockedChapter)
        assertNotNull(viewModel.userMessage.value)

        viewModel.clearUserMessage()
        assertNull(viewModel.userMessage.value)
    }

    @Test
    fun `VideoChapter toPlayerChapters mapper converts seconds to milliseconds accurately`() {
        val rawChapters = listOf(
            VideoChapter("Mở đầu", 0f),
            VideoChapter("Phần 1", 90.5f) // 90.5 * 1000 = 90500L
        )

        val playerChapters = rawChapters.toPlayerChapters(currentLessonId = "lesson_test")

        assertEquals(2, playerChapters.size)
        assertEquals(0L, playerChapters[0].startMs)
        assertEquals("00:00", playerChapters[0].durationText)
        assertEquals(90_500L, playerChapters[1].startMs)
        assertEquals("01:30", playerChapters[1].durationText)
        assertTrue(playerChapters[0].isTimestampMarker)
    }

    @Test
    fun `CourseSection toPlayerChapters mapper transforms curriculum tree to flattened chapters`() {
        val sections = listOf(
            CourseSection(
                id = "sec_1",
                title = "Chương 1",
                durationSummary = "2 bài",
                lessons = listOf(
                    CourseLesson("l1", "Bài 1", "10p", LessonType.VIDEO, isFreePreview = true, isCompleted = true, isLocked = false),
                    CourseLesson("l2", "Bài 2", "15p", LessonType.VIDEO, isFreePreview = false, isCompleted = false, isLocked = true)
                )
            )
        )

        val playerChapters = sections.toPlayerChapters(currentLessonId = "l1")

        assertEquals(2, playerChapters.size)
        assertEquals("l1", playerChapters[0].lessonId)
        assertTrue(playerChapters[0].isCurrent)
        assertTrue(playerChapters[0].isCompleted)
        assertFalse(playerChapters[0].isLocked)

        assertEquals("l2", playerChapters[1].lessonId)
        assertFalse(playerChapters[1].isCurrent)
        assertFalse(playerChapters[1].isCompleted)
        assertTrue(playerChapters[1].isLocked) // Vì không free preview và chưa hoàn thành
        assertFalse(playerChapters[1].isTimestampMarker)
    }

    @Test
    fun isFullscreen_defaultState_isFalse() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )

        assertFalse(viewModel.isFullscreen.value)
    }

    @Test
    fun toggleFullscreen_togglesStateCorrectly() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )

        viewModel.toggleFullscreen()
        assertTrue(viewModel.isFullscreen.value)

        viewModel.toggleFullscreen()
        assertFalse(viewModel.isFullscreen.value)
    }

    @Test
    fun exitFullscreen_setsStateToFalse() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle(
            mapOf(
                Screen.ARG_LESSON_ID to sampleLessonId,
                "is_fullscreen" to true
            )
        )
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )

        assertTrue(viewModel.isFullscreen.value)

        viewModel.exitFullscreen()
        assertFalse(viewModel.isFullscreen.value)
    }

    @Test
    fun `seekRelative before player ready uses known duration and accumulates offset`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(durationSec = 300, lastPositionSec = 0f)
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_BUFFERING
        every { mockExoPlayer.duration } returns androidx.media3.common.C.TIME_UNSET
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        assertEquals(300_000L, viewModel.uiState.value.durationMs)

        viewModel.seekRelative(10_000L)
        viewModel.seekRelative(10_000L)

        assertEquals(20_000L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(10_000L) }
        verify { mockExoPlayer.seekTo(20_000L) }
    }

    @Test
    fun `seekTo before duration ready does not clamp to zero and applies on STATE_READY`() = runTest(testDispatcher) {
        val listenerSlot = slot<Player.Listener>()
        every { mockExoPlayer.addListener(capture(listenerSlot)) } just Runs
        every { mockExoPlayer.playbackState } returns Player.STATE_BUFFERING
        every { mockExoPlayer.duration } returns androidx.media3.common.C.TIME_UNSET
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(durationSec = 0, lastPositionSec = 0f)
        )

        val savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId))
        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = savedStateHandle,
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.seekTo(45_000L)
        assertEquals(45_000L, viewModel.uiState.value.positionMs)

        every { mockExoPlayer.duration } returns 120_000L
        listenerSlot.captured.onPlaybackStateChanged(Player.STATE_READY)

        assertEquals(120_000L, viewModel.uiState.value.durationMs)
        assertEquals(45_000L, viewModel.uiState.value.positionMs)
        verify(atLeast = 2) { mockExoPlayer.seekTo(45_000L) }
    }

    @Test
    fun `VideoChapter toPlayerChapters filters invalid bounds and sorts ascending`() {
        val rawChapters = listOf(
            VideoChapter("Mốc cuối", 150f),
            VideoChapter("Mốc âm", -5f),
            VideoChapter("Mốc NaN", Float.NaN),
            VideoChapter("Mốc vượt thời lượng", 300f),
            VideoChapter("Mốc đúng thời lượng", 200f),
            VideoChapter("Mở đầu", 0f),
            VideoChapter("Giữa bài", 60.5f)
        )

        val playerChapters = rawChapters.toPlayerChapters(
            currentLessonId = "lesson_sort",
            maxDurationMs = 200_000L
        )

        assertEquals(3, playerChapters.size)
        assertEquals(0L, playerChapters[0].startMs)
        assertEquals("Mở đầu", playerChapters[0].title)
        assertEquals("lesson_sort_seg_0", playerChapters[0].id)
        assertEquals(60_500L, playerChapters[1].startMs)
        assertEquals("Giữa bài", playerChapters[1].title)
        assertEquals("lesson_sort_seg_1", playerChapters[1].id)
        assertEquals(150_000L, playerChapters[2].startMs)
        assertEquals("Mốc cuối", playerChapters[2].title)
        assertEquals("lesson_sort_seg_2", playerChapters[2].id)
    }

    @Test
    fun `rewindToTheory uses explicit timestamp when valid`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 150_000L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(42.5f)

        assertEquals(42_500L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(42_500L) }
    }

    @Test
    fun `rewindToTheory fallback clamps to current chapter start when within 20s`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 130_000L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(null)

        assertEquals(120_000L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(120_000L) }
    }

    @Test
    fun `rewindToTheory fallback rewinds 20s when safely inside current chapter`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 160_000L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(null)

        assertEquals(140_000L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(140_000L) }
    }

    @Test
    fun `VideoChapter toPlayerChapters drops Float MAX_VALUE and handles unknown duration`() {
        val rawChapters = listOf(
            VideoChapter("Tràn số", Float.MAX_VALUE),
            VideoChapter("Vô cực", Float.POSITIVE_INFINITY),
            VideoChapter("Phần 2", 90f),
            VideoChapter("Phần 1", -0.0f)
        )

        val playerChapters = rawChapters.toPlayerChapters(
            currentLessonId = "lesson_edge",
            maxDurationMs = 0L
        )

        assertEquals(2, playerChapters.size)
        assertEquals(0L, playerChapters[0].startMs)
        assertEquals("Phần 1", playerChapters[0].title)
        assertEquals(90_000L, playerChapters[1].startMs)
        assertEquals("Phần 2", playerChapters[1].title)
    }

    @Test
    fun `rewindToTheory rejects forward timestamp and falls back to chapter clamp`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 130_000L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(180f)

        assertEquals(120_000L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(120_000L) }
    }

    @Test
    fun `rewindToTheory fallback near start clamps to zero`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(VideoChapter("Mở đầu", 0f))
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 8_000L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(Float.NaN)

        assertEquals(0L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(0L) }
    }

    @Test
    fun `seekTo immediately updates currentChapterIndex and openLesson resets stale chapters`() = runTest(testDispatcher) {
        val nextLessonId = "lesson_02"
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 600,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f),
                    VideoChapter("Phần 3", 240f)
                )
            )
        )
        coEvery { videoUrlManager.getPlaybackUrl(nextLessonId) } returns Result.success(
            VideoPlaybackInfo(
                lessonId = nextLessonId,
                hlsUrl = "https://example.com/video2.m3u8",
                expiresAt = Long.MAX_VALUE
            )
        )
        coEvery { quizRepository.getLessonQuizMarkers(nextLessonId) } returns Result.success(emptyList())
        coEvery { lessonRepository.getLessonDetail(nextLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                id = nextLessonId,
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = emptyList()
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 600_000L
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.seekTo(250_000L)
        assertEquals(2, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[2].isCurrent)

        viewModel.openLesson(nextLessonId)
        advanceUntilIdle()

        assertTrue(viewModel.chapters.value.isEmpty())
        assertEquals(0, viewModel.currentChapterIndex.value)
    }

    @Test
    fun `initial load marks first chapter isCurrent even when currentChapterIndex starts at zero`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        assertEquals(0, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[0].isCurrent)
        assertFalse(viewModel.chapters.value[1].isCurrent)
    }

    @Test
    fun `rewindToTheory at position zero ignores positive timestamp and stays at zero`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 0f,
                chapters = listOf(VideoChapter("Mở đầu", 0f))
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_READY
        every { mockExoPlayer.duration } returns 300_000L
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        viewModel.rewindToTheory(100f)

        assertEquals(0L, viewModel.uiState.value.positionMs)
        verify { mockExoPlayer.seekTo(0L) }
    }

    @Test
    fun `startLesson highlights chapter matching pending seek when exoPlayer position is still zero`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 150f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 120f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_BUFFERING
        every { mockExoPlayer.duration } returns androidx.media3.common.C.TIME_UNSET
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        assertEquals(0, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[0].isCurrent)
    }

    @Test
    fun `startLesson highlights chapter matching lastPosition after auto-resume near start`() = runTest(testDispatcher) {
        coEvery { lessonRepository.getLessonDetail(sampleLessonId) } returns Result.success(
            sampleLessonDetail.copy(
                durationSec = 300,
                lastPositionSec = 3f,
                chapters = listOf(
                    VideoChapter("Mở đầu", 0f),
                    VideoChapter("Phần 2", 2f)
                )
            )
        )
        every { mockExoPlayer.playbackState } returns Player.STATE_BUFFERING
        every { mockExoPlayer.duration } returns androidx.media3.common.C.TIME_UNSET
        every { mockExoPlayer.currentPosition } returns 0L
        every { mockExoPlayer.playerError } returns null

        val viewModel = PlayerViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf(Screen.ARG_LESSON_ID to sampleLessonId)),
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            courseRepository = courseRepository,
            videoUrlManager = videoUrlManager,
            quizRepository = quizRepository
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.currentChapterIndex.value)
        assertTrue(viewModel.chapters.value[1].isCurrent)
        assertFalse(viewModel.chapters.value[0].isCurrent)
    }
}
