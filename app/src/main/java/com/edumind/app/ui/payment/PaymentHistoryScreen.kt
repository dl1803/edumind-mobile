package com.edumind.app.ui.payment

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.R
import com.edumind.app.data.model.response.PaymentHistoryItem
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.ui.common.EmptyStateView
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.common.shimmer
import com.edumind.app.ui.theme.BgCanvasMobile
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error100
import com.edumind.app.ui.theme.Error700
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.NebulaTextBrush
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Success100
import com.edumind.app.ui.theme.Success700
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning700
import com.edumind.app.util.formatPaymentDateTime
import com.edumind.app.util.formatVnd

@Composable
fun PaymentHistoryScreen(
    onBackClick: () -> Unit,
    onPendingOrderClick: (String) -> Unit,
    onExploreCourses: () -> Unit,
    viewModel: PaymentHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    PaymentHistoryContent(
        state = state,
        onBackClick = onBackClick,
        onSelectFilter = viewModel::selectFilter,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onPendingOrderClick = onPendingOrderClick,
        onExploreCourses = onExploreCourses
    )
}

@Composable
private fun PaymentHistoryContent(
    state: PaymentHistoryUiState,
    onBackClick: () -> Unit,
    onSelectFilter: (PaymentHistoryFilter) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onPendingOrderClick: (String) -> Unit,
    onExploreCourses: () -> Unit
) {
    val listState = rememberLazyListState()
    val nearEnd by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= layout.totalItemsCount - 3
        }
    }
    val shouldLoadMore = nearEnd && state.hasMore && !state.isLoading &&
        !state.isLoadingMore && !state.loadMoreFailed
    LaunchedEffect(shouldLoadMore, state.filter, state.page) {
        if (shouldLoadMore) onLoadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvasMobile)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
                    text = "Lịch sử thanh toán",
                    fontFamily = EduMindFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral900
                )
            }
            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PaymentHistoryFilter.entries) { filter ->
                    HistoryFilterChip(
                        label = filter.label,
                        isSelected = state.filter == filter,
                        onClick = { onSelectFilter(filter) }
                    )
                }
            }
            HorizontalDivider(color = Neutral100, thickness = 1.dp)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Neutral100)
                                    .shimmer()
                            )
                        }
                    }
                }
                state.errorMessage != null -> {
                    ErrorView(
                        message = state.errorMessage,
                        modifier = Modifier.align(Alignment.Center),
                        onRetry = onRetry
                    )
                }
                state.items.isEmpty() -> {
                    EmptyStateView(
                        title = "Chưa có giao dịch nào.",
                        modifier = Modifier.align(Alignment.Center),
                        message = "Các giao dịch mua khóa học sẽ được hiển thị tự động tại đây.",
                        actionText = "Khám phá khóa học ngay",
                        onAction = onExploreCourses
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "DANH SÁCH GIAO DỊCH",
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Neutral500,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(state.items, key = { it.orderId }) { item ->
                            PaymentHistoryRow(item = item, onPendingOrderClick = onPendingOrderClick)
                        }
                        item {
                            if (state.isLoadingMore) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = Primary700,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            } else if (state.loadMoreFailed) {
                                Text(
                                    text = "Không tải thêm được. Bấm để thử lại",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Primary700,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onLoadMore)
                                        .padding(vertical = 12.dp)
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
private fun HistoryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundModifier = if (isSelected) {
        Modifier.background(NebulaGradient)
    } else {
        Modifier
            .background(Color.White)
            .border(1.dp, Neutral200, RoundedCornerShape(9999.dp))
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9999.dp))
            .then(backgroundModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else Neutral700
        )
    }
}

