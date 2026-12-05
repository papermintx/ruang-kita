package com.papermintx.ruangkita.ui.post

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.papermintx.ruangkita.navigation.Screen

fun NavController.navigateToCreateEditPost(
    roomId: String? = null,
    postId: String? = null
) {
    navigate(Screen.CreateEditPost.createRoute(roomId = roomId, postId = postId)) {
        launchSingleTop = true
    }
}

fun NavGraphBuilder.createEditPostScreen(
    onNavigateBack: () -> Unit
) {
    composable(
        route = Screen.CreateEditPost.route,
        arguments = listOf(
            navArgument(Screen.CreateEditPost.ARG_ROOM_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument(Screen.CreateEditPost.ARG_POST_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val roomId = backStackEntry.arguments?.getString(Screen.CreateEditPost.ARG_ROOM_ID)
        val postId = backStackEntry.arguments?.getString(Screen.CreateEditPost.ARG_POST_ID)

        CreateEditPostScreen(
            roomId = roomId,
            postId = postId,
            onNavigateBack = onNavigateBack
        )
    }
}

fun NavController.navigateToMemoryDetail(
    roomId: String,
    memoryId: String,
    focusComment: Boolean = false
) {
    navigate(
        Screen.MemoryDetail.createRoute(
            roomId = roomId,
            memoryId = memoryId,
            focusComment = focusComment
        )
    ) {
        launchSingleTop = true
    }
}

fun NavGraphBuilder.memoryDetailScreen(
    onNavigateBack: () -> Unit,
    onEditPost: (roomId: String, postId: String) -> Unit
) {
    composable(
        route = Screen.MemoryDetail.route,
        arguments = listOf(
            navArgument(Screen.MemoryDetail.ARG_ROOM_ID) {
                type = NavType.StringType
            },
            navArgument(Screen.MemoryDetail.ARG_MEMORY_ID) {
                type = NavType.StringType
            },
            navArgument(Screen.MemoryDetail.ARG_FOCUS_COMMENT) {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { backStackEntry ->
        val focusComment = backStackEntry.arguments?.getBoolean(Screen.MemoryDetail.ARG_FOCUS_COMMENT) ?: false
        MemoryDetailScreen(
            focusComment = focusComment,
            onNavigateBack = onNavigateBack,
            onEditPost = onEditPost
        )
    }
}
