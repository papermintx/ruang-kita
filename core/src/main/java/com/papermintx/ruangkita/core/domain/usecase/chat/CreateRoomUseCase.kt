package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

class CreateRoomUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(roomName: String): Result<Room> {
        val trimmed = roomName.trim()
        if (trimmed.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_NAME_EMPTY))
        }
        return chatRepository.createRoom(trimmed)
    }
}
