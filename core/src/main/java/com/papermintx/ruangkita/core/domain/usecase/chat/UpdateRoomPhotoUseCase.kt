package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Memperbarui URL foto profil ruang obrolan setelah foto diunggah ke Cloudinary.
 */
class UpdateRoomPhotoUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(roomId: String, photoUrl: String): Result<Unit> {
        if (roomId.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_ID_EMPTY))
        }
        val trimmedUrl = photoUrl.trim()
        if (trimmedUrl.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.ROOM_PHOTO_URL_EMPTY))
        }
        return chatRepository.updateRoomPhoto(roomId, trimmedUrl)
    }
}
