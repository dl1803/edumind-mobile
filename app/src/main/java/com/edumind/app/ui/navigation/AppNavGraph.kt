package com.edumind.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.ui.common.AppMessageHost
import com.edumind.app.ui.common.AuthRequiredDialog
import com.edumind.app.ui.common.LocalShowMessage
import com.edumind.app.ui.theme.EduMindFontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.edumind.app.ui.auth.forgot.ForgotPasswordScreen
import com.edumind.app.ui.auth.login.LoginScreen
import com.edumind.app.ui.auth.register.RegisterScreen
import com.edumind.app.ui.course.CourseDetailScreen
import com.edumind.app.ui.exercise.ExerciseResultScreen
import com.edumind.app.ui.exercise.ExerciseScreen
import com.edumind.app.ui.explore.ExploreScreen
import com.edumind.app.ui.home.HomeScreen
import com.edumind.app.ui.search.SearchScreen
import com.edumind.app.ui.library.MyCoursesScreen
import com.edumind.app.ui.notification.NotificationScreen
import com.edumind.app.ui.onboarding.OnboardingScreen
import com.edumind.app.ui.payment.PaymentHistoryScreen
import com.edumind.app.ui.payment.PaymentResultScreen
import com.edumind.app.ui.payment.PaymentScreen
import com.edumind.app.ui.player.PlayerScreen
import com.edumind.app.ui.profile.ChangePasswordScreen
import com.edumind.app.ui.profile.EditProfileScreen
import com.edumind.app.ui.profile.ProfileScreen
import com.edumind.app.ui.progress.ProgressScreen
import com.edumind.app.ui.settings.SettingsScreen
import com.edumind.app.ui.splash.SplashDestination
import com.edumind.app.ui.splash.SplashScreen
import com.edumind.app.util.SessionEvent
import kotlinx.coroutines.flow.Flow

