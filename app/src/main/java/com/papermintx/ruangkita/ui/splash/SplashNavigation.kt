package com.papermintx.ruangkita.ui.splash

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.papermintx.ruangkita.navigation.Screen

fun NavGraphBuilder.splashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    composable(route = Screen.Splash.route) {
        SplashScreen(
            onNavigateToLogin = onNavigateToLogin,
            onNavigateToDashboard = onNavigateToDashboard
        )
    }
}
