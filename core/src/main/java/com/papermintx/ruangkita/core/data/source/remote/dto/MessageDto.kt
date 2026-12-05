package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class ReadReceiptDto(
    @get:PropertyName("user_id") @set:PropertyName("user_id")
    var userId: String = "",
    @get:PropertyName("user_name") @set:PropertyName("user_name")
    var userName: String = "",
    @get:PropertyName("user_photo_url") @set:PropertyName("user_photo_url")
    var userPhotoUrl: String = "",
    @get:PropertyName("read_at") @set:PropertyName("read_at")
    var readAt: Long = 0L
)

@Keep
data class MessageDto(
    @get:PropertyName("message_id") @set:PropertyName("message_id")
    var messageId: String = "",
    @get:PropertyName("room_id") @set:PropertyName("room_id")
    var roomId: String = "",
    @get:PropertyName("sender_id") @set:PropertyName("sender_id")
    var senderId: String = "",
    @get:PropertyName("sender_name") @set:PropertyName("sender_name")
    var senderName: String = "",
    @get:PropertyName("sender_photo_url") @set:PropertyName("sender_photo_url")
    var senderPhotoUrl: String = "",
    @get:PropertyName("content") @set:PropertyName("content")
    var content: String = "",
    @get:PropertyName("image_url") @set:PropertyName("image_url")
    var imageUrl: String = "",
    @get:PropertyName("document_url") @set:PropertyName("document_url")
    var documentUrl: String = "",
    @get:PropertyName("document_name") @set:PropertyName("document_name")
    var documentName: String = "",
    @get:PropertyName("document_size") @set:PropertyName("document_size")
    var documentSize: Long = 0L,
    @get:PropertyName("document_mime_type") @set:PropertyName("document_mime_type")
    var documentMimeType: String = "",
    @get:PropertyName("type") @set:PropertyName("type")
    var type: String = "TEXT",
    @get:PropertyName("timestamp") @set:PropertyName("timestamp")
    var timestamp: Long = 0L,
    @get:PropertyName("unlock_at") @set:PropertyName("unlock_at")
    var unlockAt: Long = 0L,
    @get:PropertyName("is_read") @set:PropertyName("is_read")
    var isRead: Boolean = false,
    @get:PropertyName("delivered_to") @set:PropertyName("delivered_to")
    var deliveredTo: List<String> = emptyList(),
    @get:PropertyName("read_by") @set:PropertyName("read_by")
    var readBy: Map<String, ReadReceiptDto> = emptyMap()
)
