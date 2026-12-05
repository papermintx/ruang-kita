package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveMemoriesUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    operator fun invoke(roomId: String): Flow<List<Memory>> =
        memoryRepository.observeMemories(roomId)
}
