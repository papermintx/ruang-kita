package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.UserDto
import com.papermintx.ruangkita.core.domain.model.User

fun UserDto.toDomain(): User = User(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl,
    customStatus = customStatus
)

fun User.toDto(): UserDto = UserDto(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl,
    customStatus = customStatus
)
