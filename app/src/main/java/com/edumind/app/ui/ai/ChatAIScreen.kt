package com.edumind.app.ui.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.data.model.request.AiFeedback
import com.edumind.app.data.model.response.ChatMessage
import com.edumind.app.data.model.response.ChatMessageStatus
import com.edumind.app.data.model.response.ChatRole
import com.edumind.app.data.model.response.Citation
import com.edumind.app.ui.common.OfflineBanner
import com.edumind.app.ui.common.SkeletonLines
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.NebulaPurple
import com.edumind.app.ui.theme.eduMindColors

private const val SHEET_HEIGHT_FRACTION = 0.94f
private const val TYPING_ITEM_KEY = "typing"
private const val ERROR_ITEM_KEY = "error"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAIScreen(
    state: ChatUiState,
    currentPositionMs: Long = 0L,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onCitationClick: (Long) -> Unit,
    onDismiss: () -> Unit,
    onSuggestionClick: (String) -> Unit = {},
    onFeedback: (String, AiFeedback) -> Unit = { _, _ -> },
    onRetryHistory: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = Color.Transparent,
        scrimColor = colors.scrim.copy(alpha = 0.65f),
        dragHandle = null
    ) {
        ChatAISheetContent(
            state = state,
            currentPositionMs = currentPositionMs,
            onInputChange = onInputChange,
            onSend = onSend,
            onRetry = onRetry,
            onCitationClick = onCitationClick,
            onClose = onDismiss,
            onSuggestionClick = onSuggestionClick,
            onFeedback = onFeedback,
            onRetryHistory = onRetryHistory,
            modifier = Modifier
                .fillMaxHeight(SHEET_HEIGHT_FRACTION)
                .fillMaxWidth()
                .imePadding()
        )
    }
}

@Composable
fun ChatAISheetContent(
    state: ChatUiState,
    currentPositionMs: Long = 0L,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onCitationClick: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSuggestionClick: (String) -> Unit = {},
    onFeedback: (String, AiFeedback) -> Unit = { _, _ -> },
    onRetryHistory: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(colors.surface)
                .border(1.dp, colors.primary.copy(alpha = 0.8f), RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
        ) {
            Spacer(modifier = Modifier.height(18.dp))
            ChatHeader(
                remaining = state.remaining,
                dailyLimit = state.dailyLimit,
                isQuotaExceeded = state.isQuotaExceeded
            )
            OfflineBanner(
                isOffline = state.isOffline,
                message = "Không có kết nối internet. Bạn chỉ có thể xem lịch sử chat."
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colors.surface)
            ) {
                when {
                    state.isHistoryLoading && state.messages.isEmpty() -> {
                        HistoryLoadingSkeleton()
                    }
                    state.historyError != null && state.messages.isEmpty() -> {
                        HistoryErrorState(
                            message = state.historyError,
                            onRetry = onRetryHistory
                        )
                    }
                    state.messages.isEmpty() && state.isQuotaExceeded -> {
                        EmptyQuotaExceededState()
                    }
                    state.messages.isEmpty() -> {
                        ChatEmptyState(
                            suggestions = state.suggestions,
                            showSuggestions = !state.isOffline && !state.isQuotaExceeded && state.suggestions.isNotEmpty(),
                            onSuggestionClick = onSuggestionClick
                        )
                    }
                    else -> {
                        ChatMessageList(
                            state = state,
                            onRetry = onRetry,
                            onCitationClick = onCitationClick,
                            onFeedback = onFeedback
                        )
                    }
                }
            }

            if (state.isQuotaExceeded) {
                QuotaExceededBanner(dailyLimit = state.dailyLimit)
            }

            ChatInputBar(
                input = state.input,
                canSend = state.canSend,
                isInputEnabled = state.isInputEnabled,
                isQuotaExceeded = state.isQuotaExceeded,
                isOffline = state.isOffline,
                isTyping = state.isTyping,
                trimmedLength = state.trimmedLength,
                currentPositionMs = currentPositionMs,
                onInputChange = onInputChange,
                onSend = onSend
            )
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(elevation = 12.dp, shape = CircleShape, spotColor = NebulaPurple)
                .clip(CircleShape)
                .background(NebulaGradient)
                .border(4.dp, colors.surface, CircleShape)
                .clickable(
                    onClickLabel = "Đóng modal quay về bài giảng",
                    role = Role.Button,
                    onClick = onClose
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Đóng modal quay về bài giảng",
                tint = colors.onPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ChatHeader(
    remaining: Int,
    dailyLimit: Int,
    isQuotaExceeded: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val badgeBg = if (isQuotaExceeded) palette.failure.container else colors.primaryContainer.copy(alpha = 0.5f)
    val badgeBorder = if (isQuotaExceeded) palette.failure.solid else colors.primary.copy(alpha = 0.35f)
    val badgeText = if (isQuotaExceeded) palette.failure.onContainer else colors.onPrimaryContainer

    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "EduAI Trợ giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.success.solid)
                        .border(2.dp, palette.success.container, CircleShape)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$remaining/$dailyLimit câu hôm nay",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeText
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant)
        )
    }
}

