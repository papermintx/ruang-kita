package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

class UpdateDisplayNameUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(displayName: String): Result<Unit> {
        val trimmed = displayName.trim()
        if (trimmed.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.DISPLAY_NAME_EMPTY))
        }
        if (trimmed.length > 100) {
            return Result.failure(CoreException(CoreErrorCode.DISPLAY_NAME_TOO_LONG))
        }
        return authRepository.updateDisplayName(trimmed)
    }
}
