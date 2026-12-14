package com.edumind.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Primary700,
    scrim = Color.Black,
    onPrimary = White,
    primaryContainer = Primary100,
    onPrimaryContainer = Primary900,
    secondary = Primary600,
    onSecondary = White,
    background = BgCanvasMobile,
    onBackground = Neutral950,
    surface = White,
    onSurface = Neutral950,
    error = Error600,
    onError = White,
    outline = Neutral300,
    surfaceVariant = Neutral100,
    onSurfaceVariant = Neutral700,
    outlineVariant = Neutral200
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary500,
    scrim = Color.Black,
    onPrimary = White,
    primaryContainer = Primary900,
    onPrimaryContainer = Primary100,
    secondary = Primary400,
    onSecondary = Neutral950,
    background = Neutral950,
    onBackground = White,
    surface = Neutral900,
    onSurface = White,
    error = Error600,
    onError = White,
    outline = Neutral700,
    surfaceVariant = Neutral800,
    onSurfaceVariant = Neutral300,
    outlineVariant = Neutral800
)

internal data class StatusColors(val solid: Color, val container: Color, val onContainer: Color)

internal data class EduMindColors(
    val success: StatusColors,
    val warning: StatusColors,
    val failure: StatusColors,
    val info: StatusColors,
    val inactive: StatusColors,
    val price: Brush,
    val messageBackground: Color,
    val messageContent: Color,
    val messageAction: Color
)

private val LightColors = EduMindColors(
    success = StatusColors(Success700, Success100, Success700),
    warning = StatusColors(Warning700, Warning100, Warning700),
    failure = StatusColors(Error700, Error100, Error700),
    info = StatusColors(Info600, Info100, Info600),
    inactive = StatusColors(Neutral600, Neutral100, Neutral600),
    price = NebulaTextBrush,
    messageBackground = LightColorScheme.surface,
    messageContent = LightColorScheme.onSurface,
    messageAction = LightColorScheme.primary
)

private fun darkStatus(solid: Color, content: Color) = StatusColors(
    solid = solid,
    container = solid.copy(alpha = 0.24f).compositeOver(DarkColorScheme.surface),
    onContainer = content
)

private val DarkColors = EduMindColors(
    success = darkStatus(Success700, Success100),
    warning = darkStatus(Warning700, Warning100),
    failure = darkStatus(Error700, Error200),
    info = darkStatus(Info600, Info100),
    inactive = StatusColors(Neutral600, DarkColorScheme.surfaceVariant, DarkColorScheme.onSurfaceVariant),
    price = Brush.linearGradient(listOf(Info100, Primary400, Primary300)),
    messageBackground = DarkColorScheme.surfaceVariant,
    messageContent = DarkColorScheme.onSurface,
    messageAction = DarkColorScheme.secondary
)

private val LocalEduMindColors = staticCompositionLocalOf { LightColors }

internal val MaterialTheme.eduMindColors: EduMindColors
    @Composable get() = LocalEduMindColors.current

@Composable
fun EduMindTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    spacing: Spacing = Spacing(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalSpacing provides spacing,
        LocalEduMindColors provides if (darkTheme) DarkColors else LightColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun ForceLightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
