package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

class UpdateCustomStatusUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(status: String): Result<Unit> {
        val trimmed = status.trim()
        if (trimmed.length > 100) {
            return Result.failure(CoreException(CoreErrorCode.CUSTOM_STATUS_TOO_LONG))
        }
        return authRepository.updateCustomStatus(trimmed)
    }
}
