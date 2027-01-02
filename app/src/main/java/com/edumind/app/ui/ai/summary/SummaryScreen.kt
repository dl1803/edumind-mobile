package com.edumind.app.ui.ai.summary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.data.model.response.LectureSummary
import com.edumind.app.data.model.response.PlayerChapter
import com.edumind.app.data.model.response.SummaryKeyTimestamp
import com.edumind.app.data.model.response.parseAiIsoTimestampMillis
import com.edumind.app.ui.common.EduMindSnackbar
import com.edumind.app.ui.player.PocPlayerState
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.eduMindColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val SHEET_HEIGHT_FRACTION = 0.82f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    state: SummaryUiState,
    lessonTitle: String = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
    chapters: List<PlayerChapter> = emptyList(),
    selectedScope: String = "full",
    selectedChapterId: String? = null,
    videoDurationMs: Long = 0L,
    onSelectScope: (String, String?) -> Unit = { _, _ -> },
    onGenerate: () -> Unit,
    onRegenerate: () -> Unit = onGenerate,
    onRetry: () -> Unit,
    onCancel: () -> Unit = {},
    onTimestampClick: (Long) -> Unit,
    onSaveToNotes: (List<Pair<String, Float>>) -> Unit = {},
    onAskEduAI: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        scrimColor = colors.scrim.copy(alpha = 0.65f),
        dragHandle = null,
        windowInsets = WindowInsets(0)
    ) {
        SummarySheetContent(
            state = state,
            lessonTitle = lessonTitle,
            chapters = chapters,
            selectedScope = selectedScope,
            selectedChapterId = selectedChapterId,
            videoDurationMs = videoDurationMs,
            onSelectScope = onSelectScope,
            onGenerate = onGenerate,
            onRegenerate = onRegenerate,
            onRetry = onRetry,
            onCancel = onCancel,
            onTimestampClick = onTimestampClick,
            onSaveToNotes = onSaveToNotes,
            onAskEduAI = onAskEduAI,
            onClose = onDismiss,
            modifier = Modifier
                .fillMaxHeight(SHEET_HEIGHT_FRACTION)
                .fillMaxWidth()
        )
    }
}

