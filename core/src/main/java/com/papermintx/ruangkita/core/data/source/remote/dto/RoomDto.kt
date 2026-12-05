package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class RoomDto(
    @get:PropertyName("room_id") @set:PropertyName("room_id")
    var roomId: String = "",
    @get:PropertyName("room_name") @set:PropertyName("room_name")
    var roomName: String = "",
    @get:PropertyName("room_photo_url") @set:PropertyName("room_photo_url")
    var photoUrl: String = "",
    @get:PropertyName("invite_code") @set:PropertyName("invite_code")
    var inviteCode: String = "",
    @get:PropertyName("created_by") @set:PropertyName("created_by")
    var createdBy: String = "",
    @get:PropertyName("members") @set:PropertyName("members")
    var members: List<String> = emptyList(),
    @get:PropertyName("created_at") @set:PropertyName("created_at")
    var createdAt: Long = 0L,
    @get:PropertyName("typing_users") @set:PropertyName("typing_users")
    var typingUsers: List<String> = emptyList()
)
