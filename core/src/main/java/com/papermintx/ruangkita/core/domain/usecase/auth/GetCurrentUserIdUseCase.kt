package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

class GetCurrentUserIdUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): String? = authRepository.getCurrentUserId()
}
