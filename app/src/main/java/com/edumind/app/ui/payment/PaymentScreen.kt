package com.edumind.app.ui.payment

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.withResumed
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.edumind.app.R
import com.edumind.app.data.model.response.CourseDetail
import com.edumind.app.data.model.response.InstructorSummary
import com.edumind.app.data.model.response.OrderDto
import com.edumind.app.ui.common.EduMindButton
import com.edumind.app.ui.common.EduMindButtonStyle
import com.edumind.app.ui.common.LocalShowMessage
import com.edumind.app.ui.common.SkeletonBox
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaBrush
import com.edumind.app.ui.theme.QrCodeBackground
import com.edumind.app.ui.theme.Typography
import com.edumind.app.ui.theme.eduMindColors
import com.edumind.app.util.findActivity
import com.edumind.app.util.toVnd
import java.net.URI
import java.util.Locale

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
    val orderCode: TextStyle
        @Composable get() = caption.copy(fontFamily = numbers, fontFeatureSettings = "tnum", color = MaterialTheme.colorScheme.onSurfaceVariant)
    val price: TextStyle
        @Composable get() = code.copy(brush = MaterialTheme.eduMindColors.price)
    val total = h1.copy(fontFamily = numbers, fontFeatureSettings = "tnum")
    val timer: TextStyle
        @Composable get() = bodyMedium.copy(fontFamily = numbers, fontFeatureSettings = "tnum", color = MaterialTheme.eduMindColors.warning.onContainer)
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
    val showMessage = LocalShowMessage.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = LocalView.current
    val pending = uiState as? PaymentUiState.AwaitingPayment
    val pendingId = pending?.order?.orderId
    val busy = uiState is PaymentUiState.CreatingOrder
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
                exit.message?.let { showMessage(it) }
                if (exit.lessonId != null) onAlreadyOwned(exit.lessonId) else onBackClick()
            }
        }
    }

    PaymentScreenContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRenewQr = viewModel::renewQr,
        onRetry = viewModel::retry,
        onCancelConfirmed = { orderId ->
            viewModel.onCancelConfirmed(orderId) { message ->
                showMessage(message)
            }
        },
        onOpenPaymentUrl = { openPaymentUrl(context, it, showMessage) },
        modifier = modifier
    )
}

