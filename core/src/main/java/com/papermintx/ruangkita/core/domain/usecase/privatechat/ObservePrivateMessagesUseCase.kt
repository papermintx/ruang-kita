package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePrivateMessagesUseCase @Inject constructor(
    private val privateChatRepository: PrivateChatRepository
) {
    operator fun invoke(chatId: String): Flow<List<Message>> =
        privateChatRepository.observeMessages(chatId)
}
