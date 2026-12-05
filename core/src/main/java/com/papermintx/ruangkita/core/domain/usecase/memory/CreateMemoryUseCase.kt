package com.papermintx.ruangkita.core.domain.usecase.memory

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import javax.inject.Inject

class CreateMemoryUseCase @Inject constructor(
    private val memoryRepository: MemoryRepository
) {
    suspend operator fun invoke(roomId: String, memory: Memory): Result<String> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        // Fleksibel: postingan valid jika ada teks cerita/caption ATAU ada foto yang diunggah
        if (memory.content.isBlank() && memory.coverImageUrl.isBlank() && memory.title.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.POST_EMPTY))
        }
        return memoryRepository.createMemory(roomId, memory)
    }
}
