package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.UserPresenceDto
import com.papermintx.ruangkita.core.domain.model.UserPresence

fun UserPresenceDto.toDomain(fallbackUserId: String = ""): UserPresence = UserPresence(
    userId = userId.ifEmpty { fallbackUserId },
    isOnline = isOnline,
    lastSeen = lastSeen
)

fun UserPresence.toDto(): UserPresenceDto = UserPresenceDto(
    userId = userId,
    isOnline = isOnline,
    lastSeen = lastSeen
)
