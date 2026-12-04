package com.edumind.app.ui.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.data.model.response.AppNotification
import com.edumind.app.data.model.response.NotificationTargetType
import com.edumind.app.data.model.response.NotificationType
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.common.SkeletonBox
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error500
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral400
import com.edumind.app.ui.theme.Neutral50
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Primary100
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Success600
import com.edumind.app.util.NotificationDayGroup
import com.edumind.app.util.NotificationTimeFormatter

private const val LOAD_MORE_THRESHOLD = 3

@Composable
fun NotificationScreen(
    onBackClick: () -> Unit,
    onCourseClick: (String) -> Unit,
    onLessonClick: (String) -> Unit,
    viewModel: NotificationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    NotificationContent(
        state = uiState,
        onBackClick = onBackClick,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onMarkAllRead = viewModel::markAllRead,
        onItemClick = { item ->
            viewModel.markRead(item.id)
            val targetId = item.targetId.orEmpty()
            when (item.targetType) {
                NotificationTargetType.COURSE -> if (targetId.isNotBlank()) onCourseClick(targetId)
                NotificationTargetType.LESSON -> if (targetId.isNotBlank()) onLessonClick(targetId)
                NotificationTargetType.PAYMENT, null -> Unit
            }
        }
    )
}

@Composable
fun NotificationContent(
    state: NotificationUiState,
    onBackClick: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onItemClick: (AppNotification) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        NotificationTopBar(
            unreadCount = state.unreadCount,
            showMarkAllRead = state.items.isNotEmpty(),
            canMarkAllRead = state.items.isNotEmpty() && state.unreadCount > 0,
            onBackClick = onBackClick,
            onMarkAllRead = onMarkAllRead
        )
        HorizontalDivider(thickness = 1.dp, color = Neutral100)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading && state.items.isEmpty() -> NotificationSkeletonList()
                state.errorMessage != null && state.items.isEmpty() -> ErrorView(
                    message = state.errorMessage.orEmpty(),
                    modifier = Modifier.align(Alignment.Center),
                    onRetry = onRetry
                )
                state.isEmpty -> NotificationEmptyState(
                    onBackClick = onBackClick,
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> NotificationList(
                    state = state,
                    onRefresh = onRefresh,
                    onLoadMore = onLoadMore,
                    onItemClick = onItemClick
                )
            }
        }
    }
}

@Composable
private fun NotificationTopBar(
    unreadCount: Int,
    showMarkAllRead: Boolean,
    canMarkAllRead: Boolean,
    onBackClick: () -> Unit,
    onMarkAllRead: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Quay lại",
                tint = Neutral700
            )
        }
        Text(
            text = "Thông báo",
            fontFamily = EduMindFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            color = Neutral900
        )
        if (unreadCount > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .clip(CircleShape)
                    .background(Error500)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = unreadCount.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (showMarkAllRead) {
            TextButton(onClick = onMarkAllRead, enabled = canMarkAllRead) {
                Text(
                    text = "Đọc tất cả",
                    fontFamily = EduMindFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = if (canMarkAllRead) Primary700 else Neutral400
                )
            }
        }
    }
}

