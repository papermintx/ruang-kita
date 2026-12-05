package com.papermintx.ruangkita.core.domain.usecase.presence

import com.papermintx.ruangkita.core.domain.repository.PresenceRepository
import javax.inject.Inject

class SetUserOfflineUseCase @Inject constructor(
    private val presenceRepository: PresenceRepository
) {
    suspend operator fun invoke(userId: String) {
        if (userId.isNotBlank()) {
            presenceRepository.setUserOffline(userId)
        }
    }
}
