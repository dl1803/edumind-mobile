package com.edumind.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.R
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.eduMindColors
import kotlinx.coroutines.launch

internal val LocalShowMessage = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun AppMessageHost(modifier: Modifier, bottomBarVisible: Boolean, content: @Composable BoxScope.() -> Unit) {
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = remember(host, scope) {
        { message ->
            scope.launch {
                host.currentSnackbarData?.dismiss()
                host.showSnackbar(message)
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalShowMessage provides showMessage) { content() }
        SnackbarHost(
            hostState = host,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = if (bottomBarVisible) 96.dp else 20.dp)
        ) { EduMindSnackbar(it) }
    }
}

@Composable
internal fun EduMindSnackbar(data: SnackbarData) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.eduMindColors
    val message = data.visuals.message
    val lower = message.lowercase()
    val isSuccess = lower.contains("thành công") || lower.startsWith("đã ")
    val isError = lower.contains("lỗi") || lower.contains("thất bại") || lower.contains("không thể")

    val borderColor = when {
        isError -> palette.failure.solid.copy(alpha = 0.35f)
        isSuccess -> palette.success.solid.copy(alpha = 0.35f)
        else -> colorScheme.primary.copy(alpha = 0.28f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.messageBackground,
        contentColor = palette.messageContent,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_edumind),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Text(
                text = message,
                fontFamily = EduMindFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = palette.messageContent,
                modifier = Modifier.weight(1f)
            )
            data.visuals.actionLabel?.let { action ->
                Text(
                    text = action,
                    fontFamily = EduMindFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.messageAction,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { data.performAction() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (data.visuals.withDismissAction) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Đóng",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable { data.dismiss() }
                )
            }
        }
    }
}
