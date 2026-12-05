package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.mapper.toDto
import com.papermintx.ruangkita.core.data.source.remote.FirebaseAuthDataSource
import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authDataSource: FirebaseAuthDataSource
) : AuthRepository {

    override fun observeAuthState(): Flow<Boolean> =
        authDataSource.observeAuthState()

    override fun getCurrentUserId(): String? =
        authDataSource.getCurrentUserId()

    override suspend fun signInWithGoogleToken(idToken: String): Result<User> =
        authDataSource.signInWithGoogleToken(idToken).map { it.toDomain() }

    override suspend fun updateCustomStatus(status: String): Result<Unit> {
        val uid = authDataSource.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return authDataSource.updateCustomStatus(uid, status)
    }

    override suspend fun updateDisplayName(displayName: String): Result<Unit> {
        val uid = authDataSource.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return authDataSource.updateDisplayName(uid, displayName)
    }

    override suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> {
        val uid = authDataSource.getCurrentUserId()
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return authDataSource.updateProfilePhoto(uid, photoUrl)
    }

    override fun observeUserProfile(userId: String): Flow<User?> =
        authDataSource.observeUserProfile(userId).map { it?.toDomain() }

    override suspend fun findUserByEmail(email: String): Result<User?> =
        authDataSource.findUserByEmail(email).map { it?.toDomain() }

    override suspend fun ensureUserDirectorySynced(user: User): Result<Unit> =
        authDataSource.ensureUserDirectorySynced(user.toDto())

    override suspend fun logout() {
        authDataSource.logout()
    }
}
