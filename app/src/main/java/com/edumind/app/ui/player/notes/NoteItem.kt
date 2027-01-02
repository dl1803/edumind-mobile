package com.edumind.app.ui.player.notes

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.data.model.response.Note
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.Error600
import com.edumind.app.ui.theme.Primary400
import com.edumind.app.ui.theme.Primary600
import com.edumind.app.ui.theme.Info100
import com.edumind.app.ui.theme.Info600
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.ui.theme.Warning700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteItem(
    note: Note,
    onSeek: (Long) -> Unit,
    onEditClick: (Note) -> Unit,
    onDeleteClick: (Note) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    if (note.isAiSummary) {
        AiSummaryNoteCard(
            note = note,
            onSeek = onSeek,
            onEditClick = onEditClick,
            onDeleteClick = onDeleteClick,
            modifier = modifier
        )
        return
    }

    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .animateContentSize()
    ) {
        // Hàng trên: Badge nhãn phân loại (bên trái) + Nút sửa/xóa phẳng (bên phải) theo Frame 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (note.tagLabel != null) {
                NoteTagBadge(tag = note.tagLabel!!)
            }
            Spacer(modifier = Modifier.weight(1f))

            // Nút sửa và xóa phẳng (không nền card) với touch target 36-40dp
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onEditClick(note) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Sửa ghi chú",
                        tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { onDeleteClick(note) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Xóa ghi chú",
                        tint = Error600.copy(alpha = 0.8f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        var hasOverflow by remember(note.cleanContent) { mutableStateOf(false) }

        Text(
            text = note.cleanContent,
            fontFamily = EduMindFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            lineHeight = 19.sp,
            maxLines = if (isExpanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (!isExpanded) {
                    hasOverflow = result.hasVisualOverflow
                }
            }
        )

        if (hasOverflow || isExpanded) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isExpanded) "Thu gọn" else "Xem thêm",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.surfaceVariant, thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))

        // Hàng dưới (Footer chuẩn Frame 3): Nguồn (bên trái) + Mốc thời gian & ngày tạo (bên phải)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Viết tay",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                )
                if (!note.isSynced) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Chưa đồng bộ",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Warning700
                    )
                }
            }

            // Mốc thời gian bấm tua video (Font monospace màu tím gạch chân) + ngày tạo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSeek(note.timestampMs) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Mốc ",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary
                )
                Text(
                    text = note.formattedTimestamp,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    modifier = Modifier
                        .padding(bottom = 1.dp)
                        .drawBehind {
                            val strokeWidth = 2.dp.toPx()
                            val y = size.height - strokeWidth / 2
                            drawLine(
                                color = colors.primary,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "- ${formatNoteDate(note.createdAt)}",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun AiSummaryNoteCard(
    note: Note,
    onSeek: (Long) -> Unit,
    onEditClick: (Note) -> Unit,
    onDeleteClick: (Note) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var isExpanded by rememberSaveable(note.id) { mutableStateOf(false) }
    val parsed = remember(note.cleanContent) { parseAiNoteContent(note.cleanContent) }
    val previewCount = 3
    val hasMore = parsed.bullets.size > previewCount || parsed.timestamps.isNotEmpty()
    val visibleBullets = if (isExpanded) parsed.bullets else parsed.bullets.take(previewCount)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AiSummaryNoteBadge()
            Spacer(modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onEditClick(note) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Sửa ghi chú",
                        tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { onDeleteClick(note) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Xóa ghi chú",
                        tint = Error600.copy(alpha = 0.8f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            visibleBullets.forEachIndexed { index, bullet ->
                if (index > 0) {
                    HorizontalDivider(
                        color = colors.surfaceVariant,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(width = 2.5.dp, height = 13.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Primary400)
                    )
                    Text(
                        text = bullet,
                        fontFamily = EduMindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        lineHeight = 19.sp,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (isExpanded && parsed.timestamps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.surfaceVariant, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mốc thời gian",
                fontFamily = EduMindFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parsed.timestamps.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSeek(entry.startMs) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.primaryContainer.copy(alpha = 0.5f))
                                .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Tua đến mốc này",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = entry.formattedTime,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = entry.label,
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

        if (hasMore) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isExpanded) "Thu gọn" else "Xem thêm",
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.surfaceVariant, thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Tạo bởi EduAI",
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                )
                if (!note.isSynced) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Chưa đồng bộ",
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Warning700
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (parsed.bullets.isNotEmpty()) {
                    val countLabel = if (parsed.timestamps.isNotEmpty()) {
                        "${parsed.bullets.size} ý / ${parsed.timestamps.size} mốc"
                    } else {
                        "${parsed.bullets.size} ý"
                    }
                    Text(
                        text = countLabel,
                        fontFamily = EduMindFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(width = 1.dp, height = 10.dp)
                            .background(colors.outline)
                    )
                }
                Text(
                    text = formatNoteDate(note.createdAt),
                    fontFamily = EduMindFontFamily,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun AiSummaryNoteBadge() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.primaryContainer)
            .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = "Tóm tắt",
            fontFamily = EduMindFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onPrimaryContainer
        )
    }
}

private data class AiNoteTimestampEntry(
    val formattedTime: String,
    val startMs: Long,
    val label: String
)

private data class ParsedAiNoteContent(
    val bullets: List<String>,
    val timestamps: List<AiNoteTimestampEntry>
)

private val AiNoteTimestampLineRegex = Regex("""^[•\-*]\s*(\d{1,2}:\d{2}(?::\d{2})?)\s*[—\-–:]\s*(.+)$""")

private fun parseAiNoteContent(cleanContent: String): ParsedAiNoteContent {
    val bullets = mutableListOf<String>()
    val timestamps = mutableListOf<AiNoteTimestampEntry>()
    var inTimestampsSection = false

    cleanContent.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { line ->
            if (line.equals("Mốc thời gian:", ignoreCase = true)) {
                inTimestampsSection = true
                return@forEach
            }
            if (inTimestampsSection) {
                val match = AiNoteTimestampLineRegex.matchEntire(line)
                if (match != null) {
                    val timeText = match.groupValues[1]
                    val label = match.groupValues[2].trim()
                    timestamps.add(
                        AiNoteTimestampEntry(
                            formattedTime = timeText,
                            startMs = parseClockToMillis(timeText),
                            label = label
                        )
                    )
                    return@forEach
                }
            }
            val cleaned = line.removePrefix("•").removePrefix("-").removePrefix("*").trim()
            if (cleaned.isNotEmpty()) {
                bullets.add(cleaned)
            }
        }
    return ParsedAiNoteContent(bullets = bullets, timestamps = timestamps)
}

private fun parseClockToMillis(clock: String): Long {
    val parts = clock.split(":").mapNotNull { it.toLongOrNull() }
    val seconds = when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0L
    }
    return seconds * 1000L
}

@Composable
fun ZeroPillTimestamp(
    formattedTimestamp: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.primaryContainer.copy(alpha = 0.5f))
            .border(1.dp, colors.primaryContainer, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Tua đến mốc này",
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "Mốc $formattedTimestamp",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Composable
internal fun noteTagColors(tag: String, selected: Boolean = true): Triple<Color, Color, Color> {
    val colors = MaterialTheme.colorScheme
    if (!selected) return Triple(colors.surface, colors.outlineVariant, colors.onSurfaceVariant)
    val dark = colors.surface.luminance() < colors.onSurface.luminance()
    return when (tag) {
        "Cú pháp" -> Triple(colors.primaryContainer, colors.primary, colors.onPrimaryContainer)
        "Lỗi thường gặp" -> Triple(
            if (dark) Warning600.copy(alpha = 0.15f) else Warning100,
            Warning600,
            if (dark) Warning100 else Warning700
        )
        else -> Triple(
            if (dark) Info600.copy(alpha = 0.15f) else Info100,
            Info600,
            if (dark) Info100 else Info600
        )
    }
}

@Composable
fun NoteTagBadge(tag: String) {
    val (bgColor, borderColor, textColor) = noteTagColors(tag)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = tag,
            fontFamily = EduMindFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

private fun formatNoteDate(millis: Long): String {
    return try {
        val sdf = SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.getDefault())
        sdf.format(Date(millis))
    } catch (_: Exception) {
        ""
    }
}

@Preview(name = "M-15 NoteItem Samples", showBackground = true)
@Composable
private fun NoteItemPreview() {
    EduMindTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoteItem(
                note = Note(
                    id = "1",
                    lessonId = "lesson_1",
                    content = "[Cú pháp] Quy tắc đặt tên biến: Luôn dùng cú pháp snake_case theo PEP 8. Không bắt đầu bằng số.",
                    timestampSeconds = 135f,
                    createdAt = System.currentTimeMillis() - 3600000,
                    updatedAt = System.currentTimeMillis() - 3600000
                ),
                onSeek = {},
                onEditClick = {},
                onDeleteClick = {}
            )

            NoteItem(
                note = Note(
                    id = "2",
                    lessonId = "lesson_1",
                    content = "[Lỗi thường gặp] Cơ chế Dynamic Typing: Python tự nhận diện kiểu dữ liệu dựa trên giá trị gán, có thể dùng hàm type() để kiểm tra. Tránh nhầm lẫn khi ép kiểu dữ liệu từ chuỗi nhập vào bằng input().",
                    timestampSeconds = 332f,
                    createdAt = System.currentTimeMillis() - 7200000,
                    updatedAt = System.currentTimeMillis() - 7200000
                ),
                onSeek = {},
                onEditClick = {},
                onDeleteClick = {}
            )

            NoteItem(
                note = Note(
                    id = "3",
                    lessonId = "lesson_1",
                    content = "[Lưu ý quan trọng] Khi ép float sang int bằng int(3.99) kết quả sẽ là 3 (bị cắt phần thập phân chứ không làm tròn).",
                    timestampSeconds = 710f,
                    createdAt = System.currentTimeMillis() - 86400000,
                    updatedAt = System.currentTimeMillis() - 86400000
                ),
                onSeek = {},
                onEditClick = {},
                onDeleteClick = {}
            )

            NoteItem(
                note = Note(
                    id = "5",
                    lessonId = "lesson_1",
                    content = """
                        [Tóm tắt]
                        • Giới thiệu mệnh đề HAVING dùng để lọc dữ liệu sau khi thực hiện GROUP BY [00:06].
                        • Phân biệt WHERE và HAVING: HAVING dùng cho hàm tổng hợp như COUNT, SUM, AVG [00:44].
                        • Thực hành ví dụ lọc khách hàng có số đơn hàng lớn hơn 20 và sắp xếp giảm dần [02:27].
                        • Giao bài tập cuối bài viết câu lệnh SQL lọc thành phố có số đơn hàng lớn hơn 16 [20:00].

                        Mốc thời gian:
                        • 00:06 — Giới thiệu mệnh đề HAVING và cấu trúc câu lệnh SQL
                        • 00:44 — Sự khác biệt giữa WHERE và HAVING
                        • 02:27 — Ví dụ 1: Lọc đơn hàng theo khách hàng
                    """.trimIndent(),
                    timestampSeconds = 0f,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    isSynced = true
                ),
                onSeek = {},
                onEditClick = {},
                onDeleteClick = {}
            )

            NoteItem(
                note = Note(
                    id = "4",
                    lessonId = "lesson_1",
                    content = "Ghi chú thường không chọn nhãn phân loại (minh họa nhãn chưa đồng bộ)",
                    timestampSeconds = 120f,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    isSynced = false
                ),
                onSeek = {},
                onEditClick = {},
                onDeleteClick = {}
            )
        }
    }
}
