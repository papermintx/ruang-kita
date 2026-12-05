package com.papermintx.ruangkita.core.domain.usecase.privatechat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

/**
 * Memulai atau membuka kembali percakapan pribadi 1-on-1 dengan pengguna lain.
 */
class StartPrivateChatUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val privateChatRepository: PrivateChatRepository
) {
    suspend operator fun invoke(partner: User, currentUserHint: User? = null): Result<PrivateChat> {
        val currentUid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        if (partner.uid.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.TARGET_USER_INVALID))
        }
        if (partner.uid == currentUid) {
            return Result.failure(CoreException(CoreErrorCode.CANNOT_PRIVATE_CHAT_SELF))
        }

        val currentUser = currentUserHint?.takeIf { it.uid == currentUid }
            ?: runCatching { authRepository.observeUserProfile(currentUid).firstOrNull() }.getOrNull()
            ?: User(uid = currentUid)

        return privateChatRepository.startOrOpenPrivateChat(
            currentUser = currentUser,
            partner = partner
        )
    }
}
