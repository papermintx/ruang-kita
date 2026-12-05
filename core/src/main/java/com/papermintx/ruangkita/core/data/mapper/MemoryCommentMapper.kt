package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.MemoryCommentDto
import com.papermintx.ruangkita.core.domain.model.MemoryComment

fun MemoryCommentDto.toDomain(): MemoryComment = MemoryComment(
    commentId = commentId,
    memoryId = memoryId,
    roomId = roomId,
    userId = userId,
    userName = userName,
    userPhotoUrl = userPhotoUrl,
    content = content,
    createdAt = createdAt
)

fun MemoryComment.toDto(): MemoryCommentDto = MemoryCommentDto(
    commentId = commentId,
    memoryId = memoryId,
    roomId = roomId,
    userId = userId,
    userName = userName,
    userPhotoUrl = userPhotoUrl,
    content = content,
    createdAt = createdAt
)
