package com.edumind.app.ui.notification

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.data.model.response.AppNotification
import com.edumind.app.data.model.response.NotificationType
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.Info100
import com.edumind.app.ui.theme.Info600
import com.edumind.app.ui.theme.Neutral500
import com.edumind.app.ui.theme.Neutral600
import com.edumind.app.ui.theme.Neutral700
import com.edumind.app.ui.theme.Neutral950
import com.edumind.app.ui.theme.Primary100
import com.edumind.app.ui.theme.Primary50
import com.edumind.app.ui.theme.Primary500
import com.edumind.app.ui.theme.Primary700
import com.edumind.app.ui.theme.Success100
import com.edumind.app.ui.theme.Success600
import com.edumind.app.ui.theme.Warning100
import com.edumind.app.ui.theme.Warning600
import com.edumind.app.util.NotificationTimeFormatter

private data class NotificationIconStyle(
    val icon: ImageVector,
    val tint: Color,
    val background: Color
)

private fun NotificationType.toIconStyle(): NotificationIconStyle = when (this) {
    NotificationType.COURSE -> NotificationIconStyle(Icons.Filled.School, Primary500, Primary100)
    NotificationType.PAYMENT -> NotificationIconStyle(Icons.Filled.CreditCard, Success600, Success100)
    NotificationType.EXERCISE -> NotificationIconStyle(Icons.AutoMirrored.Filled.MenuBook, Warning600, Warning100)
    NotificationType.SYSTEM -> NotificationIconStyle(Icons.Filled.Campaign, Info600, Info100)
}

@Composable
fun NotificationItem(
    notification: AppNotification,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = notification.type.toIconStyle()
    val isUnread = !notification.isRead

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isUnread) Primary50 else Color.White)
            .semantics(mergeDescendants = true) {
                stateDescription = if (isUnread) "Chưa đọc" else "Đã đọc"
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(style.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.tint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = notification.title,
                    modifier = Modifier.weight(1f),
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                    color = if (isUnread) Neutral950 else Neutral700,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Primary700)
                    )
                }
            }
            Text(
                text = notification.body,
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = if (isUnread) Neutral600 else Neutral500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = NotificationTimeFormatter.relativeTime(notification.createdAtMillis, nowMillis),
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Neutral500
            )
        }
    }
}
