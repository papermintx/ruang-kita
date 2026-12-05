package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.MemoryComment
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class AddCommentUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(
        roomId: String,
        memoryId: String,
        userId: String,
        userName: String,
        userPhotoUrl: String = "",
        content: String
    ): Result<String> {
        if (roomId.isBlank() || memoryId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_AND_MEMORY_ID_EMPTY))
        }
        if (userId.isBlank() || userName.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.COMMENT_USER_INVALID))
        }
        val trimmed = content.trim()
        if (trimmed.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.COMMENT_EMPTY))
        }
        if (trimmed.length > 500) {
            return Result.failure(CoreException(CoreErrorCode.COMMENT_TOO_LONG))
        }

        val comment = MemoryComment(
            memoryId = memoryId,
            roomId = roomId,
            userId = userId,
            userName = userName,
            userPhotoUrl = userPhotoUrl,
            content = trimmed,
            createdAt = System.currentTimeMillis()
        )

        return memoryRepository.addComment(roomId, memoryId, comment)
    }
}
