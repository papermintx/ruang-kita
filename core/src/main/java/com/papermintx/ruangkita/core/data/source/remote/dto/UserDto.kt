package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class UserDto(
    @get:PropertyName("uid") @set:PropertyName("uid")
    var uid: String = "",
    @get:PropertyName("display_name") @set:PropertyName("display_name")
    var displayName: String = "",
    @get:PropertyName("email") @set:PropertyName("email")
    var email: String = "",
    @get:PropertyName("photo_url") @set:PropertyName("photo_url")
    var photoUrl: String = "",
    @get:PropertyName("custom_status") @set:PropertyName("custom_status")
    var customStatus: String = ""
)
