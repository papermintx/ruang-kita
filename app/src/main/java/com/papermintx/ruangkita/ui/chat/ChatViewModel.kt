package com.papermintx.ruangkita.ui.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.model.UserPresence
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteWhisperMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.GetMessagesPageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.MarkMessagesDeliveredUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.MarkMessagesReadUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveMessagesUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SendMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SetTypingStatusUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.UpdateRoomPhotoUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.ObserveUserPresenceUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.SetUserOnlineUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadDocumentUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadImageUseCase
import com.papermintx.ruangkita.navigation.Screen
import com.papermintx.ruangkita.ui.common.AppLanguageManager
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

enum class ChatComposerMode {
    TEXT,
    WHISPER,
    CAPSULE
}

sealed interface PendingAttachment {
    data class Image(
        val uri: Uri,
        val bytes: ByteArray,
        val fileName: String
    ) : PendingAttachment

    data class Document(
        val document: PickedDocument
    ) : PendingAttachment
}

enum class OutgoingStatus {
    UPLOADING,
    SENDING_TO_SERVER,
    FAILED
}

data class PendingOutgoingMessage(
    val localId: String,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val senderPhotoUrl: String,
    val content: String,
    val type: MessageType,
    val localImageUri: Uri? = null,
    val imageBytes: ByteArray? = null,
    val fileName: String = "",
    val document: PickedDocument? = null,
    val unlockAt: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val progress: Float = 0f,
    val status: OutgoingStatus = OutgoingStatus.UPLOADING,
    val uploadedRemoteUrl: String? = null,
    val errorMessage: UiText? = null
)

