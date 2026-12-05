package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveMessagesUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    operator fun invoke(roomId: String): Flow<List<Message>> =
        chatRepository.observeMessages(roomId)
}
