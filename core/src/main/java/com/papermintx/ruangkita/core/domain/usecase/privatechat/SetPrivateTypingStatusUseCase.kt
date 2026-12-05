package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

class SetPrivateTypingStatusUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(chatId: String, isTyping: Boolean): Result<Unit> {
        if (chatId.isBlank()) return Result.success(Unit)
        return privateChatRepository.setTypingStatus(chatId, isTyping)
    }
}