data class ChatUiState(
    val roomId: String = "",
    val roomName: String = "",
    val room: Room? = null,
    val currentUserId: String = "",
    val currentUser: User? = null,
    val messages: List<Message> = emptyList(),
    val pendingOutgoingMessages: List<PendingOutgoingMessage> = emptyList(),
    val memberPresences: Map<String, UserPresence> = emptyMap(),
    val onlineMemberCount: Int = 0,
    val knownSenderNames: Map<String, String> = emptyMap(),
    val typingDisplayText: UiText? = null,
    val inputText: String = "",
    val composerMode: ChatComposerMode = ChatComposerMode.TEXT,
    val capsuleUnlockAt: Long = 0L,
    val pendingAttachment: PendingAttachment? = null,
    val isSending: Boolean = false,
    val isUpdatingRoomPhoto: Boolean = false,
    val isDeletingRoom: Boolean = false,
    val wallpaper: ChatWallpaper = ChatWallpaper.Default,
    val isLoadingOlder: Boolean = false,
    val hasMoreOlderMessages: Boolean = true,
    val openingDocumentMessageId: String? = null,
    val activeWhisperMessageId: String? = null,
    val whisperRemainingSeconds: Int = 0,
    val permissionDeniedBanner: Boolean = false,
    val snackbarMessage: UiText? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val observeRoomUseCase: ObserveRoomUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val getMessagesPageUseCase: GetMessagesPageUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val setTypingStatusUseCase: SetTypingStatusUseCase,
    private val updateRoomPhotoUseCase: UpdateRoomPhotoUseCase,
    private val syncUserChatsUseCase: SyncUserChatsUseCase,
    private val deleteMessageUseCase: DeleteMessageUseCase,
    private val deleteRoomUseCase: DeleteRoomUseCase,
    private val deleteWhisperMessageUseCase: DeleteWhisperMessageUseCase,
    private val markMessagesDeliveredUseCase: MarkMessagesDeliveredUseCase,
    private val markMessagesReadUseCase: MarkMessagesReadUseCase,
    private val observeUserPresenceUseCase: ObserveUserPresenceUseCase,
    private val setUserOnlineUseCase: SetUserOnlineUseCase,
    private val uploadImageUseCase: UploadImageUseCase,
    private val uploadDocumentUseCase: UploadDocumentUseCase,
    private val wallpaperPreferences: ChatWallpaperPreferences
) : ViewModel() {

    private val roomId: String = savedStateHandle.get<String>(Screen.Chat.ARG_ROOM_ID).orEmpty()
    private val initialRoomName: String = savedStateHandle.get<String>(Screen.Chat.ARG_ROOM_NAME).orEmpty()
    private val currentUid: String = getCurrentUserIdUseCase().orEmpty()

    private val cachedRoom = syncUserChatsUseCase.getCachedRoom(roomId)
    private val cachedMessages = syncUserChatsUseCase.getCachedMessages(roomId)
    private val initialKnownNames = buildMap {
        cachedMessages.forEach { msg ->
            if (msg.senderId.isNotBlank() && msg.senderName.isNotBlank()) {
                put(msg.senderId, msg.senderName)
            }
        }
    }

    private val _uiState = MutableStateFlow(
        ChatUiState(
            roomId = roomId,
            roomName = cachedRoom?.roomName?.ifBlank { initialRoomName } ?: initialRoomName,
            room = cachedRoom,
            currentUserId = currentUid,
            messages = cachedMessages,
            knownSenderNames = initialKnownNames,
            typingDisplayText = buildTypingText(cachedRoom, initialKnownNames),
            capsuleUnlockAt = System.currentTimeMillis() + 3_600_000L,
            wallpaper = wallpaperPreferences.getWallpaper(currentUid, roomId)
        )
    )
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val roomFlow = MutableStateFlow(cachedRoom)
    private val currentUserFlow = MutableStateFlow<User?>(null)
    private val isChatActiveFlow = MutableStateFlow(false)
    private val pagedOlderMessages = MutableStateFlow<List<Message>>(emptyList())

    private val attemptedDeliveredIds = mutableSetOf<String>()
    private val attemptedReadIds = mutableSetOf<String>()

    private var typingTimeoutJob: Job? = null
    private var whisperCountdownJob: Job? = null
    private var isCurrentlyTyping: Boolean = false

    init {
        observeCurrentUser()
        observeRoomDetails()
        observeRoomMessages()
        observeMembersPresence()
        observeReadAndDeliveryReceipts()
    }

    fun setChatActive(active: Boolean) {
        isChatActiveFlow.value = active
    }

    private fun observeCurrentUser() {
        if (currentUid.isBlank()) return
        viewModelScope.launch {
            observeUserProfileUseCase(currentUid)
                .catch { /* Abaikan error profil sementara */ }
                .collect { user ->
                    currentUserFlow.value = user
                    _uiState.update { state ->
                        val updatedNames = state.knownSenderNames.toMutableMap()
                        if (user != null && user.displayName.isNotBlank()) {
                            updatedNames[user.uid] = user.displayName
                        }
                        state.copy(
                            currentUser = user,
                            knownSenderNames = updatedNames
                        )
                    }
                }
        }
    }

    private fun observeRoomDetails() {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            observeRoomUseCase(roomId)
                .catch { error ->
                    if (isFirestorePermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    } else {
                        _uiState.update {
                            it.copy(snackbarMessage = formatFirestoreError(error, R.string.error_load_room_detail))
                        }
                    }
                }
                .collect { room ->
                    roomFlow.value = room
                    _uiState.update { state ->
                        val resolvedName = room?.roomName?.takeIf { it.isNotBlank() } ?: state.roomName
                        state.copy(
                            room = room,
                            roomName = resolvedName,
                            permissionDeniedBanner = false,
                            typingDisplayText = buildTypingText(room, state.knownSenderNames)
                        )
                    }
                }
        }
    }

    private fun observeRoomMessages() {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            combine(
                observeMessagesUseCase(roomId).catch { error ->
                    if (isFirestorePermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    } else {
                        _uiState.update {
                            it.copy(snackbarMessage = formatFirestoreError(error, R.string.error_load_messages))
                        }
                    }
                    emit(emptyList())
                },
                pagedOlderMessages
            ) { liveMessages, olderMessages ->
                (olderMessages + liveMessages)
                    .distinctBy { it.messageId.ifBlank { "${it.senderId}_${it.timestamp}_${it.content}" } }
                    .sortedBy { it.timestamp }
            }.collect { mergedMessages ->
                _uiState.update { state ->
                    val updatedNames = state.knownSenderNames.toMutableMap()
                    mergedMessages.forEach { msg ->
                        if (msg.senderId.isNotBlank() && msg.senderName.isNotBlank()) {
                            updatedNames[msg.senderId] = msg.senderName
                        }
                    }
                    state.currentUser?.let { me ->
                        if (me.displayName.isNotBlank()) {
                            updatedNames[me.uid] = me.displayName
                        }
                    }
                    state.copy(
                        messages = mergedMessages,
                        knownSenderNames = updatedNames,
                        typingDisplayText = buildTypingText(state.room, updatedNames)
                    )
                }
            }
        }
    }

    private fun observeReadAndDeliveryReceipts() {
        if (roomId.isBlank() || currentUid.isBlank()) return
        viewModelScope.launch {
            combine(
                _uiState.map { it.messages }.distinctUntilChanged(),
                currentUserFlow,
                isChatActiveFlow
            ) { messages, user, isActive ->
                Triple(messages, user, isActive)
            }.collect { (messages, user, isActive) ->
                if (messages.isEmpty()) return@collect
                val now = System.currentTimeMillis()

                // 1. Tandai terkirim (delivered_to) untuk semua pesan orang lain yang masuk
                val undeliveredIds = messages.mapNotNull { msg ->
                    val id = msg.messageId
                    if (id.isNotBlank() &&
                        msg.senderId != currentUid &&
                        !msg.deliveredTo.contains(currentUid) &&
                        attemptedDeliveredIds.add(id)
                    ) id else null
                }
                if (undeliveredIds.isNotEmpty() && !isActive) {
                    launch {
                        markMessagesDeliveredUseCase(roomId, undeliveredIds, currentUid)
                    }
                }

                // 2. Tandai dibaca (read_by + delivered_to + is_read) jika user sedang membuka chat
                if (isActive && user != null) {
                    val unreadIds = messages.mapNotNull { msg ->
                        val id = msg.messageId
                        val isReadableType = when (msg.type) {
                            MessageType.WHISPER -> false // Whisper ditandai terbaca saat diketuk penerima
                            MessageType.CAPSULE -> now >= msg.unlockAt
                            else -> true
                        }
                        if (id.isNotBlank() &&
                            isReadableType &&
                            msg.senderId != currentUid &&
                            !msg.readBy.containsKey(currentUid) &&
                            attemptedReadIds.add(id)
                        ) id else null
                    }
                    if (unreadIds.isNotEmpty()) {
                        val receipt = ReadReceipt(
                            userId = currentUid,
                            userName = user.displayName.ifBlank {
                                AppLanguageManager.wrapContext(appContext).getString(R.string.label_member)
                            },
                            userPhotoUrl = user.photoUrl,
                            readAt = now
                        )
                        launch {
                            markMessagesReadUseCase(roomId, unreadIds, receipt)
                        }
                    }
                }
            }
        }
    }

    private fun observeMembersPresence() {
        viewModelScope.launch {
            roomFlow
                .map { room -> room?.members?.filter { it != currentUid }.orEmpty().sorted() }
                .distinctUntilChanged()
                .flatMapLatest { otherMemberIds ->
                    if (otherMemberIds.isEmpty()) {
                        flowOf(emptyMap())
                    } else {
                        val presenceFlows = otherMemberIds.map { memberId ->
                            observeUserPresenceUseCase(memberId)
                                .catch { emit(UserPresence(userId = memberId, isOnline = false)) }
                        }
                        combine(presenceFlows) { presences ->
                            presences.associateBy { it.userId }
                        }
                    }
                }
                .collect { presenceMap ->
                    _uiState.update { state ->
                        state.copy(
                            memberPresences = presenceMap,
                            onlineMemberCount = presenceMap.values.count { it.isOnline }
                        )
                    }
                }
        }
    }

    private fun buildTypingText(room: Room?, knownNames: Map<String, String>): UiText? {
        val othersTyping = room?.typingUsers?.filter { it != currentUid }.orEmpty()
        if (othersTyping.isEmpty()) return null
        return if (othersTyping.size == 1) {
            val nameArg: Any = knownNames[othersTyping.first()]?.takeIf { it.isNotBlank() }
                ?: UiText.StringResource(R.string.label_friend)
            UiText.StringResource(R.string.status_user_typing, nameArg)
        } else {
            UiText.StringResource(R.string.status_many_typing, othersTyping.size)
        }
    }

    fun setOnline() {
        if (currentUid.isBlank()) return
        viewModelScope.launch {
            runCatching { setUserOnlineUseCase(currentUid) }
        }
    }

    fun onInputTextChanged(newText: String) {
        _uiState.update { it.copy(inputText = newText) }
        if (roomId.isBlank()) return

        typingTimeoutJob?.cancel()
        if (newText.isNotBlank()) {
            if (!isCurrentlyTyping) {
                isCurrentlyTyping = true
                viewModelScope.launch { setTypingStatusUseCase(roomId, true) }
            }
            typingTimeoutJob = viewModelScope.launch {
                delay(2_500L)
                if (isCurrentlyTyping) {
                    isCurrentlyTyping = false
                    setTypingStatusUseCase(roomId, false)
                }
            }
        } else {
            stopTyping()
        }
    }

    fun stopTyping() {
        typingTimeoutJob?.cancel()
        if (isCurrentlyTyping && roomId.isNotBlank()) {
            isCurrentlyTyping = false
            viewModelScope.launch {
                setTypingStatusUseCase(roomId, false)
            }
        }
    }

    fun selectComposerMode(mode: ChatComposerMode) {
        _uiState.update { state ->
            val nextUnlockAt = if (mode == ChatComposerMode.CAPSULE &&
                state.capsuleUnlockAt <= System.currentTimeMillis()
            ) {
                System.currentTimeMillis() + 3_600_000L
            } else {
                state.capsuleUnlockAt
            }
            // Dokumen selalu dikirim sebagai tipe DOCUMENT, jadi bersihkan lampiran dokumen jika pindah ke Whisper/Capsule
            val adjustedAttachment = if (mode != ChatComposerMode.TEXT &&
                state.pendingAttachment is PendingAttachment.Document
            ) {
                null
            } else {
                state.pendingAttachment
            }
            state.copy(
                composerMode = mode,
                capsuleUnlockAt = nextUnlockAt,
                pendingAttachment = adjustedAttachment
            )
        }
    }

    fun setCapsuleUnlockAt(epochMillis: Long) {
        _uiState.update {
            it.copy(
                composerMode = ChatComposerMode.CAPSULE,
                capsuleUnlockAt = epochMillis
            )
        }
    }

    fun attachImage(uri: Uri, bytes: ByteArray, fileName: String) {
        if (bytes.isEmpty()) {
            showSnackbar(UiText.StringResource(R.string.error_read_selected_image))
            return
        }
        _uiState.update { state ->
            val mode = if (state.composerMode == ChatComposerMode.WHISPER) {
                ChatComposerMode.TEXT
            } else {
                state.composerMode
            }
            state.copy(
                composerMode = mode,
                pendingAttachment = PendingAttachment.Image(
                    uri = uri,
                    bytes = bytes,
                    fileName = fileName
                )
            )
        }
    }

    fun attachDocument(document: PickedDocument) {
        if (document.bytes.isEmpty()) {
            showSnackbar(UiText.StringResource(R.string.error_document_empty_or_unreadable))
            return
        }
        if (document.sizeBytes > UploadDocumentUseCase.MAX_DOCUMENT_SIZE_BYTES) {
            showSnackbar(UiText.StringResource(R.string.error_document_max_size))
            return
        }
        _uiState.update {
            it.copy(
                composerMode = ChatComposerMode.TEXT,
                pendingAttachment = PendingAttachment.Document(document)
            )
        }
    }

    fun clearAttachment() {
        _uiState.update { it.copy(pendingAttachment = null) }
    }

    fun sendMessage() {
        val state = _uiState.value
        if (roomId.isBlank() || currentUid.isBlank()) return

        val text = state.inputText.trim()
        val attachment = state.pendingAttachment
        val mode = state.composerMode

        if (attachment == null && text.isBlank()) return

        if (mode == ChatComposerMode.CAPSULE && state.capsuleUnlockAt <= System.currentTimeMillis()) {
            showSnackbar(UiText.StringResource(R.string.error_capsule_unlock_past))
            return
        }

        val fallbackSenderName = AppLanguageManager.wrapContext(appContext)
            .getString(R.string.label_ruangkita_user)
        val senderName = state.currentUser?.displayName?.ifBlank { fallbackSenderName }
            ?: fallbackSenderName
        val senderPhotoUrl = state.currentUser?.photoUrl.orEmpty()

        if (attachment != null) {
            stopTyping()
            val localId = UUID.randomUUID().toString()
            val pendingItem = when (attachment) {
                is PendingAttachment.Image -> PendingOutgoingMessage(
                    localId = localId,
                    roomId = roomId,
                    senderId = currentUid,
                    senderName = senderName,
                    senderPhotoUrl = senderPhotoUrl,
                    content = text,
                    type = if (mode == ChatComposerMode.CAPSULE) MessageType.CAPSULE else MessageType.IMAGE,
                    localImageUri = attachment.uri,
                    imageBytes = attachment.bytes,
                    fileName = attachment.fileName,
                    unlockAt = if (mode == ChatComposerMode.CAPSULE) state.capsuleUnlockAt else 0L
                )

                is PendingAttachment.Document -> PendingOutgoingMessage(
                    localId = localId,
                    roomId = roomId,
                    senderId = currentUid,
                    senderName = senderName,
                    senderPhotoUrl = senderPhotoUrl,
                    content = text,
                    type = MessageType.DOCUMENT,
                    document = attachment.document
                )
            }

            _uiState.update {
                it.copy(
                    inputText = "",
                    pendingAttachment = null,
                    composerMode = ChatComposerMode.TEXT,
                    pendingOutgoingMessages = it.pendingOutgoingMessages + pendingItem
                )
            }
            executeOutgoingMediaUpload(localId)
            return
        }

        // Kosongkan input secara optimis agar user bisa langsung mengetik tanpa keyboard tertutup
        _uiState.update {
            it.copy(
                inputText = "",
                composerMode = ChatComposerMode.TEXT
            )
        }
        stopTyping()

        val messageType = when (mode) {
            ChatComposerMode.TEXT -> MessageType.TEXT
            ChatComposerMode.WHISPER -> MessageType.WHISPER
            ChatComposerMode.CAPSULE -> MessageType.CAPSULE
        }
        val message = Message(
            roomId = roomId,
            senderId = currentUid,
            senderName = senderName,
            senderPhotoUrl = senderPhotoUrl,
            content = text,
            type = messageType,
            timestamp = System.currentTimeMillis(),
            unlockAt = if (messageType == MessageType.CAPSULE) state.capsuleUnlockAt else 0L
        )

        viewModelScope.launch {
            sendMessageUseCase(roomId, message)
                .onFailure { error ->
                    _uiState.update { current ->
                        current.copy(
                            inputText = if (current.inputText.isBlank()) text else current.inputText,
                            permissionDeniedBanner = current.permissionDeniedBanner || isFirestorePermissionDenied(error),
                            snackbarMessage = formatFirestoreError(error, R.string.error_send_message)
                        )
                    }
                }
        }
    }

    fun retryPendingMessage(localId: String) {
        val exists = _uiState.value.pendingOutgoingMessages.any { it.localId == localId }
        if (exists) {
            executeOutgoingMediaUpload(localId)
        }
    }

    fun removePendingMessage(localId: String) {
        _uiState.update { state ->
            state.copy(
                pendingOutgoingMessages = state.pendingOutgoingMessages.filterNot { it.localId == localId }
            )
        }
    }

    private fun updatePendingItem(
        localId: String,
        transform: (PendingOutgoingMessage) -> PendingOutgoingMessage
    ) {
        _uiState.update { state ->
            state.copy(
                pendingOutgoingMessages = state.pendingOutgoingMessages.map { item ->
                    if (item.localId == localId) transform(item) else item
                }
            )
        }
    }

    private fun executeOutgoingMediaUpload(localId: String) {
        viewModelScope.launch {
            val initialItem = _uiState.value.pendingOutgoingMessages
                .firstOrNull { it.localId == localId } ?: return@launch

            var remoteUrl = initialItem.uploadedRemoteUrl

            if (remoteUrl.isNullOrBlank()) {
                updatePendingItem(localId) {
                    it.copy(
                        status = OutgoingStatus.UPLOADING,
                        progress = 0f,
                        errorMessage = null
                    )
                }

                val uploadResult: Result<String> = when {
                    initialItem.document != null -> {
                        val doc = initialItem.document
                        uploadDocumentUseCase(
                            bytes = doc.bytes,
                            fileName = doc.fileName,
                            mimeType = doc.mimeType,
                            folder = "ruangkita/documents",
                            onProgress = { progress ->
                                updatePendingItem(localId) { it.copy(progress = progress) }
                            }
                        )
                    }

                    initialItem.imageBytes != null -> {
                        uploadImageUseCase(
                            bytes = initialItem.imageBytes,
                            fileName = initialItem.fileName.ifBlank { "chat_${System.currentTimeMillis()}.jpg" },
                            folder = "ruangkita/chats",
                            onProgress = { progress ->
                                updatePendingItem(localId) { it.copy(progress = progress) }
                            }
                        )
                    }

                    else -> Result.failure(
                        com.papermintx.ruangkita.ui.common.LocalizedAppException(R.string.error_attachment_not_found)
                    )
                }

                val uploaded = uploadResult.getOrElse { error ->
                    val errText = formatFirestoreError(error, R.string.error_upload_server)
                    updatePendingItem(localId) {
                        it.copy(
                            status = OutgoingStatus.FAILED,
                            errorMessage = errText
                        )
                    }
                    showSnackbar(errText)
                    return@launch
                }
                remoteUrl = uploaded
            }

            updatePendingItem(localId) {
                it.copy(
                    uploadedRemoteUrl = remoteUrl,
                    progress = 1f,
                    status = OutgoingStatus.SENDING_TO_SERVER,
                    errorMessage = null
                )
            }

            val message = if (initialItem.document != null) {
                Message(
                    roomId = initialItem.roomId,
                    senderId = initialItem.senderId,
                    senderName = initialItem.senderName,
                    senderPhotoUrl = initialItem.senderPhotoUrl,
                    content = initialItem.content,
                    documentUrl = remoteUrl,
                    documentName = initialItem.document.fileName,
                    documentSize = initialItem.document.sizeBytes,
                    documentMimeType = initialItem.document.mimeType,
                    type = MessageType.DOCUMENT,
                    timestamp = System.currentTimeMillis()
                )
            } else {
                Message(
                    roomId = initialItem.roomId,
                    senderId = initialItem.senderId,
                    senderName = initialItem.senderName,
                    senderPhotoUrl = initialItem.senderPhotoUrl,
                    content = initialItem.content,
                    imageUrl = remoteUrl,
                    type = initialItem.type,
                    timestamp = System.currentTimeMillis(),
                    unlockAt = initialItem.unlockAt
                )
            }

            sendMessageUseCase(initialItem.roomId, message)
                .onSuccess {
                    removePendingMessage(localId)
                    showSnackbar(
                        UiText.StringResource(
                            if (initialItem.document != null) R.string.msg_document_sent
                            else R.string.msg_image_sent
                        )
                    )
                }
                .onFailure { error ->
                    val errText = formatFirestoreError(error, R.string.error_send_message)
                    updatePendingItem(localId) {
                        it.copy(
                            status = OutgoingStatus.FAILED,
                            errorMessage = errText
                        )
                    }
                    showSnackbar(errText)
                }
        }
    }

    fun revealWhisperMessage(message: Message) {
        if (message.type != MessageType.WHISPER || message.messageId.isBlank()) return
        if (message.senderId == currentUid) {
            showSnackbar(UiText.StringResource(R.string.msg_whisper_waiting))
            return
        }
        if (_uiState.value.activeWhisperMessageId == message.messageId) return

        whisperCountdownJob?.cancel()
        whisperCountdownJob = viewModelScope.launch {
            val user = currentUserFlow.value
            if (currentUid.isNotBlank() && !message.readBy.containsKey(currentUid)) {
                val receipt = ReadReceipt(
                    userId = currentUid,
                    userName = user?.displayName?.ifBlank {
                        AppLanguageManager.wrapContext(appContext).getString(R.string.label_member)
                    } ?: AppLanguageManager.wrapContext(appContext).getString(R.string.label_member),
                    userPhotoUrl = user?.photoUrl.orEmpty(),
                    readAt = System.currentTimeMillis()
                )
                launch {
                    markMessagesReadUseCase(roomId, listOf(message.messageId), receipt)
                }
            }
            _uiState.update {
                it.copy(
                    activeWhisperMessageId = message.messageId,
                    whisperRemainingSeconds = 5
                )
            }
            for (sec in 4 downTo 0) {
                delay(1_000L)
                _uiState.update { it.copy(whisperRemainingSeconds = sec) }
            }
            deleteWhisperMessageUseCase(roomId, message.messageId)
                .onFailure { error ->
                    showSnackbar(error.toUiText(R.string.error_delete_whisper))
                }
            _uiState.update {
                it.copy(
                    activeWhisperMessageId = null,
                    whisperRemainingSeconds = 0
                )
            }
        }
    }

    fun deleteMessage(message: Message) {
        if (roomId.isBlank() || message.messageId.isBlank()) return
        if (message.senderId != currentUid) {
            showSnackbar(UiText.StringResource(R.string.error_unsend_own_only))
            return
        }
        viewModelScope.launch {
            deleteMessageUseCase(roomId, message.messageId)
                .onSuccess {
                    pagedOlderMessages.update { older ->
                        older.filterNot { it.messageId == message.messageId }
                    }
                    showSnackbar(UiText.StringResource(R.string.msg_unsent_room))
                }
                .onFailure { error ->
                    showSnackbar(formatFirestoreError(error, R.string.error_unsend_message))
                }
        }
    }

    fun deleteWhisperNow(messageId: String) {
        if (roomId.isBlank() || messageId.isBlank()) return
        whisperCountdownJob?.cancel()
        viewModelScope.launch {
            deleteWhisperMessageUseCase(roomId, messageId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            activeWhisperMessageId = null,
                            whisperRemainingSeconds = 0
                        )
                    }
                }
                .onFailure { error ->
                    showSnackbar(error.toUiText(R.string.error_delete_whisper))
                }
        }
    }

    fun loadOlderMessages() {
        val state = _uiState.value
        if (state.isLoadingOlder || !state.hasMoreOlderMessages || roomId.isBlank()) return
        val oldestTimestamp = state.messages.firstOrNull()?.timestamp ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOlder = true) }
            getMessagesPageUseCase(
                roomId = roomId,
                pageSize = 20,
                lastVisibleTimestamp = oldestTimestamp
            ).onSuccess { older ->
                pagedOlderMessages.update { existing ->
                    (existing + older).distinctBy { it.messageId }
                }
                _uiState.update {
                    it.copy(
                        isLoadingOlder = false,
                        hasMoreOlderMessages = older.size >= 20
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingOlder = false,
                        snackbarMessage = error.toUiText(R.string.error_load_older_messages)
                    )
                }
            }
        }
    }

    fun updateRoomPhoto(bytes: ByteArray) {
        if (roomId.isBlank() || bytes.isEmpty() || _uiState.value.isUpdatingRoomPhoto) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingRoomPhoto = true) }
            uploadImageUseCase(
                bytes = bytes,
                fileName = "room_${roomId}_${System.currentTimeMillis()}.jpg",
                folder = "ruangkita/rooms"
            ).onSuccess { secureUrl ->
                updateRoomPhotoUseCase(roomId, secureUrl)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isUpdatingRoomPhoto = false,
                                snackbarMessage = UiText.StringResource(R.string.msg_room_photo_updated)
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingRoomPhoto = false,
                                snackbarMessage = formatFirestoreError(error, R.string.error_save_room_photo)
                            )
                        }
                    }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isUpdatingRoomPhoto = false,
                        snackbarMessage = error.toUiText(R.string.error_upload_room_photo)
                    )
                }
            }
        }
    }

    fun setWallpaperPreset(preset: ChatWallpaperPreset) {
        if (roomId.isBlank()) return
        wallpaperPreferences.setPreset(currentUid, roomId, preset)
        _uiState.update {
            it.copy(
                wallpaper = ChatWallpaper.Preset(preset),
                snackbarMessage = UiText.StringResource(
                    R.string.msg_wallpaper_preset_applied,
                    UiText.StringResource(preset.titleRes)
                )
            )
        }
    }

    fun setCustomWallpaper(uri: Uri) {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                wallpaperPreferences.saveCustomImage(currentUid, roomId, uri)
            }
            result.onSuccess { customWallpaper ->
                _uiState.update {
                    it.copy(
                        wallpaper = customWallpaper,
                        snackbarMessage = UiText.StringResource(R.string.msg_wallpaper_photo_applied)
                    )
                }
            }.onFailure { error ->
                showSnackbar(error.toUiText(R.string.error_apply_wallpaper))
            }
        }
    }

    fun resetWallpaper() {
        if (roomId.isBlank()) return
        wallpaperPreferences.resetWallpaper(currentUid, roomId)
        _uiState.update {
            it.copy(
                wallpaper = ChatWallpaper.Default,
                snackbarMessage = UiText.StringResource(R.string.msg_wallpaper_reset)
            )
        }
    }

    fun dismissPermissionBanner() {
        _uiState.update { it.copy(permissionDeniedBanner = false) }
    }

    fun deleteCurrentRoom(onRoomDeleted: () -> Unit) {
        val state = _uiState.value
        if (state.isDeletingRoom || roomId.isBlank()) return
        val room = state.room
        if (room == null || currentUid.isBlank() || room.createdBy != currentUid) {
            showSnackbar(UiText.StringResource(R.string.error_only_creator_delete_room))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingRoom = true) }
            deleteRoomUseCase(roomId)
                .onSuccess {
                    _uiState.update { it.copy(isDeletingRoom = false) }
                    onRoomDeleted()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isDeletingRoom = false) }
                    showSnackbar(formatFirestoreError(error, R.string.error_delete_room))
                }
        }
    }

    fun setOpeningDocument(messageId: String?) {
        _uiState.update { it.copy(openingDocumentMessageId = messageId) }
    }

    fun showSnackbar(message: UiText) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        typingTimeoutJob?.cancel()
        whisperCountdownJob?.cancel()
        if (isCurrentlyTyping && roomId.isNotBlank()) {
            isCurrentlyTyping = false
            kotlinx.coroutines.CoroutineScope(NonCancellable).launch {
                runCatching { setTypingStatusUseCase(roomId, false) }
            }
        }
    }
}
