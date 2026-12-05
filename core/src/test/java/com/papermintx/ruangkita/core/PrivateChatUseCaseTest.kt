package com.papermintx.ruangkita.core

import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.PrivateChatParticipant
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import com.papermintx.ruangkita.core.domain.usecase.auth.FindUserByEmailUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.DeletePrivateChatUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SendPrivateMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.StartPrivateChatUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateChatUseCaseTest {

    private class FakeAuthRepository(
        private val currentUid: String? = "uid_a",
        private val directory: Map<String, User> = emptyMap()
    ) : AuthRepository {
        override fun observeAuthState(): Flow<Boolean> = flowOf(currentUid != null)
        override fun getCurrentUserId(): String? = currentUid
        override suspend fun signInWithGoogleToken(idToken: String): Result<User> =
            Result.failure(UnsupportedOperationException())
        override suspend fun updateCustomStatus(status: String): Result<Unit> = Result.success(Unit)
        override suspend fun updateDisplayName(displayName: String): Result<Unit> = Result.success(Unit)
        override suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> = Result.success(Unit)
        override fun observeUserProfile(userId: String): Flow<User?> =
            flowOf(directory.values.firstOrNull { it.uid == userId })
        override suspend fun findUserByEmail(email: String): Result<User?> =
            Result.success(directory[email.trim().lowercase()])
        override suspend fun ensureUserDirectorySynced(user: User): Result<Unit> = Result.success(Unit)
        override suspend fun logout() {}
    }

    private class FakePrivateChatRepository : PrivateChatRepository {
        var lastStartedPair: Pair<User, User>? = null
        var lastDeletedChatId: String? = null
        var lastSentMessage: Pair<String, Message>? = null

        override suspend fun startOrOpenPrivateChat(
            currentUser: User,
            partner: User
        ): Result<PrivateChat> {
            lastStartedPair = currentUser to partner
            val chatId = PrivateChat.buildChatId(currentUser.uid, partner.uid)
            return Result.success(
                PrivateChat(
                    chatId = chatId,
                    participants = listOf(currentUser.uid, partner.uid).sorted(),
                    participantProfiles = mapOf(
                        currentUser.uid to PrivateChatParticipant(
                            uid = currentUser.uid,
                            displayName = currentUser.displayName,
                            email = currentUser.email
                        ),
                        partner.uid to PrivateChatParticipant(
                            uid = partner.uid,
                            displayName = partner.displayName,
                            email = partner.email
                        )
                    ),
                    createdBy = currentUser.uid,
                    createdAt = 1_000L
                )
            )
        }

        override suspend fun deletePrivateChat(chatId: String): Result<Unit> {
            lastDeletedChatId = chatId
            return Result.success(Unit)
        }

        override fun observePrivateChat(chatId: String): Flow<PrivateChat?> = flowOf(null)
        override fun observePrivateChats(userId: String): Flow<List<PrivateChat>> = flowOf(emptyList())
        override suspend fun setTypingStatus(chatId: String, isTyping: Boolean): Result<Unit> =
            Result.success(Unit)
        override fun observeMessages(chatId: String): Flow<List<Message>> = flowOf(emptyList())
        override suspend fun sendMessage(chatId: String, message: Message): Result<String> {
            lastSentMessage = chatId to message
            return Result.success("dm_msg_1")
        }
        override suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> =
            Result.success(Unit)
        override suspend fun markMessagesDelivered(
            chatId: String,
            messageIds: List<String>,
            userId: String
        ): Result<Unit> = Result.success(Unit)
        override suspend fun markMessagesRead(
            chatId: String,
            messageIds: List<String>,
            receipt: ReadReceipt
        ): Result<Unit> = Result.success(Unit)
        override suspend fun getMessagesPage(
            chatId: String,
            pageSize: Long,
            lastVisibleTimestamp: Long?
        ): Result<List<Message>> = Result.success(emptyList())
        override suspend fun syncPrivateChats(userId: String, cacheOnly: Boolean): Result<List<String>> =
            Result.success(emptyList())
    }

    @Test
    fun buildChatId_isDeterministicRegardlessOfOrder() {
        assertEquals(
            PrivateChat.buildChatId("uid_z", "uid_a"),
            PrivateChat.buildChatId("uid_a", "uid_z")
        )
        assertEquals("uid_a_uid_z", PrivateChat.buildChatId("uid_z", "uid_a"))
    }

    @Test
    fun findUserByEmail_invalidFormat_failsValidation() = runBlocking {
        val useCase = FindUserByEmailUseCase(FakeAuthRepository())
        val result = useCase("bukan-email")
        assertTrue(result.isFailure)
    }

    @Test
    fun findUserByEmail_ownAccount_failsValidation() = runBlocking {
        val me = User(uid = "uid_a", displayName = "Saya", email = "saya@gmail.com")
        val useCase = FindUserByEmailUseCase(
            FakeAuthRepository(
                currentUid = "uid_a",
                directory = mapOf("saya@gmail.com" to me)
            )
        )
        val result = useCase("saya@gmail.com")
        assertTrue(result.isFailure)
    }

    @Test
    fun findUserByEmail_registeredUser_returnsUser() = runBlocking {
        val friend = User(uid = "uid_b", displayName = "Budi", email = "budi@gmail.com")
        val useCase = FindUserByEmailUseCase(
            FakeAuthRepository(
                currentUid = "uid_a",
                directory = mapOf("budi@gmail.com" to friend)
            )
        )
        val result = useCase("  Budi@gmail.com ")
        assertTrue(result.isSuccess)
        assertEquals(friend, result.getOrNull())
    }

    @Test
    fun findUserByEmail_unregisteredUser_returnsNull() = runBlocking {
        val useCase = FindUserByEmailUseCase(FakeAuthRepository(currentUid = "uid_a"))
        val result = useCase("tidakada@gmail.com")
        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun startPrivateChat_sameUser_fails() = runBlocking {
        val useCase = StartPrivateChatUseCase(
            authRepository = FakeAuthRepository(currentUid = "uid_a"),
            privateChatRepository = FakePrivateChatRepository()
        )
        val result = useCase(partner = User(uid = "uid_a", email = "saya@gmail.com"))
        assertTrue(result.isFailure)
    }

    @Test
    fun startPrivateChat_validPartner_returnsPrivateChatWithPartnerInfo() = runBlocking {
        val me = User(uid = "uid_a", displayName = "Ani", email = "ani@gmail.com")
        val partner = User(uid = "uid_b", displayName = "Budi", email = "budi@gmail.com")
        val repo = FakePrivateChatRepository()
        val useCase = StartPrivateChatUseCase(
            authRepository = FakeAuthRepository(currentUid = "uid_a"),
            privateChatRepository = repo
        )
        val result = useCase(partner = partner, currentUserHint = me)
        assertTrue(result.isSuccess)
        val chat = result.getOrThrow()
        assertEquals("uid_a_uid_b", chat.chatId)
        assertEquals("Budi", chat.partnerDisplayName("uid_a"))
        assertEquals("budi@gmail.com", chat.partnerEmail("uid_a"))
    }

    @Test
    fun sendPrivateMessage_emptyText_failsValidation() = runBlocking {
        val useCase = SendPrivateMessageUseCase(FakePrivateChatRepository())
        val result = useCase(
            chatId = "uid_a_uid_b",
            message = Message(senderId = "uid_a", type = MessageType.TEXT, content = "   ")
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun sendPrivateMessage_validText_succeeds() = runBlocking {
        val repo = FakePrivateChatRepository()
        val useCase = SendPrivateMessageUseCase(repo)
        val result = useCase(
            chatId = "uid_a_uid_b",
            message = Message(senderId = "uid_a", type = MessageType.TEXT, content = "Halo pribadi!")
        )
        assertTrue(result.isSuccess)
        assertEquals("uid_a_uid_b", repo.lastSentMessage?.first)
        assertEquals("Halo pribadi!", repo.lastSentMessage?.second?.content)
    }

    @Test
    fun deletePrivateChat_blankId_failsAndValidSucceeds() = runBlocking {
        val repo = FakePrivateChatRepository()
        val useCase = DeletePrivateChatUseCase(repo)
        assertTrue(useCase("   ").isFailure)
        assertTrue(useCase("uid_a_uid_b").isSuccess)
        assertEquals("uid_a_uid_b", repo.lastDeletedChatId)
    }
}
