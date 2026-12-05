package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import javax.inject.Inject

/**
 * Menyinkronkan daftar dan pesan chat pribadi ke disk cache & ChatWarmCache
 * agar percakapan pribadi dapat dibuka secara instan.
 */
class SyncPrivateChatsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val privateChatRepository: PrivateChatRepository
) {
    suspend fun syncAll(): Result<List<String>> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return privateChatRepository.syncPrivateChats(userId = uid, cacheOnly = false)
    }

    suspend fun warmFromLocalCache(): Result<List<String>> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return privateChatRepository.syncPrivateChats(userId = uid, cacheOnly = true)
    }

    fun getCachedPrivateChats(): List<PrivateChat> = privateChatRepository.getCachedPrivateChats()

    fun getCachedPrivateChat(chatId: String): PrivateChat? =
        privateChatRepository.getCachedPrivateChat(chatId)

    fun getCachedPrivateMessages(chatId: String): List<Message> =
        privateChatRepository.getCachedPrivateMessages(chatId)
}
