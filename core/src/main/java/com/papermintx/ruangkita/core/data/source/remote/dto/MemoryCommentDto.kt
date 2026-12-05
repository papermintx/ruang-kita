package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class MemoryCommentDto(
    @get:PropertyName("comment_id") @set:PropertyName("comment_id")
    var commentId: String = "",
    @get:PropertyName("memory_id") @set:PropertyName("memory_id")
    var memoryId: String = "",
    @get:PropertyName("room_id") @set:PropertyName("room_id")
    var roomId: String = "",
    @get:PropertyName("user_id") @set:PropertyName("user_id")
    var userId: String = "",
    @get:PropertyName("user_name") @set:PropertyName("user_name")
    var userName: String = "",
    @get:PropertyName("user_photo_url") @set:PropertyName("user_photo_url")
    var userPhotoUrl: String = "",
    @get:PropertyName("content") @set:PropertyName("content")
    var content: String = "",
    @get:PropertyName("created_at") @set:PropertyName("created_at")
    var createdAt: Long = 0L
)
