package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Menandai daftar pesan telah dibaca oleh pengguna beserta metadata profil pembaca (centang 2 biru).
 */
class MarkMessagesReadUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        roomId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit> {
        if (roomId.isBlank() || receipt.userId.isBlank() || messageIds.isEmpty()) {
            return Result.success(Unit)
        }
        return chatRepository.markMessagesRead(roomId, messageIds, receipt)
    }
}
