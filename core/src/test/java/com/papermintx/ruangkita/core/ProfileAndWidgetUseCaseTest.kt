package com.papermintx.ruangkita.core

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.usecase.auth.UpdateDisplayNameUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAndWidgetUseCaseTest {

    private class FakeAuthRepository : AuthRepository {
        var savedDisplayName: String? = null

        override fun observeAuthState(): Flow<Boolean> = flowOf(true)
        override fun getCurrentUserId(): String = "uid_1"
        override suspend fun signInWithGoogleToken(idToken: String): Result<User> =
            Result.failure(UnsupportedOperationException())
        override suspend fun updateCustomStatus(status: String): Result<Unit> = Result.success(Unit)
        override suspend fun updateDisplayName(displayName: String): Result<Unit> {
            savedDisplayName = displayName
            return Result.success(Unit)
        }
        override suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> = Result.success(Unit)
        override fun observeUserProfile(userId: String): Flow<User?> = flowOf(null)
        override suspend fun findUserByEmail(email: String): Result<User?> = Result.success(null)
        override suspend fun ensureUserDirectorySynced(user: User): Result<Unit> = Result.success(Unit)
        override suspend fun logout() {}
    }

    @Test
    fun updateDisplayName_rejectsBlankInput() = runBlocking {
        val repo = FakeAuthRepository()
        val useCase = UpdateDisplayNameUseCase(repo)

        val result = useCase("   ")
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as? CoreException
        assertEquals(CoreErrorCode.DISPLAY_NAME_EMPTY, exception?.code)
    }

    @Test
    fun updateDisplayName_rejectsOver100Chars() = runBlocking {
        val repo = FakeAuthRepository()
        val useCase = UpdateDisplayNameUseCase(repo)

        val result = useCase("A".repeat(101))
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as? CoreException
        assertEquals(CoreErrorCode.DISPLAY_NAME_TOO_LONG, exception?.code)
    }

    @Test
    fun updateDisplayName_trimsAndSavesValidName() = runBlocking {
        val repo = FakeAuthRepository()
        val useCase = UpdateDisplayNameUseCase(repo)

        val result = useCase("  Raka Pratama  ")
        assertTrue(result.isSuccess)
        assertEquals("Raka Pratama", repo.savedDisplayName)
    }

    @Test
    fun roomMemory_sortsPostedTimestampWithFallbackToMemoryDate() {
        val room = Room(roomId = "r1", roomName = "Sahabat")
        val withCreatedAt = RoomMemory(
            room = room,
            memory = Memory(id = "m1", createdAt = 5_000L, memoryDate = 2_000L)
        )
        val withoutCreatedAt = RoomMemory(
            room = room,
            memory = Memory(id = "m2", createdAt = 0L, memoryDate = 3_000L)
        )

        assertEquals(5_000L, withCreatedAt.postedTimestamp)
        assertEquals(3_000L, withoutCreatedAt.postedTimestamp)
        assertEquals("r1_m1", withCreatedAt.key)
    }
}
