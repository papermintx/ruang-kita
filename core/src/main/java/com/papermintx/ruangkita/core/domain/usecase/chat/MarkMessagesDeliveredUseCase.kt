package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Menandai daftar pesan telah diterima di perangkat pengguna (centang 2 abu-abu).
 */
class MarkMessagesDeliveredUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        roomId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> {
        if (roomId.isBlank() || userId.isBlank() || messageIds.isEmpty()) {
            return Result.success(Unit)
        }
        return chatRepository.markMessagesDelivered(roomId, messageIds, userId)
    }
}
