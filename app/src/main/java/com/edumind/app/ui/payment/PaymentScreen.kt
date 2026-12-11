package com.edumind.app.ui.payment

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.edumind.app.R
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.InstructorSummary
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.ui.common.EduMindButton
import com.edumind.app.ui.common.EduMindButtonStyle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.em
import androidx.lifecycle.withResumed
import com.edumind.app.ui.theme.Typography
import java.net.URI
import com.edumind.app.ui.common.SkeletonBox
import com.edumind.app.ui.theme.Error600
import com.edumind.app.ui.theme.Error50
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral300
import com.edumind.app.ui.theme.Neutral800
import com.edumind.app.ui.theme.White
import com.edumind.app.ui.theme.Primary800
import com.edumind.app.ui.theme.Neutral50
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Neutral950
import com.edumind.app.ui.theme.Neutral400
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Primary100
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary400
import com.edumind.app.ui.theme.Primary900
import com.edumind.app.ui.theme.NebulaBrush
import com.edumind.app.ui.theme.Success700
import com.edumind.app.ui.theme.Primary50
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.theme.Warning700
import com.edumind.app.ui.theme.Primary500
import com.edumind.app.ui.theme.Primary600
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.util.findActivity
import com.edumind.app.util.toVnd
import java.util.Locale

private const val TERMS_TEXT = "Bằng việc thanh toán, bạn đồng ý với điều khoản sử dụng của EduMind."
private const val URGENT_THRESHOLD_SECONDS = 60L
private const val PAYMENT_PREVIEW_DEVICE = "spec:width=412dp,height=917dp,dpi=420"

private val PAYMENT_STEPS = listOf(
    "Mở ứng dụng ngân hàng và chọn Quét mã QR.",
    "Quét mã của đơn hàng và kiểm tra thông tin người nhận, số tiền.",
    "Xác nhận giao dịch trong ứng dụng ngân hàng."
)

private object PaymentType {
    val h1 = Typography.headlineLarge.copy(letterSpacing = (-0.02).em)
    val h3 = Typography.titleLarge
    val h4 = Typography.titleMedium
    val body = Typography.bodyMedium.copy(letterSpacing = 0.01.em)
    val bodyMedium = Typography.bodyLarge.copy(letterSpacing = 0.01.em)
    val caption = Typography.bodySmall.copy(letterSpacing = 0.02.em)
    val label = Typography.labelMedium.copy(letterSpacing = 0.04.em)
    val overline = Typography.labelSmall.copy(letterSpacing = 0.08.em)
    val strongLabel = label.copy(fontWeight = FontWeight.SemiBold)
    val action = bodyMedium.copy(fontWeight = FontWeight.SemiBold)

    val numbers = FontFamily.Monospace
    val code = bodyMedium.copy(fontFamily = numbers, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val orderCode = caption.copy(fontFamily = numbers, fontFeatureSettings = "tnum", color = Neutral600)
    val price = code.copy(brush = NebulaBrush)
    val total = h1.copy(fontFamily = numbers, fontFeatureSettings = "tnum")
    val timer = bodyMedium.copy(fontFamily = numbers, fontFeatureSettings = "tnum", color = Warning600)
}

@Composable
private fun PaymentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: EduMindButtonStyle = EduMindButtonStyle.Primary,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    MaterialTheme(typography = MaterialTheme.typography.copy(labelLarge = PaymentType.bodyMedium)) {
        EduMindButton(text, onClick, modifier, style, loading = loading, leadingIcon = leadingIcon)
    }
}

