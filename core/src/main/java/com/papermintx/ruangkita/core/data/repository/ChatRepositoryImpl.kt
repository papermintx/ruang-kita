package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.cache.ChatWarmCache
import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.mapper.toDto
import com.papermintx.ruangkita.core.data.source.remote.FirestoreChatDataSource
import com.papermintx.ruangkita.core.data.source.remote.FirestoreMemoryDataSource
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.SyncProgress
import com.papermintx.ruangkita.core.domain.model.SyncStep
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

class ChatRepositoryImpl @Inject constructor(
    private val chatDataSource: FirestoreChatDataSource,
    private val memoryDataSource: FirestoreMemoryDataSource,
    private val chatWarmCache: ChatWarmCache
) : ChatRepository {

    override suspend fun createRoom(roomName: String): Result<Room> =
        chatDataSource.createRoom(roomName)
            .map { it.toDomain() }
            .onSuccess { chatWarmCache.putRoom(it) }

    override suspend fun joinRoomByCode(inviteCode: String): Result<Room> =
        chatDataSource.joinRoomByCode(inviteCode)
            .map { it.toDomain() }
            .onSuccess { room ->
                chatWarmCache.putRoom(room)
                // Langsung hangatkan pesan terbaru room yang baru dimasuki
                chatDataSource.fetchRecentMessagesOnce(room.roomId)
                    .onSuccess { dtos ->
                        chatWarmCache.putMessages(room.roomId, dtos.map { it.toDomain() })
                    }
            }

    override fun observeRoom(roomId: String): Flow<Room?> =
        chatDataSource.observeRoom(roomId)
            .map { it?.toDomain() }
            .onEach { room -> if (room != null) chatWarmCache.putRoom(room) }
            .onStart {
                chatWarmCache.getRoom(roomId)?.let { emit(it) }
            }

    override fun observeUserRooms(userId: String): Flow<List<Room>> =
        chatDataSource.observeUserRooms(userId)
            .map { dtoList -> dtoList.map { it.toDomain() }.sortedByDescending { it.createdAt } }
            .onEach { rooms -> chatWarmCache.putRooms(rooms) }
            .onStart {
                chatWarmCache.getRooms()?.let { emit(it) }
            }

    override suspend fun setTypingStatus(roomId: String, isTyping: Boolean): Result<Unit> =
        chatDataSource.setTypingStatus(roomId, isTyping)

    override suspend fun updateRoomPhoto(roomId: String, photoUrl: String): Result<Unit> =
        chatDataSource.updateRoomPhoto(roomId, photoUrl)
            .onSuccess {
                chatWarmCache.getRoom(roomId)?.let { existing ->
                    chatWarmCache.putRoom(existing.copy(photoUrl = photoUrl))
                }
            }

    override suspend fun deleteRoom(roomId: String): Result<Unit> =
        chatDataSource.deleteRoom(roomId)
            .onSuccess {
                chatWarmCache.removeRoom(roomId)
            }

    override fun observeMessages(roomId: String): Flow<List<Message>> =
        chatDataSource.observeMessages(roomId)
            .map { dtoList -> dtoList.map { it.toDomain() } }
            .onEach { messages -> chatWarmCache.putMessages(roomId, messages) }
            .onStart {
                chatWarmCache.getMessages(roomId)?.let { emit(it) }
            }

    override suspend fun sendMessage(roomId: String, message: Message): Result<String> =
        chatDataSource.sendMessage(roomId, message.toDto())

    override suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> =
        chatDataSource.deleteMessage(roomId, messageId)
            .onSuccess {
                chatWarmCache.getMessages(roomId)?.let { existing ->
                    chatWarmCache.putMessages(roomId, existing.filterNot { it.messageId == messageId })
                }
            }

    override suspend fun deleteWhisperMessage(roomId: String, messageId: String): Result<Unit> =
        deleteMessage(roomId, messageId)

    override suspend fun markMessagesDelivered(
        roomId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> =
        chatDataSource.markMessagesDelivered(roomId, messageIds, userId)

    override suspend fun markMessagesRead(
        roomId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit> =
        chatDataSource.markMessagesRead(roomId, messageIds, receipt.toDto())

    override suspend fun getMessagesPage(
        roomId: String,
        pageSize: Long,
        lastVisibleTimestamp: Long?
    ): Result<List<Message>> =
        chatDataSource.getMessagesPage(roomId, pageSize, lastVisibleTimestamp).map { list ->
            list.map { it.toDomain() }
        }

    override fun getCachedRooms(): List<Room> = chatWarmCache.getRooms().orEmpty()

    override fun getCachedRoom(roomId: String): Room? = chatWarmCache.getRoom(roomId)

    override fun getCachedMessages(roomId: String): List<Message> =
        chatWarmCache.getMessages(roomId).orEmpty()

    override suspend fun syncAllUserChats(
        userId: String,
        cacheOnly: Boolean,
        onProgress: (SyncProgress) -> Unit
    ): Result<List<String>> = runCatching {
        onProgress(SyncProgress(step = SyncStep.LOADING_ROOMS, completedRooms = 0, totalRooms = 0))

        val rooms = chatDataSource.fetchUserRoomsOnce(userId = userId, cacheOnly = cacheOnly)
            .getOrThrow()
            .map { it.toDomain() }
            .sortedByDescending { it.createdAt }

        chatWarmCache.putRooms(rooms)

        if (rooms.isEmpty()) {
            onProgress(SyncProgress(step = SyncStep.READY, completedRooms = 0, totalRooms = 0))
            return@runCatching emptyList()
        }

        val total = rooms.size
        val completed = AtomicInteger(0)
        onProgress(
            SyncProgress(
                step = SyncStep.SYNCING_ROOMS,
                completedRooms = 0,
                totalRooms = total
            )
        )

        val semaphore = Semaphore(4)
        val imageUrls = coroutineScope {
            rooms.map { room ->
                async {
                    semaphore.withPermit {
                        val messages = chatDataSource.fetchRecentMessagesOnce(
                            roomId = room.roomId,
                            cacheOnly = cacheOnly
                        ).getOrDefault(emptyList()).map { it.toDomain() }

                        if (messages.isNotEmpty() || chatWarmCache.getMessages(room.roomId) == null) {
                            chatWarmCache.putMessages(room.roomId, messages)
                        }

                        if (!cacheOnly) {
                            val undeliveredIds = messages
                                .filter { msg ->
                                    msg.messageId.isNotBlank() &&
                                        msg.senderId != userId &&
                                        !msg.deliveredTo.contains(userId)
                                }
                                .map { it.messageId }
                            if (undeliveredIds.isNotEmpty()) {
                                chatDataSource.markMessagesDelivered(room.roomId, undeliveredIds, userId)
                            }
                        }

                        // Hangatkan juga feed kenangan terbaru ke Firestore disk cache + ChatWarmCache
                        val memories = memoryDataSource.fetchRecentMemoriesOnce(
                            roomId = room.roomId,
                            cacheOnly = cacheOnly
                        ).getOrDefault(emptyList()).map { it.toDomain() }

                        if (memories.isNotEmpty() || chatWarmCache.getMemories(room.roomId) == null) {
                            chatWarmCache.putMemories(room.roomId, memories)
                        }

                        val done = completed.incrementAndGet()
                        onProgress(
                            SyncProgress(
                                step = SyncStep.SYNCING_ROOMS,
                                completedRooms = done,
                                totalRooms = total
                            )
                        )

                        buildList {
                            if (room.photoUrl.isNotBlank()) add(room.photoUrl)
                            messages.takeLast(15).forEach { msg ->
                                if (msg.imageUrl.isNotBlank()) add(msg.imageUrl)
                                if (msg.senderPhotoUrl.isNotBlank()) add(msg.senderPhotoUrl)
                            }
                            memories.take(8).forEach { memory ->
                                if (memory.coverImageUrl.isNotBlank()) add(memory.coverImageUrl)
                            }
                        }
                    }
                }
            }.awaitAll().flatten().distinct().take(60)
        }

        onProgress(
            SyncProgress(
                step = SyncStep.ALL_READY,
                completedRooms = total,
                totalRooms = total
            )
        )
        imageUrls
    }

    override fun clearWarmCache() {
        chatWarmCache.clear()
    }
}
