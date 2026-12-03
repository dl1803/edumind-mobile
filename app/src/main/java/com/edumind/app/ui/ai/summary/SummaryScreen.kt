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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.edumind.app.data.model.response.SummarySection
import com.edumind.app.ui.player.PocPlayerState
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error200
import com.edumind.app.ui.theme.Error50
import com.edumind.app.ui.theme.Error600
import com.edumind.app.ui.theme.Info100
import com.edumind.app.ui.theme.Info600
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.NebulaPurple
import com.edumind.app.ui.theme.Neutral100
import com.edumind.app.ui.theme.Neutral200
import com.edumind.app.ui.theme.Neutral300
import com.edumind.app.ui.theme.Neutral400
import com.edumind.app.ui.theme.Neutral50
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral800
import com.edumind.app.ui.theme.Neutral900
import com.edumind.app.ui.theme.Neutral950
import com.edumind.app.ui.theme.Primary100
import com.edumind.app.ui.theme.Primary200
import com.edumind.app.ui.theme.Primary300
import com.edumind.app.ui.theme.Primary50
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Primary950
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning600
import kotlinx.coroutines.launch
import java.time.OffsetDateTime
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
    onSelectScope: (String, String?) -> Unit = { _, _ -> },
    onGenerate: () -> Unit,
    onRegenerate: () -> Unit = onGenerate,
    onRetry: () -> Unit,
    onCancel: () -> Unit = {},
    onToggleSection: (String) -> Unit = {},
    onTimestampClick: (Long) -> Unit,
    onSaveToNotes: (List<Pair<String, Float>>) -> Unit = {},
    onAskEduAI: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = null,
        windowInsets = WindowInsets(0)
    ) {
        SummarySheetContent(
            state = state,
            lessonTitle = lessonTitle,
            chapters = chapters,
            selectedScope = selectedScope,
            selectedChapterId = selectedChapterId,
            onSelectScope = onSelectScope,
            onGenerate = onGenerate,
            onRegenerate = onRegenerate,
            onRetry = onRetry,
            onCancel = onCancel,
            onToggleSection = onToggleSection,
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
    onSelectScope: (String, String?) -> Unit = { _, _ -> },
    onGenerate: () -> Unit,
    onRegenerate: () -> Unit = onGenerate,
    onRetry: () -> Unit,
    onCancel: () -> Unit = {},
    onToggleSection: (String) -> Unit = {},
    onTimestampClick: (Long) -> Unit,
    onSaveToNotes: (List<Pair<String, Float>>) -> Unit = {},
    onAskEduAI: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveModal by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color.White)
            .border(1.dp, Primary200, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SummaryDragHandle(onClose = onClose)
            SummaryHeader(
                isLoading = state is SummaryUiState.Loading,
                lessonTitle = lessonTitle
            )
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = Neutral200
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
                    color = Neutral200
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
                        onToggleSection = onToggleSection,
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
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(8.dp),
                containerColor = Neutral800,
                contentColor = Color.White
            )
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
                .background(Neutral300)
        )
    }
}

