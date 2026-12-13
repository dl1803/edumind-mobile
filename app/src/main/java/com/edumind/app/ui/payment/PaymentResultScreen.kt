package com.edumind.app.ui.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.edumind.app.data.model.response.PaymentStatus
import com.edumind.app.ui.common.EduMindButton
import com.edumind.app.ui.common.EduMindButtonStyle
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error100
import com.edumind.app.ui.theme.Error50
import com.edumind.app.ui.theme.Error600
import com.edumind.app.ui.theme.NebulaTextBrush
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral50
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Neutral950
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary50
import com.edumind.app.ui.theme.Primary600
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Primary800
import com.edumind.app.ui.theme.Success100
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.theme.Success700
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.ui.theme.Warning700
import com.edumind.app.ui.theme.White
import com.edumind.app.util.formatPaymentDateTime
import com.edumind.app.util.formatVnd

@Composable
fun PaymentResultScreen(
    onNavigateToCourse: (String) -> Unit,
    onNavigateToMyCourses: () -> Unit,
    onNavigateToHome: () -> Unit,
    onRetryPayment: (String) -> Unit,
    viewModel: PaymentResultViewModel = hiltViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startPolling()
                Lifecycle.Event.ON_STOP -> viewModel.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (val state = uiState) {
            PaymentResultUiState.Loading -> {
                CircularProgressIndicator(
                    color = Primary700,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is PaymentResultUiState.Error -> {
                ErrorView(
                    message = state.message,
                    modifier = Modifier.align(Alignment.Center),
                    onRetry = viewModel::retry,
                    onClose = onNavigateToHome
                )
            }
            is PaymentResultUiState.Loaded -> {
                PaymentResultLoadedContent(
                    state = state,
                    courseId = viewModel.courseId,
                    onCheckNow = viewModel::checkNow,
                    onNavigateToCourse = onNavigateToCourse,
                    onNavigateToMyCourses = onNavigateToMyCourses,
                    onNavigateToHome = onNavigateToHome,
                    onRetryPayment = onRetryPayment
                )
            }
        }
    }
}

@Composable
private fun PaymentResultLoadedContent(
    state: PaymentResultUiState.Loaded,
    courseId: String?,
    onCheckNow: () -> Unit,
    onNavigateToCourse: (String) -> Unit,
    onNavigateToMyCourses: () -> Unit,
    onNavigateToHome: () -> Unit,
    onRetryPayment: (String) -> Unit
) {
    val presentation = presentationOf(state.status)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        StatusHeroIcon(
            presentation = presentation,
            showSparkleBadge = state.status == PaymentStatus.PAID
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = presentation.title,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = Neutral950,
            fontFamily = EduMindFontFamily,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = presentation.description,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral500,
            fontFamily = EduMindFontFamily,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 290.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OrderSummaryCard(state = state)
        if (state.status == PaymentStatus.PAID) {
            Spacer(modifier = Modifier.height(12.dp))
            UnlockedFeatureCard()
        }
        if (presentation.showDuplicateWarning) {
            Spacer(modifier = Modifier.height(12.dp))
            DuplicatePaymentWarningCard()
        }
        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(16.dp))
        PaymentResultButtons(
            status = state.status,
            isChecking = state.isChecking,
            courseId = courseId,
            onCheckNow = onCheckNow,
            onNavigateToCourse = onNavigateToCourse,
            onNavigateToMyCourses = onNavigateToMyCourses,
            onNavigateToHome = onNavigateToHome,
            onRetryPayment = onRetryPayment
        )
    }
}

