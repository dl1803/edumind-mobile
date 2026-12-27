package com.edumind.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.R
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaBlue
import com.edumind.app.ui.theme.NebulaPink
import com.edumind.app.ui.theme.NebulaPurple
import com.edumind.app.ui.theme.Primary400
import com.edumind.app.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

@Composable
fun SplashScreen(
    onNavigate: (SplashDestination) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    // Animation trạng thái xuất hiện khi mở ứng dụng
    val alphaAnim = remember { Animatable(1f) }
    val scaleAnim = remember { Animatable(0.94f) }
    val shimmerAnim = remember { Animatable(0f) }
    var shimmerFinished by remember { mutableStateOf(false) }
    var pendingDestination by remember { mutableStateOf<SplashDestination?>(null) }
    var hasNavigated by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.checkInitialRoute()
        val startTimeMs = System.currentTimeMillis()
        val minDisplayMs = 2760L
        delay(60)
        shimmerAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 2700,
                easing = LinearEasing
            )
        )
        val elapsedMs = System.currentTimeMillis() - startTimeMs
        if (elapsedMs < minDisplayMs) {
            delay(minDisplayMs - elapsedMs)
        }
        shimmerFinished = true
    }

    LaunchedEffect(Unit) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(viewModel.destination) {
        viewModel.destination.collectLatest { destination ->
            pendingDestination = destination
        }
    }

    LaunchedEffect(shimmerFinished, pendingDestination) {
        val destination = pendingDestination
        if (shimmerFinished && destination != null && !hasNavigated) {
            hasNavigated = true
            onNavigate(destination)
        }
    }

    SplashScreenContent(
        alpha = alphaAnim.value,
        scale = scaleAnim.value,
        shimmerProgress = shimmerAnim.asState()
    )
}

/**
 * Giao diện Splash Screen với hiệu ứng vầng sáng logo và Shimmer dải màu thương hiệu.
 */
@Composable
fun SplashScreenContent(
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    scale: Float = 1f,
    shimmerProgress: State<Float>? = null
) {
    val colors = MaterialTheme.colorScheme

    val haloTransition = rememberInfiniteTransition(label = "haloTransition")
    val haloScale = haloTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )
    val haloAlpha = haloTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )

    val fallbackProgress = rememberInfiniteTransition(label = "shimmerPreviewTransition").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerPreviewProgress"
    )
    val activeShimmer = shimmerProgress ?: fallbackProgress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .alpha(alpha)
            .drawBehind {
                val centerOffset = Offset(size.width / 2f, size.height * 0.44f)
                val glowRadius = size.width * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to NebulaPurple.copy(alpha = 0.055f),
                            0.38f to NebulaPink.copy(alpha = 0.024f),
                            0.65f to NebulaBlue.copy(alpha = 0.008f),
                            1.00f to Color.Transparent
                        ),
                        center = centerOffset,
                        radius = glowRadius
                    ),
                    center = centerOffset,
                    radius = glowRadius
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .scale(scale)
        ) {
            SplashLogoWithHalo(haloScale = haloScale, haloAlpha = haloAlpha)

            Spacer(modifier = Modifier.height(18.dp))

            ShimmerAppName(
                shimmerProgress = activeShimmer,
                primaryColor = colors.primary
            )

            Spacer(modifier = Modifier.height(14.dp))

            ShimmerLearningBadge(
                shimmerProgress = activeShimmer,
                canvasColor = colors.background,
                primaryColor = colors.primary
            )
        }
    }
}

@Composable
private fun SplashLogoWithHalo(
    haloScale: State<Float>,
    haloAlpha: State<Float>
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(210.dp)
            .drawBehind {
                val centerPoint = center
                val currentScale = haloScale.value
                val currentAlpha = haloAlpha.value
                val maxRadius = 175.dp.toPx() * currentScale

                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to NebulaPurple.copy(alpha = 0.03f * currentAlpha),
                            0.35f to NebulaPurple.copy(alpha = 0.06f * currentAlpha),
                            0.58f to NebulaPurple.copy(alpha = 0.09f * currentAlpha),
                            0.78f to NebulaPink.copy(alpha = 0.06f * currentAlpha),
                            0.90f to NebulaBlue.copy(alpha = 0.02f * currentAlpha),
                            1.00f to Color.Transparent
                        ),
                        center = centerPoint,
                        radius = maxRadius
                    ),
                    radius = maxRadius,
                    center = centerPoint
                )

                val innerRadius = maxRadius * 0.82f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.28f to NebulaPurple.copy(alpha = 0.03f * currentAlpha),
                            0.54f to NebulaPurple.copy(alpha = 0.15f * currentAlpha),
                            0.74f to NebulaPink.copy(alpha = 0.10f * currentAlpha),
                            0.88f to NebulaBlue.copy(alpha = 0.05f * currentAlpha),
                            1.00f to Color.Transparent
                        ),
                        center = centerPoint,
                        radius = innerRadius
                    ),
                    radius = innerRadius,
                    center = centerPoint
                )
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_edumind),
            contentDescription = "EduMind Logo",
            modifier = Modifier.size(200.dp)
        )
    }
}