@Composable
private fun PaymentScreenContent(
    uiState: PaymentUiState,
    onBackClick: () -> Unit,
    onRenewQr: () -> Unit,
    onRetry: () -> Unit,
    onCancelConfirmed: (String) -> Unit,
    onOpenPaymentUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialFrame: PaymentFrame? = null
) {
    val colors = MaterialTheme.colorScheme
    val pendingId = (uiState as? PaymentUiState.AwaitingPayment)?.order?.orderId
    val baseFrame = when (uiState) {
        is PaymentUiState.AwaitingPayment -> PaymentFrame.Qr
        is PaymentUiState.Expired -> PaymentFrame.Expired
        else -> null
    }
    var frame by key(pendingId, baseFrame) { rememberSaveable { mutableStateOf(initialFrame ?: baseFrame) } }
    var beforeCheck by key(pendingId, baseFrame) { rememberSaveable { mutableStateOf(baseFrame) } }
    var dialogOrderId by rememberSaveable(pendingId) { mutableStateOf<String?>(null) }
    val busy = uiState is PaymentUiState.CreatingOrder
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val activity = LocalContext.current.findActivity()
    DisposableEffect(lifecycle, pendingId, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && pendingId != null && activity?.isChangingConfigurations != true &&
                frame == PaymentFrame.Qr && dialogOrderId == null) {
                frame = PaymentFrame.Resume
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val back = {
        if (frame == PaymentFrame.Checking) frame = beforeCheck else onBackClick()
    }
    BackHandler(enabled = frame == PaymentFrame.Checking, onBack = back)
    Scaffold(
        modifier = modifier, containerColor = colors.background,
        topBar = { PaymentTopBar(back, !busy, frame) },
        bottomBar = {
            PaymentBottomBar(
                frame = frame, onRenewQr = onRenewQr,
                onConfirmTransfer = { beforeCheck = frame; frame = PaymentFrame.Checking },
                onShowQr = { frame = PaymentFrame.Qr },
                onCancelClick = { dialogOrderId = pendingId }, onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                PaymentUiState.LoadingCourse, PaymentUiState.CreatingOrder -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = colors.secondary
                )
                is PaymentUiState.Error -> PaymentNotice(
                    if (state.course == null) "Không thể tải thông tin khóa học" else "Không thể tạo mã thanh toán",
                    state.message, onRetry = onRetry
                )
                is PaymentUiState.Unavailable -> PaymentNotice("Mã đơn: ${state.order.orderCode}", state.message)
                is PaymentUiState.Exit, PaymentUiState.Leaving -> Unit
                is PaymentUiState.AwaitingPayment -> when (frame) {
                    PaymentFrame.Checking -> CheckingContent(state.course, state.order)
                    PaymentFrame.Resume -> ResumeContent(state)
                    else -> AwaitingContent(state, onOpenPaymentUrl)
                }
                is PaymentUiState.Expired -> if (frame == PaymentFrame.Checking) {
                    CheckingContent(state.course, state.order)
                } else ExpiredContent(state)
            }
        }
    }

    if (pendingId != null && pendingId == dialogOrderId) {
        Dialog(
            onDismissRequest = { dialogOrderId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CancelPaymentCard(
                onContinue = { dialogOrderId = null },
                onConfirm = {
                    dialogOrderId = null
                    onCancelConfirmed(pendingId)
                }
            )
        }
    }
}

@Composable
private fun CancelPaymentCard(onContinue: () -> Unit, onConfirm: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Surface(
        modifier = Modifier.fillMaxWidth(0.9f),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        shadowElevation = 8.dp
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val iconShape = RoundedCornerShape(16.dp)
            Box(
                Modifier.size(56.dp).background(palette.failure.container, iconShape).border(1.dp, palette.failure.solid, iconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(24.dp), tint = palette.failure.onContainer)
            }
            Spacer(Modifier.height(16.dp))
            Text("Hủy thanh toán?", style = PaymentType.h3, color = colors.onSurface, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Bạn có chắc muốn hủy thanh toán đơn hàng này?", style = PaymentType.body,
                color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PaymentButton("Xác nhận hủy", onConfirm, Modifier.fillMaxWidth(), EduMindButtonStyle.Destructive)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant)
            ) {
                Text("Tiếp tục thanh toán", style = PaymentType.action)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentTopBar(onBackClick: () -> Unit, enabled: Boolean, frame: PaymentFrame?) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(Modifier.fillMaxWidth().background(colors.surface).statusBarsPadding()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick, enabled = enabled) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Quay lại", Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                }
                Text(frame?.heading ?: "Thanh toán khóa học", style = PaymentType.h3, color = colors.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (frame != null) {
                val ink = when (frame) {
                    PaymentFrame.Checking -> palette.info.onContainer
                    PaymentFrame.Expired -> colors.onSurfaceVariant
                    else -> palette.warning.onContainer
                }
                val background = when (frame) {
                    PaymentFrame.Checking -> palette.info.container
                    PaymentFrame.Expired -> colors.outlineVariant
                    else -> palette.warning.container
                }
                Text(
                    text = frame.badge,
                    modifier = Modifier.align(Alignment.CenterVertically).padding(start = 4.dp)
                        .background(background, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
                    style = PaymentType.label,
                    color = ink,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun PaymentBottomBar(
    frame: PaymentFrame?, onRenewQr: () -> Unit,
    onConfirmTransfer: () -> Unit, onShowQr: () -> Unit, onCancelClick: () -> Unit, onBackClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    if (frame == null || frame == PaymentFrame.Checking) return

    Surface(color = colors.surface, shadowElevation = 4.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransferConfirmationButton(onConfirmTransfer)
            when (frame) {
                PaymentFrame.Qr -> OutlinedButton(
                    onClick = onCancelClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, palette.failure.onContainer), shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Hủy thanh toán đơn hàng", style = PaymentType.action, color = palette.failure.onContainer)
                }
                PaymentFrame.Resume -> PaymentButton("Tiếp tục xem mã QR & Số tài khoản", onShowQr,
                    Modifier.fillMaxWidth(), EduMindButtonStyle.Outlined)
                PaymentFrame.Expired -> {
                    PaymentButton("Tạo mã QR mới", onRenewQr, Modifier.fillMaxWidth(), EduMindButtonStyle.Outlined)
                    OutlinedButton(
                        onClick = onBackClick,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.onSurfaceVariant.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text("Quay lại chi tiết khóa học", style = PaymentType.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                PaymentFrame.Checking -> Unit
            }
        }
    }
}

@Composable
private fun PaymentCard(
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    containerColor: Color = MaterialTheme.colorScheme.surface,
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
    val colors = MaterialTheme.colorScheme
    val thumbnailModifier = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(colors.surfaceVariant)
    if (url.isNullOrBlank() || LocalInspectionMode.current) {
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
private fun AwaitingContent(
    state: PaymentUiState.AwaitingPayment,
    onOpenPaymentUrl: (String) -> Unit
) {
    val palette = MaterialTheme.eduMindColors
    val order = state.order
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OrderInfoCard(course = state.course, order = order)
        QrCard(order = order, remainingSeconds = state.remainingSeconds)
        TransferDetailsCard()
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
                Text("Liên kết thanh toán không hợp lệ.", style = PaymentType.caption, color = palette.failure.onContainer)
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
    val colors = MaterialTheme.colorScheme
    OrderDetailRow("Mã đơn hàng", order.orderCode, valueStyle = PaymentType.orderCode)
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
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
                color = colors.onSurface,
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
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    PaymentCard(borderWidth = 2.dp, borderColor = colors.primary) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).background(palette.success.solid, CircleShape))
                Text("Mã QR", Modifier.weight(1f), style = PaymentType.strongLabel, color = colors.onSurfaceVariant)
                Text(
                    "VietQR/PayOS",
                    Modifier.background(colors.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    style = PaymentType.overline, color = colors.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.surfaceVariant)
            Spacer(Modifier.height(12.dp))
            var attempt by remember(order.orderId) { mutableStateOf(0) }
            fun qrModifier(hasImage: Boolean) = Modifier.fillMaxWidth(0.6f).aspectRatio(1f)
                .background(if (hasImage) QrCodeBackground else colors.surface, RoundedCornerShape(12.dp))
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp)).padding(8.dp)
            if (LocalInspectionMode.current) {
                Image(
                    painter = painterResource(R.drawable.payment_preview_vietqr),
                    contentDescription = "Mã VietQR của đơn hàng",
                    modifier = qrModifier(hasImage = true)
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
                            Text("Không tải được mã QR", style = PaymentType.caption, color = colors.onSurfaceVariant)
                            TextButton(onClick = { attempt++ }) {
                                Text("Tải lại mã QR", style = PaymentType.bodyMedium, color = colors.primary)
                            }
                        }
                    },
                    modifier = qrModifier(hasImage = loaded).scale(scale)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Số tiền cần thanh toán", style = PaymentType.caption, color = colors.onSurfaceVariant.copy(alpha = 0.8f))
            Text(
                text = order.amount.paymentCurrency(),
                style = PaymentType.total,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            CountdownText(remainingSeconds = remainingSeconds)
            Spacer(Modifier.height(8.dp))
            Text("Quét mã bằng ứng dụng ngân hàng.", style = PaymentType.caption, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CountdownText(remainingSeconds: Long) {
    val palette = MaterialTheme.eduMindColors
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
        modifier = Modifier.background(if (isUrgent) palette.failure.container else palette.warning.container, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = if (isUrgent) palette.failure.onContainer else palette.warning.onContainer, modifier = Modifier.size(16.dp))
        Text(text = "QR hết hạn sau", style = PaymentType.label, color = if (isUrgent) palette.failure.onContainer else palette.warning.onContainer)
        Text(
            text = formatCountdown(remainingSeconds),
            style = PaymentType.timer,
            color = if (isUrgent) palette.failure.onContainer else palette.warning.onContainer,
            modifier = Modifier.alpha(if (isUrgent) pulse else 1f)
        )
    }
}

@Composable
private fun PaymentStepsCard() {
    val colors = MaterialTheme.colorScheme
    PaymentCard(containerColor = colors.background) {
        Text(text = "Cách thức thanh toán", style = PaymentType.h4, color = colors.onSurface)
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
                        .background(colors.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${index + 1}", style = PaymentType.strongLabel, color = colors.onPrimary)
                }
                Text(
                    text = emphasize(step, listOf("Quét mã QR")),
                    style = PaymentType.body,
                    color = colors.onSurfaceVariant,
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
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).background(colors.surface, CircleShape)
            .border(8.dp, palette.warning.container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.HourglassBottom, null, Modifier.size(36.dp), tint = palette.warning.onContainer)
        }
        PaymentHeading("Mã QR thanh toán đã hết hạn", AnnotatedString("Nếu chưa chuyển khoản, bạn có thể tạo mã mới."))
        PaymentOrderSummary(state.course, state.order)
        Spacer(Modifier.height(16.dp))
        ExpiredPaymentNotice()
    }
}

@Composable
private fun PaymentHeading(title: String, description: AnnotatedString) {
    val colors = MaterialTheme.colorScheme
    Spacer(Modifier.height(20.dp))
    Text(title, style = PaymentType.h3, color = colors.onSurface, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(description, Modifier.widthIn(max = 300.dp),
        style = PaymentType.caption, color = colors.onSurfaceVariant.copy(alpha = 0.8f), textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PaymentOrderSummary(course: CourseDetail, order: OrderDto) {
    val colors = MaterialTheme.colorScheme
    PaymentCard {
        OrderDetailRow("Mã đơn hàng:", order.orderCode, valueStyle = PaymentType.orderCode)
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.surfaceVariant)
        OrderDetailRow("Khóa học:", order.courseTitle.ifBlank { course.title })
        Spacer(Modifier.height(8.dp))
        OrderDetailRow("Số tiền:", order.amount.paymentCurrency(), valueStyle = PaymentType.price)
    }
}

@Composable
private fun ExpiredPaymentNotice() {
    val palette = MaterialTheme.eduMindColors
    Row(
        Modifier.fillMaxWidth().background(palette.warning.container, RoundedCornerShape(12.dp))
            .border(1.dp, palette.warning.solid, RoundedCornerShape(12.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Outlined.GppMaybe, null, Modifier.size(16.dp), tint = palette.warning.onContainer)
        Text("Nếu đã chuyển khoản, hãy kiểm tra lịch sử giao dịch trước khi thanh toán lại.", style = PaymentType.caption, color = palette.warning.onContainer)
    }
}

@Composable
private fun OrderDetailRow(
    label: String,
    value: String,
    valueStyle: TextStyle = PaymentType.action.copy(color = MaterialTheme.colorScheme.onSurface)
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = PaymentType.body, color = colors.onSurfaceVariant)
        Text(
            value, Modifier.weight(1f).wrapContentWidth(Alignment.End),
            style = valueStyle,
            textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaymentNotice(title: String, detail: String, onRetry: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PaymentCard {
            Text(title, style = PaymentType.h3, color = colors.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(detail, style = PaymentType.body, color = colors.onSurfaceVariant)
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

private fun openPaymentUrl(context: Context, url: String, showMessage: (String) -> Unit) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    } catch (_: ActivityNotFoundException) {
        showMessage("Không thể mở trang thanh toán")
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
private fun TransferDetailsCard() {
    val colors = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    PaymentCard {
        Text("Thông tin tài khoản nhận tiền", style = PaymentType.h4, color = colors.onSurface)
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.surfaceVariant)
        OrderDetailRow("Ngân hàng:", "MBBank (Ngân hàng Quân Đội)")
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Số tài khoản:", Modifier.weight(1f), style = PaymentType.body, color = colors.onSurfaceVariant)
            Text(TransferExample.account, style = PaymentType.code, color = colors.onSurface)
            CopyExampleButton("Chép", emphasized = false) { clipboard.setText(AnnotatedString(TransferExample.account)) }
        }
        Spacer(Modifier.height(8.dp))
        val shape = RoundedCornerShape(12.dp)
        Column(
            Modifier.fillMaxWidth().background(colors.primaryContainer.copy(alpha = 0.5f), shape)
                .border(2.dp, colors.secondary, shape).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.LocalOffer, null, Modifier.size(16.dp), tint = colors.onPrimaryContainer)
                Text("Nội dung chuyển khoản (bắt buộc):", Modifier.weight(1f), style = PaymentType.strongLabel, color = colors.onPrimaryContainer)
            }
            Row(
                Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(8.dp))
                    .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(TransferExample.reference, Modifier.weight(1f),
                    style = PaymentType.code, color = colors.onPrimaryContainer)
                CopyExampleButton("Sao chép", emphasized = true) { clipboard.setText(AnnotatedString(TransferExample.reference)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(16.dp), tint = colors.onPrimaryContainer)
                Text("Giữ đúng nội dung để hệ thống nhận diện giao dịch.",
                    style = PaymentType.caption, color = colors.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun CopyExampleButton(label: String, emphasized: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val bg = if (emphasized) Modifier.background(NebulaBrush) else Modifier.background(colors.surfaceVariant)
    val color = if (emphasized) colors.onPrimary else colors.onSurfaceVariant
    Row(
        Modifier.clip(RoundedCornerShape(4.dp)).then(bg).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(12.dp), tint = color)
        Text(label, style = if (emphasized) PaymentType.strongLabel else PaymentType.label, color = color)
    }
}

@Composable
private fun CheckingContent(course: CourseDetail, order: OrderDto) {
    val colors = MaterialTheme.colorScheme
    val rotation by rememberInfiniteTransition(label = "checking").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing)), label = "checkingRing"
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).border(4.dp, colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { 0.78f }, modifier = Modifier.fillMaxSize().rotate(rotation), color = colors.secondary, strokeWidth = 4.dp, trackColor = Color.Transparent)
            Icon(Icons.Rounded.Cached, null, Modifier.size(32.dp).rotate(rotation), tint = colors.secondary)
        }
        PaymentHeading("Đang xác nhận giao dịch", AnnotatedString("Đang chờ PayOS xác nhận thanh toán."))
        PaymentOrderSummary(course, order)
        Spacer(Modifier.height(16.dp))
        PaymentCard {
            Text("Tiến trình xử lý", style = PaymentType.h4, color = colors.onSurface)
            Spacer(Modifier.height(12.dp))
            PaymentTimeline(currentStep = 1)
        }
    }
}

@Composable
private fun PaymentTimeline(currentStep: Int) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val labels = listOf("Đã tạo đơn hàng", "Chờ xác nhận từ PayOS", "Mở khóa học")
    labels.forEachIndexed { index, label ->
        val complete = index < currentStep
        val active = index == currentStep
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(28.dp).background(when {
                complete -> palette.success.solid
                active -> colors.primaryContainer.copy(alpha = 0.5f)
                else -> colors.surfaceVariant
            }, CircleShape), contentAlignment = Alignment.Center) {
                when {
                    complete -> Icon(Icons.Outlined.Check, "Đã hoàn tất", Modifier.size(16.dp), tint = colors.onPrimary)
                    active -> Icon(Icons.Outlined.HourglassTop, "Đang xử lý", Modifier.size(20.dp), tint = colors.onPrimaryContainer)
                    else -> Icon(Icons.Outlined.Lock, "Chưa bắt đầu", Modifier.size(16.dp), tint = colors.onSurfaceVariant.copy(alpha = 0.65f))
                }
            }
            Text(label, style = if (active) PaymentType.action else PaymentType.bodyMedium,
                color = when {
                    complete -> palette.success.onContainer
                    active -> colors.primary
                    else -> colors.onSurfaceVariant.copy(alpha = 0.8f)
                })
        }
        if (index < labels.lastIndex) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.width(2.dp).height(16.dp).background(if (complete) palette.success.solid else colors.outlineVariant))
            }
        }
    }
}

@Composable
private fun ResumeContent(state: PaymentUiState.AwaitingPayment) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(80.dp).background(colors.primaryContainer.copy(alpha = 0.5f), CircleShape)
            .border(8.dp, colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(36.dp), tint = colors.onPrimaryContainer)
        }
        PaymentHeading("Đơn hàng đang chờ thanh toán", AnnotatedString("Bạn có thể tiếp tục dùng mã QR khi mã còn hạn."))
        PaymentCard {
            PaymentOrderRow(state.course, state.order)
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.surfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.HourglassTop, null, Modifier.size(16.dp), tint = palette.warning.onContainer)
                Text("QR hết hạn sau", Modifier.weight(1f), style = PaymentType.bodyMedium, color = colors.onSurfaceVariant)
                Text(formatCountdown(state.remainingSeconds), style = PaymentType.timer)
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).background(colors.surfaceVariant, CircleShape)) {
                Box(Modifier.fillMaxWidth((state.remainingSeconds / (15 * 60f)).coerceIn(0f, 1f))
                    .height(8.dp).background(palette.warning.solid, CircleShape))
            }
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = colors.outlineVariant)
            Text("Thông tin chuyển khoản", style = PaymentType.h4, color = colors.onSurface)
            Spacer(Modifier.height(12.dp))
            OrderDetailRow("Ngân hàng", "MBBank")
            Spacer(Modifier.height(8.dp))
            OrderDetailRow("Nội dung", TransferExample.reference, valueStyle = PaymentType.code)
        }
        Spacer(Modifier.height(20.dp))
        Text("Bạn đã hoàn tất chuyển khoản chưa?", style = PaymentType.action, color = colors.onSurfaceVariant)
    }
}

