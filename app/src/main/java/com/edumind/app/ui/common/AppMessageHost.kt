package com.edumind.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
                .padding(bottom = if (bottomBarVisible) 88.dp else 16.dp)
        ) { EduMindSnackbar(it) }
    }
}

@Composable
internal fun EduMindSnackbar(data: SnackbarData) {
    val colors = MaterialTheme.eduMindColors
    Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(8.dp),
        containerColor = colors.messageBackground,
        contentColor = colors.messageContent,
        actionColor = colors.messageAction,
        dismissActionContentColor = colors.messageContent
    )
}
