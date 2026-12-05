package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class ToggleMemoryLikeUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(
        roomId: String,
        memoryId: String,
        userId: String
    ): Result<Boolean> {
        if (roomId.isBlank() || memoryId.isBlank() || userId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.LIKE_IDS_EMPTY))
        }
        return memoryRepository.toggleMemoryLike(roomId, memoryId, userId)
    }
}
