package com.papermintx.ruangkita.core.domain.usecase.presence

import com.papermintx.ruangkita.core.domain.model.UserPresence
import com.papermintx.ruangkita.core.domain.repository.PresenceRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveUserPresenceUseCase @Inject constructor(
    private val presenceRepository: PresenceRepository
) {
    operator fun invoke(userId: String): Flow<UserPresence> =
        presenceRepository.observeUserPresence(userId)
}
