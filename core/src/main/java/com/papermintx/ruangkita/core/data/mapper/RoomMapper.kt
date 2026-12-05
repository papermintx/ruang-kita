package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.RoomDto
import com.papermintx.ruangkita.core.domain.model.Room

fun RoomDto.toDomain(): Room = Room(
    roomId = roomId,
    roomName = roomName,
    photoUrl = photoUrl,
    inviteCode = inviteCode,
    createdBy = createdBy,
    members = members,
    createdAt = createdAt,
    typingUsers = typingUsers
)

fun Room.toDto(): RoomDto = RoomDto(
    roomId = roomId,
    roomName = roomName,
    photoUrl = photoUrl,
    inviteCode = inviteCode,
    createdBy = createdBy,
    members = members,
    createdAt = createdAt,
    typingUsers = typingUsers
)