@Composable
fun AppNavGraph(
    navController: NavHostController,
    sessionEvents: Flow<SessionEvent>,
    isLoggedIn: Boolean = true,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var pendingAuthRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var authPromptMessage by remember { mutableStateOf<String?>(null) }

    fun requestAuth(message: String, returnRoute: String?) {
        pendingAuthRoute = returnRoute
        authPromptMessage = message
    }

    fun navigateToAuthResult() {
        val target = pendingAuthRoute
        pendingAuthRoute = null
        authPromptMessage = null
        navController.navigate(Screen.Home.route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
        if (!target.isNullOrBlank() && target != Screen.Home.route) {
            if (bottomNavItems.any { it.route == target }) {
                navController.navigate(target) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(target) {
                    launchSingleTop = true
                }
            }
        }
    }

    fun navigateToTab(route: String) {
        if (!isLoggedIn && AccessPolicy.requiresAuth(route)) {
            requestAuth(AccessPolicy.authPromptMessageFor(route), route)
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun redirectDeepLinkToLogin(targetRoute: String) {
        pendingAuthRoute = targetRoute
        authPromptMessage = null
        navController.navigate(Screen.Login.route) {
            popUpTo(Screen.Home.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    // Chỉ hiển thị Bottom Navigation Bar khi route hiện tại nằm trong 5 tab chính
    val shouldShowBottomBar = bottomNavItems.any { it.route == currentRoute }

    // Xử lý phím Back: Nếu đang ở tab phụ (Explore, Profile,...) thì quay về Home
    if (shouldShowBottomBar && currentRoute != Screen.Home.route) {
        BackHandler {
            navController.navigate(Screen.Home.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    AppMessageHost(modifier, bottomBarVisible = shouldShowBottomBar) {
        val showMessage = LocalShowMessage.current
        LaunchedEffect(navController, sessionEvents) {
            sessionEvents.collect { event ->
                if (event != SessionEvent.Expired) return@collect
                when (navController.currentDestination?.route) {
                    null, Screen.Splash.route, Screen.Onboarding.route, Screen.Login.route,
                    Screen.Register.route, Screen.ForgotPassword.route -> return@collect
                }
                authPromptMessage = null
                pendingAuthRoute = null
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
                showMessage("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.")
            }
        }
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.fillMaxSize()
        ) {
                // --- Auth Flow ---
                composable(
                    route = Screen.Splash.route,
                    exitTransition = {
                        fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                    }
                ) {
                    SplashScreen(
                        onNavigate = { destination ->
                            when (destination) {
                                SplashDestination.Home -> {
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                                SplashDestination.Onboarding -> {
                                    navController.navigate(Screen.Onboarding.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                                SplashDestination.Login -> {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Onboarding.route,
                    enterTransition = {
                        if (initialState.destination.route == Screen.Splash.route) {
                            fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        } else null
                    }
                ) {
                    OnboardingScreen(
                        onFinishOnboarding = {
                            navController.navigate(Screen.Login.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        },
                        onExploreAsGuest = {
                            pendingAuthRoute = null
                            authPromptMessage = null
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Login.route,
                    enterTransition = {
                        if (initialState.destination.route == Screen.Splash.route) {
                            fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        } else null
                    }
                ) {
                    LoginScreen(
                        onLoginSuccess = {
                            navigateToAuthResult()
                        },
                        onNavigateToRegister = {
                            navController.navigate(Screen.Register.route)
                        },
                        onNavigateToForgotPassword = {
                            navController.navigate(Screen.ForgotPassword.route)
                        },
                        onNavigateToOtp = { _ ->
                            navController.navigate(Screen.Register.route)
                        },
                        onContinueAsGuest = {
                            pendingAuthRoute = null
                            authPromptMessage = null
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Register.route) {
                    RegisterScreen(
                        onRegisterSuccess = {
                            navigateToAuthResult()
                        },
                        onNavigateToLogin = {
                            navController.navigate(Screen.Login.route) {
                                popUpTo(Screen.Register.route) { inclusive = true }
                            }
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(Screen.ForgotPassword.route) {
                    ForgotPasswordScreen(
                        onNavigateBackToLogin = {
                            navController.navigate(Screen.Login.route) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Home.route,
                    enterTransition = {
                        if (initialState.destination.route == Screen.Splash.route) {
                            fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        } else null
                    }
                ) {
                    HomeScreen(
                        onCourseClick = { courseId ->
                            navController.navigate(Screen.CourseDetail.createRoute(courseId))
                        },
                        onContinueClick = { _, lessonId ->
                            if (!isLoggedIn) {
                                requestAuth(
                                    AccessPolicy.authPromptMessageFor(Screen.VideoPlayer.createRoute(lessonId)),
                                    Screen.VideoPlayer.createRoute(lessonId)
                                )
                            } else {
                                navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                            }
                        },
                        onSearchClick = {
                            navController.navigate(Screen.Search.route)
                        },
                        onNotificationClick = {
                            if (!isLoggedIn) {
                                requestAuth(
                                    AccessPolicy.authPromptMessageFor(Screen.Notification.route),
                                    Screen.Notification.route
                                )
                            } else {
                                navController.navigate(Screen.Notification.route)
                            }
                        },
                        onAvatarClick = {
                            navigateToTab(Screen.Profile.route)
                        },
                        onStreakClick = {
                            navigateToTab(Screen.Progress.route)
                        },
                        onSeeAllCoursesClick = {
                            navigateToTab(Screen.MyCourses.route)
                        },
                        onExploreCoursesClick = {
                            navigateToTab(Screen.Explore.route)
                        },
                        onLoginClick = {
                            pendingAuthRoute = Screen.Home.route
                            authPromptMessage = null
                            navController.navigate(Screen.Login.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Explore.route) {
                    ExploreScreen(
                        onCourseClick = { courseId ->
                            navController.navigate(Screen.CourseDetail.createRoute(courseId))
                        },
                        onSearchClick = {
                            navController.navigate(Screen.Search.route)
                        }
                    )
                }

                composable(Screen.MyCourses.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.MyCourses.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        MyCoursesScreen(
                            onCourseClick = { courseId ->
                                navController.navigate(Screen.CourseDetail.createRoute(courseId))
                            },
                            onResumeLearningClick = { _, lessonId ->
                                navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                            },
                            onExploreClick = {
                                navigateToTab(Screen.Explore.route)
                            }
                        )
                    }
                }

                composable(Screen.Progress.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Progress.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        ProgressScreen(
                            onExploreClick = {
                                navigateToTab(Screen.Explore.route)
                            },
                            onCourseClick = { courseId ->
                                navController.navigate(Screen.CourseDetail.createRoute(courseId))
                            },
                            onPlayClick = { courseId ->
                                navController.navigate(Screen.CourseDetail.createRoute(courseId))
                            },
                            onNotificationClick = {
                                navController.navigate(Screen.Notification.route)
                            },
                            onAvatarClick = {
                                navigateToTab(Screen.Profile.route)
                            }
                        )
                    }
                }

                composable(Screen.Profile.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Profile.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        ProfileScreen(
                            onEditProfileClick = {
                                navController.navigate(Screen.EditProfile.route)
                            },
                            onChangePasswordClick = {
                                navController.navigate(Screen.ChangePassword.route)
                            },
                            onNotificationsClick = {
                                navController.navigate(Screen.Notification.route)
                            },
                            onPaymentHistoryClick = {
                                navController.navigate(Screen.PaymentHistory.route)
                            },
                            onSettingsClick = {
                                navController.navigate(Screen.Settings.route)
                            },
                            onLogoutSuccess = {
                                pendingAuthRoute = null
                                authPromptMessage = null
                                navController.navigate(Screen.Login.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                composable(Screen.EditProfile.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.EditProfile.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        EditProfileScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }

                composable(Screen.ChangePassword.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.ChangePassword.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        ChangePasswordScreen(
                            onBackClick = { navController.popBackStack() },
                            onForgotPasswordClick = {
                                navController.navigate(Screen.ForgotPassword.route)
                            }
                        )
                    }
                }

                composable(Screen.Notification.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Notification.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        NotificationScreen(
                            onBackClick = { navController.popBackStack() },
                            onCourseClick = { courseId ->
                                navController.navigate(Screen.CourseDetail.createRoute(courseId))
                            },
                            onLessonClick = { lessonId ->
                                navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                            },
                            onPaymentClick = {
                                navController.navigate(Screen.PaymentHistory.route)
                            }
                        )
                    }
                }

                composable(Screen.PaymentHistory.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.PaymentHistory.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        PaymentHistoryScreen(
                            onBackClick = { navController.popBackStack() },
                            onPendingOrderClick = { orderId ->
                                navController.navigate(Screen.PaymentResult.createRoute(orderId))
                            },
                            onExploreCourses = {
                                navController.navigate(Screen.Explore.route) {
                                    popUpTo(Screen.Home.route)
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                composable(Screen.Settings.route) {
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Settings.route,
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        SettingsScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }

                composable(
                    route = Screen.CourseDetail.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_COURSE_ID) { type = NavType.StringType }
                    )
                ) { entry ->
                    val currentCourseId = entry.arguments?.getString(Screen.ARG_COURSE_ID).orEmpty()
                    CourseDetailScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToPlayer = { lessonId ->
                            if (lessonId.isNotBlank()) {
                                navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                            }
                        },
                        onNavigateToPayment = { courseId ->
                            navController.navigate(Screen.Payment.createRoute(courseId)) {
                                launchSingleTop = true
                            }
                        },
                        isGuest = !isLoggedIn,
                        onRequireAuth = { reason ->
                            val returnRoute = if (currentCourseId.isNotBlank()) {
                                Screen.CourseDetail.createRoute(currentCourseId)
                            } else {
                                Screen.Home.route
                            }
                            requestAuth(reason, returnRoute)
                        }
                    )
                }

                composable(
                    route = Screen.Payment.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_COURSE_ID) { type = NavType.StringType }
                    ),
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(250)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(200)
                        )
                    }
                ) { entry ->
                    val targetCourseId = entry.arguments?.getString(Screen.ARG_COURSE_ID).orEmpty()
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Payment.createRoute(targetCourseId),
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        PaymentScreen(
                            onBackClick = { navController.popBackStack() },
                            onAlreadyOwned = { lessonId ->
                                navController.navigate(Screen.VideoPlayer.createRoute(lessonId)) {
                                    popUpTo(Screen.Payment.route) { inclusive = true }
                                }
                            },
                            onOpenResult = { orderId, courseId ->
                                navController.navigate(Screen.PaymentResult.createRoute(orderId, courseId)) {
                                    popUpTo(Screen.Payment.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                composable(
                    route = Screen.PaymentResult.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_ORDER_ID) { type = NavType.StringType },
                        navArgument(Screen.ARG_COURSE_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    deepLinks = listOf(
                        navDeepLink {
                            uriPattern = "edumind://payment/result?orderId={orderId}&courseId={courseId}"
                        }
                    )
                ) { entry ->
                    val targetOrderId = entry.arguments?.getString(Screen.ARG_ORDER_ID).orEmpty()
                    val targetCourseId = entry.arguments?.getString(Screen.ARG_COURSE_ID)
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.PaymentResult.createRoute(targetOrderId, targetCourseId),
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        PaymentResultScreen(
                            onNavigateToCourse = { courseId ->
                                navController.navigate(Screen.CourseDetail.createRoute(courseId)) {
                                    popUpTo(Screen.PaymentResult.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToMyCourses = {
                                navController.navigate(Screen.MyCourses.route) {
                                    popUpTo(Screen.PaymentResult.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToHome = {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.PaymentResult.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onRetryPayment = { courseId ->
                                navController.navigate(Screen.Payment.createRoute(courseId)) {
                                    popUpTo(Screen.PaymentResult.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                composable(Screen.Search.route) {
                    SearchScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToExplore = {
                            navController.navigate(Screen.Explore.route) {
                                popUpTo(Screen.Home.route)
                                launchSingleTop = true
                            }
                        },
                        onCourseClick = { courseId ->
                            navController.navigate(Screen.CourseDetail.createRoute(courseId))
                        }
                    )
                }

                composable(
                    route = Screen.VideoPlayer.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_LESSON_ID) { type = NavType.StringType }
                    ),
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(250)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(200)
                        )
                    }
                ) { entry ->
                    val targetLessonId = entry.arguments?.getString(Screen.ARG_LESSON_ID).orEmpty()
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.VideoPlayer.createRoute(targetLessonId),
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        PlayerScreen(
                            onBackClick = { navController.popBackStack() },
                            onExerciseClick = { exerciseId ->
                                navController.navigate(Screen.Exercise.createRoute(exerciseId))
                            }
                        )
                    }
                }

                composable(
                    route = Screen.Exercise.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_EXERCISE_ID) { type = NavType.StringType }
                    ),
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(250)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(200)
                        )
                    }
                ) { entry ->
                    val targetExerciseId = entry.arguments?.getString(Screen.ARG_EXERCISE_ID).orEmpty()
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.Exercise.createRoute(targetExerciseId),
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        ExerciseScreen(
                            onBackClick = { navController.popBackStack() },
                            onViewResult = { exerciseId ->
                                navController.navigate(Screen.ExerciseResult.createRoute(exerciseId)) {
                                    popUpTo(Screen.Exercise.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                composable(
                    route = Screen.ExerciseResult.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_EXERCISE_ID) { type = NavType.StringType }
                    ),
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(250)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(200)
                        )
                    }
                ) { entry ->
                    val targetExerciseId = entry.arguments?.getString(Screen.ARG_EXERCISE_ID).orEmpty()
                    RequireAuthGuard(
                        isLoggedIn = isLoggedIn,
                        route = Screen.ExerciseResult.createRoute(targetExerciseId),
                        onRedirectToLogin = ::redirectDeepLinkToLogin
                    ) {
                        ExerciseResultScreen(
                            onBackClick = { navController.popBackStack() },
                            onRetryClick = { exerciseId ->
                                navController.navigate(Screen.Exercise.createRoute(exerciseId)) {
                                    popUpTo(Screen.ExerciseResult.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                if (com.edumind.app.BuildConfig.DEBUG) {
                    composable(Screen.PlayerPoc.route) {
                        RequireAuthGuard(
                            isLoggedIn = isLoggedIn,
                            route = Screen.PlayerPoc.route,
                            onRedirectToLogin = ::redirectDeepLinkToLogin
                        ) {
                            PlayerScreen(
                                onBackClick = { navController.popBackStack() },
                                onExerciseClick = { exerciseId ->
                                    navController.navigate(Screen.Exercise.createRoute(exerciseId))
                                }
                            )
                        }
                    }
                }
            }

        // Floating Bottom Navigation Dock nổi đè lên trên ở đáy màn hình
        if (shouldShowBottomBar) {
            BottomNavBar(
                currentRoute = currentRoute,
                onNavigateToRoute = { targetRoute ->
                    navigateToTab(targetRoute)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        val currentPrompt = authPromptMessage
        if (currentPrompt != null) {
            AuthRequiredDialog(
                message = currentPrompt,
                onDismiss = {
                    authPromptMessage = null
                    pendingAuthRoute = null
                },
                onLoginClick = {
                    authPromptMessage = null
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                },
                onRegisterClick = {
                    authPromptMessage = null
                    navController.navigate(Screen.Register.route) {
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

@Composable
private fun RequireAuthGuard(
    isLoggedIn: Boolean,
    route: String,
    onRedirectToLogin: (String) -> Unit,
    content: @Composable () -> Unit
) {
    if (isLoggedIn) {
        content()
    } else {
        LaunchedEffect(route) {
            onRedirectToLogin(route)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        )
    }
}
