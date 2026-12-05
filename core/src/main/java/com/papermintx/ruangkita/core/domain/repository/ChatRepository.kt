package com.papermintx.ruangkita.core.domain.repository

import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.SyncProgress
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun createRoom(roomName: String): Result<Room>
    suspend fun joinRoomByCode(inviteCode: String): Result<Room>
    suspend fun deleteRoom(roomId: String): Result<Unit>
    fun observeRoom(roomId: String): Flow<Room?>
    fun observeUserRooms(userId: String): Flow<List<Room>>
    suspend fun setTypingStatus(roomId: String, isTyping: Boolean): Result<Unit>
    suspend fun updateRoomPhoto(roomId: String, photoUrl: String): Result<Unit>
    fun observeMessages(roomId: String): Flow<List<Message>>
    suspend fun sendMessage(roomId: String, message: Message): Result<String>
    suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit>
    suspend fun deleteWhisperMessage(roomId: String, messageId: String): Result<Unit>
    suspend fun markMessagesDelivered(
        roomId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit>
    suspend fun markMessagesRead(
        roomId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit>
    suspend fun getMessagesPage(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<Message>>

    fun getCachedRooms(): List<Room> = emptyList()
    fun getCachedRoom(roomId: String): Room? = null
    fun getCachedMessages(roomId: String): List<Message> = emptyList()

    suspend fun syncAllUserChats(
        userId: String,
        cacheOnly: Boolean = false,
        onProgress: (SyncProgress) -> Unit = {}
    ): Result<List<String>>

    fun clearWarmCache() {}
}
