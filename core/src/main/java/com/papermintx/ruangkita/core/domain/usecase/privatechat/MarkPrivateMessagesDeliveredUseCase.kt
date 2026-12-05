package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

class MarkPrivateMessagesDeliveredUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(
        chatId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> {
        if (chatId.isBlank() || messageIds.isEmpty() || userId.isBlank()) {
            return Result.success(Unit)
        }
        return privateChatRepository.markMessagesDelivered(chatId, messageIds, userId)
    }
}
