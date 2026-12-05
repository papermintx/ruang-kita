package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.MessageDto
import com.papermintx.ruangkita.core.data.source.remote.dto.ReadReceiptDto
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.ReadReceipt

fun ReadReceiptDto.toDomain(): ReadReceipt = ReadReceipt(
    userId = userId,
    userName = userName,
    userPhotoUrl = userPhotoUrl,
    readAt = readAt
)

fun ReadReceipt.toDto(): ReadReceiptDto = ReadReceiptDto(
    userId = userId,
    userName = userName,
    userPhotoUrl = userPhotoUrl,
    readAt = readAt
)

fun MessageDto.toDomain(): Message = Message(
    messageId = messageId,
    roomId = roomId,
    senderId = senderId,
    senderName = senderName,
    senderPhotoUrl = senderPhotoUrl,
    content = content,
    imageUrl = imageUrl,
    documentUrl = documentUrl,
    documentName = documentName,
    documentSize = documentSize,
    documentMimeType = documentMimeType,
    type = runCatching { MessageType.valueOf(type) }.getOrDefault(MessageType.TEXT),
    timestamp = timestamp,
    unlockAt = unlockAt,
    isRead = isRead,
    deliveredTo = deliveredTo,
    readBy = readBy.mapValues { (_, dto) -> dto.toDomain() }
)

fun Message.toDto(): MessageDto = MessageDto(
    messageId = messageId,
    roomId = roomId,
    senderId = senderId,
    senderName = senderName,
    senderPhotoUrl = senderPhotoUrl,
    content = content,
    imageUrl = imageUrl,
    documentUrl = documentUrl,
    documentName = documentName,
    documentSize = documentSize,
    documentMimeType = documentMimeType,
    type = type.name,
    timestamp = timestamp,
    unlockAt = unlockAt,
    isRead = isRead,
    deliveredTo = deliveredTo,
    readBy = readBy.mapValues { (_, receipt) -> receipt.toDto() }
)
