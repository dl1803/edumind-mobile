package com.edumind.app.ui.player

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsManifest
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.edumind.app.BuildConfig
import com.edumind.app.data.model.response.LessonDetail
import com.edumind.app.data.model.response.PlayerChapter
import com.edumind.app.data.model.response.QuizMarker
import com.edumind.app.data.model.response.toPlayerChapters
import com.edumind.app.data.remote.VideoUrlManager
import com.edumind.app.repository.CourseRepository
import com.edumind.app.repository.LessonAccessDeniedException
import com.edumind.app.repository.LessonNotFoundException
import com.edumind.app.repository.LessonRepository
import com.edumind.app.repository.ProgressRepository
import com.edumind.app.repository.QuizRepository
import com.edumind.app.repository.VideoProcessingException
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.Constants
import com.edumind.app.util.quiz.QuizTriggerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

private const val TAG = "PlayerViewModel"
private const val KEY_IS_FULLSCREEN = "is_fullscreen"
private const val MAX_RENEW_ATTEMPTS = 2
private const val THEORY_REWIND_FALLBACK_MS = 20_000L
private val URL_REJECTED_STATUS_CODES = setOf(401, 403, 410)

sealed interface LessonLoadState {
    data object Loading : LessonLoadState
    data class Ready(val lesson: LessonDetail) : LessonLoadState
    data class Forbidden(val message: String) : LessonLoadState
    data class Processing(val message: String) : LessonLoadState
    data class Error(val message: String) : LessonLoadState
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val savedStateHandle: SavedStateHandle,
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val courseRepository: CourseRepository,
    private val videoUrlManager: VideoUrlManager,
    private val quizRepository: QuizRepository
) : ViewModel() {

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(context))
        .build()

    private val _uiState = MutableStateFlow(PocPlayerState())
    val uiState: StateFlow<PocPlayerState> = _uiState.asStateFlow()

    private val _loadState = MutableStateFlow<LessonLoadState>(LessonLoadState.Loading)
    val loadState: StateFlow<LessonLoadState> = _loadState.asStateFlow()

    private val _availableQualities = MutableStateFlow<List<QualityOption>>(emptyList())
    val availableQualities: StateFlow<List<QualityOption>> = _availableQualities.asStateFlow()

    private val _selectedQuality = MutableStateFlow<QualityOption?>(null)
    val selectedQuality: StateFlow<QualityOption?> = _selectedQuality.asStateFlow()

    private val _resumePromptPositionMs = MutableStateFlow<Long?>(null)
    val resumePromptPositionMs: StateFlow<Long?> = _resumePromptPositionMs.asStateFlow()

    private val _chapters = MutableStateFlow<List<PlayerChapter>>(emptyList())
    val chapters: StateFlow<List<PlayerChapter>> = _chapters.asStateFlow()

    private val _courseLessons = MutableStateFlow<List<PlayerChapter>>(emptyList())
    val courseLessons: StateFlow<List<PlayerChapter>> = _courseLessons.asStateFlow()

    private val _summaryChapters = MutableStateFlow<List<PlayerChapter>>(emptyList())
    val summaryChapters: StateFlow<List<PlayerChapter>> = _summaryChapters.asStateFlow()

    private val _currentChapterIndex = MutableStateFlow<Int>(0)
    val currentChapterIndex: StateFlow<Int> = _currentChapterIndex.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val quizTriggerManager = QuizTriggerManager()

    private val _quizEvent = MutableSharedFlow<QuizMarker>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val quizEvent: SharedFlow<QuizMarker> = _quizEvent.asSharedFlow()

    val isFullscreen: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_IS_FULLSCREEN, false)

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private var tickerJob: Job? = null
    private var controlsTimeoutJob: Job? = null
    private var currentLessonId: String? = null
    private var currentStreamUrl: String? = null
    private var knownDurationMs: Long = 0L
    private var pendingSeekPositionMs: Long? = null
    private var renewJob: Job? = null
    private var renewAttempts = 0

    init {
        setupPlayerListener()
        setupNetworkListener(context)
        val navLessonId = savedStateHandle.get<String>(Screen.ARG_LESSON_ID)
        currentLessonId = navLessonId
        if (!navLessonId.isNullOrBlank()) {
            fetchLesson(navLessonId)
        } else if (BuildConfig.DEBUG) {
            // Tuyến dự phòng debug / preview
            load(Constants.SAMPLE_HLS_URL)
            _chapters.value = listOf(
                PlayerChapter("sample_0", "1. Giới thiệu tổng quan bài học", 0L, "00:00", "sample", true, groupTitle = "Phân đoạn bài hiện tại"),
                PlayerChapter("sample_1", "2. Quy tắc khai báo biến chuẩn PEP 8", 135_000L, "02:15", "sample", groupTitle = "Phân đoạn bài hiện tại"),
                PlayerChapter("sample_2", "3. Kiểu số nguyên int & số thực float", 255_000L, "04:15", "sample", groupTitle = "Phân đoạn bài hiện tại"),
                PlayerChapter("sample_3", "4. Chuỗi ký tự (str) & Kiểu Logic (bool)", 380_000L, "06:20", "sample", groupTitle = "Phân đoạn bài hiện tại")
            )
            updateCurrentChapterIndex(0L)
        } else {
            _loadState.value = LessonLoadState.Error("Không tìm thấy mã bài giảng.")
        }
    }

    private fun setupNetworkListener(context: Context) {
        connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModelScope.launch(Dispatchers.Main) {
                    progressRepository.syncPending()
                    if ((exoPlayer.playerError != null || exoPlayer.playbackState == Player.STATE_IDLE) && renewJob?.isActive != true) {
                        delay(300)
                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Network restored, auto recovering ExoPlayer...")
                        }
                        retryPlayback(autoPlay = exoPlayer.playWhenReady)
                    }
                }
            }
        }
        try {
            networkCallback?.let { connectivityManager?.registerDefaultNetworkCallback(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Cannot register network callback: ${e.message}")
        }
    }

    fun fetchLesson(lessonId: String) {
        renewJob?.cancel()
        renewAttempts = 0
        viewModelScope.launch {
            _loadState.value = LessonLoadState.Loading
            lessonRepository.getLessonDetail(lessonId).fold(
                onSuccess = { lesson ->
                    videoUrlManager.getPlaybackUrl(lesson.id).fold(
                        onSuccess = { playbackInfo -> startLesson(lesson, playbackInfo.hlsUrl) },
                        onFailure = { error -> _loadState.value = loadFailureState(error) }
                    )
                },
                onFailure = { error -> _loadState.value = loadFailureState(error) }
            )
        }
    }

    private fun loadFailureState(error: Throwable): LessonLoadState = when (error) {
        is LessonAccessDeniedException ->
            LessonLoadState.Forbidden(error.message ?: "Chưa đăng ký khóa học")
        is VideoProcessingException ->
            LessonLoadState.Processing(error.message ?: "Video đang xử lý")
        is LessonNotFoundException ->
            LessonLoadState.Error(error.message ?: "Bài giảng không tồn tại")
        else -> LessonLoadState.Error(error.localizedMessage ?: "Lỗi tải bài giảng")
    }

    private suspend fun startLesson(lesson: LessonDetail, streamUrl: String) {
        knownDurationMs = lesson.durationMs.coerceAtLeast(0L)
        pendingSeekPositionMs = null
        _loadState.value = LessonLoadState.Ready(lesson)
        _uiState.update {
            it.copy(
                title = lesson.title,
                description = lesson.description.orEmpty(),
                durationMs = knownDurationMs
            )
        }

        load(streamUrl)

        val localPosition = progressRepository.getPlaybackPosition(lesson.id)
        val serverPositionMs = lesson.lastPositionMs

        // Ưu tiên bản ghi chưa đồng bộ của máy hiện tại, hoặc mốc lớn nhất giữa server và local
        val candidatePositionMs = if (localPosition != null && !localPosition.synced && localPosition.positionMs > 0L) {
            localPosition.positionMs
        } else {
            maxOf(localPosition?.positionMs ?: 0L, serverPositionMs)
        }

        val totalDurationMs = lesson.durationMs
        val isCompleted = localPosition?.completed == true || (totalDurationMs > 0L && candidatePositionMs >= totalDurationMs * 0.9f)
        val isNearStart = candidatePositionMs <= 5_000L
        val isNearEnd = totalDurationMs > 0L && (totalDurationMs - candidatePositionMs <= 10_000L)

        if (!isCompleted && !isNearStart && !isNearEnd) {
            exoPlayer.pause()
            _resumePromptPositionMs.value = candidatePositionMs
        } else {
            _resumePromptPositionMs.value = null
            if (candidatePositionMs > 0L && !isCompleted) {
                seekTo(candidatePositionMs)
            }
            exoPlayer.play()
        }

        viewModelScope.launch {
            quizRepository.getLessonQuizMarkers(lesson.id).onSuccess { markers ->
                if (currentLessonId == lesson.id) {
                    quizTriggerManager.load(markers)
                }
            }
        }

        // Nạp danh sách phân đoạn mốc thời gian của bài hiện tại và cấu trúc bài học trong khóa
        if (lesson.chapters.isNotEmpty()) {
            val videoChapters = lesson.chapters.toPlayerChapters(
                currentLessonId = lesson.id,
                maxDurationMs = lesson.durationMs
            )
            _chapters.value = videoChapters
            if (videoChapters.isEmpty()) {
                _currentChapterIndex.value = 0
            } else {
                val initialPosMs = pendingSeekPositionMs
                    ?: exoPlayer.currentPosition.takeIf { it > 0L }
                    ?: _uiState.value.positionMs.coerceAtLeast(0L)
                updateCurrentChapterIndex(initialPosMs)
            }
        } else {
            _chapters.value = emptyList()
            _currentChapterIndex.value = 0
        }
        if (lesson.courseId.isNotBlank()) {
            viewModelScope.launch {
                courseRepository.getCourseDetail(lesson.courseId).onSuccess { courseDetail ->
                    if (currentLessonId == lesson.id) {
                        _courseLessons.value = courseDetail.sections.toPlayerChapters(lesson.id)
                        _summaryChapters.value = courseDetail.sections.map { section ->
                            PlayerChapter(
                                id = section.id,
                                title = section.title,
                                startMs = null,
                                durationText = section.durationSummary,
                                lessonId = lesson.id,
                                isCurrent = section.id == lesson.chapterId
                            )
                        }
                    }
                }
            }
        } else {
            _courseLessons.value = emptyList()
            _summaryChapters.value = emptyList()
        }
    }

    fun confirmResume() {
        val targetMs = _resumePromptPositionMs.value ?: 0L
        seekTo(targetMs)
        exoPlayer.play()
        _resumePromptPositionMs.value = null
    }

    fun restartFromBeginning() {
        pendingSeekPositionMs = null
        seekTo(0L)
        exoPlayer.play()
        _resumePromptPositionMs.value = null
    }

    fun setQuality(option: QualityOption?) {
        _selectedQuality.value = option
        val parametersBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (option == null) {
            exoPlayer.trackSelectionParameters = parametersBuilder
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .build()
        } else {
            val override = TrackSelectionOverride(
                option.trackGroup,
                listOf(option.trackIndex)
            )
            exoPlayer.trackSelectionParameters = parametersBuilder
                .setOverrideForType(override)
                .build()
        }
    }

    fun saveCurrentProgress(completed: Boolean = false) {
        val lessonId = currentLessonId ?: return
        val pos = exoPlayer.currentPosition
        val dur = exoPlayer.duration
        if (dur > 0L && pos >= 0L) {
            viewModelScope.launch {
                progressRepository.saveProgress(
                    lessonId = lessonId,
                    positionMs = pos,
                    totalDurationMs = dur,
                    completed = completed
                ).onSuccess { percent ->
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Progress saved successfully: $percent% (pos: ${pos}ms / ${dur}ms)")
                    }
                }.onFailure { e ->
                    Log.e(TAG, "Failed to save progress: ${e.message}")
                }
            }
        }
    }

    fun retry() {
        currentLessonId?.let { fetchLesson(it) }
    }

    private fun setupPlayerListener() {
        exoPlayer.addListener(object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                val options = mutableListOf<QualityOption>()
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_VIDEO) {
                        val mediaTrackGroup = group.mediaTrackGroup
                        for (i in 0 until mediaTrackGroup.length) {
                            if (group.isTrackSupported(i)) {
                                val format = mediaTrackGroup.getFormat(i)
                                if (format.height > 0) {
                                    options.add(
                                        QualityOption(
                                            height = format.height,
                                            bitrate = format.bitrate,
                                            trackGroup = mediaTrackGroup,
                                            trackIndex = i
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                val distinctOptions = options
                    .groupBy { it.height }
                    .map { it.value.maxByOrNull { opt -> opt.bitrate } ?: it.value.first() }
                    .sortedByDescending { it.height }

                _availableQualities.value = if (distinctOptions.size >= 2) distinctOptions else emptyList()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startPositionTicker()
                    scheduleControlsAutoHide()
                } else {
                    stopPositionTicker()
                    saveCurrentProgress()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val isBuffering = playbackState == Player.STATE_BUFFERING
                val isHls = exoPlayer.currentManifest is HlsManifest

                val resolvedDuration = exoPlayer.duration.takeIf { it > 0L }
                    ?.also { knownDurationMs = it }
                    ?: knownDurationMs

                if (playbackState == Player.STATE_READY) {
                    renewAttempts = 0
                    val pendingSeek = pendingSeekPositionMs
                    if (pendingSeek != null) {
                        val safeTarget = if (resolvedDuration > 0L) {
                            pendingSeek.coerceIn(0L, resolvedDuration)
                        } else {
                            pendingSeek.coerceAtLeast(0L)
                        }
                        pendingSeekPositionMs = null
                        exoPlayer.seekTo(safeTarget)
                    }
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "ExoPlayer READY - HlsManifest: $isHls, duration: ${exoPlayer.duration}ms")
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    saveCurrentProgress(completed = true)
                }

                _uiState.update {
                    it.copy(
                        playbackState = playbackState,
                        isBuffering = isBuffering,
                        positionMs = pendingSeekPositionMs ?: it.positionMs,
                        durationMs = resolvedDuration,
                        isHlsManifest = isHls,
                        error = if (playbackState == Player.STATE_READY) null else it.error
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "ExoPlayer Error: ${error.errorCodeName} - ${error.message}", error)
                val httpStatus = error.httpStatusCode()
                when {
                    error.isNetworkError() -> publishPlaybackError(PlayerErrorType.NETWORK)
                    httpStatus != null && httpStatus in URL_REJECTED_STATUS_CODES -> renewPlaybackUrl()
                    else -> publishPlaybackError(PlayerErrorType.UNKNOWN)
                }
            }
        })
    }

    fun load(url: String) {
        currentStreamUrl = url
        val mediaItem = MediaItem.fromUri(url)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        _uiState.update { it.copy(error = null) }
    }

    fun retryPlayback(autoPlay: Boolean = true) {
        if (renewJob?.isActive == true) return
        val targetPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val url = currentStreamUrl
        if (url != null) {
            val mediaItem = MediaItem.fromUri(url)
            exoPlayer.setMediaItem(mediaItem, targetPos)
            exoPlayer.prepare()
            if (autoPlay) {
                exoPlayer.play()
            }
        } else {
            exoPlayer.prepare()
            if (targetPos > 0L) {
                exoPlayer.seekTo(targetPos)
            }
            if (autoPlay) {
                exoPlayer.play()
            }
        }
        _uiState.update { it.copy(error = null) }
    }

    fun retryAfterError() {
        val type = _uiState.value.error
        renewAttempts = 0
        _uiState.update { it.copy(error = null) }
        if (type == PlayerErrorType.URL_EXPIRED) {
            renewPlaybackUrl()
        } else {
            retryPlayback(autoPlay = true)
        }
    }

    private fun renewPlaybackUrl() {
        val lessonId = currentLessonId
        if (lessonId == null) {
            publishPlaybackError(PlayerErrorType.UNKNOWN)
            return
        }
        if (renewAttempts >= MAX_RENEW_ATTEMPTS) {
            publishPlaybackError(PlayerErrorType.URL_EXPIRED)
            return
        }
        renewAttempts++
        renewJob?.cancel()
        _uiState.update { it.copy(isBuffering = true) }
        renewJob = viewModelScope.launch {
            videoUrlManager.renew(lessonId).fold(
                onSuccess = { playbackInfo ->
                    currentStreamUrl = playbackInfo.hlsUrl
                    retryPlayback(autoPlay = true)
                },
                onFailure = { error -> publishPlaybackError(renewFailureType(error)) }
            )
        }
    }

    private fun publishPlaybackError(type: PlayerErrorType) {
        _uiState.update { it.copy(error = type, isBuffering = false) }
    }

    private fun renewFailureType(error: Throwable): PlayerErrorType = when {
        error is LessonAccessDeniedException -> PlayerErrorType.NOT_ENROLLED
        error is IOException || error.cause is IOException -> PlayerErrorType.NETWORK
        else -> PlayerErrorType.UNKNOWN
    }

    private fun PlaybackException.isNetworkError(): Boolean =
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            (cause is IOException && cause !is HttpDataSource.InvalidResponseCodeException)

    private fun PlaybackException.httpStatusCode(): Int? {
        var cause: Throwable? = this
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) return cause.responseCode
            cause = cause.cause
        }
        return null
    }

    fun togglePlayPause() {
        if (renewJob?.isActive == true) return
        if (exoPlayer.playerError != null || exoPlayer.playbackState == Player.STATE_IDLE) {
            retryPlayback(autoPlay = true)
        } else if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
        scheduleControlsAutoHide()
    }

    fun pause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
        saveCurrentProgress()
    }

    fun seekTo(positionMs: Long) {
        val duration = exoPlayer.duration.takeIf { it > 0L }
            ?.also { knownDurationMs = it }
            ?: _uiState.value.durationMs.takeIf { it > 0L }
            ?: knownDurationMs
        val clamped = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        val isPreparing = exoPlayer.playbackState != Player.STATE_READY && exoPlayer.duration <= 0L
        if (exoPlayer.playerError != null || exoPlayer.playbackState == Player.STATE_IDLE) {
            val url = currentStreamUrl
            if (url != null) {
                pendingSeekPositionMs = clamped
                val mediaItem = MediaItem.fromUri(url)
                exoPlayer.setMediaItem(mediaItem, clamped)
                exoPlayer.prepare()
            }
        } else if (isPreparing) {
            pendingSeekPositionMs = clamped
            exoPlayer.seekTo(clamped)
        } else {
            pendingSeekPositionMs = null
            exoPlayer.seekTo(clamped)
        }
        _uiState.update {
            it.copy(
                positionMs = clamped,
                durationMs = if (duration > 0L) duration else it.durationMs,
                error = null
            )
        }
        updateCurrentChapterIndex(clamped)
        scheduleControlsAutoHide()
        saveCurrentProgress()
    }

    fun seekAndPlay(positionMs: Long) {
        seekTo(positionMs)
        exoPlayer.play()
    }

    fun seekRelative(offsetMs: Long) {
        val basePos = pendingSeekPositionMs
            ?: exoPlayer.currentPosition.takeIf { it > 0L }
            ?: _uiState.value.positionMs
        seekTo(basePos + offsetMs)
    }

    fun rewindToTheory(theoryTimestampSec: Float?) {
        val basePos = pendingSeekPositionMs
            ?: exoPlayer.currentPosition.takeIf { it > 0L }
            ?: _uiState.value.positionMs
        if (theoryTimestampSec != null && theoryTimestampSec.isFinite() && theoryTimestampSec >= 0f) {
            val rawTargetMs = theoryTimestampSec.toDouble() * 1000.0
            val targetMs = if (rawTargetMs >= Long.MAX_VALUE.toDouble()) Long.MAX_VALUE else rawTargetMs.toLong()
            if (targetMs == 0L || (basePos > 0L && targetMs < basePos)) {
                seekTo(targetMs)
                return
            }
        }
        val currentChapterStartMs = _chapters.value
            .asSequence()
            .filter { it.isTimestampMarker }
            .mapNotNull { it.startMs }
            .filter { it <= basePos }
            .maxOrNull()
            ?: 0L
        val fallbackTargetMs = maxOf(
            currentChapterStartMs,
            (basePos - THEORY_REWIND_FALLBACK_MS).coerceAtLeast(0L)
        )
        seekTo(fallbackTargetMs)
    }

    fun toggleControlsVisibility() {
        val nextVisible = !_uiState.value.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = nextVisible) }
        if (nextVisible && _uiState.value.isPlaying) {
            scheduleControlsAutoHide()
        }
    }

    private fun scheduleControlsAutoHide() {
        controlsTimeoutJob?.cancel()
        controlsTimeoutJob = viewModelScope.launch {
            delay(4000)
            _uiState.update { it.copy(isControlsVisible = false) }
        }
    }

    fun onChapterSelected(chapter: PlayerChapter) {
        if (chapter.isTimestampMarker) {
            val targetMs = chapter.startMs ?: 0L
            seekTo(targetMs)
            exoPlayer.play()
        } else {
            if (chapter.isLocked) {
                _userMessage.value = "Bài học có tính phí. Vui lòng đăng ký khóa học để học tiếp."
                return
            }
            openLesson(chapter.lessonId)
        }
    }

    fun openLesson(newLessonId: String) {
        if (newLessonId == currentLessonId) return
        saveCurrentProgress()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        quizTriggerManager.reset()
        currentLessonId = newLessonId
        currentStreamUrl = null
        knownDurationMs = 0L
        pendingSeekPositionMs = null
        _chapters.value = emptyList()
        _currentChapterIndex.value = 0
        _courseLessons.update { list -> list.map { it.copy(isCurrent = false) } }
        _resumePromptPositionMs.value = null
        _uiState.update { it.copy(positionMs = 0L, durationMs = 0L, error = null) }
        fetchLesson(newLessonId)
    }

    fun onQuizClosed(quizId: String, answered: Boolean) {
        if (answered) {
            quizTriggerManager.markAnswered(quizId)
        } else {
            quizTriggerManager.markSkipped(quizId)
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun toggleFullscreen() {
        val current = savedStateHandle.get<Boolean>(KEY_IS_FULLSCREEN) ?: false
        savedStateHandle[KEY_IS_FULLSCREEN] = !current
    }

    fun exitFullscreen() {
        savedStateHandle[KEY_IS_FULLSCREEN] = false
    }

    private fun updateCurrentChapterIndex(positionMs: Long) {
        val chapterList = _chapters.value
        if (chapterList.isEmpty()) return

        val newIndex = if (chapterList.firstOrNull()?.isTimestampMarker == true) {
            val idx = chapterList.indexOfLast { it.startMs != null && it.startMs <= positionMs }
            if (idx >= 0) idx else 0
        } else {
            val idx = chapterList.indexOfFirst { it.lessonId == currentLessonId }
            if (idx >= 0) idx else 0
        }

        val needsFlagSync = chapterList.indices.any { i -> chapterList[i].isCurrent != (i == newIndex) }
        if (_currentChapterIndex.value != newIndex) {
            _currentChapterIndex.value = newIndex
        }
        if (needsFlagSync) {
            _chapters.update { list ->
                list.mapIndexed { i, ch -> ch.copy(isCurrent = i == newIndex) }
            }
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                val rawPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val pendingSeek = pendingSeekPositionMs
                val currentPos = if (pendingSeek != null) {
                    if (exoPlayer.playbackState == Player.STATE_READY && kotlin.math.abs(rawPos - pendingSeek) < 1_500L) {
                        pendingSeekPositionMs = null
                        rawPos
                    } else {
                        pendingSeek
                    }
                } else {
                    rawPos
                }
                val duration = exoPlayer.duration.takeIf { it > 0L }
                    ?.also { knownDurationMs = it }
                    ?: knownDurationMs
                _uiState.update {
                    it.copy(
                        positionMs = currentPos,
                        durationMs = duration
                    )
                }
                updateCurrentChapterIndex(currentPos)
                quizTriggerManager.onPositionChanged(currentPos)?.let { marker ->
                    _quizEvent.tryEmit(marker)
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Quiz trigger: ${marker.quizId} at ${currentPos}ms")
                    }
                }
                tickCount++
                if (tickCount % 75 == 0) { // Mỗi 15 giây lưu 1 lần (75 * 200ms = 15s)
                    saveCurrentProgress()
                }
                delay(200)
            }
        }
    }

    private fun stopPositionTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun onCleared() {
        val lessonId = currentLessonId
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        super.onCleared()
        if (!lessonId.isNullOrBlank() && dur > 0L) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
                progressRepository.saveProgress(lessonId, pos, dur, completed = false)
            }
        }
        stopPositionTicker()
        controlsTimeoutJob?.cancel()
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Cannot unregister network callback: ${e.message}")
        }
        exoPlayer.release()
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "ExoPlayer instance has been safely released.")
        }
    }
}
