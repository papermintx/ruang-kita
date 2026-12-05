package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class DeleteCommentUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(
        roomId: String,
        memoryId: String,
        commentId: String
    ): Result<Unit> {
        if (roomId.isBlank() || memoryId.isBlank() || commentId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.COMMENT_IDS_EMPTY))
        }
        return memoryRepository.deleteComment(roomId, memoryId, commentId)
    }
}