@Composable
private fun PaymentHistoryRow(
    item: PaymentHistoryItem,
    onPendingOrderClick: (String) -> Unit
) {
    val status = when (item.status) {
        PaymentStatus.PAID -> HistoryStatusStyle(R.drawable.ic_ph_seal_check, "Đã thanh toán", Success700, Success100)
        PaymentStatus.PENDING -> HistoryStatusStyle(R.drawable.ic_ph_clock_countdown, "Đang chờ", Warning700, Warning100)
        PaymentStatus.FAILED -> HistoryStatusStyle(R.drawable.ic_ph_warning_circle, "Thất bại", Error700, Error100)
        PaymentStatus.CANCELLED -> HistoryStatusStyle(R.drawable.ic_ph_prohibit, "Đã hủy", Neutral600, Neutral100)
        PaymentStatus.EXPIRED -> HistoryStatusStyle(R.drawable.ic_ph_hourglass_low, "Hết hạn", Neutral600, Neutral100)
        PaymentStatus.UNKNOWN -> HistoryStatusStyle(R.drawable.ic_ph_question, "Không xác định", Neutral600, Neutral100)
    }
    val isPending = item.status == PaymentStatus.PENDING
    val isInactiveAmount = item.status == PaymentStatus.FAILED ||
        item.status == PaymentStatus.CANCELLED ||
        item.status == PaymentStatus.EXPIRED
    val shape = RoundedCornerShape(12.dp)
    val clickModifier = if (isPending) {
        Modifier.clickable(role = Role.Button) { onPendingOrderClick(item.orderId) }
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, if (isPending) Primary200 else Neutral200, shape)
            .then(clickModifier)
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .fillMaxHeight()
                .background(status.color),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(status.iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(1.dp).fillMaxHeight().background(Neutral200))
        Column(
            modifier = Modifier.weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mã đơn: ${item.orderCode}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    color = Neutral900,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = status.color,
                    modifier = Modifier
                        .background(status.badgeBackground, RoundedCornerShape(percent = 50))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider(color = Neutral200)
            Text(
                text = item.courseTitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Neutral900,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatVnd(item.amount),
                    style = MaterialTheme.typography.bodyLarge.copy(brush = NebulaTextBrush),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isInactiveAmount) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = formatPaymentDateTime(item.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = Neutral500,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            if (isPending) {
                Text(
                    text = "Xem trạng thái",
                    style = MaterialTheme.typography.bodySmall,
                    color = Primary700,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

private data class HistoryStatusStyle(
    @DrawableRes val iconRes: Int,
    val label: String,
    val color: Color,
    val badgeBackground: Color
)

@Preview(showBackground = true)
@Composable
private fun PaymentHistoryLoadedPreview() {
    EduMindTheme(darkTheme = false) {
        PaymentHistoryContent(
            state = PaymentHistoryUiState(
                filter = PaymentHistoryFilter.ALL,
                isLoading = false,
                items = listOf(
                    PaymentHistoryItem("1", "EDU000001", "Lập trình Python chuyên sâu & Phân tích Dữ liệu", 499_000L, PaymentStatus.PAID, "2026-12-01T09:30:00Z", "FT-SEED-1"),
                    PaymentHistoryItem("2", "EDU000002", "Kỹ thuật Prompt Engineering & Tích hợp LLM", 299_000L, PaymentStatus.PENDING, "2026-12-03T14:05:00Z"),
                    PaymentHistoryItem("3", "EDU000003", "Thiết kế Giao diện UI/UX Hiện đại với Figma", 510_000L, PaymentStatus.FAILED, "2026-12-04T10:15:00Z"),
                    PaymentHistoryItem("4", "EDU000004", "Android Jetpack Compose", 399_000L, PaymentStatus.CANCELLED, "2026-12-05T16:40:00Z")
                )
            ),
            onBackClick = {},
            onSelectFilter = {},
            onRetry = {},
            onLoadMore = {},
            onPendingOrderClick = {},
            onExploreCourses = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PaymentHistoryEmptyPreview() {
    EduMindTheme(darkTheme = false) {
        PaymentHistoryContent(
            state = PaymentHistoryUiState(
                filter = PaymentHistoryFilter.PAID,
                isLoading = false,
                items = emptyList()
            ),
            onBackClick = {},
            onSelectFilter = {},
            onRetry = {},
            onLoadMore = {},
            onPendingOrderClick = {},
            onExploreCourses = {}
        )
    }
}
