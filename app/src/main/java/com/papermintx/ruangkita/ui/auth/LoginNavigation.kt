package com.papermintx.ruangkita.ui.auth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.papermintx.ruangkita.navigation.Screen

fun NavController.navigateToLogin() {
    navigate(Screen.Login.route) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

fun NavGraphBuilder.loginScreen(
    onLoginSuccess: () -> Unit
) {
    composable(route = Screen.Login.route) {
        LoginScreen(onLoginSuccess = onLoginSuccess)
    }
}
