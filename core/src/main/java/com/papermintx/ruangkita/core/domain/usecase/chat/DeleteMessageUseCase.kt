package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Menarik / menghapus pesan milik pengirim di ruang obrolan.
 */
class DeleteMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(roomId: String, messageId: String): Result<Unit> {
        if (roomId.isBlank() || messageId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_AND_MESSAGE_ID_EMPTY))
        }
        return chatRepository.deleteMessage(roomId, messageId)
    }
}
