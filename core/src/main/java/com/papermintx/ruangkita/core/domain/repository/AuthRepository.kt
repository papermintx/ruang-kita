package com.papermintx.ruangkita.core.domain.repository

import com.papermintx.ruangkita.core.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeAuthState(): Flow<Boolean>
    fun getCurrentUserId(): String?
    suspend fun signInWithGoogleToken(idToken: String): Result<User>
    suspend fun updateCustomStatus(status: String): Result<Unit>
    suspend fun updateDisplayName(displayName: String): Result<Unit>
    suspend fun updateProfilePhoto(photoUrl: String): Result<Unit>
    fun observeUserProfile(userId: String): Flow<User?>
    suspend fun findUserByEmail(email: String): Result<User?>
    suspend fun ensureUserDirectorySynced(user: User): Result<Unit>
    suspend fun logout()
}
