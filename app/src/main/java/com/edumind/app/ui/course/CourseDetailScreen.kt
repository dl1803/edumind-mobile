package com.edumind.app.ui.course

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RemoveRedEye
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.CourseSection
import com.edumind.app.data.model.response.LessonType
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.NebulaBrush
import com.edumind.app.ui.theme.Primary600
import com.edumind.app.ui.theme.Success100
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.theme.Success700
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.util.toVnd

@Composable
fun CourseDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPlayer: (String) -> Unit,
    onNavigateToPayment: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CourseDetailViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCourseDetail()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    when (val state = uiState) {
        is CourseDetailUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.primary)
            }
        }

        is CourseDetailUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                ErrorView(
                    title = "Khóa học chưa sẵn sàng",
                    message = state.message,
                    onRetry = viewModel::retry,
                    onClose = onNavigateBack
                )
            }
        }

        is CourseDetailUiState.Success -> {
            LaunchedEffect(state.userMessage) {
                state.userMessage?.let {
                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    viewModel.clearUserMessage()
                }
            }

            val course = state.course
            val totalLessons = course.sections.sumOf { it.lessons.size }

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = if (course.isEnrolled) 90.dp else 80.dp)
                ) {
                    CourseHeaderMedia(
                        thumbnailUrl = course.thumbnailUrl,
                        isEnrolled = course.isEnrolled,
                        onBack = onNavigateBack,
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, course.title)
                                putExtra(Intent.EXTRA_TEXT, "Tham gia khóa học \"${course.title}\" trên EduMind: https://edumind.app/courses/${course.id}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ khóa học"))
                        },
                        onPlayPreview = {
                            val firstLesson = course.sections.firstOrNull()?.lessons?.firstOrNull()?.id ?: "les_01"
                            onNavigateToPlayer(firstLesson)
                        }
                    )

                    CourseInfoSection(course = course)

                    TabRow(
                        selectedTabIndex = state.selectedTab,
                        containerColor = colors.surface,
                        contentColor = colors.primary,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[state.selectedTab]),
                                color = Primary600
                            )
                        }
                    ) {
                        Tab(
                            selected = state.selectedTab == 0,
                            onClick = { viewModel.onTabSelected(0) },
                            text = {
                                Text(
                                    text = "Giới thiệu",
                                    fontFamily = EduMindFontFamily,
                                    fontWeight = if (state.selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (state.selectedTab == 0) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        )
                        Tab(
                            selected = state.selectedTab == 1,
                            onClick = { viewModel.onTabSelected(1) },
                            text = {
                                Text(
                                    text = "Nội dung ($totalLessons)",
                                    fontFamily = EduMindFontFamily,
                                    fontWeight = if (state.selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (state.selectedTab == 1) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        )
                        Tab(
                            selected = state.selectedTab == 2,
                            onClick = { viewModel.onTabSelected(2) },
                            text = {
                                Text(
                                    text = "Đánh giá (${course.reviewCount})",
                                    fontFamily = EduMindFontFamily,
                                    fontWeight = if (state.selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (state.selectedTab == 2) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        )
                    }

                    when (state.selectedTab) {
                        0 -> CourseIntroTab(
                            course = course,
                            onContinueLearning = {
                                val isCompleted = course.isEnrolled && course.progressPercent >= 100
                                val target = if (isCompleted) {
                                    course.sections.firstOrNull()?.lessons?.firstOrNull()?.id ?: "les_01"
                                } else {
                                    course.lastLessonId ?: course.sections.firstOrNull()?.lessons?.firstOrNull()?.id ?: "les_01"
                                }
                                onNavigateToPlayer(target)
                            }
                        )
                        1 -> CourseSyllabusTab(
                            sections = course.sections,
                            isEnrolled = course.isEnrolled,
                            totalHours = course.totalHours,
                            expandedIds = state.expandedSectionIds,
                            onToggleSection = viewModel::onToggleSection,
                            onToggleExpandAll = viewModel::onToggleExpandAll,
                            onLessonClick = { lessonId, _ ->
                                onNavigateToPlayer(lessonId)
                            }
                        )
                        2 -> CourseReviewsTab(
                            course = course,
                            onWriteReviewClick = {
                                Toast.makeText(context, "Mở giao diện viết đánh giá", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                CourseStickyCtaBar(
                    course = course,
                    isEnrolling = state.isEnrolling,
                    onBuyClick = { onNavigateToPayment(course.id) },
                    onEnrollFreeClick = {
                        viewModel.onEnrollClick(
                            onPaymentRequired = {
                                Toast.makeText(context, "Khóa học có phí, vui lòng mua để mở khóa", Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onContinueClick = {
                        val isCompleted = course.isEnrolled && course.progressPercent >= 100
                        val targetLesson = if (isCompleted) {
                            course.sections.firstOrNull()?.lessons?.firstOrNull()?.id ?: "les_01"
                        } else {
                            course.lastLessonId
                                ?: course.sections.firstOrNull()?.lessons?.firstOrNull()?.id
                                ?: "les_01"
                        }
                        onNavigateToPlayer(targetLesson)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun CourseHeaderMedia(
    thumbnailUrl: String,
    isEnrolled: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onPlayPreview: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.9f)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.75f),
                                Color.Black.copy(alpha = 0.20f),
                                Color.Black.copy(alpha = 0.60f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Chia sẻ",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f))
                    .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                    .clickable(onClick = onPlayPreview),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(NebulaBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Xem thử",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (isEnrolled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Success600.copy(alpha = 0.95f))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Đã sở hữu khóa học",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlayPreview)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.RemoveRedEye,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Xem trước",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseInfoSection(course: CourseDetail) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(colors.primaryContainer)
                .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text(
                text = course.categoryName,
                fontFamily = EduMindFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = course.title,
            fontFamily = EduMindFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Warning600,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${course.rating}",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "(${course.reviewCount} đánh giá)",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.People,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${course.studentCount} học viên",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Giảng viên: ",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f)
                )
                Text(
                    text = course.instructor.name,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${course.totalHours} giờ học",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun CourseIntroTab(
    course: CourseDetail,
    onContinueLearning: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val darkSurface = colors.surface.luminance() < colors.onSurface.luminance()
    val completedColor = if (darkSurface) Success100 else Success700
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (course.isEnrolled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Primary600,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tiến độ bài học",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }

                    val isCompleted = course.progressPercent >= 100
                    Text(
                        text = "${course.progressPercent}% hoàn thành",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) completedColor else colors.primary
                    )
                }

                val isCompleted = course.progressPercent >= 100
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isCompleted) Success100 else colors.surfaceVariant)
                ) {
                    if (course.progressPercent > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (course.progressPercent / 100f).coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isCompleted) {
                                        Brush.horizontalGradient(listOf(Success600, Success700))
                                    } else {
                                        NebulaBrush
                                    }
                                )
                        )
                    }
                }

                if (isCompleted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (darkSurface) Success600.copy(alpha = 0.1f) else Success100.copy(alpha = 0.5f))
                            .border(1.dp, Success600.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onContinueLearning)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Success600),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Hoàn thành xuất sắc 100%!",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = completedColor
                                )
                                Text(
                                    text = "Nhấn để ôn tập lại từ bài học đầu tiên",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = completedColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryContainer.copy(alpha = 0.5f))
                            .border(1.dp, colors.primaryContainer, RoundedCornerShape(12.dp))
                            .clickable(onClick = onContinueLearning)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(NebulaBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Đang học dở:",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 10.sp,
                                    color = colors.onPrimaryContainer
                                )
                                Text(
                                    text = course.lastLessonTitle ?: "Bài 5: Vòng lặp For và While",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primaryContainer.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Primary600,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI Trợ giảng tương tác ngữ cảnh",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
                Text(
                    text = "Học viên được hỗ trợ bởi AI Trợ giảng tương tác theo ngữ cảnh bài giảng (hạn mức 50 câu hỏi/ngày và 10 lượt tóm tắt/ngày).",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                    lineHeight = 18.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Giới thiệu khóa học",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }

            Text(
                text = course.description,
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                lineHeight = 18.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = Primary600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${course.totalHours} giờ video HD",
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Primary600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Trợ giảng 24/7",
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = Primary600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "24 bài giảng (4 chương)",
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Laptop,
                            contentDescription = null,
                            tint = Success600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dự án & Thực hành",
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.surfaceVariant)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mục tiêu & Chuẩn đầu ra",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                course.learningObjectives.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Success600,
                            modifier = Modifier
                                .size(15.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item,
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.surfaceVariant)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Yêu cầu tham gia",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                course.requirements.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.onSurfaceVariant.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item,
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Giảng viên hướng dẫn",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NebulaBrush)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = remember(course.instructor.name) {
                            val parts = course.instructor.name.trim().split("\\s+".toRegex())
                            if (parts.size >= 2) "${parts.first().take(1)}${parts.last().take(1)}".uppercase()
                            else course.instructor.name.take(2).uppercase()
                        }
                        Text(
                            text = initials.ifBlank { "GV" },
                            fontFamily = EduMindFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = course.instructor.name,
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = course.instructor.title.ifBlank { "Giảng viên chuyên môn" },
                        fontFamily = EduMindFontFamily,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = Warning600,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append("★ ${course.instructor.rating} Đánh giá")
                            }
                            append("  •  ${course.instructor.courseCount} Khóa học  •  ${course.instructor.studentCount} học viên")
                        },
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            val bioText = course.instructor.bio
            if (!bioText.isNullOrBlank()) {
                var isExpanded by rememberSaveable { mutableStateOf(false) }

                HorizontalDivider(
                    color = colors.outlineVariant.copy(alpha = 0.6f),
                    thickness = 1.dp
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Text(
                        text = bioText,
                        fontFamily = EduMindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 19.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                        maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (bioText.length > 120) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isExpanded) "Thu gọn ↑" else "Xem thêm ↓",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { isExpanded = !isExpanded }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseSyllabusTab(
    sections: List<CourseSection>,
    isEnrolled: Boolean,
    totalHours: Int = 0,
    expandedIds: Set<String>,
    onToggleSection: (String) -> Unit,
    onToggleExpandAll: () -> Unit,
    onLessonClick: (String, Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val darkSurface = colors.surface.luminance() < colors.onSurface.luminance()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner Học thử miễn phí (Chỉ hiện khi Chưa mua)
        val trialLesson = sections.asSequence().flatMap { it.lessons.asSequence() }.firstOrNull { it.isFreePreview }
            ?: sections.firstOrNull()?.lessons?.firstOrNull()
        if (!isEnrolled && trialLesson != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFEFF6FF).copy(alpha = 0.85f),
                                Color(0xFFFAF5FF).copy(alpha = 0.85f),
                                Color(0xFFFDF2F8).copy(alpha = 0.65f)
                            )
                        ),
                        alpha = if (darkSurface) 0.1f else 1f
                    )
                    .border(
                        width = 1.dp,
                        color = colors.primary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        onLessonClick(trialLesson.id, true)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NebulaBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Học thử miễn phí: ${trialLesson.title}",
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Trải nghiệm chất lượng video & Trợ giảng AI",
                                fontFamily = EduMindFontFamily,
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Xem thử",
                            fontFamily = EduMindFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                }
            }
        }

        val totalSections = sections.size
        val totalLessons = sections.sumOf { it.lessons.size }
        val hoursText = if (totalHours > 0) "${totalHours}h tổng cộng" else "14h tổng cộng"

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$totalSections Chương • $totalLessons Bài giảng • $hoursText",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.75f)
            )

            Text(
                text = if (expandedIds.size == sections.size) "Thu gọn tất cả" else "Mở rộng tất cả",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.clickable(onClick = onToggleExpandAll)
            )
        }

        sections.forEachIndexed { index, section ->
            val isExpanded = expandedIds.contains(section.id)
            val completedCount = section.lessons.count { it.isCompleted }
            val isCompletedChapter = section.lessons.isNotEmpty() && completedCount == section.lessons.size
            val isCurrentChapter = isEnrolled && !isCompletedChapter && index == 0
            val isLockedChapter = !isEnrolled && index > 0

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(
                        width = if (isCurrentChapter) 1.5.dp else 1.dp,
                        color = if (isCurrentChapter) colors.primary.copy(alpha = 0.3f) else colors.outlineVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isCurrentChapter) colors.primaryContainer.copy(alpha = 0.5f) else colors.surfaceVariant
                        )
                        .clickable {
                            if (isLockedChapter) {
                                onLessonClick("", false)
                            } else {
                                onToggleSection(section.id)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isLockedChapter -> colors.surfaceVariant
                                        isCurrentChapter -> colors.primaryContainer
                                        else -> colors.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLockedChapter) Icons.Default.Lock else Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = when {
                                    isLockedChapter -> colors.onSurfaceVariant.copy(alpha = 0.5f)
                                    isCurrentChapter -> colors.onPrimaryContainer
                                    else -> colors.onSurfaceVariant.copy(alpha = 0.9f)
                                },
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = section.title,
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrentChapter) colors.onPrimaryContainer else colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    isCompletedChapter -> "${section.lessons.size} bài giảng • 45 phút • Đã hoàn thành 100%"
                                    isCurrentChapter -> "${section.lessons.size} bài giảng • ${section.durationSummary.ifBlank { "1h 20p" }}"
                                    !isEnrolled && section.lessons.any { it.isFreePreview } -> "${section.lessons.size} bài giảng • ${section.durationSummary.ifBlank { "45 phút" }} • ${section.lessons.count { it.isFreePreview }} bài học thử"
                                    else -> "${section.lessons.size} bài giảng • ${section.durationSummary.ifBlank { "1h 20p" }}"
                                },
                                fontFamily = EduMindFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isCompletedChapter || isCurrentChapter) FontWeight.Medium else FontWeight.Normal,
                                color = when {
                                    isCompletedChapter -> if (darkSurface) Success100 else Success700
                                    isCurrentChapter -> colors.onPrimaryContainer
                                    else -> colors.onSurfaceVariant.copy(alpha = 0.75f)
                                }
                            )
                        }
                    }

                    if (isLockedChapter) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Đã khóa",
                                fontFamily = EduMindFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = if (isCurrentChapter) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = isExpanded && !isLockedChapter) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
                    ) {
                        section.lessons.forEachIndexed { lessonIndex, lesson ->
                            val isCompleted = lesson.isCompleted
                            val isCurrent = isEnrolled && !isCompleted && lesson.isCurrent
                            val isFreeTrial = !isEnrolled && index == 0 && lessonIndex == 0
                            val isUnlocked = isEnrolled || isFreeTrial

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isFreeTrial -> colors.primaryContainer.copy(alpha = 0.5f)
                                            isCurrent -> colors.primaryContainer.copy(alpha = 0.5f)
                                            else -> colors.surface
                                        }
                                    )
                                    .then(
                                        if (isFreeTrial || isCurrent) {
                                            Modifier.drawBehind {
                                                drawRect(
                                                    color = Primary600,
                                                    topLeft = Offset.Zero,
                                                    size = Size(4.dp.toPx(), size.height)
                                                )
                                            }
                                        } else Modifier
                                    )
                                    .clickable { onLessonClick(lesson.id, isUnlocked) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    when {
                                        isCompleted -> {
                                            Box(
                                                modifier = Modifier.size(26.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(Success600),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        isCurrent -> {
                                            Box(
                                                modifier = Modifier.size(26.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(NebulaBrush),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                        isFreeTrial -> {
                                            Box(
                                                modifier = Modifier.size(26.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(NebulaBrush),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                        isUnlocked -> {
                                            Box(
                                                modifier = Modifier.size(26.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.surfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = colors.onSurfaceVariant.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier.size(26.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.surfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = null,
                                                        tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = lesson.title,
                                            fontFamily = EduMindFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (isFreeTrial || isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isCurrent -> colors.onPrimaryContainer
                                                isFreeTrial -> colors.onSurface
                                                isUnlocked -> colors.onSurface
                                                else -> colors.onSurfaceVariant.copy(alpha = 0.75f)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = when {
                                                    lesson.type == LessonType.QUIZ -> "Quiz kiểm tra • ${lesson.durationText}"
                                                    else -> "Thời lượng: ${lesson.durationText}"
                                                },
                                                fontFamily = EduMindFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal,
                                                color = if (isCurrent || isFreeTrial) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                            if (isFreeTrial) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(colors.primaryContainer)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Học thử miễn phí",
                                                        fontFamily = EduMindFontFamily,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                when {
                                    isCurrent -> {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NebulaBrush)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Tiếp tục",
                                                fontFamily = EduMindFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    isFreeTrial -> {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NebulaBrush)
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Học ngay",
                                                fontFamily = EduMindFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    isCompleted -> {
                                        Box(
                                            modifier = Modifier.width(58.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (lesson.type == LessonType.QUIZ) Icons.Outlined.CheckCircle else Icons.Outlined.PlayArrow,
                                                contentDescription = null,
                                                tint = if (lesson.type == LessonType.QUIZ) Primary600 else Success600.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    !isUnlocked -> {
                                        Box(
                                            modifier = Modifier.width(58.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (lesson.type == LessonType.QUIZ) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = if (lesson.type == LessonType.QUIZ) colors.onSurfaceVariant.copy(alpha = 0.5f) else colors.outline,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (lessonIndex < section.lessons.size - 1) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(colors.surfaceVariant)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseReviewsTab(
    course: CourseDetail,
    onWriteReviewClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val darkSurface = colors.surface.luminance() < colors.onSurface.luminance()
    var selectedFilterTag by remember { mutableStateOf("Tất cả (${course.reviewCount})") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(end = 16.dp)
                ) {
                    Text(
                        text = "${course.rating}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        repeat(5) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Warning600,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "${course.reviewCount} đánh giá",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(72.dp)
                        .background(colors.outlineVariant)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RatingDistributionBar(star = "5", percent = 78, percentText = "78%")
                    RatingDistributionBar(star = "4", percent = 16, percentText = "16%")
                    RatingDistributionBar(star = "3", percent = 4, percentText = "4%")
                    RatingDistributionBar(star = "2", percent = 1, percentText = "1%")
                    RatingDistributionBar(star = "1", percent = 1, percentText = "1%")
                }
            }
        }

        if (course.isEnrolled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFEFF6FF), Color(0xFFFAF5FF), Color(0xFFFDF2F8))
                        ),
                        alpha = if (darkSurface) 0.1f else 1f
                    )
                    .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NebulaBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Viết đánh giá của bạn",
                                fontFamily = EduMindFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Success100)
                                    .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Success700,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Tiến độ ${course.progressPercent}%",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Success700
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Đủ điều kiện gửi nhận xét (≥20% tiến độ)",
                            fontFamily = EduMindFontFamily,
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NebulaBrush)
                        .clickable(onClick = onWriteReviewClick),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Viết đánh giá ngay",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Chỉ học viên đã mua khóa học và hoàn thành từ 20% bài giảng mới có thể gửi nhận xét.",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                    lineHeight = 16.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chips = listOf("Tất cả (${course.reviewCount})", "5 sao (110)", "Có nhận xét AI", "Mới nhất")
            chips.forEach { chipText ->
                val isSelected = chipText == selectedFilterTag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isSelected) {
                                Modifier.background(NebulaBrush)
                            } else {
                                Modifier
                                    .background(colors.surface)
                                    .border(
                                        width = 1.dp,
                                        color = colors.outlineVariant,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            }
                        )
                        .clickable { selectedFilterTag = chipText }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = chipText,
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) Color.White else colors.onSurfaceVariant.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ReviewCardItem(
                avatarText = "TM",
                name = "Trần Thị Mai",
                time = "2 ngày trước",
                rating = 5,
                content = "Khóa học cực kỳ chi tiết cho người mới. Điểm mình thích nhất là tính năng AI Trợ giảng: đoạn nào xem video chưa hiểu chỉ cần bấm hỏi là AI trích dẫn giải thích ngay!"
            )
            ReviewCardItem(
                avatarText = "LA",
                name = "Lê Tuấn Anh",
                time = "1 tuần trước",
                rating = 5,
                content = "Thầy Nam giảng rất thực tế, không lý thuyết suông. Bài tập chương 2 hơi thử thách một chút nhưng làm xong hiểu sâu bản chất vòng lặp luôn."
            )
            ReviewCardItem(
                avatarText = "DM",
                name = "Đặng Đức Minh",
                time = "2 tuần trước",
                rating = 5,
                content = "Video nét 1080p, phụ đề AI nhận diện tiếng Việt rất chuẩn. Mong app ra thêm khóa Django chuyên sâu sau khóa này."
            )
        }
    }
}

@Composable
private fun RatingDistributionBar(
    star: String,
    percent: Int,
    percentText: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = star,
            fontFamily = EduMindFontFamily,
            fontSize = 10.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.width(12.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (percent / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Warning600)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = percentText,
            fontFamily = EduMindFontFamily,
            fontSize = 10.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ReviewCardItem(
    avatarText: String,
    name: String,
    time: String,
    rating: Int,
    content: String
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarText,
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = name,
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        text = time,
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(rating) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Warning600,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Text(
            text = content,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            color = colors.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun CourseStickyCtaBar(
    course: CourseDetail,
    isEnrolling: Boolean,
    onBuyClick: () -> Unit,
    onEnrollFreeClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    if (course.isEnrolled) {
        val isCompleted = course.progressPercent >= 100
        val lessonShortName = remember(course.lastLessonTitle) {
            val raw = course.lastLessonTitle ?: "Bài 5"
            val match = Regex("""Bài\s*\d+""", RegexOption.IGNORE_CASE).find(raw)
            match?.value ?: (if (raw.contains(":")) raw.substringBefore(":").trim() else raw.take(10).trim())
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(width = 1.dp, color = colors.outlineVariant)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isCompleted) {
                            Brush.horizontalGradient(listOf(Success600, Success700))
                        } else {
                            NebulaBrush
                        }
                    )
                    .clickable(onClick = onContinueClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.Replay else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCompleted) "Ôn tập khóa học (Học lại từ đầu)" else "Tiếp tục học ($lessonShortName)",
                        fontFamily = EduMindFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    } else {
        val isFree = course.priceVnd == 0L
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(width = 1.dp, color = colors.outlineVariant)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isFree) "Miễn phí" else course.priceVnd.toVnd(),
                    fontFamily = EduMindFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    style = if (isFree) {
                        TextStyle(color = Success600)
                    } else {
                        TextStyle(brush = NebulaBrush)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(NebulaBrush)
                    .clickable(
                        enabled = !isEnrolling,
                        onClick = if (isFree) onEnrollFreeClick else onBuyClick
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isEnrolling) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isFree) "Đăng ký miễn phí" else "Mua khóa học",
                            fontFamily = EduMindFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

