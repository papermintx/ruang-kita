package com.papermintx.ruangkita.core.data.source.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.papermintx.ruangkita.core.data.source.remote.dto.MessageDto
import com.papermintx.ruangkita.core.data.source.remote.dto.ReadReceiptDto
import com.papermintx.ruangkita.core.data.source.remote.dto.RoomDto
import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreChatDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) {
    companion object {
        private const val COLLECTION_ROOMS = "rooms"
        private const val COLLECTION_MESSAGES = "messages"
        private const val COLLECTION_MEMORIES = "memories"
        private const val COLLECTION_COMMENTS = "comments"
        private const val FIELD_INVITE_CODE = "invite_code"
        private const val FIELD_MEMBERS = "members"
        private const val FIELD_TYPING_USERS = "typing_users"
        private const val FIELD_ROOM_PHOTO_URL = "room_photo_url"
        private const val FIELD_TIMESTAMP = "timestamp"
        private const val FIELD_DELIVERED_TO = "delivered_to"
        private const val FIELD_READ_BY = "read_by"
        private const val FIELD_IS_READ = "is_read"
        private const val DEFAULT_REALTIME_MESSAGE_LIMIT = 50L
        private const val INVITE_CODE_LENGTH = 6
        private const val ALLOWED_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    }

    private fun generateInviteCode(): String = (1..INVITE_CODE_LENGTH)
        .map { ALLOWED_CHARS.random() }
        .joinToString("")

    suspend fun createRoom(roomName: String): Result<RoomDto> = runCatching {
        val uid = firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)
        val inviteCode = generateInviteCode()
        val roomRef = firestore.collection(COLLECTION_ROOMS).document()
        val roomDto = RoomDto(
            roomId = roomRef.id,
            roomName = roomName,
            inviteCode = inviteCode,
            createdBy = uid,
            members = listOf(uid),
            createdAt = System.currentTimeMillis(),
            typingUsers = emptyList()
        )
        roomRef.set(roomDto).await()
        roomDto
    }

    suspend fun joinRoomByCode(inviteCode: String): Result<RoomDto> = runCatching {
        val uid = firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)
        val querySnapshot = firestore.collection(COLLECTION_ROOMS)
            .whereEqualTo(FIELD_INVITE_CODE, inviteCode.trim().uppercase())
            .limit(1)
            .get()
            .await()

        val document = querySnapshot.documents.firstOrNull()
            ?: throw CoreException(CoreErrorCode.ROOM_NOT_FOUND_BY_CODE, inviteCode)

        val existingRoom = document.toObject(RoomDto::class.java)
        if (existingRoom != null && existingRoom.members.contains(uid)) {
            return@runCatching existingRoom
        }

        firestore.collection(COLLECTION_ROOMS)
            .document(document.id)
            .update(FIELD_MEMBERS, FieldValue.arrayUnion(uid))
            .await()

        val updatedDoc = firestore.collection(COLLECTION_ROOMS).document(document.id).get().await()
        updatedDoc.toObject(RoomDto::class.java)
            ?: throw CoreException(CoreErrorCode.ROOM_DATA_PROCESS_FAILED)
    }

    fun observeRoom(roomId: String): Flow<RoomDto?> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .snapshotFlow<RoomDto>()

    fun observeUserRooms(userId: String): Flow<List<RoomDto>> =
        firestore.collection(COLLECTION_ROOMS)
            .whereArrayContains(FIELD_MEMBERS, userId)
            .snapshotListFlow<RoomDto>()

    suspend fun setTypingStatus(roomId: String, isTyping: Boolean): Result<Unit> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .update(
                FIELD_TYPING_USERS,
                if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            )
            .awaitUnit()
    }

    suspend fun updateRoomPhoto(roomId: String, photoUrl: String): Result<Unit> {
        firebaseAuth.currentUser?.uid
            ?: return Result.failure(CoreException(CoreErrorCode.USER_NOT_LOGGED_IN))
        return firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .update(FIELD_ROOM_PHOTO_URL, photoUrl)
            .awaitUnit()
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> = runCatching {
        val uid = firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)
        val roomRef = firestore.collection(COLLECTION_ROOMS).document(roomId)
        val roomSnapshot = roomRef.get().await()
        if (!roomSnapshot.exists()) {
            return@runCatching
        }
        val room = roomSnapshot.toObject(RoomDto::class.java)
            ?: throw CoreException(CoreErrorCode.ROOM_DATA_PROCESS_FAILED)
        if (room.createdBy != uid) {
            throw CoreException(CoreErrorCode.ONLY_ROOM_CREATOR_CAN_DELETE)
        }

        // Bersihkan subkoleksi agar tidak menyisakan dokumen yatim di Firestore
        deleteCollectionInBatches(roomRef.collection(COLLECTION_MESSAGES))

        val memoriesSnapshot = roomRef.collection(COLLECTION_MEMORIES).get().await()
        for (memoryDoc in memoriesSnapshot.documents) {
            deleteCollectionInBatches(memoryDoc.reference.collection(COLLECTION_COMMENTS))
        }
        if (!memoriesSnapshot.isEmpty) {
            memoriesSnapshot.documents.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }

        roomRef.delete().await()
    }

    private suspend fun deleteCollectionInBatches(
        collection: com.google.firebase.firestore.CollectionReference
    ) {
        while (true) {
            val snapshot = collection.limit(400).get().await()
            if (snapshot.isEmpty) break
            val batch = firestore.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            if (snapshot.size() < 400) break
        }
    }

    fun observeMessages(roomId: String, limit: Long = DEFAULT_REALTIME_MESSAGE_LIMIT): Flow<List<MessageDto>> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.ASCENDING)
            .limitToLast(limit)
            .snapshotListFlow<MessageDto>()

    suspend fun fetchUserRoomsOnce(
        userId: String,
        cacheOnly: Boolean = false
    ): Result<List<RoomDto>> = runCatching {
        val source = if (cacheOnly) Source.CACHE else Source.DEFAULT
        val snapshot = firestore.collection(COLLECTION_ROOMS)
            .whereArrayContains(FIELD_MEMBERS, userId)
            .get(source)
            .await()
        snapshot.toObjects(RoomDto::class.java)
    }

    suspend fun fetchRecentMessagesOnce(
        roomId: String,
        limit: Long = DEFAULT_REALTIME_MESSAGE_LIMIT,
        cacheOnly: Boolean = false
    ): Result<List<MessageDto>> = runCatching {
        val source = if (cacheOnly) Source.CACHE else Source.DEFAULT
        val snapshot = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.ASCENDING)
            .limitToLast(limit)
            .get(source)
            .await()
        snapshot.toObjects(MessageDto::class.java)
    }

    suspend fun sendMessage(roomId: String, message: MessageDto): Result<String> = runCatching {
        val messageRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)
            .document()
        val finalMessage = message.copy(
            messageId = messageRef.id,
            roomId = roomId,
            timestamp = if (message.timestamp == 0L) System.currentTimeMillis() else message.timestamp
        )
        messageRef.set(finalMessage).await()
        messageRef.id
    }

    suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)
            .document(messageId)
            .delete()
            .awaitUnit()

    suspend fun deleteWhisperMessage(roomId: String, messageId: String): Result<Unit> =
        deleteMessage(roomId, messageId)

    suspend fun markMessagesDelivered(
        roomId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> = runCatching {
        if (messageIds.isEmpty() || userId.isBlank()) return@runCatching
        val messagesRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)

        messageIds.distinct().chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { msgId ->
                batch.update(
                    messagesRef.document(msgId),
                    FIELD_DELIVERED_TO,
                    FieldValue.arrayUnion(userId)
                )
            }
            batch.commit().await()
        }
    }

    suspend fun markMessagesRead(
        roomId: String,
        messageIds: List<String>,
        receipt: ReadReceiptDto
    ): Result<Unit> = runCatching {
        if (messageIds.isEmpty() || receipt.userId.isBlank()) return@runCatching
        val messagesRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)

        messageIds.distinct().chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { msgId ->
                batch.update(
                    messagesRef.document(msgId),
                    FieldPath.of(FIELD_READ_BY, receipt.userId),
                    receipt,
                    FieldPath.of(FIELD_DELIVERED_TO),
                    FieldValue.arrayUnion(receipt.userId),
                    FieldPath.of(FIELD_IS_READ),
                    true
                )
            }
            batch.commit().await()
        }
    }

    suspend fun getMessagesPage(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<MessageDto>> = runCatching {
        var query = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MESSAGES)
            .orderBy(FIELD_TIMESTAMP, Query.Direction.DESCENDING)
            .limit(pageSize)

        if (lastVisibleTimestamp != null && lastVisibleTimestamp > 0L) {
            query = query.startAfter(lastVisibleTimestamp)
        }

        val snapshot = query.get().await()
        snapshot.toObjects(MessageDto::class.java)
    }
}
