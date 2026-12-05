package com.papermintx.ruangkita.core.data.source.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.papermintx.ruangkita.core.data.mapper.toParticipantDto
import com.papermintx.ruangkita.core.data.source.remote.dto.MessageDto
import com.papermintx.ruangkita.core.data.source.remote.dto.PrivateChatDto
import com.papermintx.ruangkita.core.data.source.remote.dto.ReadReceiptDto
import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestorePrivateChatDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) {
    companion object {
        private const val COLLECTION_PRIVATE_CHATS = "private_chats"
        private const val COLLECTION_MESSAGES = "messages"
        private const val FIELD_PARTICIPANTS = "participants"
        private const val FIELD_TYPING_USERS = "typing_users"
        private const val FIELD_TIMESTAMP = "timestamp"
        private const val FIELD_LAST_MESSAGE = "last_message"
        private const val FIELD_LAST_MESSAGE_AT = "last_message_at"
        private const val FIELD_LAST_MESSAGE_SENDER_ID = "last_message_sender_id"
        private const val DEFAULT_REALTIME_MESSAGE_LIMIT = 50L
    }

    suspend fun startOrOpenPrivateChat(
        currentUser: User,
        partner: User
    ): Result<PrivateChatDto> = runCatching {
        val uid = firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)
        if (partner.uid.isBlank()) throw CoreException(CoreErrorCode.TARGET_USER_INVALID)
        if (uid == partner.uid) throw CoreException(CoreErrorCode.CANNOT_PRIVATE_CHAT_SELF)

        val chatId = PrivateChat.buildChatId(uid, partner.uid)
        val chatRef = firestore.collection(COLLECTION_PRIVATE_CHATS).document(chatId)
        val existingSnapshot = chatRef.get().await()

        val sortedParticipants = listOf(uid, partner.uid).sorted()
        val updatedProfiles = mapOf(
            uid to currentUser.copy(uid = uid).toParticipantDto(),
            partner.uid to partner.toParticipantDto()
        )

        if (existingSnapshot.exists()) {
            val existing = existingSnapshot.toObject(PrivateChatDto::class.java)
                ?: throw CoreException(CoreErrorCode.PRIVATE_CHAT_LOAD_FAILED)
            runCatching {
                chatRef.update("participant_profiles", updatedProfiles).await()
            }
            return@runCatching existing.copy(participantProfiles = updatedProfiles)
        }

        val dto = PrivateChatDto(
            chatId = chatId,
            participants = sortedParticipants,
            participantProfiles = updatedProfiles,
            createdBy = uid,
            createdAt = System.currentTimeMillis(),
            lastMessage = "",
            lastMessageAt = 0L,
            lastMessageSenderId = "",
            typingUsers = emptyList()
        )
        chatRef.set(dto).await()
        dto
    }

    suspend fun deletePrivateChat(chatId: String): Result<Unit> = runCatching {
        val uid = firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)
        val chatRef = firestore.collection(COLLECTION_PRIVATE_CHATS).document(chatId)
        val snapshot = chatRef.get().await()
        if (!snapshot.exists()) return@runCatching

        val chat = snapshot.toObject(PrivateChatDto::class.java)
            ?: throw CoreException(CoreErrorCode.PRIVATE_CHAT_PROCESS_FAILED)
        if (!chat.participants.contains(uid)) {
            throw CoreException(CoreErrorCode.NOT_PRIVATE_CHAT_PARTICIPANT)
        }

        deleteFirestoreCollectionInBatches(firestore, chatRef.collection(COLLECTION_MESSAGES))
        chatRef.delete().await()
    }

    fun observePrivateChat(chatId: String): Flow<PrivateChatDto?> =
        firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .snapshotFlow<PrivateChatDto>()

    fun observePrivateChats(userId: String): Flow<List<PrivateChatDto>> =
        firestore.collection(COLLECTION_PRIVATE_CHATS)
            .whereArrayContains(FIELD_PARTICIPANTS, userId)
            .snapshotListFlow<PrivateChatDto>()

    suspend fun fetchPrivateChatsOnce(
        userId: String,
        cacheOnly: Boolean = false
    ): Result<List<PrivateChatDto>> = runCatching {
        val source = if (cacheOnly) Source.CACHE else Source.DEFAULT
        val snapshot = firestore.collection(COLLECTION_PRIVATE_CHATS)
            .whereArrayContains(FIELD_PARTICIPANTS, userId)
            .get(source)
            .await()
        snapshot.toObjects(PrivateChatDto::class.java)
    }

    suspend fun fetchRecentPrivateMessagesOnce(
        chatId: String,
        limit: Long = DEFAULT_REALTIME_MESSAGE_LIMIT,
        cacheOnly: Boolean = false
    ): Result<List<MessageDto>> = runCatching {
        val source = if (cacheOnly) Source.CACHE else Source.DEFAULT
        val snapshot = firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.ASCENDING)
            .limitToLast(limit)
            .get(source)
            .await()
        snapshot.toObjects(MessageDto::class.java)
    }

    suspend fun setTypingStatus(chatId: String, isTyping: Boolean): Result<Unit> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .update(
                FIELD_TYPING_USERS,
                if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            )
            .awaitUnit()
    }

    fun observeMessages(
        chatId: String,
        limit: Long = DEFAULT_REALTIME_MESSAGE_LIMIT
    ): Flow<List<MessageDto>> =
        firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.ASCENDING)
            .limitToLast(limit)
            .snapshotListFlow<MessageDto>()

    suspend fun sendMessage(chatId: String, message: MessageDto): Result<String> = runCatching {
        val chatRef = firestore.collection(COLLECTION_PRIVATE_CHATS).document(chatId)
        val messageRef = chatRef.collection(COLLECTION_MESSAGES).document()
        val now = if (message.timestamp == 0L) System.currentTimeMillis() else message.timestamp
        val finalMessage = message.copy(
            messageId = messageRef.id,
            roomId = chatId,
            timestamp = now
        )
        val batch = firestore.batch()
        batch.set(messageRef, finalMessage)
        batch.update(
            chatRef,
            mapOf(
                FIELD_LAST_MESSAGE to buildLastMessagePreview(finalMessage),
                FIELD_LAST_MESSAGE_AT to now,
                FIELD_LAST_MESSAGE_SENDER_ID to finalMessage.senderId
            )
        )
        batch.commit().await()
        messageRef.id
    }

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> =
        firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES)
            .document(messageId)
            .delete()
            .awaitUnit()

    suspend fun markMessagesDelivered(
        chatId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> = markCollectionMessagesDelivered(
        firestore = firestore,
        messagesRef = firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES),
        messageIds = messageIds,
        userId = userId
    )

    suspend fun markMessagesRead(
        chatId: String,
        messageIds: List<String>,
        receipt: ReadReceiptDto
    ): Result<Unit> = markCollectionMessagesRead(
        firestore = firestore,
        messagesRef = firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES),
        messageIds = messageIds,
        receipt = receipt
    )

    suspend fun getMessagesPage(
        chatId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<MessageDto>> = fetchCollectionMessagesPage(
        messagesRef = firestore.collection(COLLECTION_PRIVATE_CHATS)
            .document(chatId)
            .collection(COLLECTION_MESSAGES),
        pageSize = pageSize,
        lastVisibleTimestamp = lastVisibleTimestamp
    )

    private fun buildLastMessagePreview(message: MessageDto): String {
        val type = runCatching { MessageType.valueOf(message.type) }.getOrDefault(MessageType.TEXT)
        return when (type) {
            MessageType.TEXT -> message.content
            MessageType.IMAGE -> message.content.ifBlank { PrivateChat.PREVIEW_IMAGE_TOKEN }
            MessageType.DOCUMENT -> "${PrivateChat.PREVIEW_DOCUMENT_TOKEN_PREFIX}${message.documentName}"
            MessageType.WHISPER -> PrivateChat.PREVIEW_WHISPER_TOKEN
            MessageType.CAPSULE -> PrivateChat.PREVIEW_CAPSULE_TOKEN
        }.take(120)
    }
}
