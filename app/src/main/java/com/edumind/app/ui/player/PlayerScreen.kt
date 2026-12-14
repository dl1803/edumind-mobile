package com.edumind.app.ui.player

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.edumind.app.util.findActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.edumind.app.BuildConfig
import com.edumind.app.data.local.datastore.SubtitleFontSize
import com.edumind.app.data.model.response.PlayerChapter
import com.edumind.app.ui.player.subtitle.SubtitleOverlay
import com.edumind.app.ui.player.subtitle.SubtitleViewModel
import com.edumind.app.ui.player.subtitle.TranscriptPanel
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.ForceLightTheme
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.Primary600
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.ai.ChatAIScreen
import com.edumind.app.ui.ai.ChatAIViewModel
import com.edumind.app.ui.ai.summary.SummaryScreen
import com.edumind.app.ui.ai.summary.SummaryViewModel
import com.edumind.app.ui.player.notes.NoteEditorSheet
import com.edumind.app.ui.player.notes.NotesTab
import com.edumind.app.ui.player.notes.NotesViewModel
import com.edumind.app.ui.player.notes.NotesUiState
import com.edumind.app.ui.player.pip.PipHost
import com.edumind.app.ui.player.pip.PipPlayerController
import com.edumind.app.ui.quiz.QuizOverlay
import com.edumind.app.ui.quiz.QuizUiState
import com.edumind.app.ui.quiz.QuizViewModel
import com.edumind.app.ui.exercise.ExerciseEntryCard
import com.edumind.app.ui.exercise.ExerciseEntryViewModel
import kotlinx.coroutines.flow.MutableStateFlow

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    onBackClick: () -> Unit,
    onExerciseClick: (String) -> Unit = {},
    viewModel: PlayerViewModel = hiltViewModel(),
    notesViewModel: NotesViewModel = hiltViewModel(),
    subtitleViewModel: SubtitleViewModel = hiltViewModel(),
    chatViewModel: ChatAIViewModel = hiltViewModel(),
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    quizViewModel: QuizViewModel = hiltViewModel(),
    exerciseEntryViewModel: ExerciseEntryViewModel = hiltViewModel(),
    playbackDefaultsViewModel: PlaybackDefaultsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val loadState by viewModel.loadState.collectAsState()
    val availableQualities by viewModel.availableQualities.collectAsState()
    val selectedQuality by viewModel.selectedQuality.collectAsState()
    val resumePromptPositionMs by viewModel.resumePromptPositionMs.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val courseLessons by viewModel.courseLessons.collectAsState()
    val currentChapterIndex by viewModel.currentChapterIndex.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()
    val subtitleState by subtitleViewModel.uiState.collectAsState()
    val chatState by chatViewModel.uiState.collectAsState()
    val summaryState by summaryViewModel.uiState.collectAsState()
    val quizState by quizViewModel.uiState.collectAsState()
    val exerciseEntry by exerciseEntryViewModel.entry.collectAsState()
    val readyLesson = (loadState as? LessonLoadState.Ready)?.lesson
    val defaultQualityHeight by playbackDefaultsViewModel.defaultQualityHeight.collectAsState()
    LaunchedEffect(readyLesson?.id, availableQualities, defaultQualityHeight) {
        if (readyLesson != null) {
            playbackDefaultsViewModel.applyDefaultQuality(
                lessonId = readyLesson.id,
                options = availableQualities,
                selectedQuality = selectedQuality,
                setQuality = viewModel::setQuality
            )
        }
    }
    val currentLessonCompleted = remember(chapters, courseLessons, readyLesson) {
        (chapters + courseLessons).any { it.isCurrent && it.isCompleted } ||
            (readyLesson != null && readyLesson.durationMs > 0L &&
                readyLesson.lastPositionMs >= (readyLesson.durationMs * 0.9f).toLong())
    }
    val effectiveDurationMs = if (state.durationMs > 0L) {
        state.durationMs
    } else {
        readyLesson?.durationMs ?: 0L
    }
    val reachedNinetyPercent = effectiveDurationMs > 0L &&
        state.positionMs >= (effectiveDurationMs * 0.9f).toLong()
    var hasUnlockedExercise by rememberSaveable(readyLesson?.id) { mutableStateOf(false) }
    if (currentLessonCompleted || reachedNinetyPercent) {
        hasUnlockedExercise = true
    }
    val isExerciseLocked = !hasUnlockedExercise
    var isQualitySheetVisible by remember { mutableStateOf(false) }
    var isSubtitleSettingsVisible by remember { mutableStateOf(false) }
    var isChapterSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isChatVisible by rememberSaveable { mutableStateOf(false) }
    var isSummaryVisible by rememberSaveable { mutableStateOf(false) }
    var wasPlayingBeforeSheet by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val activity = remember(context) { context.findActivity() }
    val pipHost = activity as? PipHost
    val isPipAvailable = pipHost?.isPipSupported == true
    val pipModeFlow = remember(pipHost) { pipHost?.isInPipMode ?: MutableStateFlow(false) }
    val isInPipMode by pipModeFlow.collectAsState()

    LaunchedEffect(loadState) {
        quizViewModel.reset()
        if (loadState is LessonLoadState.Ready) {
            val lesson = (loadState as LessonLoadState.Ready).lesson
            notesViewModel.initLessonId(lesson.id)
            subtitleViewModel.initLessonId(lesson.id)
            chatViewModel.initLessonId(lesson.id)
            summaryViewModel.initLessonId(lesson.id)
            exerciseEntryViewModel.initLessonId(lesson.id)
        }
    }

    LaunchedEffect(isChatVisible, readyLesson?.id) {
        if (isChatVisible && readyLesson != null) {
            chatViewModel.onOpen()
        }
    }

    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserMessage()
        }
    }

    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val window = act.window
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    BackHandler(enabled = isFullscreen) {
        viewModel.exitFullscreen()
    }

    LaunchedEffect(viewModel, quizViewModel) {
        viewModel.quizEvent.collect { marker ->
            viewModel.pause()
            quizViewModel.onQuizTriggered(marker)
        }
    }

    LaunchedEffect(viewModel, quizViewModel) {
        quizViewModel.events.collect { event ->
            viewModel.onQuizClosed(event.quizId, event.answered)
            event.message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                viewModel.exoPlayer.play()
            }
        }
    }

    val isQuizVisible = quizState !is QuizUiState.Hidden
    LaunchedEffect(isQuizVisible, state.isPlaying) {
        if (isQuizVisible && state.isPlaying) {
            viewModel.exoPlayer.pause()
        }
    }

    LaunchedEffect(state.positionMs, isInPipMode) {
        if (!isInPipMode) {
            subtitleViewModel.onPositionChanged(state.positionMs)
        }
    }

    DisposableEffect(pipHost, viewModel) {
        pipHost?.bindPipPlayer(
            PipPlayerController(
                isPlaying = { viewModel.exoPlayer.isPlaying },
                togglePlayPause = { viewModel.togglePlayPause() },
                seekBackward = { viewModel.seekRelative(-10_000L) }
            )
        )
        onDispose { pipHost?.bindPipPlayer(null) }
    }

    LaunchedEffect(isInPipMode, state.isPlaying) {
        pipHost?.updatePipActions(state.isPlaying)
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                val window = act.window
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && pipHost?.isInPipMode?.value != true) {
                viewModel.pause()
            }
            if (event == Lifecycle.Event.ON_STOP && pipHost?.isInPipMode?.value == true) {
                viewModel.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Xử lý các trạng thái phân quyền, video xử lý hoặc lỗi tải bài giảng
    when (val currentLoad = loadState) {
        is LessonLoadState.Forbidden -> {
            PlayerStateCard(
                title = "Nội dung có tính phí",
                message = currentLoad.message,
                buttonText = "Quay lại khóa học",
                onButtonClick = onBackClick
            )
        }
        is LessonLoadState.Processing -> {
            PlayerStateCard(
                title = "Video đang được xử lý",
                message = currentLoad.message,
                buttonText = "Quay lại",
                onButtonClick = onBackClick
            )
        }
        is LessonLoadState.Error -> {
            PlayerStateCard(
                title = "Không thể tải bài giảng",
                message = currentLoad.message,
                buttonText = "Thử lại",
                onButtonClick = { viewModel.retry() },
                secondaryButtonText = "Quay lại",
                onSecondaryButtonClick = onBackClick
            )
        }
        LessonLoadState.Loading,
        is LessonLoadState.Ready -> {
            PlayerScreenContent(
                state = state,
                onBackClick = {
                    if (isFullscreen) {
                        viewModel.exitFullscreen()
                    } else {
                        onBackClick()
                    }
                },
                onNavigateToAiSummary = {
                    if (!isChatVisible && !isSummaryVisible) {
                        wasPlayingBeforeSheet = state.isPlaying
                    }
                    if (isChatVisible) isChatVisible = false
                    viewModel.pause()
                    isSummaryVisible = true
                },
                onNavigateToAiChat = {
                    if (!isChatVisible && !isSummaryVisible) {
                        wasPlayingBeforeSheet = state.isPlaying
                    }
                    if (isSummaryVisible) isSummaryVisible = false
                    viewModel.pause()
                    isChatVisible = true
                },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSeek = { targetMs -> viewModel.seekTo(targetMs) },
                onSeekRelative = { offsetMs -> viewModel.seekRelative(offsetMs) },
                onOverlayClick = { viewModel.toggleControlsVisibility() },
                onToggleFullscreen = {
                    viewModel.toggleFullscreen()
                },
                isLandscape = isFullscreen || isLandscape,
                isInPipMode = isInPipMode,
                showPipButton = isPipAvailable,
                onPipClick = { pipHost?.enterPip() },
                availableQualities = availableQualities,
                onQualityClick = { isQualitySheetVisible = true },
                onChapterClick = { isChapterSheetVisible = true },
                chapters = chapters,
                courseLessons = courseLessons,
                currentChapterIndex = currentChapterIndex,
                isCurrentLessonCompleted = currentLessonCompleted,
                onChapterSelect = { chapter -> viewModel.onChapterSelected(chapter) },
                notesContent = {
                    NotesTab(
                        viewModel = notesViewModel,
                        currentPositionMs = state.positionMs,
                        lessonTitle = state.title,
                        onSeek = { targetMs -> viewModel.seekTo(targetMs) },
                        onPauseVideo = {
                            wasPlayingBeforeSheet = state.isPlaying
                            viewModel.pause()
                        },
                        onResumeVideo = {
                            if (wasPlayingBeforeSheet) {
                                viewModel.exoPlayer.play()
                                wasPlayingBeforeSheet = false
                            }
                        }
                    )
                },
                transcriptContent = {
                    TranscriptPanel(
                        segments = subtitleState.segments,
                        currentIndex = subtitleState.currentIndex,
                        isLoading = subtitleState.isLoading,
                        onSeek = { targetMs -> viewModel.seekTo(targetMs) }
                    )
                },
                subtitleText = if (subtitleState.enabled) subtitleState.currentText else null,
                subtitleFontSize = subtitleState.fontSize,
                hasSubtitles = subtitleState.hasSubtitles,
                subtitleEnabled = subtitleState.enabled,
                onSubtitleClick = { isSubtitleSettingsVisible = true },
                errorOverlay = {
                    state.error?.let { errorType ->
                        PlayerErrorOverlay(
                            type = errorType,
                            onRetry = { viewModel.retryAfterError() },
                            onBack = {
                                if (isFullscreen) {
                                    viewModel.exitFullscreen()
                                } else {
                                    onBackClick()
                                }
                            }
                        )
                    }
                },
                quizOverlay = {
                    QuizOverlay(
                        state = quizState,
                        onSelectAnswer = quizViewModel::selectAnswer,
                        onSubmit = quizViewModel::submit,
                        onNext = quizViewModel::next,
                        onFinish = quizViewModel::finish,
                        onBack = quizViewModel::onBack,
                        onErrorShown = quizViewModel::onErrorShown,
                        onRewindTheory = {
                            viewModel.seekRelative(-20_000L)
                            quizViewModel.rewind()
                        }
                    )
                },
                exerciseEntryContent = {
                    ForceLightTheme {
                        ExerciseEntryCard(
                            entry = exerciseEntry,
                            isLocked = isExerciseLocked,
                            onClick = onExerciseClick
                        )
                    }
                },
                videoSurface = {
                    if (loadState is LessonLoadState.Loading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = Primary600,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    } else {
                        var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

                        DisposableEffect(Unit) {
                            onDispose {
                                playerViewRef?.apply {
                                    visibility = android.view.View.GONE
                                    player = null
                                }
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    player = viewModel.exoPlayer
                                }.also { playerViewRef = it }
                            },
                            update = { playerView ->
                                playerView.player = viewModel.exoPlayer
                                playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                playerViewRef = playerView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            )

            // Hộp thoại xác nhận tiếp tục xem bài học từ mốc dừng cũ
            resumePromptPositionMs?.takeIf { !isInPipMode }?.let { posMs ->
                ResumePlaybackDialog(
                    positionMs = posMs,
                    onConfirmResume = { viewModel.confirmResume() },
                    onRestart = { viewModel.restartFromBeginning() }
                )
            }

            // Bảng trượt đáy chọn chất lượng video
            if (isQualitySheetVisible && !isInPipMode) {
                QualitySelectionBottomSheet(
                    availableQualities = availableQualities,
                    selectedQuality = selectedQuality,
                    onQualitySelected = { quality ->
                        readyLesson?.let { playbackDefaultsViewModel.markQualityChosen(it.id) }
                        viewModel.setQuality(quality)
                    },
                    onDismiss = { isQualitySheetVisible = false }
                )
            }

            if (isSubtitleSettingsVisible && !isInPipMode) {
                PlayerSettingsSheet(
                    subtitleEnabled = subtitleState.enabled,
                    subtitleFontSize = subtitleState.fontSize,
                    onSubtitleEnabledChange = subtitleViewModel::setEnabled,
                    onSubtitleFontSizeChange = subtitleViewModel::setFontSize,
                    onDismiss = { isSubtitleSettingsVisible = false }
                )
            }

            // Bảng trượt đáy danh sách chương và phân đoạn
            if (isChapterSheetVisible && !isInPipMode) {
                ChapterSheet(
                    chapters = chapters,
                    currentIndex = currentChapterIndex,
                    onChapterClick = { chapter ->
                        viewModel.onChapterSelected(chapter)
                    },
                    onDismiss = { isChapterSheetVisible = false }
                )
            }

            // Modal Bottom Sheet soạn thảo ghi chú M-16
            val editorState by notesViewModel.editorState.collectAsState()
            if (editorState.isOpen && !isInPipMode) {
                NoteEditorSheet(
                    editorState = editorState,
                    lessonTitle = state.title,
                    onContentChange = { notesViewModel.onContentChange(it) },
                    onSelectTag = { notesViewModel.onSelectTag(it) },
                    onSyncCurrentPosition = {
                        notesViewModel.updateTimestamp(state.positionMs / 1000f)
                    },
                    onSaveClick = {
                        notesViewModel.saveNote(onSuccess = {
                            if (wasPlayingBeforeSheet) {
                                viewModel.exoPlayer.play()
                                wasPlayingBeforeSheet = false
                            }
                        })
                    },
                    onDismiss = {
                        notesViewModel.closeEditorSheet()
                        if (wasPlayingBeforeSheet) {
                            viewModel.exoPlayer.play()
                            wasPlayingBeforeSheet = false
                        }
                    },
                    onDeleteClick = {
                        val currentNote = (notesViewModel.uiState.value as? NotesUiState.Success)
                            ?.notes?.find { it.id == editorState.noteId }
                        if (currentNote != null) {
                            // Đóng sheet trước để hiển thị AlertDialog xác nhận xóa rõ ràng, không bị trùng lớp modal
                            notesViewModel.closeEditorSheet()
                            notesViewModel.requestDelete(currentNote)
                        }
                    }
                )
            }

            if (isChatVisible && !isInPipMode) {
                ForceLightTheme {
                    ChatAIScreen(
                        state = chatState,
                        currentPositionMs = state.positionMs,
                        onInputChange = chatViewModel::onInputChange,
                        onSend = { chatViewModel.onSend(state.positionMs) },
                        onRetry = { chatViewModel.onRetry(state.positionMs) },
                        onSuggestionClick = { suggestion ->
                            chatViewModel.onSuggestionClick(suggestion, state.positionMs)
                        },
                        onFeedback = chatViewModel::onFeedback,
                        onRetryHistory = { chatViewModel.onOpen(forceReload = true) },
                        onCitationClick = { targetMs ->
                            isChatVisible = false
                            wasPlayingBeforeSheet = false
                            viewModel.seekAndPlay(targetMs)
                        },
                        onDismiss = {
                            isChatVisible = false
                            if (wasPlayingBeforeSheet) {
                                viewModel.exoPlayer.play()
                                wasPlayingBeforeSheet = false
                            }
                        }
                    )
                }
            }

            if (isSummaryVisible && !isInPipMode) {
                val selectedScope by summaryViewModel.selectedScope.collectAsState()
                val selectedChapterId by summaryViewModel.selectedChapterId.collectAsState()
                ForceLightTheme {
                    SummaryScreen(
                        state = summaryState,
                        lessonTitle = state.title,
                        chapters = if (BuildConfig.USE_FAKE_AI) chapters else emptyList(),
                        videoDurationMs = effectiveDurationMs,
                        selectedScope = selectedScope,
                        selectedChapterId = selectedChapterId,
                        onSelectScope = summaryViewModel::onSelectScope,
                        onGenerate = { summaryViewModel.onGenerate() },
                        onRegenerate = summaryViewModel::onRegenerate,
                        onRetry = summaryViewModel::onRetry,
                        onCancel = summaryViewModel::onCancel,
                        onTimestampClick = { targetMs ->
                            isSummaryVisible = false
                            wasPlayingBeforeSheet = false
                            viewModel.seekAndPlay(targetMs)
                        },
                        onSaveToNotes = summaryViewModel::saveSectionsToNotes,
                        onDismiss = {
                            isSummaryVisible = false
                            if (wasPlayingBeforeSheet) {
                                viewModel.exoPlayer.play()
                                wasPlayingBeforeSheet = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerStateCard(
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryButtonClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .padding(24.dp)
        ) {
            Text(
                text = title,
                fontFamily = EduMindFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                fontFamily = EduMindFontFamily,
                fontSize = 14.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
            androidx.compose.material3.Button(
                onClick = onButtonClick,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = colors.primary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = buttonText,
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            if (secondaryButtonText != null && onSecondaryButtonClick != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onSecondaryButtonClick,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = secondaryButtonText,
                        fontFamily = EduMindFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerScreenContent(
    state: PocPlayerState,
    onBackClick: () -> Unit,
    onNavigateToAiSummary: () -> Unit = {},
    onNavigateToAiChat: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    onSeekRelative: (Long) -> Unit = {},
    onOverlayClick: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    isLandscape: Boolean = false,
    isInPipMode: Boolean = false,
    showPipButton: Boolean = false,
    onPipClick: () -> Unit = {},
    availableQualities: List<QualityOption> = emptyList(),
    onQualityClick: () -> Unit = {},
    onChapterClick: () -> Unit = {},
    chapters: List<PlayerChapter> = emptyList(),
    courseLessons: List<PlayerChapter> = emptyList(),
    currentChapterIndex: Int = 0,
    isCurrentLessonCompleted: Boolean = false,
    onChapterSelect: (PlayerChapter) -> Unit = {},
    notesContent: @Composable () -> Unit = {},
    transcriptContent: @Composable () -> Unit = {},
    subtitleText: String? = null,
    subtitleFontSize: SubtitleFontSize = SubtitleFontSize.MEDIUM,
    hasSubtitles: Boolean = false,
    subtitleEnabled: Boolean = true,
    onSubtitleClick: () -> Unit = {},
    videoSurface: @Composable () -> Unit = {},
    errorOverlay: @Composable () -> Unit = {},
    quizOverlay: @Composable () -> Unit = {},
    exerciseEntryContent: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var selectedMainTab by remember { mutableIntStateOf(0) }
    var selectedSubTab by remember { mutableIntStateOf(0) }

    if (isLandscape || isInPipMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            videoSurface()

            if (!isInPipMode) {
                PlayerControlsOverlay(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeek = onSeek,
                    onSeekRelative = onSeekRelative,
                    onBackClick = onBackClick,
                    onToggleFullscreen = onToggleFullscreen,
                    onOverlayClick = onOverlayClick,
                    isLandscape = true,
                    availableQualities = availableQualities,
                    onQualityClick = onQualityClick,
                    onChapterClick = onChapterClick,
                    chapters = chapters,
                    hasSubtitles = hasSubtitles,
                    subtitleEnabled = subtitleEnabled,
                    onSubtitleClick = onSubtitleClick,
                    showPipButton = showPipButton,
                    onPipClick = onPipClick
                )

                SubtitleOverlay(
                    text = subtitleText,
                    controlsVisible = state.isControlsVisible,
                    isLandscape = true,
                    subtitleFontSize = subtitleFontSize
                )

                errorOverlay()
                quizOverlay()
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .background(colors.background)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                ) {
                    videoSurface()

                    PlayerControlsOverlay(
                        state = state,
                        onTogglePlayPause = onTogglePlayPause,
                        onSeek = onSeek,
                        onSeekRelative = onSeekRelative,
                        onBackClick = onBackClick,
                        onToggleFullscreen = onToggleFullscreen,
                        onOverlayClick = onOverlayClick,
                        isLandscape = false,
                        availableQualities = availableQualities,
                        onQualityClick = onQualityClick,
                        onChapterClick = onChapterClick,
                        chapters = chapters,
                        hasSubtitles = hasSubtitles,
                        subtitleEnabled = subtitleEnabled,
                        onSubtitleClick = onSubtitleClick,
                        showPipButton = showPipButton,
                        onPipClick = onPipClick
                    )

                    SubtitleOverlay(
                        text = subtitleText,
                        controlsVisible = state.isControlsVisible,
                        isLandscape = false,
                        subtitleFontSize = subtitleFontSize
                    )

                    errorOverlay()
                }

            // Thanh Tab chính dưới video: Mục lục | Ghi chú | Tóm tắt AI
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tab 1: Mục lục
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedMainTab == 0) colors.primaryContainer.copy(alpha = 0.7f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selectedMainTab == 0) colors.primary.copy(alpha = 0.3f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedMainTab = 0 }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (selectedMainTab == 0) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mục lục",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selectedMainTab == 0) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedMainTab == 0) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.9f)
                        )
                    }
                }

                // Tab 2: Ghi chú
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedMainTab == 1) colors.primaryContainer.copy(alpha = 0.7f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selectedMainTab == 1) colors.primary.copy(alpha = 0.3f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedMainTab = 1 }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = if (selectedMainTab == 1) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ghi chú",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selectedMainTab == 1) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedMainTab == 1) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.9f)
                        )
                    }
                }

                // Tab 3: Nút chuyển nhanh Tóm tắt AI
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.5f))
                        .border(1.dp, colors.primaryContainer, RoundedCornerShape(12.dp))
                        .clickable(onClick = onNavigateToAiSummary)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Primary600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tóm tắt AI",
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "↗",
                            fontFamily = EduMindFontFamily,
                            fontSize = 10.sp,
                            color = Primary600
                        )
                    }
                }
            }

            // Nội dung theo Tab chính
            if (selectedMainTab == 0) {
                // THANH TAB CON: Nội dung (50%) | Giới thiệu chung (50%)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Subtab 1: Nội dung (50%)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(if (selectedSubTab == 0) colors.primaryContainer.copy(alpha = 0.5f) else colors.surface)
                            .clickable { selectedSubTab = 0 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nội dung",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedSubTab == 0) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                        // Thanh viền dưới: nếu active thì viền tím 2dp, nếu inactive thì viền xám mờ 1dp sát mép đáy
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (selectedSubTab == 0) 2.dp else 1.dp)
                                .align(Alignment.BottomCenter)
                                .background(if (selectedSubTab == 0) Primary600 else colors.outlineVariant)
                        )
                    }

                    // Vạch ngăn cách dọc
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(colors.outlineVariant)
                    )

                    // Subtab 2: Giới thiệu chung (50%)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(if (selectedSubTab == 1) colors.primaryContainer.copy(alpha = 0.5f) else colors.surface)
                            .clickable { selectedSubTab = 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Giới thiệu chung",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedSubTab == 1) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                        // Thanh viền dưới: nếu active thì viền tím 2dp, nếu inactive thì viền xám mờ 1dp sát mép đáy
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (selectedSubTab == 1) 2.dp else 1.dp)
                                .align(Alignment.BottomCenter)
                                .background(if (selectedSubTab == 1) Primary600 else colors.outlineVariant)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(colors.outlineVariant)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(if (selectedSubTab == 2) colors.primaryContainer.copy(alpha = 0.5f) else colors.surface)
                            .clickable { selectedSubTab = 2 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Phụ đề",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selectedSubTab == 2) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedSubTab == 2) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (selectedSubTab == 2) 2.dp else 1.dp)
                                .align(Alignment.BottomCenter)
                                .background(if (selectedSubTab == 2) Primary600 else colors.outlineVariant)
                        )
                    }
                }

                // VÙNG NỘI DUNG CUỘN CỦA TAB MỤC LỤC
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                ) {
                    when (selectedSubTab) {
                        0 -> LessonContentTab(
                            chapters = chapters,
                            courseLessons = courseLessons,
                            currentIndex = currentChapterIndex,
                            isPlaying = state.isPlaying,
                            isCurrentLessonCompleted = isCurrentLessonCompleted,
                            onChapterSelect = onChapterSelect,
                            exerciseEntryContent = exerciseEntryContent
                        )
                        1 -> LessonOverviewTab()
                        else -> transcriptContent()
                    }
                }
            } else {
                // TAB GHI CHÚ (M-15)
                notesContent()
            }
        }

        // Nút tròn nổi EduAI (Nebula Gradient) ở góc dưới phải
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp)
                .size(56.dp)
                .clip(CircleShape)
                .background(NebulaGradient)
                .clickable(onClick = onNavigateToAiChat),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Hỏi EduAI",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        quizOverlay()
    }
}
}

