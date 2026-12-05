package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class UpdateMemoryUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(roomId: String, memory: Memory): Result<Unit> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        if (memory.id.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.POST_ID_EMPTY))
        }
        if (memory.content.isBlank() && memory.coverImageUrl.isBlank() && memory.title.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.POST_EMPTY))
        }
        return memoryRepository.updateMemory(roomId, memory)
    }
}