@Composable
private fun HistoryLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(3) {
            SkeletonLines(lines = 3)
        }
    }
}

@Composable
private fun HistoryErrorState(
    message: String,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = palette.failure.onContainer,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(onClick = onRetry) {
            Text(text = "Thử lại")
        }
    }
}

@Composable
private fun EmptyQuotaExceededState() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DormantAiSparklesIcon()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Bạn đã dùng hết lượt hỏi AI hôm nay.",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Lượt hỏi sẽ tự động làm mới lúc 00:00.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DormantAiSparklesIcon(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier.size(width = 96.dp, height = 60.dp)) {
        val w = size.width
        val h = size.height

        drawOval(
            color = colors.outlineVariant.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.08f, h * 0.72f),
            size = Size(w * 0.84f, h * 0.24f)
        )
        drawOval(
            color = colors.outline.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.20f, h * 0.76f),
            size = Size(w * 0.60f, h * 0.14f)
        )

        drawFourPointStar(
            center = Offset(w * 0.44f, h * 0.64f),
            radius = 15.dp.toPx(),
            color = colors.onSurfaceVariant.copy(alpha = 0.65f),
            rotationDeg = -18f
        )
        drawFourPointStar(
            center = Offset(w * 0.69f, h * 0.71f),
            radius = 10.dp.toPx(),
            color = colors.outline,
            rotationDeg = 24f
        )
        drawFourPointStar(
            center = Offset(w * 0.26f, h * 0.74f),
            radius = 7.dp.toPx(),
            color = colors.onSurfaceVariant.copy(alpha = 0.75f),
            rotationDeg = -32f
        )
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticBezierTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticBezierTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticBezierTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    rotate(degrees = rotationDeg, pivot = center) {
        drawPath(path = path, color = color)
    }
}

@Composable
private fun ChatEmptyState(
    suggestions: List<String>,
    showSuggestions: Boolean,
    onSuggestionClick: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Chào bạn! 👋",
            fontFamily = EduMindFontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Mình là EduAI Trợ giảng. Hãy đặt câu hỏi theo ngữ cảnh bài học!",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        if (showSuggestions) {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "GỢI Ý CÂU HỎI NHANH:",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }

                suggestions.forEach { suggestion ->
                    SuggestionCard(
                        text = suggestion,
                        onClick = { onSuggestionClick(suggestion) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    text: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.primaryContainer.copy(alpha = 0.5f))
            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = text,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = text,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageList(
    state: ChatUiState,
    onRetry: () -> Unit,
    onCitationClick: (Long) -> Unit,
    onFeedback: (String, AiFeedback) -> Unit
) {
    val listState = rememberLazyListState()
    val isImeVisible = WindowInsets.isImeVisible
    val itemCount = state.messages.size +
        (if (state.isTyping) 1 else 0) +
        (if (state.error != null) 1 else 0)

    LaunchedEffect(itemCount, isImeVisible) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = state.messages,
            key = { index, message -> "${index}_${message.id}" }
        ) { _, message ->
            ChatBubble(
                message = message,
                onCitationClick = onCitationClick,
                selectedFeedback = state.feedback[message.id],
                isFeedbackLocked = message.id in state.lockedFeedbackIds,
                isFeedbackEnabled = !state.isOffline,
                onFeedback = { fb -> onFeedback(message.id, fb) }
            )
        }
        if (state.isTyping) {
            item(key = TYPING_ITEM_KEY) {
                TypingIndicator()
            }
        }
        state.error?.let { errorMessage ->
            item(key = ERROR_ITEM_KEY) {
                ChatErrorBubble(
                    message = errorMessage,
                    canRetry = state.canRetryLastError,
                    onRetry = onRetry
                )
            }
        }
    }
}

@Composable
private fun QuotaExceededBanner(dailyLimit: Int) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.failure.container)
            .border(1.dp, palette.failure.solid, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.WarningAmber,
            contentDescription = null,
            tint = palette.failure.onContainer,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Bạn đã sử dụng hết lượt hỏi AI hôm nay ($dailyLimit/$dailyLimit câu)",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.failure.onContainer
            )
            Text(
                text = "Tự động làm mới vào 00:00 hằng ngày.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.failure.onContainer
            )
        }
    }
}

