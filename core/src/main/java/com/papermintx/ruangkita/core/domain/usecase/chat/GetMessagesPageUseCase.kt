package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

class GetMessagesPageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<Message>> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        val safePageSize = pageSize.coerceIn(1, 100)
        return chatRepository.getMessagesPage(roomId, safePageSize, lastVisibleTimestamp)
    }
}
