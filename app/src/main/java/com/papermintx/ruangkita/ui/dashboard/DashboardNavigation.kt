package com.papermintx.ruangkita.ui.dashboard

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.papermintx.ruangkita.navigation.Screen

fun NavController.navigateToDashboard() {
    navigate(Screen.Dashboard.route) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

fun NavGraphBuilder.dashboardScreen(
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onOpenChat: (roomId: String, roomName: String) -> Unit,
    onOpenPrivateChat: (chatId: String, partnerName: String, partnerPhotoUrl: String) -> Unit,
    onCreatePost: (roomId: String?) -> Unit,
    onEditPost: (roomId: String, postId: String) -> Unit,
    onOpenMemoryDetail: (roomId: String, memoryId: String, focusComment: Boolean) -> Unit,
    onLogout: () -> Unit
) {
    composable(route = Screen.Dashboard.route) {
        MainDashboardScreen(
            requestedTabIndex = requestedTabIndex,
            onConsumeRequestedTab = onConsumeRequestedTab,
            onOpenChat = onOpenChat,
            onOpenPrivateChat = onOpenPrivateChat,
            onCreatePost = onCreatePost,
            onEditPost = onEditPost,
            onOpenMemoryDetail = onOpenMemoryDetail,
            onLogout = onLogout
        )
    }
}
