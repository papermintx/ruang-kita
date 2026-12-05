package com.papermintx.ruangkita.core.domain.repository

import com.papermintx.ruangkita.core.domain.model.UserPresence
import kotlinx.coroutines.flow.Flow

interface PresenceRepository {
    suspend fun setUserOnline(userId: String)
    suspend fun setUserOffline(userId: String)
    fun observeUserPresence(userId: String): Flow<UserPresence>
}
