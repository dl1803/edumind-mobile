package com.edumind.app.ui.payment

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.data.model.response.PaymentHistoryItem
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.ui.common.EmptyStateView
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.common.shimmer
import com.edumind.app.ui.theme.BgCanvasMobile
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error600
import com.edumind.app.ui.theme.Error700
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral400
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Neutral950
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.theme.Success700
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.ui.theme.Warning700
import com.edumind.app.util.formatPaymentDateTime
import com.edumind.app.util.formatVnd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentHistoryScreen(
    onBackClick: () -> Unit,
    onPendingOrderClick: (String) -> Unit,
    onExploreCourses: () -> Unit,
    viewModel: PaymentHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var selectedPaidItem by remember { mutableStateOf<PaymentHistoryItem?>(null) }

    PaymentHistoryContent(
        state = state,
        selectedPaidItem = selectedPaidItem,
        onBackClick = onBackClick,
        onSelectFilter = viewModel::selectFilter,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onPaidOrderClick = { selectedPaidItem = it },
        onDismissPaidSheet = { selectedPaidItem = null },
        onPendingOrderClick = onPendingOrderClick,
        onExploreCourses = onExploreCourses
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentHistoryContent(
    state: PaymentHistoryUiState,
    selectedPaidItem: PaymentHistoryItem?,
    onBackClick: () -> Unit,
    onSelectFilter: (PaymentHistoryFilter) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onPaidOrderClick: (PaymentHistoryItem) -> Unit,
    onDismissPaidSheet: () -> Unit,
    onPendingOrderClick: (String) -> Unit,
    onExploreCourses: () -> Unit
) {
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMore && !state.isLoading && !state.isLoadingMore && !state.loadMoreFailed &&
                lastVisible >= state.items.size - 2
        }
    }
    LaunchedEffect(shouldLoadMore) {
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
                            val onClick: (() -> Unit)? = when (item.status) {
                                PaymentStatus.PAID -> ({ onPaidOrderClick(item) })
                                PaymentStatus.PENDING -> ({ onPendingOrderClick(item.orderId) })
                                else -> null
                            }
                            PaymentHistoryRow(item = item, onClick = onClick)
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

    selectedPaidItem?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissPaidSheet,
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Chi tiết giao dịch",
                    fontFamily = EduMindFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral950
                )
                HorizontalDivider(color = Neutral100, thickness = 1.dp)
                DetailRow("Khóa học", item.courseTitle)
                DetailRow("Mã đơn hàng", item.orderCode, isMonospace = true)
                DetailRow("Số tiền", formatVnd(item.amount), isMonospace = true)
                item.transactionId?.let { DetailRow("Mã giao dịch", it, isMonospace = true) }
                DetailRow("Thời gian tạo đơn", formatPaymentDateTime(item.createdAt), isMonospace = true)
                Spacer(Modifier.height(16.dp))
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
    onClick: (() -> Unit)?
) {
    val (statusIcon, iconTint, statusLabel, statusColor) = when (item.status) {
        PaymentStatus.PAID -> Quad(Icons.Filled.CheckCircle, Success600, "Đã thanh toán", Success700)
        PaymentStatus.PENDING -> Quad(Icons.Filled.HourglassEmpty, Warning600, "Đang chờ", Warning700)
        PaymentStatus.FAILED -> Quad(Icons.Filled.Cancel, Error600, "Thất bại", Error700)
        PaymentStatus.CANCELLED -> Quad(Icons.Filled.Cancel, Neutral500, "Đã hủy", Neutral600)
        PaymentStatus.EXPIRED -> Quad(Icons.Filled.Info, Neutral500, "Hết hạn", Neutral600)
        PaymentStatus.UNKNOWN -> Quad(Icons.Filled.Info, Neutral500, "Không xác định", Neutral600)
    }
    val isInactiveAmount = item.status == PaymentStatus.FAILED ||
        item.status == PaymentStatus.CANCELLED ||
        item.status == PaymentStatus.EXPIRED
    val borderColor = if (item.status == PaymentStatus.PAID) Primary200 else Neutral200
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .then(clickModifier)
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.courseTitle,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Text(
                    text = statusLabel,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatVnd(item.amount),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isInactiveAmount) Neutral400 else Neutral900,
                    textDecoration = if (isInactiveAmount) TextDecoration.LineThrough else TextDecoration.None
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatPaymentDateTime(item.createdAt),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Neutral400
                    )
                    if (onClick != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Neutral400,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Text(
                text = "Mã đơn: ${item.orderCode}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Neutral500
            )
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isMonospace: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral500
        )
        Text(
            text = value,
            fontFamily = if (isMonospace) FontFamily.Monospace else EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Neutral900,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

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
            selectedPaidItem = null,
            onBackClick = {},
            onSelectFilter = {},
            onRetry = {},
            onLoadMore = {},
            onPaidOrderClick = {},
            onDismissPaidSheet = {},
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
            selectedPaidItem = null,
            onBackClick = {},
            onSelectFilter = {},
            onRetry = {},
            onLoadMore = {},
            onPaidOrderClick = {},
            onDismissPaidSheet = {},
            onPendingOrderClick = {},
            onExploreCourses = {}
        )
    }
}
