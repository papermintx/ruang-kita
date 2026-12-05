package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Mengecek apakah pengguna dengan alamat email tertentu terdaftar di Ruang Kita
 * sebelum memulai percakapan pribadi 1-on-1.
 */
class FindUserByEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }

    suspend operator fun invoke(email: String): Result<User?> {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.EMAIL_EMPTY))
        }
        if (!EMAIL_REGEX.matches(trimmed)) {
            return Result.failure(CoreException(CoreErrorCode.EMAIL_INVALID))
        }
        val currentUid = authRepository.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))

        return authRepository.findUserByEmail(trimmed).mapCatching { found ->
            if (found != null && found.uid == currentUid) {
                throw CoreException(CoreErrorCode.CANNOT_PRIVATE_CHAT_SELF)
            }
            found
        }
    }
}
