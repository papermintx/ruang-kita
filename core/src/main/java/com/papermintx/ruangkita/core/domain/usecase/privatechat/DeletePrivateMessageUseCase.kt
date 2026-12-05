package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

class DeletePrivateMessageUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(chatId: String, messageId: String): Result<Unit> {
        if (chatId.isBlank() || messageId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.CHAT_AND_MESSAGE_ID_EMPTY))
        }
        return privateChatRepository.deleteMessage(chatId, messageId)
    }
}
