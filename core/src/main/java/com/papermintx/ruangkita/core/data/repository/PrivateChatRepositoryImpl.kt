package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.cache.ChatWarmCache
import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.mapper.toDto
import com.papermintx.ruangkita.core.data.source.remote.FirestorePrivateChatDataSource
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject

class PrivateChatRepositoryImpl @Inject constructor(
    private val privateChatDataSource: FirestorePrivateChatDataSource,
    private val chatWarmCache: ChatWarmCache
) : PrivateChatRepository {

    override suspend fun startOrOpenPrivateChat(
        currentUser: User,
        partner: User
    ): Result<PrivateChat> =
        privateChatDataSource.startOrOpenPrivateChat(currentUser, partner)
            .map { it.toDomain() }
            .onSuccess { chat ->
                chatWarmCache.putPrivateChat(chat)
                privateChatDataSource.fetchRecentPrivateMessagesOnce(chat.chatId)
                    .onSuccess { dtos ->
                        chatWarmCache.putPrivateMessages(chat.chatId, dtos.map { it.toDomain() })
                    }
            }

    override suspend fun deletePrivateChat(chatId: String): Result<Unit> =
        privateChatDataSource.deletePrivateChat(chatId)
            .onSuccess { chatWarmCache.removePrivateChat(chatId) }

    override fun observePrivateChat(chatId: String): Flow<PrivateChat?> =
        privateChatDataSource.observePrivateChat(chatId)
            .map { it?.toDomain() }
            .onEach { chat -> if (chat != null) chatWarmCache.putPrivateChat(chat) }
            .onStart { chatWarmCache.getPrivateChat(chatId)?.let { emit(it) } }

    override fun observePrivateChats(userId: String): Flow<List<PrivateChat>> =
        privateChatDataSource.observePrivateChats(userId)
            .map { list -> list.map { it.toDomain() }.sortedByDescending { it.latestSortTimestamp() } }
            .onEach { chats -> chatWarmCache.putPrivateChats(chats) }
            .onStart { chatWarmCache.getPrivateChats()?.let { emit(it) } }

    override suspend fun setTypingStatus(chatId: String, isTyping: Boolean): Result<Unit> =
        privateChatDataSource.setTypingStatus(chatId, isTyping)

    override fun observeMessages(chatId: String): Flow<List<Message>> =
        privateChatDataSource.observeMessages(chatId)
            .map { list -> list.map { it.toDomain() } }
            .onEach { messages -> chatWarmCache.putPrivateMessages(chatId, messages) }
            .onStart { chatWarmCache.getPrivateMessages(chatId)?.let { emit(it) } }

    override suspend fun sendMessage(chatId: String, message: Message): Result<String> =
        privateChatDataSource.sendMessage(chatId, message.toDto())

    override suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> =
        privateChatDataSource.deleteMessage(chatId, messageId)
            .onSuccess {
                chatWarmCache.getPrivateMessages(chatId)?.let { existing ->
                    chatWarmCache.putPrivateMessages(chatId, existing.filterNot { it.messageId == messageId })
                }
            }

    override suspend fun markMessagesDelivered(
        chatId: String,
        messageIds: List<String>,
        userId: String
    ): Result<Unit> = privateChatDataSource.markMessagesDelivered(chatId, messageIds, userId)

    override suspend fun markMessagesRead(
        chatId: String,
        messageIds: List<String>,
        receipt: ReadReceipt
    ): Result<Unit> = privateChatDataSource.markMessagesRead(chatId, messageIds, receipt.toDto())

    override suspend fun getMessagesPage(
        chatId: String,
        pageSize: Long,
        lastVisibleTimestamp: Long?
    ): Result<List<Message>> =
        privateChatDataSource.getMessagesPage(chatId, pageSize, lastVisibleTimestamp)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun syncPrivateChats(
        userId: String,
        cacheOnly: Boolean
    ): Result<List<String>> = runCatching {
        val chats = privateChatDataSource.fetchPrivateChatsOnce(userId = userId, cacheOnly = cacheOnly)
            .getOrThrow()
            .map { it.toDomain() }
            .sortedByDescending { it.latestSortTimestamp() }

        chatWarmCache.putPrivateChats(chats)
        if (chats.isEmpty()) return@runCatching emptyList()

        val semaphore = Semaphore(4)
        coroutineScope {
            chats.map { chat ->
                async {
                    semaphore.withPermit {
                        val messages = privateChatDataSource.fetchRecentPrivateMessagesOnce(
                            chatId = chat.chatId,
                            cacheOnly = cacheOnly
                        ).getOrDefault(emptyList()).map { it.toDomain() }

                        if (messages.isNotEmpty() || chatWarmCache.getPrivateMessages(chat.chatId) == null) {
                            chatWarmCache.putPrivateMessages(chat.chatId, messages)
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
                                privateChatDataSource.markMessagesDelivered(chat.chatId, undeliveredIds, userId)
                            }
                        }

                        buildList {
                            val partnerPhoto = chat.partnerPhotoUrl(userId)
                            if (partnerPhoto.isNotBlank()) add(partnerPhoto)
                            messages.takeLast(15).forEach { msg ->
                                if (msg.imageUrl.isNotBlank()) add(msg.imageUrl)
                            }
                        }
                    }
                }
            }.awaitAll().flatten().distinct().take(40)
        }
    }

    override fun getCachedPrivateChats(): List<PrivateChat> = chatWarmCache.getPrivateChats().orEmpty()

    override fun getCachedPrivateChat(chatId: String): PrivateChat? = chatWarmCache.getPrivateChat(chatId)

    override fun getCachedPrivateMessages(chatId: String): List<Message> =
        chatWarmCache.getPrivateMessages(chatId).orEmpty()
}