@Composable
fun SummarySheetContent(
    state: SummaryUiState,
    lessonTitle: String = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
    chapters: List<PlayerChapter> = emptyList(),
    selectedScope: String = "full",
    selectedChapterId: String? = null,
    videoDurationMs: Long = 0L,
    onSelectScope: (String, String?) -> Unit = { _, _ -> },
    onGenerate: () -> Unit,
    onRegenerate: () -> Unit = onGenerate,
    onRetry: () -> Unit,
    onCancel: () -> Unit = {},
    onTimestampClick: (Long) -> Unit,
    onSaveToNotes: (List<Pair<String, Float>>) -> Unit = {},
    onAskEduAI: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var showSaveModal by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.surface)
            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primaryContainer.copy(alpha = 0.7f))
            ) {
                SummaryDragHandle(onClose = onClose)
                SummaryHeader(
                    isLoading = state is SummaryUiState.Loading,
                    lessonTitle = lessonTitle
                )
            }
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = colors.outlineVariant
            )
            if (chapters.size > 1) {
                SummaryScopeBar(
                    chapters = chapters,
                    selectedScope = selectedScope,
                    selectedChapterId = selectedChapterId,
                    onSelectScope = onSelectScope
                )
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = colors.outlineVariant
                )
            }

            when (state) {
                SummaryUiState.Empty -> {
                    SummaryEmptyBody(onGenerate = onGenerate)
                }

                SummaryUiState.Loading -> {
                    SummaryLoadingBody(onCancel = onCancel)
                }

                is SummaryUiState.Error -> {
                    SummaryErrorBody(
                        message = state.message,
                        onRetry = onRetry
                    )
                }

                is SummaryUiState.NotReady -> {
                    SummaryNotReadyBody(message = state.message)
                }

                is SummaryUiState.QuotaExceeded -> {
                    SummaryQuotaExceededBody(message = state.message)
                }

                is SummaryUiState.Success -> {
                    SummarySuccessBody(
                        state = state,
                        videoDurationMs = videoDurationMs,
                        onTimestampClick = onTimestampClick,
                        onRegenerate = onRegenerate,
                        onCopy = {
                            val text = state.summary.toClipboardText()
                            if (text.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(text))
                                coroutineScope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar("Đã sao chép tóm tắt")
                                }
                            }
                        },
                        onOpenSaveNotes = { showSaveModal = true },
                        onAskEduAI = onAskEduAI
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp)
        ) { data ->
            EduMindSnackbar(data)
        }

        val currentSuccess = state as? SummaryUiState.Success
        AnimatedVisibility(
            visible = showSaveModal && currentSuccess != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (currentSuccess != null) {
                SaveToNotesModal(
                    lessonTitle = lessonTitle,
                    summary = currentSuccess.summary,
                    videoDurationMs = videoDurationMs,
                    onClose = { showSaveModal = false },
                    onSave = { selectedNotes ->
                        showSaveModal = false
                        onSaveToNotes(selectedNotes)
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("Đã lưu ${selectedNotes.size} mục vào Sổ ghi chú")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryDragHandle(onClose: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClose)
            .padding(top = 10.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.outline)
        )
    }
}

@Composable
private fun SummaryHeader(
    isLoading: Boolean,
    lessonTitle: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NebulaGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (isLoading) "EduAI đang tóm tắt..." else "EduAI Tóm tắt bài giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLoading) "Đang quét phụ đề video" else lessonTitle,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SummaryScopeBar(
    chapters: List<PlayerChapter>,
    selectedScope: String,
    selectedChapterId: String?,
    onSelectScope: (String, String?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            val isFullSelected = selectedScope == "full"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (isFullSelected) Modifier.background(NebulaGradient)
                        else Modifier.background(colors.outlineVariant.copy(alpha = 0.7f))
                    )
                    .clickable { onSelectScope("full", null) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Toàn bộ bài giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = if (isFullSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isFullSelected) colors.onPrimary else colors.onSurfaceVariant
                )
            }
        }
        items(chapters, key = { it.id }) { chapter ->
            val isSelected = selectedScope == "chapter" && selectedChapterId == chapter.id
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (isSelected) Modifier.background(NebulaGradient)
                        else Modifier.background(colors.outlineVariant.copy(alpha = 0.7f))
                    )
                    .clickable { onSelectScope("chapter", chapter.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = chapter.title,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SummarySuccessBody(
    state: SummaryUiState.Success,
    videoDurationMs: Long = 0L,
    onTimestampClick: (Long) -> Unit,
    onRegenerate: () -> Unit,
    onCopy: () -> Unit,
    onOpenSaveNotes: () -> Unit,
    onAskEduAI: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        val summaryBlocks = remember(state.summary.rawSummary) {
            parseSummaryBlocks(state.summary.rawSummary)
        }
        val visibleKeyTimestamps = remember(state.summary.keyTimestamps, videoDurationMs) {
            state.summary.keyTimestamps.filter { videoDurationMs <= 0L || it.startMs <= videoDurationMs }
        }
        if (state.summary.isCached) {
            formatGeneratedAt(state.summary.generatedAt)?.let { generatedAt ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Tạo lúc $generatedAt",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = colors.outlineVariant.copy(alpha = 0.8f)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (summaryBlocks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummarySectionHeader(
                                title = "Ý chính bài giảng",
                                countLabel = "${summaryBlocks.size} ý"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.primaryContainer, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                SummaryBlocksContent(blocks = summaryBlocks)
                            }
                        }
                    }
                }
                if (visibleKeyTimestamps.isNotEmpty()) {
                    item {
                        SummaryKeyTimestamps(
                            timestamps = visibleKeyTimestamps,
                            onTimestampClick = onTimestampClick
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NebulaGradient)
                    .clickable(role = Role.Button, onClick = onAskEduAI),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Hỏi EduAI",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .clickable(role = Role.Button, onClick = onCopy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Sao chép tóm tắt",
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.primary, RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .clickable(onClick = onRegenerate),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Tạo lại",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1.45f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NebulaGradient)
                    .clickable(onClick = onOpenSaveNotes),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lưu vào ghi chú",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SummarySectionHeader(
    title: String,
    countLabel: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.primaryContainer.copy(alpha = 0.5f))
                .border(1.dp, colors.primaryContainer, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = countLabel,
                fontFamily = EduMindFontFamily,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun SummaryTimestampChip(
    startMs: Long,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.primaryContainer)
            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Xem tại mốc thời gian",
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = PocPlayerState.formatTime(startMs),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun SummaryBlocksContent(blocks: List<SummaryBlock>) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = colors.surfaceVariant
                )
            }
            when (block) {
                is SummaryBlock.Bullet -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.secondary)
                    )
                    Text(
                        text = formatSummaryInlineText(block.text, colors),
                        fontFamily = EduMindFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                is SummaryBlock.Paragraph -> Text(
                    text = formatSummaryInlineText(block.text, colors),
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryKeyTimestamps(
    timestamps: List<SummaryKeyTimestamp>,
    onTimestampClick: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummarySectionHeader(
            title = "Mốc thời gian đáng chú ý",
            countLabel = "${timestamps.size} mốc"
        )
        timestamps.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onTimestampClick(item.startMs) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryTimestampChip(
                    startMs = item.startMs,
                    onClick = { onTimestampClick(item.startMs) }
                )
                Text(
                    text = item.label,
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SaveToNotesModal(
    lessonTitle: String,
    summary: LectureSummary,
    videoDurationMs: Long = 0L,
    onClose: () -> Unit,
    onSave: (List<Pair<String, Float>>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val summaryBlocks = remember(summary.rawSummary) {
        parseSummaryBlocks(summary.rawSummary)
    }
    val visibleKeyTimestamps = remember(summary.keyTimestamps, videoDurationMs) {
        summary.keyTimestamps.filter { videoDurationMs <= 0L || it.startMs <= videoDurationMs }
    }
    val hasSaveableContent = summaryBlocks.isNotEmpty() || summary.rawSummary.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SummaryDragHandle()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Lưu vào Sổ ghi chú",
                            fontFamily = EduMindFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = lessonTitle,
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primaryContainer.copy(alpha = 0.7f))
                    .border(1.dp, colors.primary.copy(alpha = 0.35f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "THƯ MỤC ĐÍCH LƯU TRỮ:",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer
                )
                Text(
                    text = lessonTitle,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Xem lại bất cứ lúc nào tại tab Ghi chú.",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Nội dung bản tóm tắt sẽ lưu:",
                    fontFamily = EduMindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primaryContainer)
                        .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Tóm tắt",
                        fontFamily = EduMindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summaryBlocks.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            SummaryBlocksContent(blocks = summaryBlocks)
                        }
                    }
                }
                if (visibleKeyTimestamps.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.background)
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Mốc thời gian kèm theo (${visibleKeyTimestamps.size})",
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant
                            )
                            visibleKeyTimestamps.forEach { ts ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.primaryContainer)
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = PocPlayerState.formatTime(ts.startMs),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = ts.label,
                                        fontFamily = EduMindFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant)
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Hủy",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NebulaGradient)
                        .clickable(enabled = hasSaveableContent) {
                            val bodyLines = summaryBlocks.joinToString("\n") { block ->
                                val plain = stripSummaryMarkdown(
                                    when (block) {
                                        is SummaryBlock.Bullet -> block.text
                                        is SummaryBlock.Paragraph -> block.text
                                    }
                                )
                                "• $plain"
                            }.ifBlank { stripSummaryMarkdown(summary.rawSummary.trim()) }
                            val timestampsSection = if (visibleKeyTimestamps.isNotEmpty()) {
                                val lines = visibleKeyTimestamps.joinToString("\n") { ts ->
                                    "• ${PocPlayerState.formatTime(ts.startMs)} — ${ts.label}"
                                }
                                "\n\nMốc thời gian:\n$lines"
                            } else {
                                ""
                            }
                            onSave(listOf("[Tóm tắt]\n$bodyLines$timestampsSection" to 0f))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Lưu vào ghi chú",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryEmptyBody(onGenerate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.primaryContainer.copy(alpha = 0.5f))
                .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Chưa có bản tóm tắt bài giảng",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "EduAI sẽ trích xuất ý chính của bài giảng và gắn mốc thời gian để bạn xem lại video nhanh chóng.",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(280.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .width(270.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NebulaGradient)
                .clickable(onClick = onGenerate),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tạo tóm tắt bài giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary
                )
            }
        }
    }
}