@Composable
fun PaymentScreen(
    onBackClick: () -> Unit,
    onAlreadyOwned: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = LocalView.current
    val pending = uiState as? PaymentUiState.AwaitingPayment
    val pendingId = pending?.order?.orderId
    val busy = uiState is PaymentUiState.CreatingOrder || uiState is PaymentUiState.Cancelling
    var announcedId by rememberSaveable { mutableStateOf<String?>(null) }
    val belowTwoMinutes = pending != null && pending.remainingSeconds in 1L..119L

    BackHandler(enabled = busy) {}
    LaunchedEffect(pendingId, belowTwoMinutes, lifecycle) {
        if (belowTwoMinutes && pendingId != null && announcedId != pendingId) {
            lifecycle.withResumed {
                view.announceForAccessibility("Mã QR còn hiệu lực dưới hai phút.")
                announcedId = pendingId
            }
        }
    }

    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val exit = uiState as? PaymentUiState.Exit
    LaunchedEffect(exit, lifecycle) {
        if (exit != null) lifecycle.withResumed {
            if (viewModel.consumeExit(exit)) {
                exit.message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                if (exit.lessonId != null) onAlreadyOwned(exit.lessonId) else onBackClick()
            }
        }
    }

    PaymentScreenContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onPayClick = viewModel::onPayClick,
        onRetry = viewModel::retry,
        onCancelConfirmed = viewModel::onCancelConfirmed,
        onOpenPaymentUrl = { openPaymentUrl(context, it) },
        modifier = modifier
    )
}

@Composable
private fun PaymentScreenContent(
    uiState: PaymentUiState,
    onBackClick: () -> Unit,
    onPayClick: () -> Unit,
    onRetry: () -> Unit,
    onCancelConfirmed: (String) -> Unit,
    onOpenPaymentUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingId = (uiState as? PaymentUiState.AwaitingPayment)?.order?.orderId
    var dialogOrderId by rememberSaveable(pendingId) { mutableStateOf<String?>(null) }
    val busy = uiState is PaymentUiState.CreatingOrder || uiState is PaymentUiState.Cancelling

    Scaffold(
        modifier = modifier,
        containerColor = Neutral50,
        topBar = {
            PaymentTopBar(
                onBackClick = onBackClick,
                enabled = !busy,
                status = when (uiState) {
                    is PaymentUiState.AwaitingPayment -> "Chờ thanh toán"
                    is PaymentUiState.Expired -> "Mã QR hết hạn"
                    else -> null
                },
                pending = pendingId != null
            )
        },
        bottomBar = {
            PaymentBottomBar(
                state = uiState,
                onPayClick = onPayClick,
                onCancelClick = { dialogOrderId = pendingId },
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is PaymentUiState.LoadingCourse -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Primary600
                )
                is PaymentUiState.Error -> PaymentNotice(
                    if (state.course == null) "Không thể tải thông tin khóa học" else "Không thể tạo mã thanh toán",
                    state.message, onRetry = onRetry
                )
                is PaymentUiState.Unavailable -> PaymentNotice("Mã đơn: ${state.order.orderCode}", state.message)
                is PaymentUiState.Cancelling -> PaymentNotice("Đang hủy thanh toán", "Mã đơn: ${state.order.orderCode}")
                is PaymentUiState.Exit, PaymentUiState.Leaving -> Unit
                is PaymentUiState.Idle -> CheckoutContent(course = state.course)
                is PaymentUiState.CreatingOrder -> CheckoutContent(course = state.course)
                is PaymentUiState.AwaitingPayment -> AwaitingContent(
                    state = state,
                    onOpenPaymentUrl = onOpenPaymentUrl
                )
                is PaymentUiState.Expired -> ExpiredContent(state)
            }
        }
    }

    if (pendingId != null && pendingId == dialogOrderId) {
        AlertDialog(
            onDismissRequest = { dialogOrderId = null },
            containerColor = White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(text = "Hủy thanh toán?", style = PaymentType.h3, color = Neutral900)
            },
            text = {
                Text(
                    text = "Bạn có chắc muốn hủy thanh toán?",
                    style = PaymentType.body,
                    color = Neutral700
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        dialogOrderId = null
                        onCancelConfirmed(pendingId)
                    }
                ) {
                    Text(text = "Xác nhận hủy", style = PaymentType.bodyMedium, color = Error600)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogOrderId = null }) {
                    Text(
                        text = "Tiếp tục thanh toán",
                        style = PaymentType.action,
                        color = Neutral700
                    )
                }
            }
        )
    }
}

