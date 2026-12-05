package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePrivateChatUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    operator fun invoke(chatId: String): Flow<PrivateChat?> =
        privateChatRepository.observePrivateChat(chatId)
}
