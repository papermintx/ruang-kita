package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.SyncProgress
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

/**
 * Menyinkronkan seluruh ruang obrolan, pesan terbaru, dan data cache pengguna
 * saat pertama kali login atau menghangatkan cache saat aplikasi dibuka kembali.
 */
class SyncUserChatsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository
) {
    suspend fun syncAll(
        onProgress: (SyncProgress) -> Unit = {}
    ): Result<List<String>> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return chatRepository.syncAllUserChats(
            userId = uid,
            cacheOnly = false,
            onProgress = onProgress
        )
    }

    suspend fun warmFromLocalCache(): Result<List<String>> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return chatRepository.syncAllUserChats(
            userId = uid,
            cacheOnly = true,
            onProgress = {}
        )
    }

    fun getCachedRooms(): List<Room> = chatRepository.getCachedRooms()

    fun getCachedRoom(roomId: String): Room? = chatRepository.getCachedRoom(roomId)

    fun getCachedMessages(roomId: String): List<Message> = chatRepository.getCachedMessages(roomId)
}