@Composable
private fun SummaryLoadingBody(onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.primaryContainer.copy(alpha = 0.9f))
                .border(1.dp, colors.primary.copy(alpha = 0.35f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = colors.onPrimaryContainer,
                strokeWidth = 2.dp
            )
            Text(
                text = "AI đang tạo bản tóm tắt...",
                modifier = Modifier.weight(1f),
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onPrimaryContainer
            )
            Text(
                text = "Hủy",
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onCancel)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.background)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 160.dp, height = 16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.outlineVariant)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.outlineVariant)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceVariant)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceVariant)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant)
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.outlineVariant)
            )
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.outline)
            )
        }
    }
}

@Composable
private fun SummaryNotReadyBody(message: String) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.info.container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = palette.info.onContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Chưa thể tạo tóm tắt",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(260.dp)
        )
    }
}

@Composable
private fun SummaryQuotaExceededBody(message: String) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.warning.container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = null,
                tint = palette.warning.onContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Đã hết lượt tóm tắt hôm nay",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(260.dp)
        )
    }
}

@Composable
private fun SummaryErrorBody(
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
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.failure.container)
                .border(1.dp, palette.failure.solid, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = palette.failure.onContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Không thể tạo bản tóm tắt",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message.ifBlank { "Hệ thống đang hoàn thiện trích xuất transcript chi tiết cho video bài học này hoặc kết nối mạng tạm thời bị gián đoạn." },
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(260.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .width(270.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NebulaGradient)
                .clickable(onClick = onRetry),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Thử lại ngay",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary
                )
            }
        }
    }
}

