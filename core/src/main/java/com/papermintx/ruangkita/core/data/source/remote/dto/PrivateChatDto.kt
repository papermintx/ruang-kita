package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class PrivateChatParticipantDto(
    @get:PropertyName("uid") @set:PropertyName("uid")
    var uid: String = "",
    @get:PropertyName("display_name") @set:PropertyName("display_name")
    var displayName: String = "",
    @get:PropertyName("email") @set:PropertyName("email")
    var email: String = "",
    @get:PropertyName("photo_url") @set:PropertyName("photo_url")
    var photoUrl: String = ""
)

@Keep
data class PrivateChatDto(
    @get:PropertyName("chat_id") @set:PropertyName("chat_id")
    var chatId: String = "",
    @get:PropertyName("participants") @set:PropertyName("participants")
    var participants: List<String> = emptyList(),
    @get:PropertyName("participant_profiles") @set:PropertyName("participant_profiles")
    var participantProfiles: Map<String, PrivateChatParticipantDto> = emptyMap(),
    @get:PropertyName("created_by") @set:PropertyName("created_by")
    var createdBy: String = "",
    @get:PropertyName("created_at") @set:PropertyName("created_at")
    var createdAt: Long = 0L,
    @get:PropertyName("last_message") @set:PropertyName("last_message")
    var lastMessage: String = "",
    @get:PropertyName("last_message_at") @set:PropertyName("last_message_at")
    var lastMessageAt: Long = 0L,
    @get:PropertyName("last_message_sender_id") @set:PropertyName("last_message_sender_id")
    var lastMessageSenderId: String = "",
    @get:PropertyName("typing_users") @set:PropertyName("typing_users")
    var typingUsers: List<String> = emptyList()
)

@Keep
data class UserDirectoryDto(
    @get:PropertyName("uid") @set:PropertyName("uid")
    var uid: String = "",
    @get:PropertyName("display_name") @set:PropertyName("display_name")
    var displayName: String = "",
    @get:PropertyName("email") @set:PropertyName("email")
    var email: String = "",
    @get:PropertyName("photo_url") @set:PropertyName("photo_url")
    var photoUrl: String = "",
    @get:PropertyName("custom_status") @set:PropertyName("custom_status")
    var customStatus: String = "",
    @get:PropertyName("updated_at") @set:PropertyName("updated_at")
    var updatedAt: Long = 0L
)