@Composable
private fun NotificationEmptyState(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String = "Quay lại Trang chủ"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(120.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Primary100.copy(alpha = 0.7f))
                    .border(1.dp, Primary200, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = Primary700,
                    modifier = Modifier.size(60.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Success600)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Chưa có thông báo nào",
            fontFamily = EduMindFontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Neutral900,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Các thông báo mới về khóa học, bài tập, giao dịch và hệ thống sẽ xuất hiện tại đây.",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral500,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 280.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Primary700)
                .clickable(role = Role.Button, onClick = onBackClick),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = actionLabel,
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationList(
    state: NotificationUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (AppNotification) -> Unit
) {
    val listState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()
    val nowMillis = remember(state.items) { System.currentTimeMillis() }
    val grouped = remember(state.items, nowMillis) {
        state.items.groupBy { NotificationTimeFormatter.dayGroup(it.createdAtMillis, nowMillis) }
    }

    if (pullRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            onRefresh()
        }
    }
    LaunchedEffect(state.isRefreshing) {
        if (!state.isRefreshing) {
            pullRefreshState.endRefresh()
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore, state.items.size) {
        if (shouldLoadMore) onLoadMore()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(pullRefreshState.nestedScrollConnection)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            NotificationDayGroup.entries.forEach { group ->
                val groupItems = grouped[group].orEmpty()
                if (groupItems.isNotEmpty()) {
                    item(key = "header_${group.name}") {
                        NotificationGroupHeader(label = group.label)
                    }
                    items(groupItems, key = { it.id }) { notification ->
                        NotificationItem(
                            notification = notification,
                            nowMillis = nowMillis,
                            onClick = { onItemClick(notification) }
                        )
                        HorizontalDivider(thickness = 1.dp, color = Neutral100)
                    }
                }
            }
            if (state.isLoadingMore) {
                item(key = "loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Primary700,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }

        if (pullRefreshState.isRefreshing || pullRefreshState.progress > 0f) {
            PullToRefreshContainer(
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun NotificationGroupHeader(label: String) {
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .background(Neutral50)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        fontFamily = EduMindFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = Neutral500
    )
}

@Composable
private fun NotificationSkeletonList() {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBox(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(16.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.6f).height(16.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(12.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
                }
            }
        }
    }
}

private val PreviewItems = listOf(
    AppNotification(
        id = "preview_1",
        title = "Bài học mới: Cấu trúc Dữ liệu Nâng cao trong Python",
        body = "Giảng viên TS. Lê Hoàng Nam vừa xuất bản video bài giảng chương 4 kèm bài tập thực hành AI.",
        type = NotificationType.COURSE,
        isRead = false,
        createdAtMillis = System.currentTimeMillis() - 10 * 60_000L,
        targetType = NotificationTargetType.COURSE,
        targetId = "mock-course-01"
    ),
    AppNotification(
        id = "preview_2",
        title = "Xác nhận thanh toán học phí thành công",
        body = "Giao dịch VietQR đơn hàng TX-2026-8891 (1.290.000 ₫) đã hoàn tất. Khóa học đã mở vĩnh viễn.",
        type = NotificationType.PAYMENT,
        isRead = false,
        createdAtMillis = System.currentTimeMillis() - 2 * 3_600_000L,
        targetType = NotificationTargetType.PAYMENT
    ),
    AppNotification(
        id = "preview_3",
        title = "Nhắc nhở: Bạn còn bài kiểm tra trắc nghiệm chưa làm",
        body = "Bài kiểm tra 15 phút về Cú pháp Python cơ bản sẽ kết thúc đợt ôn tập tuần này vào 23:59.",
        type = NotificationType.EXERCISE,
        isRead = false,
        createdAtMillis = System.currentTimeMillis() - 24 * 3_600_000L,
        targetType = NotificationTargetType.LESSON,
        targetId = "mock-lesson-01"
    ),
    AppNotification(
        id = "preview_4",
        title = "Thông báo bảo trì máy chủ định kỳ hệ thống",
        body = "EduMind sẽ tiến hành nâng cấp cụm máy chủ AI từ 01:00 đến 03:00 ngày 20/09/2026.",
        type = NotificationType.SYSTEM,
        isRead = true,
        createdAtMillis = System.currentTimeMillis() - 4 * 24 * 3_600_000L
    )
)

@Preview(name = "1. Danh sách thông báo", showBackground = true, heightDp = 720)
@Composable
private fun NotificationListPreview() {
    EduMindTheme {
        NotificationContent(
            state = NotificationUiState(isLoading = false, items = PreviewItems, unreadCount = 3)
        )
    }
}

@Preview(name = "2. Đang tải (Shimmer)", showBackground = true, heightDp = 720)
@Composable
private fun NotificationLoadingPreview() {
    EduMindTheme {
        NotificationContent(state = NotificationUiState(isLoading = true))
    }
}

@Preview(name = "3. Rỗng (Empty)", showBackground = true, heightDp = 720)
@Composable
private fun NotificationEmptyPreview() {
    EduMindTheme {
        NotificationContent(state = NotificationUiState(isLoading = false))
    }
}

@Preview(name = "4. Lỗi tải (Error)", showBackground = true, heightDp = 720)
@Composable
private fun NotificationErrorPreview() {
    EduMindTheme {
        NotificationContent(
            state = NotificationUiState(
                isLoading = false,
                errorMessage = "Không thể tải thông báo. Vui lòng thử lại."
            )
        )
    }
}