@Composable
private fun PaymentTopBar(
    onBackClick: () -> Unit, enabled: Boolean, status: String?, pending: Boolean,
    title: String = "Thanh toán khóa học"
) {
    Column(Modifier.background(White).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBackClick, enabled = enabled) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại", modifier = Modifier.size(20.dp), tint = Neutral700)
            }
            Text(title, Modifier.weight(1f), style = PaymentType.h3, color = Neutral900)
            if (status != null) {
                Row(
                    modifier = Modifier.background(if (pending) Warning100 else Neutral200, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (pending) Box(Modifier.size(8.dp).background(Warning600, CircleShape))
                    Text(status, style = PaymentType.strongLabel, color = if (pending) Warning700 else Neutral700)
                }
            }
        }
        HorizontalDivider(color = Neutral200)
    }
}

@Composable
private fun PaymentBottomBar(
    state: PaymentUiState,
    onPayClick: () -> Unit,
    onCancelClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val isVisible = state is PaymentUiState.Idle ||
        state is PaymentUiState.CreatingOrder ||
        state is PaymentUiState.AwaitingPayment ||
        state is PaymentUiState.Expired
    if (!isVisible) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = White,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            when (state) {
                is PaymentUiState.Idle, is PaymentUiState.CreatingOrder -> PaymentButton(
                    text = "Thanh toán",
                    onClick = onPayClick,
                    loading = state is PaymentUiState.CreatingOrder,
                    modifier = Modifier.fillMaxWidth()
                )
                is PaymentUiState.AwaitingPayment -> TextButton(
                    onClick = onCancelClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Hủy thanh toán đơn hàng", style = PaymentType.action, color = Error600)
                }
                is PaymentUiState.Expired -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PaymentButton(text = "Tạo mã thanh toán mới", onClick = onPayClick, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = onBackClick) {
                        Text("Quay lại trang chi tiết khóa học", style = PaymentType.bodyMedium, color = Neutral600)
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun PaymentCard(
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.dp,
    borderColor: Color = Neutral200,
    containerColor: Color = White,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, shape)
            .clip(shape)
            .background(containerColor)
            .border(borderWidth, borderColor, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun CourseThumbnail(url: String?, modifier: Modifier = Modifier) {
    val thumbnailModifier = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Neutral100)
    if (LocalInspectionMode.current) {
        val assets = LocalContext.current.assets
        val cover = remember(assets) {
            assets.open("courses/course_python.jpg").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
        Image(cover, contentDescription = null, modifier = thumbnailModifier, contentScale = ContentScale.Crop)
        return
    }
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = thumbnailModifier
    )
}

@Composable
private fun CheckoutContent(course: CourseDetail) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PaymentCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CourseThumbnail(url = course.thumbnailUrl, modifier = Modifier.size(48.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = course.title,
                        style = PaymentType.h4,
                        color = Neutral900,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = course.instructor.name,
                        style = PaymentType.body,
                        color = Neutral600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = course.priceVnd.toVnd(),
                        style = PaymentType.price
                    )
                }
            }
        }

        PaymentCard {
            Text(text = "Phương thức thanh toán", style = PaymentType.h4, color = Neutral900)
            HorizontalDivider(Modifier.padding(top = 8.dp), color = Neutral100)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(text = "VietQR / PayOS", style = PaymentType.bodyMedium, color = Neutral900)
                    Text(
                        text = "Thanh toán bằng mã QR của đơn hàng.",
                        style = PaymentType.caption,
                        color = Neutral600
                    )
                }
            }
        }

        PaymentCard {
            Text(text = "Tóm tắt đơn hàng", style = PaymentType.h4, color = Neutral900)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Tổng thanh toán", style = PaymentType.body, color = Neutral600)
            Text(
                text = course.priceVnd.toVnd(),
                style = PaymentType.total,
                color = Neutral950
            )
        }

        Text(text = TERMS_TEXT, style = PaymentType.caption, color = Neutral600)
    }
}

@Composable
private fun AwaitingContent(
    state: PaymentUiState.AwaitingPayment,
    onOpenPaymentUrl: (String) -> Unit
) {
    val order = state.order
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        state.message?.let { Text(it, style = PaymentType.body, color = Error600) }
        OrderInfoCard(course = state.course, order = order)
        QrCard(order = order, remainingSeconds = state.remainingSeconds)
        PaymentStepsCard()
        val rawUrl = order.paymentUrl
        if (!rawUrl.isNullOrBlank()) {
            if (validPaymentUrl(rawUrl)) {
                PaymentButton(
                    text = "Mở trang thanh toán",
                    onClick = { onOpenPaymentUrl(rawUrl) },
                    style = EduMindButtonStyle.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Liên kết thanh toán không hợp lệ.", style = PaymentType.caption, color = Error600)
            }
        }
    }
}