@Composable
private fun LessonContentTab(
    chapters: List<PlayerChapter>,
    courseLessons: List<PlayerChapter>,
    currentIndex: Int,
    isPlaying: Boolean,
    isCurrentLessonCompleted: Boolean,
    onChapterSelect: (PlayerChapter) -> Unit,
    exerciseEntryContent: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val currentLessonIdx = remember(courseLessons) {
        courseLessons.indexOfFirst { it.isCurrent }
    }
    val previousLesson = remember(courseLessons, currentLessonIdx) {
        if (currentLessonIdx > 0) courseLessons[currentLessonIdx - 1] else null
    }
    val currentLesson = remember(courseLessons, currentLessonIdx) {
        courseLessons.getOrNull(currentLessonIdx)
    }
    val nextLesson = remember(courseLessons, currentLessonIdx) {
        when {
            currentLessonIdx in 0 until courseLessons.lastIndex ->
                courseLessons[currentLessonIdx + 1]
            currentLessonIdx < 0 -> courseLessons.firstOrNull()
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (previousLesson != null) {
            CurriculumSectionHeader(
                title = "BÀI HỌC TRƯỚC",
                trailingText = previousLesson.durationText,
                accentColor = colors.onSurfaceVariant.copy(alpha = 0.75f),
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook
            )
            CourseLessonCard(
                lesson = previousLesson,
                isPrevious = true,
                isLocked = false,
                onClick = { onChapterSelect(previousLesson) }
            )
            Spacer(modifier = Modifier.height(2.dp))
        }

        CurriculumSectionHeader(
            title = "NỘI DUNG BÀI HIỆN TẠI",
            trailingText = currentLesson?.durationText ?: if (chapters.isNotEmpty()) "${chapters.size} phần" else null,
            accentColor = colors.primary,
            leadingIcon = Icons.AutoMirrored.Filled.MenuBook
        )

        if (chapters.isEmpty()) {
            currentLesson?.let { lesson ->
                CurrentLessonFallbackCard(
                    lesson = lesson,
                    isPlaying = isPlaying
                )
            }
        } else {
            chapters.forEachIndexed { index, segment ->
                SegmentTimestampCard(
                    segment = segment,
                    isActive = index == currentIndex,
                    isPassed = index < currentIndex,
                    isPlaying = isPlaying,
                    onClick = { onChapterSelect(segment) }
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        exerciseEntryContent()

        if (nextLesson != null) {
            val nextUnavailable = !isCurrentLessonCompleted || nextLesson.isLocked
            Spacer(modifier = Modifier.height(2.dp))
            CurriculumSectionHeader(
                title = "BÀI HỌC TIẾP THEO",
                trailingText = nextLesson.durationText,
                accentColor = colors.onSurfaceVariant.copy(alpha = 0.75f),
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook
            )
            CourseLessonCard(
                lesson = nextLesson,
                isPrevious = false,
                isLocked = nextUnavailable,
                onClick = { onChapterSelect(nextLesson) }
            )
        }

        Spacer(modifier = Modifier.height(96.dp))
    }
}

@Composable
private fun CurriculumSectionHeader(
    title: String,
    trailingText: String?,
    accentColor: Color,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = title,
                fontFamily = EduMindFontFamily,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = accentColor
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor
            )
        }
    }
}

@Composable
private fun SegmentTimestampCard(
    segment: PlayerChapter,
    isActive: Boolean,
    isPassed: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val badgeModifier = Modifier.clip(RoundedCornerShape(6.dp))
    val styledBadgeModifier = if (isActive && isPlaying) {
        badgeModifier.background(NebulaGradient)
    } else if (isActive || isPassed) {
        badgeModifier.background(colors.primaryContainer)
    } else {
        badgeModifier.background(colors.surfaceVariant)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) colors.primaryContainer.copy(alpha = 0.5f) else colors.surface)
            .border(
                width = 1.dp,
                color = if (isActive) colors.primary.copy(alpha = 0.3f) else colors.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = styledBadgeModifier.padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = segment.durationText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isActive && isPlaying -> Color.White
                        isActive || isPassed -> colors.onPrimaryContainer
                        else -> colors.onSurfaceVariant.copy(alpha = 0.9f)
                    }
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = segment.title,
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) colors.onPrimaryContainer else colors.onSurface
            )
        }
        Icon(
            imageVector = if (isActive) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.PlayArrow,
            contentDescription = if (isActive) "Đang phát" else "Phát mốc giảng",
            tint = if (isActive) Primary600 else colors.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CurrentLessonFallbackCard(
    lesson: PlayerChapter,
    isPlaying: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val badgeModifier = if (isPlaying) {
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(NebulaGradient)
    } else {
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.primaryContainer)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.primaryContainer.copy(alpha = 0.5f))
            .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = badgeModifier.padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = lesson.durationText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlaying) Color.White else colors.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = lesson.title,
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Đang phát",
            tint = Primary600,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CourseLessonCard(
    lesson: PlayerChapter,
    isPrevious: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isUnavailable = isLocked
    val isCompleted = isPrevious || lesson.isCompleted
    val iconContainerColor = when {
        isUnavailable -> colors.surfaceVariant
        isCompleted -> Success600.copy(alpha = 0.12f)
        else -> colors.primaryContainer.copy(alpha = 0.5f)
    }
    val iconTint = when {
        isUnavailable -> colors.onSurfaceVariant.copy(alpha = 0.5f)
        isCompleted -> Success600
        else -> Primary600
    }
    val titleColor = if (isUnavailable) colors.onSurfaceVariant.copy(alpha = 0.9f) else colors.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(enabled = !isUnavailable, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompleted && !isUnavailable) Icons.Default.Star else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = lesson.title,
            fontFamily = EduMindFontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = when {
                isUnavailable -> Icons.Filled.Lock
                isCompleted -> Icons.Default.Replay
                else -> Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = when {
                isUnavailable -> "Bị khóa"
                isCompleted -> "Xem lại"
                else -> "Mở bài học"
            },
            tint = if (isCompleted && !isUnavailable) Success600.copy(alpha = 0.7f) else colors.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
    }
}



