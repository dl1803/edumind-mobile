package com.edumind.app.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.EduMindTheme
import com.edumind.app.ui.theme.NebulaBlue
import com.edumind.app.ui.theme.NebulaGradient
import com.edumind.app.ui.theme.NebulaGradientHover
import com.edumind.app.ui.theme.NebulaPink
import com.edumind.app.ui.theme.NebulaPurple
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Màn hình Onboarding (Walkthrough) giới thiệu các tính năng chính của ứng dụng.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    onExploreAsGuest: () -> Unit = onFinishOnboarding,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val pages = onboardingPages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel.navigateToLogin) {
        viewModel.navigateToLogin.collectLatest {
            onFinishOnboarding()
        }
    }

    LaunchedEffect(viewModel.navigateToGuestHome) {
        viewModel.navigateToGuestHome.collectLatest {
            onExploreAsGuest()
        }
    }

    val isLastPage = pagerState.currentPage == pages.size - 1

    OnboardingScreenContent(
        pages = pages,
        currentPage = pagerState.currentPage,
        isLastPage = isLastPage,
        onSkipClick = { viewModel.exploreAsGuest() },
        onExploreAsGuestClick = { viewModel.exploreAsGuest() },
        onNextClick = {
            if (isLastPage) {
                viewModel.completeOnboarding()
            } else {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            }
        },
        pagerContent = {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                OnboardingSlideItem(
                    page = pages[pageIndex],
                    pageIndex = pageIndex
                )
            }
        }
    )
}

@Composable
fun OnboardingScreenContent(
    pages: List<OnboardingPage>,
    currentPage: Int,
    isLastPage: Boolean,
    onSkipClick: () -> Unit,
    onExploreAsGuestClick: () -> Unit = onSkipClick,
    onNextClick: () -> Unit,
    pagerContent: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar chứa nút "Bỏ qua"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            this@Column.AnimatedVisibility(
                visible = !isLastPage,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val skipInteraction = remember { MutableInteractionSource() }
                val isSkipPressed by skipInteraction.collectIsPressedAsState()

                Text(
                    text = "Bỏ qua",
                    color = if (isSkipPressed) colors.onPrimaryContainer else colors.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EduMindFontFamily,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSkipPressed) colors.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = null,
                            onClick = onSkipClick
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Nội dung Slides
        pagerContent()

        // Vùng Điều Khiển Dưới Đáy
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hàng Page Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                repeat(pages.size) { index ->
                    val isSelected = currentPage == index
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    NebulaGradient
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.outline)
                        )
                    }
                }
            }

            // Nút chuyển slide hoặc hoàn thành Onboarding
            val btnInteraction = remember { MutableInteractionSource() }
            val isBtnPressed by btnInteraction.collectIsPressedAsState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(
                        elevation = if (isBtnPressed) 4.dp else 10.dp,
                        shape = RoundedCornerShape(12.dp),
                        clip = false,
                        ambientColor = NebulaPurple.copy(alpha = 0.376f),
                        spotColor = NebulaPurple.copy(alpha = 0.502f)
                    )
                    .background(
                        brush = if (isBtnPressed) {
                            NebulaGradientHover
                        } else {
                            NebulaGradient
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = btnInteraction,
                        indication = null,
                        onClick = onNextClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLastPage) "Đăng nhập / Đăng ký" else "Tiếp theo",
                    color = colors.onPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EduMindFontFamily
                )
            }

            if (isLastPage) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Khám phá ngay",
                    color = colors.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EduMindFontFamily,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onExploreAsGuestClick)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Slide đơn lẻ gồm khu vực minh họa Nebula Ambient + Tiêu đề & Mô tả
 */
@Composable
fun OnboardingSlideItem(
    page: OnboardingPage,
    pageIndex: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(colors.background)
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to NebulaBlue.copy(alpha = 0.157f),
                            0.38f to NebulaPurple.copy(alpha = 0.196f),
                            0.72f to NebulaPink.copy(alpha = 0.169f),
                            1.00f to NebulaPurple.copy(alpha = 0.125f)
                        )
                    )
                )
                .drawBehind {
                    val centerOffset = Offset(size.width / 2f, size.height / 2f)
                    val glowRadius = size.width * 0.46f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to NebulaPurple.copy(alpha = 0.271f),
                                0.40f to NebulaPink.copy(alpha = 0.157f),
                                0.72f to NebulaBlue.copy(alpha = 0.071f),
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
            when (pageIndex) {
                0 -> OnboardingIllustration1()
                1 -> OnboardingIllustration2()
                2 -> OnboardingIllustration3()
                3 -> OnboardingIllustration4()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colors.surface, Color.Transparent)
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, colors.surface)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = page.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp,
                fontFamily = EduMindFontFamily
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = page.description,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
                fontFamily = EduMindFontFamily
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun OnboardingSlide1Preview() {
    EduMindTheme {
        OnboardingScreenContent(
            pages = onboardingPages,
            currentPage = 0,
            isLastPage = false,
            onSkipClick = {},
            onNextClick = {},
            pagerContent = {
                OnboardingSlideItem(
                    page = onboardingPages[0],
                    pageIndex = 0
                )
            }
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun OnboardingSlide4Preview() {
    EduMindTheme {
        OnboardingScreenContent(
            pages = onboardingPages,
            currentPage = 3,
            isLastPage = true,
            onSkipClick = {},
            onNextClick = {},
            pagerContent = {
                OnboardingSlideItem(
                    page = onboardingPages[3],
                    pageIndex = 3
                )
            }
        )
    }
}
