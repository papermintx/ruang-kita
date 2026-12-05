package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(roomId: String, message: Message): Result<String> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        validateOutgoingMessage(message)?.let { return Result.failure(it) }
        return chatRepository.sendMessage(roomId, message)
    }
}