@Composable
private fun SummaryHeader(
    isLoading: Boolean,
    lessonTitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Primary50.copy(alpha = 0.7f))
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
                    tint = Color.White,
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
                    color = Primary950,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLoading) "Đang quét phụ đề video" else lessonTitle,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Neutral500,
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
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(Neutral50)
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
                        else Modifier.background(Neutral200.copy(alpha = 0.7f))
                    )
                    .clickable { onSelectScope("full", null) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Toàn bộ bài giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = if (isFullSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isFullSelected) Color.White else Neutral700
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
                        else Modifier.background(Neutral200.copy(alpha = 0.7f))
                    )
                    .clickable { onSelectScope("chapter", chapter.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = chapter.title,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Neutral700,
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
    onToggleSection: (String) -> Unit = {},
    onTimestampClick: (Long) -> Unit,
    onRegenerate: () -> Unit,
    onCopy: () -> Unit,
    onOpenSaveNotes: () -> Unit,
    onAskEduAI: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.summary.isCached) {
            formatGeneratedAt(state.summary.generatedAt)?.let { generatedAt ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Neutral50)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Tạo lúc $generatedAt",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Neutral500
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = Neutral200.copy(alpha = 0.8f)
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.summary.sections.isNotEmpty()) {
                    itemsIndexed(state.summary.sections) { index, section ->
                        SummaryCardItem(
                            index = index,
                            section = section,
                            onToggle = { onToggleSection(section.id) },
                            onTimestampClick = onTimestampClick
                        )
                    }
                } else if (state.summary.rawSummary.isNotBlank()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Neutral50.copy(alpha = 0.8f))
                                .border(1.dp, Primary200.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = state.summary.rawSummary,
                                fontFamily = EduMindFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = Neutral900
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NebulaGradient)
                    .clickable(onClick = onAskEduAI),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Hỏi EduAI",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, Neutral200)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Neutral300, RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable(role = Role.Button, onClick = onCopy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Sao chép tóm tắt",
                    tint = Primary700,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Primary700, RoundedCornerShape(12.dp))
                    .background(Color.White)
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
                        tint = Primary700,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Tạo lại bản mới",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary700,
                        maxLines = 1,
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
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lưu vào ghi chú",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCardItem(
    index: Int,
    section: SummarySection,
    onToggle: () -> Unit = {},
    onTimestampClick: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Neutral50.copy(alpha = 0.8f))
            .border(1.dp, Primary200.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Primary100),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        fontFamily = EduMindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary700
                    )
                }
                Text(
                    text = section.title,
                    fontFamily = EduMindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral900
                )
            }
            section.startMs?.let { startMs ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Primary100)
                        .clickable(role = Role.Button) { onTimestampClick(startMs) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Xem tại mốc thời gian",
                            tint = Primary700,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = PocPlayerState.formatTime(startMs),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary700
                        )
                    }
                }
            }
        }
        Text(
            text = section.content,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Neutral600
        )
    }
}

@Composable
private fun SaveToNotesModal(
    lessonTitle: String,
    summary: LectureSummary,
    onClose: () -> Unit,
    onSave: (List<Pair<String, Float>>) -> Unit
) {
    val noteCandidates = remember(summary) {
        if (summary.sections.isNotEmpty()) {
            summary.sections.mapIndexed { index, section ->
                Triple(
                    "Mục ${index + 1}: ${section.title}",
                    section.startMs?.let { PocPlayerState.formatTime(it) } ?: "Tóm tắt",
                    section.content to ((section.startMs ?: 0L) / 1000f)
                )
            }
        } else if (summary.rawSummary.isNotBlank()) {
            listOf(
                Triple(
                    "Tóm tắt bài giảng",
                    "Tóm tắt",
                    summary.rawSummary to 0f
                )
            )
        } else {
            emptyList()
        }
    }

    val selectedItems = remember(noteCandidates) {
        mutableStateMapOf<Int, Boolean>().apply {
            noteCandidates.indices.forEach { put(it, true) }
        }
    }

    val selectedCount = selectedItems.values.count { it }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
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
                            .background(Primary100),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = Primary700,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Lưu vào Sổ ghi chú",
                            fontFamily = EduMindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Neutral900
                        )
                        Text(
                            text = lessonTitle,
                            fontFamily = EduMindFontFamily,
                            fontSize = 11.sp,
                            color = Neutral500
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Primary50.copy(alpha = 0.7f))
                    .border(1.dp, Primary200)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "THƯ MỤC ĐÍCH LƯU TRỮ:",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Primary700
                )
                Text(
                    text = lessonTitle,
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary950,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Xem lại bất cứ lúc nào tại Sổ ghi chú.",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    color = Neutral500
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chọn các mục muốn lưu ($selectedCount/${noteCandidates.size}):",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral700
                )
                Text(
                    text = "Chọn tất cả",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Primary700,
                    modifier = Modifier.clickable {
                        noteCandidates.indices.forEach { selectedItems[it] = true }
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(noteCandidates) { index, item ->
                    val isChecked = selectedItems[index] == true
                    val (title, badgeText, contentAndTime) = item
                    val (contentText, _) = contentAndTime
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isChecked) Primary50.copy(alpha = 0.5f) else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (isChecked) Primary300 else Neutral200.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedItems[index] = !isChecked }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isChecked) 0.dp else 1.5.dp,
                                    color = if (isChecked) Color.Transparent else Neutral300,
                                    shape = CircleShape
                                )
                                .then(
                                    if (isChecked) Modifier.background(NebulaGradient)
                                    else Modifier.background(Color.White)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChecked) Neutral900 else Neutral700,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isChecked) Primary100 else Neutral100)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isChecked) Primary700 else Neutral600
                                    )
                                }
                            }
                            Text(
                                text = contentText,
                                fontFamily = EduMindFontFamily,
                                fontSize = 11.sp,
                                color = Neutral600,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(1.dp, Neutral200)
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Neutral100)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Hủy",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Neutral700
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NebulaGradient)
                        .clickable(enabled = selectedCount > 0) {
                            val payload = noteCandidates.mapIndexedNotNull { idx, candidate ->
                                if (selectedItems[idx] == true) {
                                    val (title, _, contentAndTime) = candidate
                                    val (contentText, timeSec) = contentAndTime
                                    "$title\n$contentText" to timeSec
                                } else {
                                    null
                                }
                            }
                            onSave(payload)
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
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Lưu $selectedCount mục đã chọn",
                            fontFamily = EduMindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryEmptyBody(onGenerate: () -> Unit) {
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
                .background(Primary50)
                .border(1.dp, Primary200, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Primary700,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Chưa có bản tóm tắt bài giảng",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Neutral900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "EduAI sẽ trích xuất ý chính của bài giảng và gắn mốc thời gian để bạn xem lại video nhanh chóng.",
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Neutral600,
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
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tạo tóm tắt bài giảng",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SummaryLoadingBody(onCancel: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Primary50.copy(alpha = 0.9f))
                .border(1.dp, Primary200)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = Primary700,
                strokeWidth = 2.dp
            )
            Text(
                text = "AI đang tạo bản tóm tắt...",
                modifier = Modifier.weight(1f),
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Primary950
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
                color = Primary700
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
                        .background(Neutral50)
                        .border(1.dp, Neutral200, RoundedCornerShape(16.dp))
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
                                .background(Neutral200)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Neutral200)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Neutral100)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Neutral100)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, Neutral200)
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Neutral200)
            )
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Neutral300)
            )
        }
    }
}