@Composable
private fun OrderInfoCard(course: CourseDetail, order: OrderDto) {
    PaymentCard { PaymentOrderRow(course, order) }
}

@Composable
private fun PaymentOrderRow(course: CourseDetail, order: OrderDto) {
    OrderDetailRow("Mã đơn hàng", order.orderCode, valueStyle = PaymentType.orderCode)
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Neutral200)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CourseThumbnail(url = course.thumbnailUrl, modifier = Modifier.size(48.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = order.courseTitle.ifBlank { course.title },
                style = PaymentType.h4,
                color = Neutral900,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = order.amount.paymentCurrency(),
                style = PaymentType.price
            )
        }
    }
}

private fun Long.paymentCurrency(): String = if (this > 0L) toVnd().removeSuffix("đ") + " VNĐ" else toVnd()

@Composable
private fun QrCard(order: OrderDto, remainingSeconds: Long) {
    PaymentCard(borderWidth = 2.dp, borderColor = Primary500) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).background(Success600, CircleShape))
                Text("Mã QR động", Modifier.weight(1f), style = PaymentType.strongLabel, color = Neutral700)
                Text(
                    "VietQR • PayOS",
                    Modifier.background(Primary50, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    style = PaymentType.overline, color = Primary700
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Neutral100)
            Spacer(Modifier.height(12.dp))
            var attempt by remember(order.orderId) { mutableStateOf(0) }
            val qrModifier = Modifier.fillMaxWidth(0.6f).aspectRatio(1f)
                .border(1.dp, Neutral200, RoundedCornerShape(12.dp)).padding(8.dp)
            if (LocalInspectionMode.current) {
                Image(
                    painter = painterResource(R.drawable.payment_preview_vietqr),
                    contentDescription = "Mã VietQR của đơn hàng",
                    modifier = qrModifier
                )
            } else key(order.orderId, attempt) {
                var loaded by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(if (loaded) 1f else 0.95f, label = "qrScale")
                SubcomposeAsyncImage(
                    model = order.qrCodeUrl,
                    contentDescription = "Mã VietQR của đơn hàng",
                    contentScale = ContentScale.Fit,
                    onSuccess = { loaded = true },
                    loading = { SkeletonBox(modifier = Modifier.fillMaxSize()) },
                    error = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("Không tải được mã QR", style = PaymentType.caption, color = Neutral600)
                            TextButton(onClick = { attempt++ }) {
                                Text("Tải lại mã QR", style = PaymentType.bodyMedium, color = Primary700)
                            }
                        }
                    },
                    modifier = qrModifier.scale(scale)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Số tiền cần thanh toán", style = PaymentType.caption, color = Neutral500)
            Text(
                text = order.amount.paymentCurrency(),
                style = PaymentType.total,
                color = Neutral950,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            CountdownText(remainingSeconds = remainingSeconds)
            Spacer(Modifier.height(8.dp))
            Text("Quét mã bằng ứng dụng ngân hàng.", style = PaymentType.caption, color = Neutral600, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CountdownText(remainingSeconds: Long) {
    val isUrgent = remainingSeconds < URGENT_THRESHOLD_SECONDS
    val transition = rememberInfiniteTransition(label = "countdownPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "countdownPulseAlpha"
    )
    Row(
        modifier = Modifier.background(if (isUrgent) Error50 else Warning100, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = if (isUrgent) Error600 else Warning700, modifier = Modifier.size(16.dp))
        Text(text = "QR hết hạn sau", style = PaymentType.label, color = if (isUrgent) Error600 else Warning700)
        Text(
            text = formatCountdown(remainingSeconds),
            style = PaymentType.timer,
            color = if (isUrgent) Error600 else Warning600,
            modifier = Modifier.alpha(if (isUrgent) pulse else 1f)
        )
    }
}

@Composable
private fun PaymentStepsCard() {
    PaymentCard(containerColor = Neutral50) {
        Text(text = "Cách thức thanh toán", style = PaymentType.h4, color = Neutral900)
        Spacer(modifier = Modifier.height(12.dp))
        PAYMENT_STEPS.forEachIndexed { index, step ->
            if (index > 0) Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Primary700, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${index + 1}", style = PaymentType.strongLabel, color = White)
                }
                Text(
                    text = emphasize(step, listOf("Quét mã QR")),
                    style = PaymentType.body,
                    color = Neutral600,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExpiredContent(
    state: PaymentUiState.Expired,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).background(White, CircleShape)
            .border(8.dp, Warning100, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.HourglassBottom, null, Modifier.size(36.dp), tint = Warning700)
        }
        PaymentHeading("Mã QR thanh toán đã hết hạn", AnnotatedString("Nếu chưa chuyển khoản, bạn có thể tạo mã mới."))
        PaymentOrderSummary(state.course, state.order)
        Spacer(Modifier.height(16.dp))
        ExpiredPaymentNotice()
    }
}

@Composable
private fun PaymentHeading(title: String, description: AnnotatedString) {
    Spacer(Modifier.height(20.dp))
    Text(title, style = PaymentType.h3, color = Neutral900, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(description, Modifier.widthIn(max = 300.dp),
        style = PaymentType.caption, color = Neutral500, textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PaymentOrderSummary(course: CourseDetail, order: OrderDto) {
    PaymentCard {
        OrderDetailRow("Mã đơn hàng:", order.orderCode, valueStyle = PaymentType.orderCode)
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Neutral100)
        OrderDetailRow("Khóa học:", order.courseTitle.ifBlank { course.title })
        Spacer(Modifier.height(8.dp))
        OrderDetailRow("Số tiền:", order.amount.paymentCurrency(), valueStyle = PaymentType.price)
    }
}

@Composable
private fun ExpiredPaymentNotice() {
    Row(
        Modifier.fillMaxWidth().background(Warning100, RoundedCornerShape(12.dp))
            .border(1.dp, Warning600, RoundedCornerShape(12.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Outlined.GppMaybe, null, Modifier.size(16.dp), tint = Warning700)
        Text("Nếu đã chuyển khoản, hãy kiểm tra lịch sử giao dịch trước khi thanh toán lại.", style = PaymentType.caption, color = Warning700)
    }
}

@Composable
private fun OrderDetailRow(
    label: String,
    value: String,
    valueStyle: TextStyle = PaymentType.action.copy(color = Neutral900)
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = PaymentType.body, color = Neutral700)
        Text(
            value, Modifier.weight(1f).wrapContentWidth(Alignment.End),
            style = valueStyle,
            textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaymentNotice(title: String, detail: String, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PaymentCard {
            Text(title, style = PaymentType.h3, color = Neutral900)
            Spacer(Modifier.height(8.dp))
            Text(detail, style = PaymentType.body, color = Neutral700)
            if (onRetry != null) {
                Spacer(Modifier.height(16.dp))
                PaymentButton(text = "Thử lại ngay", onClick = onRetry)
            }
        }
    }
}

private fun validPaymentUrl(raw: String): Boolean = runCatching {
    val uri = URI(raw)
    uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null
}.getOrDefault(false)

private fun formatCountdown(totalSeconds: Long): String =
    String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

private fun openPaymentUrl(context: Context, url: String) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Không thể mở trang thanh toán", Toast.LENGTH_SHORT).show()
    }
}

private fun emphasize(
    text: String,
    phrases: List<String>,
    style: SpanStyle = SpanStyle(fontWeight = FontWeight.Bold)
) = buildAnnotatedString {
    append(text)
    phrases.forEach { phrase ->
        val start = text.indexOf(phrase)
        if (start >= 0) addStyle(style, start, start + phrase.length)
    }
}

private enum class PaymentFrame(val heading: String, val badge: String) {
    Qr("Thanh toán khóa học", "Chờ thanh toán"),
    Checking("Xác nhận thanh toán", "Đang kiểm tra"),
    Expired("Thanh toán khóa học", "Mã QR hết hạn"),
    Resume("Đơn hàng của bạn", "Chờ thanh toán")
}

private object TransferExample {
    const val account = "0988 123 456 789"
    const val reference = "EDUTECH 82914"
}

@Composable
private fun TransferExampleCard() {
    val clipboard = LocalClipboardManager.current
    PaymentCard {
        Text("Thông tin tài khoản nhận tiền", style = PaymentType.h4, color = Neutral900)
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Neutral100)
        OrderDetailRow("Ngân hàng:", "MBBank (Ngân hàng Quân Đội)")
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Số tài khoản:", Modifier.weight(1f), style = PaymentType.body, color = Neutral700)
            Text(TransferExample.account, style = PaymentType.code, color = Neutral950)
            CopyExampleButton("Chép", emphasized = false) { clipboard.setText(AnnotatedString(TransferExample.account)) }
        }
        Spacer(Modifier.height(8.dp))
        val shape = RoundedCornerShape(12.dp)
        Column(
            Modifier.fillMaxWidth().background(Primary50, shape)
                .border(2.dp, Primary400, shape).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.LocalOffer, null, Modifier.size(16.dp), tint = Primary700)
                Text("Nội dung chuyển khoản (bắt buộc):", Modifier.weight(1f), style = PaymentType.strongLabel, color = Primary900)
            }
            Row(
                Modifier.fillMaxWidth().background(White, RoundedCornerShape(8.dp))
                    .border(1.dp, Primary200, RoundedCornerShape(8.dp)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(TransferExample.reference, Modifier.weight(1f),
                    style = PaymentType.code, color = Primary900)
                CopyExampleButton("Sao chép", emphasized = true) { clipboard.setText(AnnotatedString(TransferExample.reference)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(16.dp), tint = Primary600)
                Text("Giữ đúng nội dung để hệ thống nhận diện giao dịch.",
                    style = PaymentType.caption, color = Primary800)
            }
        }
    }
}

@Composable
private fun CopyExampleButton(label: String, emphasized: Boolean, onClick: () -> Unit) {
    val bg = if (emphasized) Modifier.background(NebulaBrush) else Modifier.background(Neutral100)
    val color = if (emphasized) White else Neutral700
    Row(
        Modifier.clip(RoundedCornerShape(4.dp)).then(bg).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(12.dp), tint = color)
        Text(label, style = if (emphasized) PaymentType.strongLabel else PaymentType.label, color = color)
    }
}

@Composable
private fun CheckingExample(course: CourseDetail, order: OrderDto) {
    val rotation by rememberInfiniteTransition(label = "checking").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing)), label = "checkingRing"
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).border(4.dp, Primary100, CircleShape), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { 0.78f }, modifier = Modifier.fillMaxSize().rotate(rotation), color = Primary600, strokeWidth = 4.dp, trackColor = Color.Transparent)
            Icon(Icons.Rounded.Cached, null, Modifier.size(32.dp).rotate(rotation), tint = Primary600)
        }
        PaymentHeading("Đang xác nhận giao dịch", AnnotatedString("Đang chờ PayOS xác nhận thanh toán."))
        PaymentOrderSummary(course, order)
        Spacer(Modifier.height(16.dp))
        PaymentCard {
            Text("Tiến trình xử lý", style = PaymentType.h4, color = Neutral900)
            Spacer(Modifier.height(12.dp))
            PaymentTimeline(currentStep = 1)
        }
    }
}

