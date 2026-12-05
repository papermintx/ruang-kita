package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.database.PropertyName

@Keep
data class UserPresenceDto(
    @get:PropertyName("is_online") @set:PropertyName("is_online")
    var isOnline: Boolean = false,
    @get:PropertyName("last_seen") @set:PropertyName("last_seen")
    var lastSeen: Long = 0L,
    @get:PropertyName("user_id") @set:PropertyName("user_id")
    var userId: String = ""
)
