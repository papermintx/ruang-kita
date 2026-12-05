package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

class JoinRoomByCodeUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(inviteCode: String): Result<Room> {
        val trimmed = inviteCode.trim().uppercase()
        if (trimmed.length != 6) {
            return Result.failure(CoreException(CoreErrorCode.INVITE_CODE_INVALID_LENGTH))
        }
        return chatRepository.joinRoomByCode(trimmed)
    }
}