@Composable
private fun PaymentTimeline(currentStep: Int) {
    val labels = listOf("Đã tạo đơn hàng", "Chờ xác nhận từ PayOS", "Mở khóa học")
    labels.forEachIndexed { index, label ->
        val complete = index < currentStep
        val active = index == currentStep
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(28.dp).background(when {
                complete -> Success700
                active -> Primary50
                else -> Neutral100
            }, CircleShape), contentAlignment = Alignment.Center) {
                when {
                    complete -> Icon(Icons.Outlined.Check, "Đã hoàn tất", Modifier.size(16.dp), tint = White)
                    active -> CircularProgressIndicator(Modifier.size(20.dp), color = Primary600, strokeWidth = 2.dp)
                    else -> Icon(Icons.Outlined.Lock, "Chưa bắt đầu", Modifier.size(16.dp), tint = Neutral400)
                }
            }
            Text(label, style = if (active) PaymentType.action else PaymentType.bodyMedium,
                color = when {
                    complete -> Success700
                    active -> Primary700
                    else -> Neutral500
                })
        }
        if (index < labels.lastIndex) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.width(2.dp).height(16.dp).background(if (complete) Success700 else Neutral200))
            }
        }
    }
}

@Composable
private fun ResumeExample(course: CourseDetail, order: OrderDto) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).background(Primary50, CircleShape)
            .border(8.dp, Primary100, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(36.dp), tint = Primary700)
        }
        PaymentHeading("Đơn hàng đang chờ thanh toán", AnnotatedString("Bạn có thể tiếp tục dùng mã QR khi mã còn hạn."))
        PaymentCard {
            PaymentOrderRow(course, order)
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Neutral100)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.HourglassTop, null, Modifier.size(16.dp), tint = Warning700)
                Text("QR hết hạn sau", Modifier.weight(1f), style = PaymentType.bodyMedium, color = Neutral700)
                Text(formatCountdown(PaymentPreviewData.resumeSeconds), style = PaymentType.timer)
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).background(Neutral100, CircleShape)) {
                Box(Modifier.fillMaxWidth(PaymentPreviewData.resumeSeconds / PaymentPreviewData.sampleLifetimeSeconds.toFloat())
                    .height(8.dp).background(Warning600, CircleShape))
            }
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Neutral200)
            Text("Thông tin chuyển khoản", style = PaymentType.h4, color = Neutral900)
            Spacer(Modifier.height(12.dp))
            OrderDetailRow("Ngân hàng", "MBBank")
            Spacer(Modifier.height(8.dp))
            OrderDetailRow("Nội dung", TransferExample.reference, valueStyle = PaymentType.code)
        }
        Spacer(Modifier.height(20.dp))
        Text("Bạn đã hoàn tất chuyển khoản chưa?", style = PaymentType.action, color = Neutral700)
    }
}

