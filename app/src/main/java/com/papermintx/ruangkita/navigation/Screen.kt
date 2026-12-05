package com.papermintx.ruangkita.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Dashboard : Screen("dashboard")

    data object Chat : Screen("chat/{roomId}?roomName={roomName}") {
        const val ARG_ROOM_ID = "roomId"
        const val ARG_ROOM_NAME = "roomName"

        fun createRoute(roomId: String, roomName: String = ""): String {
            val encodedId = Uri.encode(roomId)
            val encodedName = Uri.encode(roomName)
            return "chat/$encodedId?roomName=$encodedName"
        }
    }

    data object PrivateChat : Screen(
        "private_chat/{chatId}?partnerName={partnerName}&partnerPhotoUrl={partnerPhotoUrl}"
    ) {
        const val ARG_CHAT_ID = "chatId"
        const val ARG_PARTNER_NAME = "partnerName"
        const val ARG_PARTNER_PHOTO = "partnerPhotoUrl"

        fun createRoute(
            chatId: String,
            partnerName: String = "",
            partnerPhotoUrl: String = ""
        ): String {
            val encodedId = Uri.encode(chatId)
            val encodedName = Uri.encode(partnerName)
            val encodedPhoto = Uri.encode(partnerPhotoUrl)
            return "private_chat/$encodedId?partnerName=$encodedName&partnerPhotoUrl=$encodedPhoto"
        }
    }

    data object CreateEditPost : Screen("create_edit_post?roomId={roomId}&postId={postId}") {
        const val ARG_ROOM_ID = "roomId"
        const val ARG_POST_ID = "postId"

        fun createRoute(roomId: String? = null, postId: String? = null): String {
            val params = buildList {
                if (!roomId.isNullOrBlank()) add("roomId=${Uri.encode(roomId)}")
                if (!postId.isNullOrBlank()) add("postId=${Uri.encode(postId)}")
            }
            return if (params.isEmpty()) {
                "create_edit_post"
            } else {
                "create_edit_post?${params.joinToString("&")}"
            }
        }
    }

    data object MemoryDetail :
        Screen("memory_detail/{roomId}/{memoryId}?focusComment={focusComment}") {
        const val ARG_ROOM_ID = "roomId"
        const val ARG_MEMORY_ID = "memoryId"
        const val ARG_FOCUS_COMMENT = "focusComment"

        fun createRoute(
            roomId: String,
            memoryId: String,
            focusComment: Boolean = false
        ): String {
            val encodedRoom = Uri.encode(roomId)
            val encodedMemory = Uri.encode(memoryId)
            return "memory_detail/$encodedRoom/$encodedMemory?focusComment=$focusComment"
        }
    }
}
