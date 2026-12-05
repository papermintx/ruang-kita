package com.papermintx.ruangkita.core

import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.mapper.toDto
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.SyncProgress
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import com.papermintx.ruangkita.core.domain.repository.StorageRepository
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SendMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.UpdateRoomPhotoUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadDocumentUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChatDocumentUseCaseTest {

    private class FakeChatRepository : ChatRepository {
        var lastSentMessage: Message? = null
        var lastDeletedMessage: Pair<String, String>? = null
        var lastDeletedRoomId: String? = null
        var lastUpdatedRoomPhoto: Pair<String, String>? = null

        override suspend fun createRoom(roomName: String): Result<Room> =
            Result.success(Room(roomId = "room1", roomName = roomName))

        override suspend fun joinRoomByCode(inviteCode: String): Result<Room> =
            Result.success(Room(roomId = "room1", inviteCode = inviteCode))

        override suspend fun deleteRoom(roomId: String): Result<Unit> {
            lastDeletedRoomId = roomId
            return Result.success(Unit)
        }

        override fun observeRoom(roomId: String): Flow<Room?> = flowOf(null)
        override fun observeUserRooms(userId: String): Flow<List<Room>> = flowOf(emptyList())
        override suspend fun setTypingStatus(roomId: String, isTyping: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun updateRoomPhoto(roomId: String, photoUrl: String): Result<Unit> {
            lastUpdatedRoomPhoto = roomId to photoUrl
            return Result.success(Unit)
        }
        override fun observeMessages(roomId: String): Flow<List<Message>> = flowOf(emptyList())

        override suspend fun sendMessage(roomId: String, message: Message): Result<String> {
            lastSentMessage = message
            return Result.success("msg_1")
        }

        override suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> {
            lastDeletedMessage = roomId to messageId
            return Result.success(Unit)
        }

        override suspend fun deleteWhisperMessage(roomId: String, messageId: String): Result<Unit> =
            deleteMessage(roomId, messageId)

        override suspend fun markMessagesDelivered(
            roomId: String,
            messageIds: List<String>,
            userId: String
        ): Result<Unit> = Result.success(Unit)

        override suspend fun markMessagesRead(
            roomId: String,
            messageIds: List<String>,
            receipt: ReadReceipt
        ): Result<Unit> = Result.success(Unit)

        override suspend fun getMessagesPage(
            roomId: String,
            pageSize: Long,
            lastVisibleTimestamp: Long?
        ): Result<List<Message>> = Result.success(emptyList())

        override suspend fun syncAllUserChats(
            userId: String,
            cacheOnly: Boolean,
            onProgress: (SyncProgress) -> Unit
        ): Result<List<String>> = Result.success(emptyList())
    }

    private class FakeStorageRepository : StorageRepository {
        var uploadedDocName: String? = null

        override suspend fun uploadImage(
            file: File,
            folder: String,
            onProgress: (Float) -> Unit
        ): Result<String> =
            Result.success("https://res.cloudinary.com/demo/image.jpg")

        override suspend fun uploadImageBytes(
            bytes: ByteArray,
            fileName: String,
            folder: String,
            onProgress: (Float) -> Unit
        ): Result<String> =
            Result.success("https://res.cloudinary.com/demo/$fileName")

        override suspend fun uploadDocument(
            file: File,
            mimeType: String,
            folder: String,
            onProgress: (Float) -> Unit
        ): Result<String> =
            Result.success("https://res.cloudinary.com/demo/raw/${file.name}")

        override suspend fun uploadDocumentBytes(
            bytes: ByteArray,
            fileName: String,
            mimeType: String,
            folder: String,
            onProgress: (Float) -> Unit
        ): Result<String> {
            onProgress(1f)
            uploadedDocName = fileName
            return Result.success("https://res.cloudinary.com/demo/raw/$fileName")
        }
    }

    @Test
    fun sendMessage_documentWithoutUrl_failsValidation() = runBlocking {
        val useCase = SendMessageUseCase(FakeChatRepository())
        val result = useCase(
            roomId = "room1",
            message = Message(
                senderId = "user1",
                type = MessageType.DOCUMENT,
                documentUrl = "",
                documentName = "laporan.pdf"
            )
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun sendMessage_documentWithoutName_failsValidation() = runBlocking {
        val useCase = SendMessageUseCase(FakeChatRepository())
        val result = useCase(
            roomId = "room1",
            message = Message(
                senderId = "user1",
                type = MessageType.DOCUMENT,
                documentUrl = "https://example.com/file.pdf",
                documentName = ""
            )
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun sendMessage_validDocument_succeeds() = runBlocking {
        val repo = FakeChatRepository()
        val useCase = SendMessageUseCase(repo)
        val message = Message(
            senderId = "user1",
            type = MessageType.DOCUMENT,
            documentUrl = "https://example.com/file.pdf",
            documentName = "laporan.pdf",
            documentSize = 2048L,
            documentMimeType = "application/pdf"
        )
        val result = useCase(roomId = "room1", message = message)
        assertTrue(result.isSuccess)
        assertEquals("laporan.pdf", repo.lastSentMessage?.documentName)
    }

    @Test
    fun uploadDocument_emptyBytes_fails() = runBlocking {
        val useCase = UploadDocumentUseCase(FakeStorageRepository())
        val result = useCase(
            bytes = byteArrayOf(),
            fileName = "empty.pdf"
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun uploadDocument_exceedsMaxSize_fails() = runBlocking {
        val useCase = UploadDocumentUseCase(FakeStorageRepository())
        val oversized = ByteArray(UploadDocumentUseCase.MAX_DOCUMENT_SIZE_BYTES.toInt() + 1)
        val result = useCase(
            bytes = oversized,
            fileName = "huge.pdf"
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun uploadDocument_validBytes_succeeds() = runBlocking {
        val repo = FakeStorageRepository()
        val useCase = UploadDocumentUseCase(repo)
        val result = useCase(
            bytes = "hello pdf".toByteArray(),
            fileName = "notes.pdf",
            mimeType = "application/pdf"
        )
        assertTrue(result.isSuccess)
        assertEquals("notes.pdf", repo.uploadedDocName)
    }

    @Test
    fun messageMapper_preservesDocumentFields() {
        val original = Message(
            messageId = "m1",
            roomId = "r1",
            senderId = "u1",
            senderName = "Dika",
            content = "Ini file tugasnya",
            documentUrl = "https://res.cloudinary.com/demo/raw/upload/tugas.pdf",
            documentName = "tugas.pdf",
            documentSize = 102400L,
            documentMimeType = "application/pdf",
            type = MessageType.DOCUMENT,
            timestamp = 1700000000000L
        )
        val mapped = original.toDto().toDomain()
        assertEquals(original, mapped)
    }

    @Test
    fun updateRoomPhoto_blankUrl_fails() = runBlocking {
        val useCase = UpdateRoomPhotoUseCase(FakeChatRepository())
        val result = useCase(roomId = "room1", photoUrl = "   ")
        assertTrue(result.isFailure)
    }

    @Test
    fun updateRoomPhoto_validUrl_succeeds() = runBlocking {
        val repo = FakeChatRepository()
        val useCase = UpdateRoomPhotoUseCase(repo)
        val result = useCase(roomId = "room1", photoUrl = "https://res.cloudinary.com/demo/room.jpg")
        assertTrue(result.isSuccess)
        assertEquals("room1" to "https://res.cloudinary.com/demo/room.jpg", repo.lastUpdatedRoomPhoto)
    }

    @Test
    fun roomMapper_preservesPhotoUrl() {
        val room = Room(
            roomId = "r1",
            roomName = "Circle",
            photoUrl = "https://res.cloudinary.com/demo/room.jpg",
            inviteCode = "AB12CD",
            createdBy = "u1",
            members = listOf("u1"),
            createdAt = 1700000000000L
        )
        assertEquals(room, room.toDto().toDomain())
    }

    @Test
    fun messageMapper_preservesReadReceiptsAndDeliveredTo() {
        val receipt = ReadReceipt(
            userId = "u2",
            userName = "Budi",
            userPhotoUrl = "https://example.com/budi.jpg",
            readAt = 1700000005000L
        )
        val message = Message(
            messageId = "m2",
            roomId = "r1",
            senderId = "u1",
            content = "Halo",
            type = MessageType.TEXT,
            timestamp = 1700000000000L,
            isRead = true,
            deliveredTo = listOf("u2"),
            readBy = mapOf("u2" to receipt)
        )
        assertEquals(message, message.toDto().toDomain())
        assertEquals(1, message.readersExcludingSender().size)
        assertTrue(message.isDeliveredToOthers())
    }

    @Test
    fun deleteMessageUseCase_validIds_succeeds() = runBlocking {
        val repo = FakeChatRepository()
        val useCase = DeleteMessageUseCase(repo)
        val result = useCase(roomId = "room1", messageId = "msg1")
        assertTrue(result.isSuccess)
        assertEquals("room1" to "msg1", repo.lastDeletedMessage)
    }

    @Test
    fun deleteRoomUseCase_validId_succeeds() = runBlocking {
        val repo = FakeChatRepository()
        val useCase = DeleteRoomUseCase(repo)
        val result = useCase(roomId = "room1")
        assertTrue(result.isSuccess)
        assertEquals("room1", repo.lastDeletedRoomId)
    }

    @Test
    fun deleteRoomUseCase_blankId_fails() = runBlocking {
        val useCase = DeleteRoomUseCase(FakeChatRepository())
        val result = useCase(roomId = "   ")
        assertTrue(result.isFailure)
    }
}