private object PaymentPreviewData {
    const val sampleLifetimeSeconds = 15 * 60L
    const val resumeSeconds = 11 * 60L + 20
    val course = CourseDetail(
        id = "preview-course",
        title = "Nhập môn Lập trình Python",
        categoryName = "Lập trình",
        thumbnailUrl = "",
        priceVnd = 499_000L,
        description = "",
        instructor = InstructorSummary(id = "preview-instructor", name = "Giảng viên EduMind", title = "")
    )
    val order = OrderDto(orderId = "preview-order", orderCode = "#DH-82914", courseTitle = course.title, amount = course.priceVnd)
    val awaiting = PaymentUiState.AwaitingPayment(course, order, expiresAtMillis = 0L, remainingSeconds = 872L)
}

@Composable
private fun PaymentPreview(initialState: PaymentUiState) {
    var state by remember(initialState) { mutableStateOf(initialState) }
    val checkout = PaymentUiState.Idle(PaymentPreviewData.course)
    EduMindTheme {
        PaymentScreenContent(
            uiState = state,
            onBackClick = { state = checkout },
            onPayClick = { state = PaymentPreviewData.awaiting },
            onRetry = { state = PaymentPreviewData.awaiting },
            onCancelConfirmed = { state = checkout },
            onOpenPaymentUrl = {}
        )
    }
}

