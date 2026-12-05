package com.papermintx.ruangkita.core.data.cache

import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.Room
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cache in-memory ringan untuk menyajikan daftar room dan pesan terbaru secara instan (0 ms)
 * sebelum listener real-time Firestore selesai melakukan emit pertama.
 */
@Singleton
class ChatWarmCache @Inject constructor() {

    @Volatile
    private var cachedRooms: List<Room>? = null

    @Volatile
    private var cachedPrivateChats: List<PrivateChat>? = null

    private val roomsById = ConcurrentHashMap<String, Room>()
    private val messagesByRoomId = ConcurrentHashMap<String, List<Message>>()
    private val memoriesByRoomId = ConcurrentHashMap<String, List<Memory>>()
    private val privateChatsById = ConcurrentHashMap<String, PrivateChat>()
    private val messagesByPrivateChatId = ConcurrentHashMap<String, List<Message>>()

    fun getRooms(): List<Room>? = cachedRooms

    fun putRooms(rooms: List<Room>) {
        cachedRooms = rooms
        rooms.forEach { room ->
            roomsById[room.roomId] = room
        }
    }

    fun getRoom(roomId: String): Room? = roomsById[roomId]

    fun putRoom(room: Room) {
        roomsById[room.roomId] = room
        val current = cachedRooms ?: return
        cachedRooms = (listOf(room) + current.filterNot { it.roomId == room.roomId })
            .sortedByDescending { it.createdAt }
    }

    fun getMessages(roomId: String): List<Message>? = messagesByRoomId[roomId]

    fun putMessages(roomId: String, messages: List<Message>) {
        messagesByRoomId[roomId] = messages
    }

    fun removeRoom(roomId: String) {
        roomsById.remove(roomId)
        messagesByRoomId.remove(roomId)
        memoriesByRoomId.remove(roomId)
        cachedRooms = cachedRooms?.filterNot { it.roomId == roomId }
    }

    fun getMemories(roomId: String): List<Memory>? = memoriesByRoomId[roomId]

    fun putMemories(roomId: String, memories: List<Memory>) {
        memoriesByRoomId[roomId] = memories
    }

    fun getPrivateChats(): List<PrivateChat>? = cachedPrivateChats

    fun putPrivateChats(chats: List<PrivateChat>) {
        cachedPrivateChats = chats
        chats.forEach { chat ->
            privateChatsById[chat.chatId] = chat
        }
    }

    fun getPrivateChat(chatId: String): PrivateChat? = privateChatsById[chatId]

    fun putPrivateChat(chat: PrivateChat) {
        privateChatsById[chat.chatId] = chat
        val current = cachedPrivateChats ?: return
        cachedPrivateChats = (listOf(chat) + current.filterNot { it.chatId == chat.chatId })
            .sortedByDescending { it.latestSortTimestamp() }
    }

    fun getPrivateMessages(chatId: String): List<Message>? = messagesByPrivateChatId[chatId]

    fun putPrivateMessages(chatId: String, messages: List<Message>) {
        messagesByPrivateChatId[chatId] = messages
    }

    fun removePrivateChat(chatId: String) {
        privateChatsById.remove(chatId)
        messagesByPrivateChatId.remove(chatId)
        cachedPrivateChats = cachedPrivateChats?.filterNot { it.chatId == chatId }
    }

    fun clear() {
        cachedRooms = null
        cachedPrivateChats = null
        roomsById.clear()
        messagesByRoomId.clear()
        memoriesByRoomId.clear()
        privateChatsById.clear()
        messagesByPrivateChatId.clear()
    }
}
