package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.source.remote.FirebasePresenceDataSource
import com.papermintx.ruangkita.core.domain.model.UserPresence
import com.papermintx.ruangkita.core.domain.repository.PresenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PresenceRepositoryImpl @Inject constructor(
    private val presenceDataSource: FirebasePresenceDataSource
) : PresenceRepository {

    override suspend fun setUserOnline(userId: String) {
        presenceDataSource.setUserOnline(userId)
    }

    override suspend fun setUserOffline(userId: String) {
        presenceDataSource.setUserOffline(userId)
    }

    override fun observeUserPresence(userId: String): Flow<UserPresence> =
        presenceDataSource.observeUserPresence(userId).map { it.toDomain(userId) }
}
