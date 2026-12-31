package com.edumind.app.ui.navigation

object AccessPolicy {

    private val publicExactRoutes = setOf(
        Screen.Splash.route,
        Screen.Onboarding.route,
        Screen.Login.route,
        Screen.Register.route,
        Screen.ForgotPassword.route,
        Screen.Home.route,
        Screen.Explore.route,
        Screen.Search.route
    )

    private val publicRoutePrefixes = listOf(
        "course_detail/"
    )

    fun isPublicRoute(route: String?): Boolean {
        if (route.isNullOrBlank()) return true
        if (route in publicExactRoutes) return true
        return publicRoutePrefixes.any { route.startsWith(it) }
    }

    fun requiresAuth(route: String?): Boolean = !isPublicRoute(route)

    fun authPromptMessageFor(route: String?): String = when {
        route == Screen.MyCourses.route ->
            "Vui lòng đăng nhập hoặc đăng ký để xem danh sách khóa học của bạn."
        route == Screen.Progress.route ->
            "Vui lòng đăng nhập hoặc đăng ký để theo dõi tiến độ học tập cá nhân."
        route == Screen.Profile.route ||
            route == Screen.EditProfile.route ||
            route == Screen.ChangePassword.route ||
            route == Screen.Settings.route ->
            "Vui lòng đăng nhập hoặc đăng ký để quản lý tài khoản cá nhân."
        route == Screen.Notification.route ->
            "Vui lòng đăng nhập hoặc đăng ký để xem thông báo của bạn."
        route == Screen.PaymentHistory.route ->
            "Vui lòng đăng nhập hoặc đăng ký để xem lịch sử thanh toán."
        route?.startsWith("payment/") == true || route?.startsWith("payment_result/") == true ->
            "Vui lòng đăng nhập hoặc đăng ký để mua và kích hoạt khóa học."
        route?.startsWith("video_player/") == true || route == Screen.PlayerPoc.route ->
            "Vui lòng đăng nhập hoặc đăng ký để xem video bài giảng và tương tác với AI Trợ giảng."
        route?.startsWith("exercise/") == true || route?.startsWith("exercise_result/") == true ->
            "Vui lòng đăng nhập hoặc đăng ký để làm bài tập và lưu kết quả học tập."
        else ->
            "Vui lòng đăng nhập hoặc đăng ký tài khoản để sử dụng tính năng này."
    }
}
