package com.edumind.app.ui.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessPolicyTest {

    @Test
    fun publicRoutes_allowGuestAccess() {
        assertTrue(AccessPolicy.isPublicRoute(Screen.Splash.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Onboarding.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Login.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Register.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.ForgotPassword.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Home.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Explore.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.Search.route))
        assertTrue(AccessPolicy.isPublicRoute(Screen.CourseDetail.createRoute("course-123")))
    }

    @Test
    fun protectedRoutes_requireAuthentication() {
        assertFalse(AccessPolicy.isPublicRoute(Screen.MyCourses.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Progress.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Profile.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.EditProfile.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.ChangePassword.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Notification.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.PaymentHistory.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Settings.route))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Payment.createRoute("course-123")))
        assertFalse(AccessPolicy.isPublicRoute(Screen.PaymentResult.createRoute("order-1")))
        assertFalse(AccessPolicy.isPublicRoute(Screen.VideoPlayer.createRoute("lesson-1")))
        assertFalse(AccessPolicy.isPublicRoute(Screen.Exercise.createRoute("ex-1")))
        assertFalse(AccessPolicy.isPublicRoute(Screen.ExerciseResult.createRoute("ex-1")))
        assertFalse(AccessPolicy.isPublicRoute(Screen.PlayerPoc.route))
    }

    @Test
    fun authPromptMessageFor_returnsContextualCopy() {
        assertTrue(AccessPolicy.authPromptMessageFor(Screen.Payment.createRoute("c1")).contains("mua"))
        assertTrue(AccessPolicy.authPromptMessageFor(Screen.VideoPlayer.createRoute("l1")).contains("video"))
        assertTrue(AccessPolicy.authPromptMessageFor(Screen.MyCourses.route).contains("khóa học của bạn"))
        assertTrue(AccessPolicy.authPromptMessageFor(Screen.Progress.route).contains("tiến độ"))
    }
}
