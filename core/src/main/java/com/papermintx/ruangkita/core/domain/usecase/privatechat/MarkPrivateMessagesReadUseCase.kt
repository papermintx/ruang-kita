package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

class MarkPrivateMessagesReadUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(
        chatId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit> {
        if (chatId.isBlank() || messageIds.isEmpty() || receipt.userId.isBlank()) {
            return Result.success(Unit)
        }
        return privateChatRepository.markMessagesRead(chatId, messageIds, receipt)
    }
}
