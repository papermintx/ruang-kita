package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import com.papermintx.ruangkita.core.domain.usecase.chat.validateOutgoingMessage
import javax.inject.Inject

class SendPrivateMessageUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(chatId: String, message: Message): Result<String> {
        if (chatId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.CHAT_ID_EMPTY))
        }
        validateOutgoingMessage(message)?.let { return Result.failure(it) }
        return privateChatRepository.sendMessage(chatId, message)
    }
}