private object PaymentPreviewData {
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
private fun PaymentPreview(initialState: PaymentUiState, frame: PaymentFrame? = null) {
    var state by remember(initialState) { mutableStateOf(initialState) }
    EduMindTheme {
        PaymentScreenContent(
            uiState = state,
            initialFrame = frame.takeIf { state == initialState },
            onBackClick = { state = initialState },
            onRenewQr = { state = PaymentPreviewData.awaiting },
            onRetry = { state = PaymentPreviewData.awaiting },
            onCancelConfirmed = { state = initialState },
            onOpenPaymentUrl = {}
        )
    }
}

@Composable
private fun TransferConfirmationButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    PaymentButton(
        text = "Tôi đã chuyển khoản", onClick = onClick, modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Outlined.CheckCircleOutline, null, Modifier.size(20.dp), tint = colors.onPrimary) }
    )
}

private const val DESIGN_PREVIEW_GROUP = "M-10 · Thiết kế gốc"

@Preview(name = "Xác nhận hủy thanh toán", group = DESIGN_PREVIEW_GROUP, widthDp = 360, showBackground = true)
@Composable
private fun CancelPaymentPreview() {
    EduMindTheme {
        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            CancelPaymentCard(onContinue = {}, onConfirm = {})
        }
    }
}

