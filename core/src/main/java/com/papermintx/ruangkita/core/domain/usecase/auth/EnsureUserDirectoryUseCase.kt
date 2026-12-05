package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

class EnsureUserDirectoryUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(user: User): Result<Unit> =
        authRepository.ensureUserDirectorySynced(user)
}
