package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

class DeletePrivateChatUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(chatId: String): Result<Unit> {
        if (chatId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.CHAT_ID_EMPTY))
        }
        return privateChatRepository.deletePrivateChat(chatId)
    }
}