@Composable
private fun PaymentDesignPreview(initial: PaymentFrame, showFullContent: Boolean = false) {
    val course = PaymentPreviewData.course
    val order = PaymentPreviewData.order
    var frame by remember(initial) { mutableStateOf(initial) }
    var beforeCheck by remember(initial) { mutableStateOf(initial) }
    val check = { beforeCheck = frame; frame = PaymentFrame.Checking }
    val back = { frame = if (frame == PaymentFrame.Checking) beforeCheck else initial }
    val wrapQrContent = showFullContent && frame == PaymentFrame.Qr
    val frameSize = if (wrapQrContent) Modifier.fillMaxWidth() else Modifier.fillMaxSize()

    EduMindTheme {
        Box(frameSize.background(Neutral50)) {
            Column(frameSize) {
                PaymentTopBar(back, true, frame.badge, pending = frame != PaymentFrame.Expired, title = frame.heading)
                Box(if (wrapQrContent) Modifier.fillMaxWidth() else Modifier.weight(1f, fill = frame != PaymentFrame.Qr)) {
                    key(frame) {
                        when (frame) {
                            PaymentFrame.Qr -> QrExample(course, order, scrollable = !wrapQrContent)
                            PaymentFrame.Checking -> CheckingExample(course, order)
                            PaymentFrame.Expired -> ExpiredContent(
                                PaymentUiState.Expired(course, order)
                            )
                            PaymentFrame.Resume -> ResumeExample(course, order)
                        }
                    }
                }
                when (frame) {
                    PaymentFrame.Checking -> Unit
                    PaymentFrame.Expired, PaymentFrame.Resume -> Column(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TransferConfirmationButton(check)
                        val expired = frame == PaymentFrame.Expired
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).shadow(1.dp, shape).clip(shape)
                                .background(White).border(1.dp, Neutral300, shape)
                                .clickable { frame = PaymentFrame.Qr }.padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(if (expired) Icons.Rounded.Cached else Icons.Outlined.QrCode, null, Modifier.size(16.dp),
                                tint = if (expired) Neutral600 else Primary700)
                            Text(if (expired) "Tạo mã QR mới" else "Tiếp tục xem mã QR & Số tài khoản",
                                style = PaymentType.action, color = Neutral800)
                        }
                        if (expired) TextButton(onClick = back) {
                            Text("Quay lại trang chi tiết khóa học", style = PaymentType.strongLabel, color = Neutral600)
                        }
                    }
                    PaymentFrame.Qr -> Column(
                        Modifier.fillMaxWidth().background(White).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TransferConfirmationButton(check)
                        TextButton(onClick = back) {
                            Text("Hủy thanh toán đơn hàng", style = PaymentType.action, color = Error600)
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(128.dp, 4.dp)
                .background(Neutral900.copy(alpha = 0.4f), CircleShape))
        }
    }
}

@Composable
private fun QrExample(course: CourseDetail, order: OrderDto, scrollable: Boolean) {
    val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(
        Modifier.fillMaxWidth().then(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OrderInfoCard(course, order)
        QrCard(order, remainingSeconds = PaymentPreviewData.awaiting.remainingSeconds)
        TransferExampleCard()
        PaymentStepsCard()
    }
}

@Composable
private fun TransferConfirmationButton(onClick: () -> Unit) {
    PaymentButton(
        text = "Tôi đã chuyển khoản", onClick = onClick, modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Outlined.CheckCircleOutline, null, Modifier.size(20.dp), tint = White) }
    )
}

