package com.papermintx.ruangkita.ui.chat

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.papermintx.ruangkita.navigation.Screen

fun NavController.navigateToChat(roomId: String, roomName: String = "") {
    navigate(Screen.Chat.createRoute(roomId = roomId, roomName = roomName)) {
        launchSingleTop = true
    }
}

fun NavGraphBuilder.chatScreen(
    onNavigateBack: () -> Unit
) {
    composable(
        route = Screen.Chat.route,
        arguments = listOf(
            navArgument(Screen.Chat.ARG_ROOM_ID) {
                type = NavType.StringType
            },
            navArgument(Screen.Chat.ARG_ROOM_NAME) {
                type = NavType.StringType
                defaultValue = ""
            }
        )
    ) { backStackEntry ->
        val roomId = backStackEntry.arguments?.getString(Screen.Chat.ARG_ROOM_ID).orEmpty()
        val roomName = backStackEntry.arguments?.getString(Screen.Chat.ARG_ROOM_NAME).orEmpty()

        ChatScreen(
            roomId = roomId,
            roomName = roomName,
            onNavigateBack = onNavigateBack
        )
    }
}
