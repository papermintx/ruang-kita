package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Menghapus ruang obrolan secara permanen (hanya dapat dilakukan oleh pembuat room).
 */
class DeleteRoomUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(roomId: String): Result<Unit> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        return chatRepository.deleteRoom(roomId)
    }
}
