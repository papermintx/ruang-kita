package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.MemoryComment
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveCommentsUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    operator fun invoke(
        roomId: String,
        memoryId: String
    ): Flow<List<MemoryComment>> =
        memoryRepository.observeComments(roomId, memoryId)
}
