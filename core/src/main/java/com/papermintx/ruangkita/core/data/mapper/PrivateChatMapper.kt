package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.PrivateChatDto
import com.papermintx.ruangkita.core.data.source.remote.dto.PrivateChatParticipantDto
import com.papermintx.ruangkita.core.data.source.remote.dto.UserDirectoryDto
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.PrivateChatParticipant
import com.papermintx.ruangkita.core.domain.model.User

fun PrivateChatParticipantDto.toDomain(): PrivateChatParticipant = PrivateChatParticipant(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl
)

fun PrivateChatParticipant.toDto(): PrivateChatParticipantDto = PrivateChatParticipantDto(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl
)

fun User.toParticipantDto(): PrivateChatParticipantDto = PrivateChatParticipantDto(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl
)

fun PrivateChatDto.toDomain(): PrivateChat = PrivateChat(
    chatId = chatId,
    participants = participants,
    participantProfiles = participantProfiles.mapValues { (_, dto) -> dto.toDomain() },
    createdBy = createdBy,
    createdAt = createdAt,
    lastMessage = lastMessage,
    lastMessageAt = lastMessageAt,
    lastMessageSenderId = lastMessageSenderId,
    typingUsers = typingUsers
)

fun UserDirectoryDto.toUser(): User = User(
    uid = uid,
    displayName = displayName,
    email = email,
    photoUrl = photoUrl,
    customStatus = customStatus
)
