package com.edumind.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.edumind.app.ui.theme.NebulaBlue
import com.edumind.app.ui.theme.NebulaPink
import com.edumind.app.ui.theme.NebulaPurple

@Composable
fun EduMindTabBackdrop(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < colors.onSurface.luminance()
    val tintAlpha = if (isDark) 0.38f else 0.30f

    val nebulaBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.00f to NebulaBlue.copy(alpha = tintAlpha),
            0.50f to NebulaPurple.copy(alpha = tintAlpha),
            1.00f to NebulaPink.copy(alpha = tintAlpha)
        )
    )

    val verticalFadeMask = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color.White,
            0.28f to Color.White.copy(alpha = 0.72f),
            0.58f to Color.White.copy(alpha = 0.25f),
            0.86f to Color.White.copy(alpha = 0.04f),
            1.00f to Color.Transparent
        )
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        drawRect(brush = nebulaBrush)
        drawRect(brush = verticalFadeMask, blendMode = BlendMode.DstIn)
    }
}