@Composable
private fun StatusHeroIcon(
    presentation: ResultPresentation,
    showSparkleBadge: Boolean
) {
    Box(modifier = Modifier.size(80.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(8.dp, presentation.outerRing, CircleShape)
                .background(presentation.innerBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = presentation.icon,
                contentDescription = null,
                tint = presentation.accent,
                modifier = Modifier.size(36.dp)
            )
        }
        if (showSparkleBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(24.dp)
                    .background(Success600, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(state: PaymentResultUiState.Loaded) {
    val hasOrderCode = !state.orderCode.isNullOrBlank()
    val hasDetails = !state.courseTitle.isNullOrBlank() ||
        state.amount != null ||
        (state.status == PaymentStatus.PAID && (!state.transactionId.isNullOrBlank() || !state.paidAt.isNullOrBlank())) ||
        (state.status == PaymentStatus.FAILED && !state.failureReason.isNullOrBlank())

    if (!hasOrderCode && !hasDetails) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Neutral50, RoundedCornerShape(16.dp))
            .border(1.dp, Neutral200, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasOrderCode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mã đơn hàng:",
                    fontSize = 12.sp,
                    color = Neutral500,
                    fontFamily = EduMindFontFamily
                )
                Text(
                    text = state.orderCode.orEmpty(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral900,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (hasDetails) {
                HorizontalDivider(color = Neutral200, thickness = 1.dp)
            }
        }
        state.courseTitle?.takeIf { it.isNotBlank() }?.let { title ->
            SummaryRow(
                label = "Khóa học:",
                value = title,
                valueColor = Neutral900,
                valueWeight = FontWeight.SemiBold
            )
        }
        state.amount?.let { amount ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Số tiền:",
                    fontSize = 12.sp,
                    color = Neutral500,
                    fontFamily = EduMindFontFamily
                )
                Text(
                    text = formatVnd(amount),
                    style = TextStyle(
                        brush = NebulaTextBrush,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }
        if (state.status == PaymentStatus.PAID) {
            state.transactionId?.takeIf { it.isNotBlank() }?.let { txnId ->
                SummaryRow(
                    label = "Mã giao dịch đối soát:",
                    value = txnId,
                    valueColor = Primary700,
                    valueWeight = FontWeight.Bold,
                    valueFontFamily = FontFamily.Monospace
                )
            }
            state.paidAt?.takeIf { it.isNotBlank() }?.let { paidAt ->
                SummaryRow(
                    label = "Thời gian xác nhận:",
                    value = formatPaymentDateTime(paidAt),
                    valueColor = Neutral600,
                    valueWeight = FontWeight.Normal,
                    valueFontFamily = FontFamily.Monospace
                )
            }
        }
        if (state.status == PaymentStatus.FAILED) {
            state.failureReason?.takeIf { it.isNotBlank() }?.let { reason ->
                SummaryRow(
                    label = "Lý do thất bại:",
                    value = reason,
                    valueColor = Error600,
                    valueWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    valueWeight: FontWeight,
    valueFontFamily: FontFamily = EduMindFontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Neutral500,
            fontFamily = EduMindFontFamily
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = valueWeight,
            color = valueColor,
            fontFamily = valueFontFamily,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun UnlockedFeatureCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Primary50, RoundedCornerShape(12.dp))
            .border(1.dp, Primary200, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Primary600, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Đã mở khóa khóa học & AI Trợ giảng",
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Primary800,
                    fontFamily = EduMindFontFamily
                )
                Text(
                    text = "Kích hoạt",
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Success700,
                    fontFamily = EduMindFontFamily,
                    modifier = Modifier
                        .background(Success100, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "Bạn có thể hỏi đáp ngữ cảnh trực tiếp trong từng video bài giảng và nhận tóm tắt kiến thức tự động.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Neutral600,
                fontFamily = EduMindFontFamily
            )
        }
    }
}

@Composable
private fun DuplicatePaymentWarningCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Warning100.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .border(2.dp, Warning600, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = Warning700,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Nếu bạn ĐÃ CHUYỂN KHOẢN thành công:",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Warning700,
                fontFamily = EduMindFontFamily
            )
        }
        Text(
            text = buildAnnotatedString {
                append("Vui lòng ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append("KHÔNG bấm thanh toán lại ngay")
                }
                append(" để tránh bị trừ tiền 2 lần. Một số ngân hàng có thể mất từ 1 đến 3 phút để chuyển tiếp đối soát. Hãy bấm ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append("Kiểm tra lại trạng thái")
                }
                append(" để cập nhật.")
            },
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral900,
            fontFamily = EduMindFontFamily
        )
    }
}

@Composable
private fun PaymentResultButtons(
    status: PaymentStatus,
    isChecking: Boolean,
    courseId: String?,
    onCheckNow: () -> Unit,
    onNavigateToCourse: (String) -> Unit,
    onNavigateToMyCourses: () -> Unit,
    onNavigateToHome: () -> Unit,
    onRetryPayment: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (status) {
            PaymentStatus.PAID -> {
                EduMindButton(
                    text = "Bắt đầu học ngay",
                    onClick = {
                        if (courseId != null) onNavigateToCourse(courseId) else onNavigateToMyCourses()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TertiaryNavigationButton(
                    text = "Về màn hình Trang chủ",
                    icon = Icons.Filled.Home,
                    onClick = onNavigateToHome
                )
            }
            PaymentStatus.PENDING -> {
                EduMindButton(
                    text = "Kiểm tra lại trạng thái",
                    onClick = onCheckNow,
                    loading = isChecking,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TertiaryNavigationButton(
                    text = if (courseId != null) "Quay lại khóa học" else "Về màn hình Trang chủ",
                    icon = if (courseId != null) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Home,
                    onClick = {
                        if (courseId != null) onNavigateToCourse(courseId) else onNavigateToHome()
                    }
                )
            }
            PaymentStatus.EXPIRED -> {
                EduMindButton(
                    text = "Kiểm tra lại trạng thái",
                    onClick = onCheckNow,
                    loading = isChecking,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (courseId != null) {
                    EduMindButton(
                        text = "Thanh toán lại (tạo mã mới)",
                        onClick = { onRetryPayment(courseId) },
                        style = EduMindButtonStyle.Outlined,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = Primary600,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TertiaryNavigationButton(
                        text = "Quay lại khóa học",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = { onNavigateToCourse(courseId) }
                    )
                } else {
                    TertiaryNavigationButton(
                        text = "Về màn hình Trang chủ",
                        icon = Icons.Filled.Home,
                        onClick = onNavigateToHome
                    )
                }
            }
            PaymentStatus.CANCELLED -> {
                EduMindButton(
                    text = if (courseId != null) "Thanh toán lại (tạo mã mới)" else "Về màn hình Trang chủ",
                    onClick = {
                        if (courseId != null) onRetryPayment(courseId) else onNavigateToHome()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (courseId != null) Icons.Filled.QrCode2 else Icons.Filled.Home,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (courseId != null) {
                    TertiaryNavigationButton(
                        text = "Về màn hình Trang chủ",
                        icon = Icons.Filled.Home,
                        onClick = onNavigateToHome
                    )
                }
            }
            else -> {
                EduMindButton(
                    text = if (courseId != null) "Thử lại" else "Về màn hình Trang chủ",
                    onClick = {
                        if (courseId != null) onRetryPayment(courseId) else onNavigateToHome()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (courseId != null) Icons.Filled.Refresh else Icons.Filled.Home,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (courseId != null) {
                    TertiaryNavigationButton(
                        text = "Về màn hình Trang chủ",
                        icon = Icons.Filled.Home,
                        onClick = onNavigateToHome
                    )
                }
            }
        }
    }
}

@Composable
private fun TertiaryNavigationButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(Neutral100, shape)
            .border(1.dp, Neutral200, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Neutral600,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Neutral700,
            fontFamily = EduMindFontFamily
        )
    }
}

private data class ResultPresentation(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val innerBg: Color,
    val outerRing: Color,
    val showDuplicateWarning: Boolean
)

private fun presentationOf(status: PaymentStatus): ResultPresentation = when (status) {
    PaymentStatus.PAID -> ResultPresentation(
        "Thanh toán thành công!",
        "Chúc mừng bạn đã sở hữu khóa học. Khóa học và AI Trợ giảng đã sẵn sàng phục vụ bạn.",
        Icons.Filled.Check,
        Success600,
        Success100.copy(alpha = 0.5f),
        Success100,
        false
    )
    PaymentStatus.PENDING -> ResultPresentation(
        "Đang chờ xác nhận thanh toán",
        "Hệ thống đang chờ ngân hàng xác nhận. Màn hình sẽ tự cập nhật khi có kết quả.",
        Icons.Filled.Info,
        Warning600,
        Warning100.copy(alpha = 0.5f),
        Warning100,
        true
    )
    PaymentStatus.EXPIRED -> ResultPresentation(
        "Mã thanh toán đã hết hạn",
        "Giao dịch chưa được xác nhận hoặc đã quá thời gian phản hồi từ ngân hàng phát hành.",
        Icons.Filled.Warning,
        Warning600,
        Warning100.copy(alpha = 0.5f),
        Warning100,
        true
    )
    PaymentStatus.CANCELLED -> ResultPresentation(
        "Giao dịch đã bị hủy",
        "Đơn hàng đã được hủy.",
        Icons.Filled.Close,
        Error600,
        Error50,
        Error100,
        false
    )
    else -> ResultPresentation(
        "Thanh toán không thành công",
        "Giao dịch chưa được xác nhận hoặc đã bị từ chối.",
        Icons.Filled.Warning,
        Error600,
        Error50,
        Error100,
        false
    )
}

@Preview(showBackground = true)
@Composable
private fun PaymentResultPaidPreview() {
    EduMindTheme(darkTheme = false) {
        PaymentResultLoadedContent(
            state = PaymentResultUiState.Loaded(
                status = PaymentStatus.PAID,
                orderCode = "EDU000001",
                courseTitle = "Nhập môn Lập trình Python",
                amount = 499_000L,
                transactionId = "TXN-82914-MB92",
                paidAt = "2026-12-01T09:30:00Z"
            ),
            courseId = "course-1",
            onCheckNow = {},
            onNavigateToCourse = {},
            onNavigateToMyCourses = {},
            onNavigateToHome = {},
            onRetryPayment = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PaymentResultExpiredPreview() {
    EduMindTheme(darkTheme = false) {
        PaymentResultLoadedContent(
            state = PaymentResultUiState.Loaded(
                status = PaymentStatus.EXPIRED,
                orderCode = "EDU000005",
                courseTitle = "Nhập môn Lập trình Python",
                amount = 499_000L
            ),
            courseId = "course-1",
            onCheckNow = {},
            onNavigateToCourse = {},
            onNavigateToMyCourses = {},
            onNavigateToHome = {},
            onRetryPayment = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PaymentResultFailedPreview() {
    EduMindTheme(darkTheme = false) {
        PaymentResultLoadedContent(
            state = PaymentResultUiState.Loaded(
                status = PaymentStatus.FAILED,
                orderCode = "EDU000003",
                courseTitle = "Nhập môn Lập trình Python",
                amount = 499_000L,
                failureReason = "Giao dịch bị ngân hàng từ chối."
            ),
            courseId = "course-1",
            onCheckNow = {},
            onNavigateToCourse = {},
            onNavigateToMyCourses = {},
            onNavigateToHome = {},
            onRetryPayment = {}
        )
    }
}
