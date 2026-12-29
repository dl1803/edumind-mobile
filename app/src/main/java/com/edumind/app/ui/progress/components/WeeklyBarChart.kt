package com.edumind.app.ui.progress.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.data.model.response.DailyStudyTime
import com.edumind.app.ui.theme.*

@Composable
fun WeeklyBarChart(
    weeklyData: List<DailyStudyTime>,
    dailyGoalMinutes: Int,
    onEditGoalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Thời lượng học trong tuần",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = EduMindFontFamily,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append("Mục tiêu hiện tại: ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = EduMindFontFamily,
                                    color = colors.primary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("$dailyGoalMinutes phút / ngày")
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEditGoalClick() },
                    color = colors.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Đổi mục tiêu",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Đổi mục tiêu",
                            fontFamily = EduMindFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (weeklyData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chưa có dữ liệu thời lượng học theo tuần từ máy chủ.",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                val peakMinutes = weeklyData.maxOfOrNull { it.minutes } ?: 0
                val isAllZero = peakMinutes <= 0
                val maxMinutes = maxOf(
                    dailyGoalMinutes.toFloat(),
                    peakMinutes.toFloat(),
                    60f
                )
                val chartHeight = if (isAllZero) 72.dp else 122.dp
                val trackHeight = if (isAllZero) 48.dp else 98.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyData.forEach { item ->
                        val barHeight = if (item.minutes <= 0) 6.dp
                        else ((item.minutes / maxMinutes) * 74f).coerceIn(10f, 74f).dp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(trackHeight),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${item.minutes}p",
                                        fontFamily = EduMindFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (item.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (item.isToday) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(barHeight)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .then(
                                                if (item.isToday) Modifier.background(NebulaBrush)
                                                else if (item.minutes > 0) Modifier.background(colors.primary.copy(alpha = 0.35f))
                                                else Modifier.background(colors.surfaceVariant)
                                            )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier.height(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (item.isToday) "${item.dayOfWeek} (Hôm nay)" else item.dayOfWeek,
                                    fontFamily = EduMindFontFamily,
                                    fontSize = if (item.isToday) 9.5.sp else 10.sp,
                                    fontWeight = if (item.isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (item.isToday) colors.primary else if (item.minutes == 0) colors.onSurfaceVariant.copy(alpha = 0.65f) else colors.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                    modifier = Modifier.wrapContentWidth(unbounded = true)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
