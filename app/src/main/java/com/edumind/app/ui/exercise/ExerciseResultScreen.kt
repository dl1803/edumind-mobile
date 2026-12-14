package com.edumind.app.ui.exercise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.ui.common.EduMindButton
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.theme.EduMindColors
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaBrush
import com.edumind.app.ui.theme.StatusColors
import com.edumind.app.ui.theme.eduMindColors
import kotlin.math.roundToInt

@Composable
fun ExerciseResultScreen(
    onBackClick: () -> Unit,
    onRetryClick: (String) -> Unit,
    viewModel: ExerciseResultViewModel = hiltViewModel()
) {
    ExerciseResultScreenContent(
        state = viewModel.uiState,
        onBackClick = onBackClick,
        onRetryClick = onRetryClick
    )
}

@Composable
fun ExerciseResultScreenContent(
    state: ExerciseResultUiState,
    onBackClick: () -> Unit,
    onRetryClick: (String) -> Unit,
    initialShowResultDetail: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    var hasNavigated by remember { mutableStateOf(false) }
    var showResultDetail by rememberSaveable { mutableStateOf(initialShowResultDetail) }

    val safeBackClick: () -> Unit = {
        if (!hasNavigated) {
            hasNavigated = true
            onBackClick()
        }
    }
    val safeRetryClick: (String) -> Unit = { exerciseId ->
        if (!hasNavigated) {
            hasNavigated = true
            onRetryClick(exerciseId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = safeBackClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Đóng",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        when (state) {
            ExerciseResultUiState.Missing -> ErrorView(
                message = "Không tìm thấy kết quả bài làm.",
                title = "Không thể hiển thị kết quả",
                onClose = safeBackClick,
                modifier = Modifier.weight(1f)
            )

            is ExerciseResultUiState.Content -> if (!showResultDetail) {
                ExerciseSubmissionSuccessContent(
                    content = state.content,
                    onViewResult = { showResultDetail = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                ExerciseResultBody(
                    content = state.content,
                    onBackClick = safeBackClick,
                    onRetryClick = safeRetryClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExerciseSubmissionSuccessContent(
    content: ExerciseResultContent,
    onViewResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val isPending = content.outcome == ExerciseOutcome.PENDING
    val badgeShape = RoundedCornerShape(24.dp)
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(badgeShape)
                .background(palette.success.container.copy(alpha = 0.5f))
                .border(2.dp, palette.success.container, badgeShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = palette.success.onContainer,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Nộp bài thành công!",
            fontFamily = EduMindFontFamily,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Bài làm của bạn đã được ghi nhận an toàn trên hệ thống.",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, cardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubmissionDetailRow(
                label = "Bài tập:",
                value = formatExerciseSubmissionTitle(content.exerciseTitle),
                valueColor = colors.onSurface
            )
            if (content.mcqTotalCount > 0) {
                HorizontalDivider(color = colors.surfaceVariant)
                SubmissionDetailRow(
                    label = "Số câu trắc nghiệm:",
                    value = "${content.mcqAnsweredCount} / ${content.mcqTotalCount} câu",
                    valueColor = colors.primary
                )
            }
            if (content.essayTotalCount > 0) {
                HorizontalDivider(color = colors.surfaceVariant)
                SubmissionDetailRow(
                    label = "Số câu tự luận:",
                    value = "${content.essayAnsweredCount} / ${content.essayTotalCount} câu",
                    valueColor = colors.primary
                )
            }
            HorizontalDivider(color = colors.surfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trạng thái:",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isPending) Icons.Filled.Schedule else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (isPending) palette.warning.onContainer else palette.success.onContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPending) "Chờ chấm tự luận" else "Đã chấm tự động",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isPending) palette.warning.onContainer else palette.success.onContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            HorizontalDivider(color = colors.surfaceVariant)
            SubmissionDetailRow(
                label = "Thời gian làm bài:",
                value = formatDurationText(content.timeSpentSeconds),
                valueColor = colors.onSurface
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        EduMindButton(
            text = "Xem kết quả bài tập",
            onClick = onViewResult,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SubmissionDetailRow(
    label: String,
    value: String,
    valueColor: Color
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ExerciseResultBody(
    content: ExerciseResultContent,
    onBackClick: () -> Unit,
    onRetryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var hasAnimatedScoreRing by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                ExerciseResultHero(
                    content = content,
                    shouldAnimateScoreRing = !hasAnimatedScoreRing,
                    onScoreRingAnimationStarted = { hasAnimatedScoreRing = true }
                )
            }
            if (content.reviewItems.isNotEmpty()) {
                item(key = "review-title") {
                    Text(
                        text = "Chi tiết bài làm",
                        fontFamily = EduMindFontFamily,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
                items(content.reviewItems, key = { it.id }) { item ->
                    ExerciseReviewCard(item = item)
                }
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (content.canRetry) {
                SecondaryActionButton(
                    text = "Về bài học",
                    onClick = onBackClick,
                    modifier = Modifier.weight(1f)
                )
                EduMindButton(
                    text = "Làm lại bài tập",
                    onClick = { onRetryClick(content.exerciseId) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.weight(1.3f)
                )
            } else {
                EduMindButton(
                    text = "Về bài học",
                    onClick = onBackClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ExerciseResultHero(
    content: ExerciseResultContent,
    shouldAnimateScoreRing: Boolean = true,
    onScoreRingAnimationStarted: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val shape = RoundedCornerShape(24.dp)
    val borderColor = when (content.outcome) {
        ExerciseOutcome.PASSED -> colors.outlineVariant
        ExerciseOutcome.FAILED -> palette.failure.solid
        ExerciseOutcome.PENDING -> palette.warning.onContainer.copy(alpha = 0.35f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, borderColor, shape),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (content.outcome) {
            ExerciseOutcome.PASSED -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(NebulaBrush)
            )
            ExerciseOutcome.FAILED -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(palette.failure.solid)
            )
            ExerciseOutcome.PENDING -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(palette.warning.solid)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (content.outcome == ExerciseOutcome.PENDING) {
                ExercisePendingHeader()
            } else {
                ExerciseScoredHeader(
                    content = content,
                    shouldAnimateScoreRing = shouldAnimateScoreRing,
                    onScoreRingAnimationStarted = onScoreRingAnimationStarted
                )
            }
            HorizontalDivider(color = colors.surfaceVariant)
            ExerciseResultStats(content = content)
        }
    }
}

@Composable
private fun ExerciseScoredHeader(
    content: ExerciseResultContent,
    shouldAnimateScoreRing: Boolean = true,
    onScoreRingAnimationStarted: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val isPassed = content.outcome == ExerciseOutcome.PASSED
    val ringColor = if (isPassed) palette.success.onContainer else palette.failure.onContainer
    val trackColor = if (isPassed) colors.outlineVariant else palette.failure.container
    val scoreColor = if (isPassed) colors.onSurface else palette.failure.onContainer
    val badgeBg = if (isPassed) palette.success.container else palette.failure.container
    val badgeTextColor = if (isPassed) palette.success.onContainer else palette.failure.onContainer

    ExerciseScoreRing(
        scorePercent = content.scorePercent ?: 0,
        color = ringColor,
        trackColor = trackColor,
        scoreColor = scoreColor,
        shouldAnimate = shouldAnimateScoreRing,
        onAnimationStarted = onScoreRingAnimationStarted
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(badgeBg)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isPassed) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = null,
            tint = ringColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (isPassed) "ĐẠT YÊU CẦU BÀI HỌC" else "CHƯA ĐẠT YÊU CẦU",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = badgeTextColor
        )
    }

    Text(
        text = "Mức đạt chuẩn tối thiểu: ${content.passingScore}% / 100%",
        fontFamily = EduMindFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
        textAlign = TextAlign.Center
    )

    if (!isPassed && !content.canRetry) {
        Text(
            text = "Đã hết số lần làm bài.",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.failure.onContainer,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ExercisePendingHeader() {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(palette.warning.container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.HourglassBottom,
            contentDescription = null,
            tint = palette.warning.onContainer,
            modifier = Modifier.size(48.dp)
        )
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.warning.container)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = palette.warning.onContainer,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "CHỜ CHẤM TỰ LUẬN",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.warning.onContainer
        )
    }
    Text(
        text = "Bài đã được gửi. Kết quả sẽ được cập nhật sau.",
        fontFamily = EduMindFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ExerciseScoreRing(
    scorePercent: Int,
    color: Color,
    trackColor: Color,
    scoreColor: Color,
    shouldAnimate: Boolean = true,
    onAnimationStarted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val target = scorePercent.coerceIn(0, 100) / 100f
    val isInspection = LocalInspectionMode.current
    val progress = remember(target, isInspection) {
        Animatable(if (isInspection || !shouldAnimate) target else 0f)
    }

    LaunchedEffect(target, isInspection) {
        if (!isInspection && shouldAnimate) {
            onAnimationStarted()
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        } else {
            progress.snapTo(target)
        }
    }

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(144.dp)) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (progress.value > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress.value * 100f).roundToInt()}%",
                fontFamily = EduMindFontFamily,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = scoreColor
            )
            Text(
                text = "/ 100%",
                fontFamily = EduMindFontFamily,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun ExerciseResultStats(content: ExerciseResultContent) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val time = formatTimer(content.timeSpentSeconds)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (content.outcome == ExerciseOutcome.PENDING) {
            ExerciseStatCell(
                label = "Đã trả lời",
                value = "${content.answeredCount} câu",
                valueColor = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            ExerciseStatCell(
                label = "Chưa làm",
                value = "${content.skippedCount} câu",
                valueColor = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            ExerciseStatCell(
                label = "Thời gian",
                value = time,
                valueColor = colors.primary,
                isMonospace = true,
                modifier = Modifier.weight(1f)
            )
        } else {
            ExerciseStatCell(
                label = "Đúng",
                value = "${content.correctCount} câu",
                valueColor = palette.success.onContainer,
                modifier = Modifier.weight(1f)
            )
            ExerciseStatCell(
                label = "Sai",
                value = "${content.wrongCount} câu",
                valueColor = palette.failure.onContainer,
                modifier = Modifier.weight(1f)
            )
            if (content.skippedCount > 0) {
                ExerciseStatCell(
                    label = "Chưa làm",
                    value = "${content.skippedCount} câu",
                    valueColor = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            ExerciseStatCell(
                label = "Thời gian",
                value = time,
                valueColor = colors.primary,
                isMonospace = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExerciseStatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    isMonospace: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            fontFamily = if (isMonospace) FontFamily.Monospace else EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ExerciseReviewCard(item: ExerciseReviewItem) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    var expanded by rememberSaveable {
        mutableStateOf(item.verdict == ExerciseVerdict.WRONG || item.verdict == ExerciseVerdict.SKIPPED)
    }
    val verdict = item.verdict.statusColors(MaterialTheme.eduMindColors)
    val isWrong = item.verdict == ExerciseVerdict.WRONG
    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (isWrong) palette.failure.solid else colors.outlineVariant
    val borderWidth = if (isWrong) 2.dp else 1.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(borderWidth, borderColor, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = if (expanded) "Thu gọn" else "Mở rộng",
                    role = Role.Button
                ) { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(verdict.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.verdict.icon(),
                    contentDescription = item.verdict.label(),
                    tint = verdict.onContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "Câu ${item.number.toString().padStart(2, '0')}: ${item.content}",
                fontFamily = EduMindFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp)
            )
        }

        if (expanded) {
            HorizontalDivider(color = colors.surfaceVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = item.content,
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurface
                )
                if (item.verdict == ExerciseVerdict.SKIPPED) {
                    ExerciseAnswerHighlightBox(
                        label = "Đáp án bạn chọn:",
                        lines = listOf("Bạn chưa trả lời câu này."),
                        containerColor = colors.surfaceVariant,
                        textColor = colors.onSurfaceVariant,
                        icon = Icons.Filled.Remove,
                        iconTint = colors.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                } else {
                    val isCorrect = item.verdict == ExerciseVerdict.CORRECT
                    ExerciseAnswerHighlightBox(
                        label = "Đáp án bạn chọn:",
                        lines = item.yourAnswerLines,
                        containerColor = when {
                            isCorrect -> palette.success.container.copy(alpha = 0.55f)
                            isWrong -> palette.failure.container.copy(alpha = 0.55f)
                            else -> colors.surfaceVariant
                        },
                        textColor = when {
                            isCorrect -> palette.success.onContainer
                            isWrong -> palette.failure.onContainer
                            else -> colors.onSurface
                        },
                        icon = when {
                            isCorrect -> Icons.Filled.CheckCircle
                            isWrong -> Icons.Filled.Cancel
                            else -> Icons.Filled.HourglassBottom
                        },
                        iconTint = when {
                            isCorrect -> palette.success.onContainer
                            isWrong -> palette.failure.onContainer
                            else -> palette.warning.onContainer
                        }
                    )
                }
                if (item.correctAnswerLines.isNotEmpty()) {
                    ExerciseAnswerHighlightBox(
                        label = "Đáp án đúng:",
                        lines = item.correctAnswerLines,
                        containerColor = palette.success.container.copy(alpha = 0.55f),
                        textColor = palette.success.onContainer,
                        icon = Icons.Filled.CheckCircle,
                        iconTint = palette.success.onContainer
                    )
                }
                if (item.explanation != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold)) {
                                    append("Giải thích: ")
                                }
                                withStyle(SpanStyle(color = colors.onPrimaryContainer)) {
                                    append(item.explanation)
                                }
                            },
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseAnswerHighlightBox(
    label: String,
    lines: List<String>,
    containerColor: Color,
    textColor: Color,
    icon: ImageVector,
    iconTint: Color
) {
    val colors = MaterialTheme.colorScheme
    if (lines.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            lines.forEach { line ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = line,
                        fontFamily = EduMindFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun formatExerciseSubmissionTitle(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    if (!trimmed.startsWith("Bài tập cuối bài", ignoreCase = true)) {
        return trimmed
    }
    return trimmed
        .drop("Bài tập cuối bài".length)
        .trimStart { it == ':' || it == '-' || it == '–' || it.isWhitespace() }
        .ifEmpty { trimmed }
}

private fun formatDurationText(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return if (minutes > 0) "$minutes phút $seconds giây" else "$seconds giây"
}

private fun ExerciseVerdict.label(): String = when (this) {
    ExerciseVerdict.CORRECT -> "Đúng"
    ExerciseVerdict.WRONG -> "Sai"
    ExerciseVerdict.SKIPPED -> "Chưa làm"
    ExerciseVerdict.UNGRADED -> "Chờ chấm"
}

private fun ExerciseVerdict.statusColors(palette: EduMindColors): StatusColors = when (this) {
    ExerciseVerdict.CORRECT -> palette.success
    ExerciseVerdict.WRONG -> palette.failure
    ExerciseVerdict.SKIPPED -> palette.inactive
    ExerciseVerdict.UNGRADED -> palette.warning
}

private fun ExerciseVerdict.icon(): ImageVector = when (this) {
    ExerciseVerdict.CORRECT -> Icons.Filled.Check
    ExerciseVerdict.WRONG -> Icons.Filled.Close
    ExerciseVerdict.SKIPPED -> Icons.Filled.Remove
    ExerciseVerdict.UNGRADED -> Icons.Filled.HourglassBottom
}

private fun previewContent(outcome: ExerciseOutcome, canRetry: Boolean) = ExerciseResultContent(
    exerciseId = "exercise-preview",
    exerciseTitle = "Bài 03: Biến & Kiểu dữ liệu",
    mcqAnsweredCount = 9,
    mcqTotalCount = 9,
    essayAnsweredCount = 1,
    essayTotalCount = 1,
    outcome = outcome,
    scorePercent = if (outcome == ExerciseOutcome.PASSED) 85 else 40,
    passingScore = 70,
    correctCount = 8,
    wrongCount = 2,
    answeredCount = 10,
    skippedCount = 0,
    timeSpentSeconds = 680,
    canRetry = canRetry,
    reviewItems = if (outcome == ExerciseOutcome.PENDING) {
        emptyList()
    } else {
        listOf(
            ExerciseReviewItem(
                id = "q1",
                number = 1,
                content = "Kiểu dữ liệu nào dưới đây là bất biến trong Python?",
                verdict = ExerciseVerdict.CORRECT,
                yourAnswerLines = listOf("B. Tuple"),
                correctAnswerLines = emptyList(),
                explanation = "Tuple là kiểu dữ liệu bất biến."
            ),
            ExerciseReviewItem(
                id = "q2",
                number = 2,
                content = "Đặc điểm kiểu dữ liệu Set",
                verdict = ExerciseVerdict.WRONG,
                yourAnswerLines = listOf("D. Cho phép truy xuất phần tử qua index"),
                correctAnswerLines = listOf("B. Set không có thứ tự và không hỗ trợ đánh chỉ mục"),
                explanation = "Trong Python, Set là tập hợp các phần tử duy nhất không có thứ tự (unordered), nên không thể truy xuất bằng chỉ mục (index)."
            )
        )
    }
)

@Preview(showBackground = true, widthDp = 412, heightDp = 890)
@Composable
private fun ExerciseSubmissionSuccessPreview() {
    EduMindTheme {
        ExerciseResultScreenContent(
            state = ExerciseResultUiState.Content(previewContent(ExerciseOutcome.PASSED, canRetry = false)),
            onBackClick = {},
            onRetryClick = {},
            initialShowResultDetail = false
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 890)
@Composable
private fun ExerciseResultPassedPreview() {
    EduMindTheme {
        ExerciseResultScreenContent(
            state = ExerciseResultUiState.Content(previewContent(ExerciseOutcome.PASSED, canRetry = false)),
            onBackClick = {},
            onRetryClick = {},
            initialShowResultDetail = true
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 890)
@Composable
private fun ExerciseResultFailedCanRetryPreview() {
    EduMindTheme {
        ExerciseResultScreenContent(
            state = ExerciseResultUiState.Content(previewContent(ExerciseOutcome.FAILED, canRetry = true)),
            onBackClick = {},
            onRetryClick = {},
            initialShowResultDetail = true
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 890)
@Composable
private fun ExerciseResultPendingPreview() {
    EduMindTheme {
        ExerciseResultScreenContent(
            state = ExerciseResultUiState.Content(previewContent(ExerciseOutcome.PENDING, canRetry = false)),
            onBackClick = {},
            onRetryClick = {},
            initialShowResultDetail = true
        )
    }
}