@Composable
private fun ChatInputBar(
    input: String,
    canSend: Boolean,
    isInputEnabled: Boolean,
    isQuotaExceeded: Boolean,
    isOffline: Boolean,
    isTyping: Boolean,
    trimmedLength: Int,
    currentPositionMs: Long,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val keyboardController = LocalSoftwareKeyboardController.current
    val totalSeconds = (currentPositionMs.coerceAtLeast(0L) / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val formattedTime = String.format("%02d:%02d", minutes, seconds)

    val placeholderText = when {
        isQuotaExceeded -> "Đã hết lượt hỏi hôm nay"
        isOffline -> "Đang ngoại tuyến"
        isTyping -> "AI đang soạn câu trả lời..."
        else -> "Hỏi EduAI về bài học tại $formattedTime..."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .clickable(enabled = isInputEnabled) { keyboardController?.show() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = if (isInputEnabled) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = isInputEnabled) { keyboardController?.show() }
                ) {
                    if (input.isEmpty()) {
                        Text(
                            text = placeholderText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        enabled = isInputEnabled,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send,
                            keyboardType = KeyboardType.Text
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend) {
                                    onSend()
                                    keyboardController?.hide()
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (canSend) NebulaGradient else SolidColor(colors.outlineVariant))
                        .clickable(
                            enabled = canSend,
                            onClickLabel = "Gửi câu hỏi",
                            role = Role.Button,
                            onClick = {
                                onSend()
                                keyboardController?.hide()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Gửi câu hỏi",
                        tint = if (canSend) colors.onPrimary else colors.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (input.isNotBlank() && trimmedLength < ChatUiState.MIN_QUESTION_LENGTH) {
                    Text(
                        text = "Tối thiểu 5 ký tự",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Text(
                    text = "${input.length}/${ChatUiState.MAX_QUESTION_LENGTH}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (input.length >= ChatUiState.MAX_QUESTION_LENGTH) palette.failure.onContainer else colors.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Preview(name = "M-13 AI Chat - Hội thoại, ngoài phạm vi & feedback", showBackground = true, heightDp = 680)
@Composable
private fun ChatAIScreenPreview() {
    val colors = MaterialTheme.colorScheme
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.75f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            ChatAISheetContent(
                state = ChatUiState(
                    messages = listOf(
                        ChatMessage(
                            id = "1",
                            role = ChatRole.USER,
                            text = "Tại sao trong Python mình gán x = 10 thì x là số nguyên, mà không cần khai báo từ khóa như JavaScript vậy AI?",
                            status = ChatMessageStatus.SENT
                        ),
                        ChatMessage(
                            id = "2",
                            role = ChatRole.AI,
                            text = "Chào bạn! Đó chính là nguyên lý Dynamic Typing (Định kiểu động) trong Python: trình thông dịch tự suy luận kiểu dữ liệu tại thời điểm runtime dựa vào giá trị gán.",
                            citations = listOf(
                                Citation(timestampMs = 135_000L, label = "02:15 – 02:48")
                            ),
                            status = ChatMessageStatus.SENT
                        ),
                        ChatMessage(
                            id = "3",
                            role = ChatRole.AI,
                            text = "Nội dung này không nằm trong phạm vi bài giảng hiện tại nên mình chưa thể trả lời.",
                            status = ChatMessageStatus.SENT,
                            isOutOfScope = true
                        )
                    ),
                    input = "Toán tử chia lấy dư?",
                    remaining = 47,
                    feedback = mapOf("2" to AiFeedback.UP)
                ),
                onInputChange = {},
                onSend = {},
                onRetry = {},
                onCitationClick = {},
                onClose = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(name = "M-13 AI Chat - Trạng thái rỗng có gợi ý", showBackground = true, heightDp = 680)
@Composable
private fun ChatAIEmptyPreview() {
    val colors = MaterialTheme.colorScheme
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.75f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            ChatAISheetContent(
                state = ChatUiState(
                    suggestions = listOf(
                        "Tại sao Python không cần khai báo kiểu biến?",
                        "Tóm tắt 3 quy tắc đặt tên biến PEP 8",
                        "Cho ví dụ về ép kiểu dữ liệu trong bài giảng"
                    )
                ),
                onInputChange = {},
                onSend = {},
                onRetry = {},
                onCitationClick = {},
                onClose = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(name = "M-13 AI Chat - Hết lượt", showBackground = true, heightDp = 680)
@Composable
private fun ChatAIQuotaExceededPreview() {
    val colors = MaterialTheme.colorScheme
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.75f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            ChatAISheetContent(
                state = ChatUiState(
                    remaining = 0,
                    dailyLimit = 50,
                    messages = listOf(
                        ChatMessage(
                            id = "1",
                            role = ChatRole.USER,
                            text = "Tóm tắt nội dung bài giảng giúp mình"
                        ),
                        ChatMessage(
                            id = "2",
                            role = ChatRole.AI,
                            text = "Bài giảng trình bày về biến và kiểu dữ liệu trong Python."
                        )
                    )
                ),
                onInputChange = {},
                onSend = {},
                onRetry = {},
                onCitationClick = {},
                onClose = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(name = "M-13 AI Chat - Offline", showBackground = true, heightDp = 680)
@Composable
private fun ChatAIOfflinePreview() {
    val colors = MaterialTheme.colorScheme
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.75f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            ChatAISheetContent(
                state = ChatUiState(
                    isOffline = true,
                    remaining = 48,
                    messages = listOf(
                        ChatMessage(
                            id = "1",
                            role = ChatRole.USER,
                            text = "Tóm tắt nội dung bài giảng giúp mình"
                        ),
                        ChatMessage(
                            id = "2",
                            role = ChatRole.AI,
                            text = "Bài giảng trình bày về biến và kiểu dữ liệu trong Python."
                        )
                    )
                ),
                onInputChange = {},
                onSend = {},
                onRetry = {},
                onCitationClick = {},
                onClose = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
