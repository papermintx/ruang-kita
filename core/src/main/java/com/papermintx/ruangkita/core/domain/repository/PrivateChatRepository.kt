package com.papermintx.ruangkita.core.domain.repository

import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.User
import kotlinx.coroutines.flow.Flow

interface PrivateChatRepository {
    suspend fun startOrOpenPrivateChat(currentUser: User, partner: User): Result<PrivateChat>
    suspend fun deletePrivateChat(chatId: String): Result<Unit>
    fun observePrivateChat(chatId: String): Flow<PrivateChat?>
    fun observePrivateChats(userId: String): Flow<List<PrivateChat>>
    suspend fun setTypingStatus(chatId: String, isTyping: Boolean): Result<Unit>
    fun observeMessages(chatId: String): Flow<List<Message>>
    suspend fun sendMessage(chatId: String, message: Message): Result<String>
    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit>
    suspend fun markMessagesDelivered(
        chatId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit>
    suspend fun markMessagesRead(
        chatId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit>
    suspend fun getMessagesPage(
        chatId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<Message>>
    suspend fun syncPrivateChats(userId: String, cacheOnly: Boolean = false): Result<List<String>>

    fun getCachedPrivateChats(): List<PrivateChat> = emptyList()
    fun getCachedPrivateChat(chatId: String): PrivateChat? = null
    fun getCachedPrivateMessages(chatId: String): List<Message> = emptyList()
}
