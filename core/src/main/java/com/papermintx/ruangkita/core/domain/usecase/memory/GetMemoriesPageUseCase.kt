package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class GetMemoriesPageUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<Memory>> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        val safePageSize = pageSize.coerceIn(1, 100)
        return memoryRepository.getMemoriesPage(roomId, safePageSize, lastVisibleTimestamp)
    }
}