@Preview(name = "1. Chờ thanh toán", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun QrDesignPreview() = PaymentPreview(PaymentPreviewData.awaiting)

@Preview(name = "1b. Chờ thanh toán · Toàn bộ nội dung", group = DESIGN_PREVIEW_GROUP,
    device = "spec:width=412dp,height=1480dp,dpi=420")
@Composable
private fun FullQrDesignPreview() = PaymentPreview(PaymentPreviewData.awaiting)

@Preview(name = "2. Đang xác nhận", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun CheckingDesignPreview() = PaymentPreview(PaymentPreviewData.awaiting, PaymentFrame.Checking)

@Preview(name = "3. Mã QR hết hạn", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun ExpiredDesignPreview() = PaymentPreview(PaymentUiState.Expired(PaymentPreviewData.course, PaymentPreviewData.order))

@Preview(name = "4. Quay lại khi rời app", group = DESIGN_PREVIEW_GROUP, device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun ResumeDesignPreview() = PaymentPreview(PaymentPreviewData.awaiting.copy(remainingSeconds = 680), PaymentFrame.Resume)


@Preview(name = "Lỗi tạo đơn", group = "M-10 · App ngày 69", device = PAYMENT_PREVIEW_DEVICE)
@Composable
private fun PaymentErrorPreview() {
    PaymentPreview(PaymentUiState.Error("Không thể tạo mã thanh toán. Vui lòng thử lại.", PaymentPreviewData.course))
}
