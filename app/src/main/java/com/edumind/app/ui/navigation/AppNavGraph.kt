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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edumind.app.ui.common.AppMessageHost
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
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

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
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        },
                        onNavigateToRegister = {
                            navController.navigate(Screen.Register.route)
                        },
                        onNavigateToForgotPassword = {
                            navController.navigate(Screen.ForgotPassword.route)
                        },
                        onNavigateToOtp = { _ ->
                            navController.navigate(Screen.Register.route)
                        }
                    )
                }

                composable(Screen.Register.route) {
                    RegisterScreen(
                        onRegisterSuccess = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Register.route) { inclusive = true }
                            }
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
                            navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                        },
                        onSearchClick = {
                            navController.navigate(Screen.Search.route)
                        },
                        onNotificationClick = {
                            navController.navigate(Screen.Notification.route)
                        },
                        onAvatarClick = {
                            navController.navigate(Screen.Profile.route)
                        },
                        onStreakClick = {
                            navController.navigate(Screen.Progress.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onSeeAllCoursesClick = {
                            navController.navigate(Screen.MyCourses.route)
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
                    MyCoursesScreen(
                        onCourseClick = { courseId ->
                            navController.navigate(Screen.CourseDetail.createRoute(courseId))
                        },
                        onResumeLearningClick = { _, lessonId ->
                            navController.navigate(Screen.VideoPlayer.createRoute(lessonId))
                        },
                        onExploreClick = {
                            navController.navigate(Screen.Explore.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.Progress.route) {
                    ProgressScreen(
                        onExploreClick = {
                            navController.navigate(Screen.Explore.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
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
                            navController.navigate(Screen.Profile.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.Profile.route) {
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
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.EditProfile.route) {
                    EditProfileScreen(
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(Screen.ChangePassword.route) {
                    ChangePasswordScreen(
                        onBackClick = { navController.popBackStack() },
                        onForgotPasswordClick = {
                            navController.navigate(Screen.ForgotPassword.route)
                        }
                    )
                }

                composable(Screen.Notification.route) {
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

                composable(Screen.PaymentHistory.route) {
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

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.CourseDetail.route,
                    arguments = listOf(
                        navArgument(Screen.ARG_COURSE_ID) { type = NavType.StringType }
                    )
                ) {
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
                ) {
                    PlayerScreen(
                        onBackClick = { navController.popBackStack() },
                        onExerciseClick = { exerciseId ->
                            navController.navigate(Screen.Exercise.createRoute(exerciseId))
                        }
                    )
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

                if (com.edumind.app.BuildConfig.DEBUG) {
                    composable(Screen.PlayerPoc.route) {
                        PlayerScreen(
                            onBackClick = { navController.popBackStack() },
                            onExerciseClick = { exerciseId ->
                                navController.navigate(Screen.Exercise.createRoute(exerciseId))
                            }
                        )
                    }
                }
            }

        // Floating Bottom Navigation Dock nổi đè lên trên ở đáy màn hình
        if (shouldShowBottomBar) {
            BottomNavBar(
                currentRoute = currentRoute,
                onNavigateToRoute = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
