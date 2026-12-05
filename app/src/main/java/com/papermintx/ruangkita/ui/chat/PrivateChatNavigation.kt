package com.papermintx.ruangkita.ui.chat

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.papermintx.ruangkita.navigation.Screen

fun NavController.navigateToPrivateChat(
    chatId: String,
    partnerName: String = "",
    partnerPhotoUrl: String = ""
) {
    navigate(
        Screen.PrivateChat.createRoute(
            chatId = chatId,
            partnerName = partnerName,
            partnerPhotoUrl = partnerPhotoUrl
        )
    ) {
        launchSingleTop = true
    }
}

fun NavGraphBuilder.privateChatScreen(
    onNavigateBack: () -> Unit
) {
    composable(
        route = Screen.PrivateChat.route,
        arguments = listOf(
            navArgument(Screen.PrivateChat.ARG_CHAT_ID) {
                type = NavType.StringType
            },
            navArgument(Screen.PrivateChat.ARG_PARTNER_NAME) {
                type = NavType.StringType
                defaultValue = ""
            },
            navArgument(Screen.PrivateChat.ARG_PARTNER_PHOTO) {
                type = NavType.StringType
                defaultValue = ""
            }
        )
    ) { backStackEntry ->
        val chatId = backStackEntry.arguments?.getString(Screen.PrivateChat.ARG_CHAT_ID).orEmpty()
        val partnerName = backStackEntry.arguments?.getString(Screen.PrivateChat.ARG_PARTNER_NAME).orEmpty()
        val partnerPhoto = backStackEntry.arguments?.getString(Screen.PrivateChat.ARG_PARTNER_PHOTO).orEmpty()

        PrivateChatScreen(
            chatId = chatId,
            initialPartnerName = partnerName,
            initialPartnerPhotoUrl = partnerPhoto,
            onNavigateBack = onNavigateBack
        )
    }
}
