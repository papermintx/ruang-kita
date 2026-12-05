package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke() {
        chatRepository.clearWarmCache()
        authRepository.logout()
    }
}