@Composable
private fun ShimmerAppName(
    shimmerProgress: State<Float>,
    primaryColor: Color
) {
    val density = LocalDensity.current
    val gradientWidthPx = with(density) { 900.dp.toPx() }
    val fallbackTextWidthPx = with(density) { 185.dp.toPx() }
    var textWidthPx by remember { mutableFloatStateOf(fallbackTextWidthPx) }

    val startX0 = -gradientWidthPx * 0.62f
    val startX1 = textWidthPx - gradientWidthPx * 0.34f
    val startX = startX0 + shimmerProgress.value * (startX1 - startX0)

    val brush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to primaryColor,
            0.16f to Color(0xFF2563EB),
            0.34f to primaryColor,
            0.44f to Color(0xFFDB2777),
            0.50f to White,
            0.56f to Color(0xFFF43F5E),
            0.68f to primaryColor,
            0.84f to Color(0xFF2563EB),
            1.00f to primaryColor
        ),
        start = Offset(startX, 0f),
        end = Offset(startX + gradientWidthPx, 0f),
        tileMode = TileMode.Clamp
    )

    Text(
        text = "EduMind",
        modifier = Modifier.onSizeChanged { size ->
            val w = size.width.toFloat()
            if (w > 0f && abs(w - textWidthPx) > 1f) textWidthPx = w
        },
        style = TextStyle(
            brush = brush,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.2).sp
        )
    )
}

@Composable
private fun ShimmerLearningBadge(
    shimmerProgress: State<Float>,
    canvasColor: Color,
    primaryColor: Color
) {
    val density = LocalDensity.current
    val gradientWidthPx = with(density) { 680.dp.toPx() }
    val fallbackBadgeWidthPx = with(density) { 160.dp.toPx() }
    var badgeWidthPx by remember { mutableFloatStateOf(fallbackBadgeWidthPx) }

    val startX0 = -gradientWidthPx * 0.62f
    val startX1 = badgeWidthPx - gradientWidthPx * 0.34f
    val startX = startX0 + shimmerProgress.value * (startX1 - startX0)

    val contentBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to primaryColor,
            0.18f to Color(0xFF2563EB),
            0.34f to primaryColor,
            0.44f to NebulaPink,
            0.50f to White,
            0.56f to NebulaPink,
            0.68f to primaryColor,
            0.84f to Color(0xFF2563EB),
            1.00f to primaryColor
        ),
        start = Offset(startX, 0f),
        end = Offset(startX + gradientWidthPx, 0f),
        tileMode = TileMode.Clamp
    )

    val borderBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Primary400.copy(alpha = 0.40f),
            0.22f to NebulaBlue.copy(alpha = 0.55f),
            0.45f to NebulaPink.copy(alpha = 0.65f),
            0.50f to White.copy(alpha = 0.85f),
            0.55f to NebulaPink.copy(alpha = 0.65f),
            0.78f to NebulaPurple.copy(alpha = 0.55f),
            1.00f to Primary400.copy(alpha = 0.40f)
        ),
        start = Offset(startX, 0f),
        end = Offset(startX + gradientWidthPx, 0f),
        tileMode = TileMode.Clamp
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .onSizeChanged { size ->
                val w = size.width.toFloat()
                if (w > 0f && abs(w - badgeWidthPx) > 1f) badgeWidthPx = w
            }
            .background(
                color = canvasColor,
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "✦",
            style = TextStyle(
                brush = contentBrush,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = "AI-Powered Learning",
            style = TextStyle(
                brush = contentBrush,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun SplashScreenPreview() {
    EduMindTheme {
        SplashScreenContent()
    }
}
