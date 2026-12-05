package com.papermintx.ruangkita.core.domain.model

enum class MessageType {
    TEXT,
    IMAGE,
    DOCUMENT,
    WHISPER,
    CAPSULE
}

data class ReadReceipt(
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String = "",
    val readAt: Long = 0L
)

data class Message(
    val messageId: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String = "",
    val content: String = "",
    val imageUrl: String = "",
    val documentUrl: String = "",
    val documentName: String = "",
    val documentSize: Long = 0L,
    val documentMimeType: String = "",
    val type: MessageType = MessageType.TEXT,
    val timestamp: Long = 0L,
    val unlockAt: Long = 0L,
    val isRead: Boolean = false,
    val deliveredTo: List<String> = emptyList(),
    val readBy: Map<String, ReadReceipt> = emptyMap()
) {
    fun readersExcludingSender(): List<ReadReceipt> =
        readBy.values
            .filter { it.userId.isNotBlank() && it.userId != senderId }
            .sortedBy { it.readAt }

    fun isDeliveredToOthers(): Boolean =
        deliveredTo.any { it.isNotBlank() && it != senderId } || readersExcludingSender().isNotEmpty()
}