// -----------------------------------------------------------------------------------------
// TAB CON 2: GIỚI THIỆU CHUNG BÀI HỌC
// -----------------------------------------------------------------------------------------
@Composable
private fun LessonOverviewTab() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 1: Tổng quan bài 03
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.5f))
                        .border(1.dp, colors.primaryContainer, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Python Core",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
                Text(
                    text = "15:30",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Bài 03: Khái niệm Biến và Kiểu dữ liệu cơ bản trong Python",
                fontFamily = EduMindFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bài học này cung cấp kiến thức nền tảng về cơ chế cấp phát bộ nhớ, nguyên lý Dynamic Typing trong Python, cách khai báo biến tuân theo chuẩn PEP 8 và 4 kiểu dữ liệu cơ bản: int, float, str, bool.",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                lineHeight = 18.sp
            )
        }

        // Card 2: Mục tiêu bài học
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🎯 Mục tiêu bài học",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )

            val objectives = listOf(
                "Hiểu rõ nguyên lý Dynamic Typing và cách Python tự suy luận kiểu.",
                "Thành thạo quy tắc đặt tên biến snake_case chuẩn PEP 8.",
                "Phân biệt và thực hiện ép kiểu chính xác giữa int, float và string."
            )

            objectives.forEach { obj ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Success600,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = obj,
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Card 3: Giảng viên phụ trách
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "👨‍🏫 Giảng viên phụ trách",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer)
                        .border(1.dp, colors.primary.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ThS. Nguyễn Hoàng Nam",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Senior Python Engineer - 8+ năm giảng dạy",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Card 4: Tài liệu đính kèm
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "📁 Tài liệu đính kèm",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Slide_Bai03_Python_Bien.pdf",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "2.4 MB • Tài liệu bài giảng",
                            fontFamily = EduMindFontFamily,
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }
                Text(
                    text = "Tải về",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

// -----------------------------------------------------------------------------------------
// PREVIEW CHUẨN MỰC
// -----------------------------------------------------------------------------------------
@Preview(name = "M-12 PlayerScreen (Toàn bộ màn hình)", showBackground = true, showSystemUi = true)
@Composable
private fun PlayerScreenPreview() {
    EduMindTheme {
        PlayerScreenContent(
            state = PocPlayerState(
                isPlaying = true,
                positionMs = 255000L, // 04:15
                durationMs = 930000L, // 15:30
                isControlsVisible = true,
                title = "Bài 03: Biến & Kiểu dữ liệu cơ bản"
            ),
            onBackClick = {},
            videoSurface = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1E1E2E))
                )
            }
        )
    }
}