private const val DESIGN_PREVIEW_GROUP = "M-10 · Thiết kế gốc"

@Preview(name = "1. Chờ thanh toán", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun QrDesignPreview() = PaymentDesignPreview(PaymentFrame.Qr)

@Preview(name = "1b. Chờ thanh toán · Toàn bộ nội dung", group = DESIGN_PREVIEW_GROUP,
    device = "spec:width=412dp,height=1480dp,dpi=420")
@Composable
private fun FullQrDesignPreview() = PaymentDesignPreview(PaymentFrame.Qr, showFullContent = true)

@Preview(name = "2. Đang xác nhận", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun CheckingDesignPreview() = PaymentDesignPreview(PaymentFrame.Checking)

@Preview(name = "3. Mã QR hết hạn", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun ExpiredDesignPreview() = PaymentDesignPreview(PaymentFrame.Expired)

@Preview(name = "4. Quay lại khi rời app", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun ResumeDesignPreview() = PaymentDesignPreview(PaymentFrame.Resume)

@Preview(name = "Thanh toán khóa học", group = "M-10 · App ngày 69", device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun CheckoutPreview() {
    PaymentPreview(PaymentUiState.Idle(PaymentPreviewData.course))
}

@Preview(name = "Chờ thanh toán QR", group = "M-10 · App ngày 69", device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun AwaitingPaymentPreview() {
    PaymentPreview(PaymentPreviewData.awaiting)
}

@Preview(name = "Mã QR hết hạn", group = "M-10 · App ngày 69", device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun ExpiredPaymentPreview() {
    PaymentPreview(PaymentUiState.Expired(PaymentPreviewData.course, PaymentPreviewData.order))
}

@Preview(name = "Lỗi tạo đơn", group = "M-10 · App ngày 69", device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun PaymentErrorPreview() {
    PaymentPreview(PaymentUiState.Error("Không thể tạo mã thanh toán. Vui lòng thử lại.", PaymentPreviewData.course))
}