private val GeneratedAtFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")

private fun formatGeneratedAt(iso: String): String? {
    val millis = parseAiIsoTimestampMillis(iso, Long.MIN_VALUE)
    if (millis == Long.MIN_VALUE) return null
    return GeneratedAtFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

private val SampleLectureSummary = LectureSummary(
    lessonId = "lesson_03",
    keyPoints = emptyList(),
    sections = emptyList(),
    rawSummary = """
        - Giới thiệu về mệnh đề **HAVING** dùng để lọc dữ liệu sau khi thực hiện `GROUP BY` [00:06].
        - Phân biệt giữa `WHERE` và `HAVING`: `HAVING` dùng cho hàm tổng hợp như `COUNT`, `SUM`, `AVG` sau khi nhóm dữ liệu [00:44].
        - Thực hành ví dụ lọc khách hàng có số đơn hàng lớn hơn 20 và sắp xếp giảm dần [02:27].
    """.trimIndent(),
    generatedAt = "2026-11-07T09:00:00Z",
    keyTimestamps = listOf(
        SummaryKeyTimestamp("Giới thiệu mệnh đề HAVING và cấu trúc câu lệnh SQL", 6_000L, 43_000L),
        SummaryKeyTimestamp("Sự khác biệt giữa WHERE và HAVING", 44_000L, 146_000L),
        SummaryKeyTimestamp("Ví dụ 1: Lọc đơn hàng theo khách hàng", 147_000L, 300_000L)
    )
)

@Preview(name = "1. M-14 Kết quả tóm tắt", showBackground = true, heightDp = 720)
@Composable
private fun SummaryVersion1Preview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Success(SampleLectureSummary),
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "2. M-14 Đang tổng hợp (Loading Skeleton)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryLoadingPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Loading,
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "3. M-14 Lỗi tạo tóm tắt (Error State)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryErrorPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Error("Hệ thống đang hoàn thiện trích xuất transcript chi tiết cho video bài học này hoặc kết nối mạng tạm thời bị gián đoạn."),
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "4. M-14 Chưa có tóm tắt (Empty State)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryEmptyPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Empty,
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "5. M-15 Lưu vào Ghi chú (Modal)", showBackground = true, heightDp = 720)
@Composable
private fun SummarySaveToNotesPreview() {
    val colors = MaterialTheme.colorScheme
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            SaveToNotesModal(
                lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
                summary = SampleLectureSummary,
                onClose = {},
                onSave = {}
            )
        }
    }
}

@Preview(name = "6. M-14 Bản đã lưu (Cached)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryCachedPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Success(SampleLectureSummary.copy(isCached = true)),
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "7. M-14 Chưa thể tạo tóm tắt (NotReady)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryNotReadyPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.NotReady("Nội dung bài giảng quá ngắn để tóm tắt."),
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}

@Preview(name = "8. M-14 Hết lượt sử dụng (QuotaExceeded)", showBackground = true, heightDp = 720)
@Composable
private fun SummaryQuotaExceededPreview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.QuotaExceeded("Bạn đã sử dụng hết hạn mức tóm tắt AI hôm nay."),
            lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
            onGenerate = {},
            onRetry = {},
            onTimestampClick = {},
            onClose = {}
        )
    }
}
