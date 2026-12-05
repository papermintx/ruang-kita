package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class GetRecentMemoriesOnceUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(
        roomId: String,
        limit: Long = 20,
        cacheOnly: Boolean = false
    ): Result<List<Memory>> = memoryRepository.fetchRecentMemoriesOnce(
        roomId = roomId,
        limit = limit,
        cacheOnly = cacheOnly
    )

    fun getCachedMemories(roomId: String): List<Memory> =
        memoryRepository.getCachedMemories(roomId)
}