@Composable
private fun SummaryNotReadyBody(message: String) {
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
                .background(Info100),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = Info600,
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
            color = Neutral900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral600,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(260.dp)
        )
    }
}

@Composable
private fun SummaryQuotaExceededBody(message: String) {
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
                .background(Warning100),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = null,
                tint = Warning600,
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
            color = Neutral900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Neutral600,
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
                .background(Error50)
                .border(1.dp, Error200, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = Error600,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Chưa thể tạo bản tóm tắt tự động",
            fontFamily = EduMindFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Neutral900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message.ifBlank { "Hệ thống đang hoàn thiện trích xuất transcript chi tiết cho video bài học này hoặc kết nối mạng tạm thời bị gián đoạn." },
            fontFamily = EduMindFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Neutral600,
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
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Thử lại ngay",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

private val GeneratedAtFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")

private fun formatGeneratedAt(iso: String): String? =
    runCatching {
        GeneratedAtFormatter.format(OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()))
    }.getOrNull()

private val Version1Summary = LectureSummary(
    lessonId = "lesson_03",
    keyPoints = listOf(
        "Quy tắc đặt tên biến",
        "4 Kiểu dữ liệu nguyên thủy cơ bản",
        "Ép kiểu tường minh"
    ),
    sections = listOf(
        SummarySection(
            id = "sec_1",
            title = "Quy tắc đặt tên biến (Identifier)",
            content = "Tên biến chỉ được bắt đầu bằng chữ cái (a-z, A-Z) hoặc dấu gạch dưới (_). Tuyệt đối không bắt đầu bằng số và không trùng 35 từ khóa bảo lưu của Python.",
            startMs = 135_000L
        ),
        SummarySection(
            id = "sec_2",
            title = "4 Kiểu dữ liệu nguyên thủy cơ bản",
            content = "Bao gồm: int (số nguyên), float (số thực), str (chuỗi ký tự nháy đơn/kép), và bool (True/False).",
            startMs = 460_000L
        ),
        SummarySection(
            id = "sec_3",
            title = "Ép kiểu tường minh (Type Casting)",
            content = "Dùng hàm type() để xem kiểu dữ liệu. Chuyển đổi qua lại bằng hàm int('20'), str(100).",
            startMs = 710_000L
        )
    ),
    generatedAt = "2026-11-07T09:00:00Z"
)

@Preview(name = "1. M-14 Kết quả tóm tắt", showBackground = true, heightDp = 720)
@Composable
private fun SummaryVersion1Preview() {
    EduMindTheme {
        SummarySheetContent(
            state = SummaryUiState.Success(Version1Summary, emptySet()),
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
    EduMindTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            SaveToNotesModal(
                lessonTitle = "Bài 03: Biến & Kiểu dữ liệu cơ bản",
                summary = Version1Summary,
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
            state = SummaryUiState.Success(Version1Summary.copy(isCached = true), emptySet()),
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
