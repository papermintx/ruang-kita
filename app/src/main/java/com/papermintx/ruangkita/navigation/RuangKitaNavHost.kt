package com.papermintx.ruangkita.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.papermintx.ruangkita.WidgetDeepLinkTarget
import com.papermintx.ruangkita.ui.auth.loginScreen
import com.papermintx.ruangkita.ui.auth.navigateToLogin
import com.papermintx.ruangkita.ui.chat.chatScreen
import com.papermintx.ruangkita.ui.chat.navigateToChat
import com.papermintx.ruangkita.ui.chat.navigateToPrivateChat
import com.papermintx.ruangkita.ui.chat.privateChatScreen
import com.papermintx.ruangkita.ui.dashboard.dashboardScreen
import com.papermintx.ruangkita.ui.dashboard.navigateToDashboard
import com.papermintx.ruangkita.ui.post.createEditPostScreen
import com.papermintx.ruangkita.ui.post.memoryDetailScreen
import com.papermintx.ruangkita.ui.post.navigateToCreateEditPost
import com.papermintx.ruangkita.ui.post.navigateToMemoryDetail
import com.papermintx.ruangkita.ui.splash.splashScreen

@Composable
fun RuangKitaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    widgetDeepLink: WidgetDeepLinkTarget? = null,
    onConsumeWidgetDeepLink: () -> Unit = {}
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    var requestedDashboardTab by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(widgetDeepLink, currentRoute) {
        val target = widgetDeepLink ?: return@LaunchedEffect
        if (currentRoute == Screen.Dashboard.route) {
            if (!target.roomId.isNullOrBlank() && !target.memoryId.isNullOrBlank()) {
                navController.navigateToMemoryDetail(
                    roomId = target.roomId,
                    memoryId = target.memoryId,
                    focusComment = false
                )
            } else if (target.tabIndex != null) {
                requestedDashboardTab = target.tabIndex
            }
            onConsumeWidgetDeepLink()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(250)) },
        exitTransition = { fadeOut(animationSpec = tween(250)) },
        popEnterTransition = { fadeIn(animationSpec = tween(250)) },
        popExitTransition = { fadeOut(animationSpec = tween(250)) }
    ) {
        splashScreen(
            onNavigateToLogin = { navController.navigateToLogin() },
            onNavigateToDashboard = { navController.navigateToDashboard() }
        )

        loginScreen(
            onLoginSuccess = { navController.navigateToDashboard() }
        )

        dashboardScreen(
            requestedTabIndex = requestedDashboardTab,
            onConsumeRequestedTab = { requestedDashboardTab = null },
            onOpenChat = { roomId, roomName ->
                navController.navigateToChat(roomId = roomId, roomName = roomName)
            },
            onOpenPrivateChat = { chatId, partnerName, partnerPhotoUrl ->
                navController.navigateToPrivateChat(
                    chatId = chatId,
                    partnerName = partnerName,
                    partnerPhotoUrl = partnerPhotoUrl
                )
            },
            onCreatePost = { roomId ->
                navController.navigateToCreateEditPost(roomId = roomId)
            },
            onEditPost = { roomId, postId ->
                navController.navigateToCreateEditPost(roomId = roomId, postId = postId)
            },
            onOpenMemoryDetail = { roomId, memoryId, focusComment ->
                navController.navigateToMemoryDetail(
                    roomId = roomId,
                    memoryId = memoryId,
                    focusComment = focusComment
                )
            },
            onLogout = {
                navController.navigateToLogin()
            }
        )

        chatScreen(
            onNavigateBack = { navController.popBackStack() }
        )

        privateChatScreen(
            onNavigateBack = { navController.popBackStack() }
        )

        createEditPostScreen(
            onNavigateBack = { navController.popBackStack() }
        )

        memoryDetailScreen(
            onNavigateBack = { navController.popBackStack() },
            onEditPost = { roomId, postId ->
                navController.navigateToCreateEditPost(roomId = roomId, postId = postId)
            }
        )
    }
}
