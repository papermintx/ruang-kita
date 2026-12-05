package com.papermintx.ruangkita.ui.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.ReadReceipt
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.model.UserPresence
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.ObserveUserPresenceUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.SetUserOnlineUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.DeletePrivateChatUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.DeletePrivateMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.GetPrivateMessagesPageUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.MarkPrivateMessagesDeliveredUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.MarkPrivateMessagesReadUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.ObservePrivateChatUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.ObservePrivateMessagesUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SendPrivateMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SetPrivateTypingStatusUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SyncPrivateChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadDocumentUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadImageUseCase
import com.papermintx.ruangkita.navigation.Screen
import com.papermintx.ruangkita.ui.common.AppLanguageManager
import com.papermintx.ruangkita.ui.common.LocalizedAppException
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.util.UUID
import javax.inject.Inject

data class PrivateChatUiState(
    val chatId: String = "",
    val partnerName: String = "",
    val partnerEmail: String = "",
    val partnerPhotoUrl: String = "",
    val privateChat: PrivateChat? = null,
    val currentUserId: String = "",
    val currentUser: User? = null,
    val messages: List<Message> = emptyList(),
    val pendingOutgoingMessages: List<PendingOutgoingMessage> = emptyList(),
    val partnerPresence: UserPresence? = null,
    val isPartnerTyping: Boolean = false,
    val inputText: String = "",
    val composerMode: ChatComposerMode = ChatComposerMode.TEXT,
    val capsuleUnlockAt: Long = 0L,
    val pendingAttachment: PendingAttachment? = null,
    val isSending: Boolean = false,
    val isDeletingChat: Boolean = false,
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
class PrivateChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val observePrivateChatUseCase: ObservePrivateChatUseCase,
    private val observePrivateMessagesUseCase: ObservePrivateMessagesUseCase,
    private val getPrivateMessagesPageUseCase: GetPrivateMessagesPageUseCase,
    private val sendPrivateMessageUseCase: SendPrivateMessageUseCase,
    private val setPrivateTypingStatusUseCase: SetPrivateTypingStatusUseCase,
    private val deletePrivateMessageUseCase: DeletePrivateMessageUseCase,
    private val deletePrivateChatUseCase: DeletePrivateChatUseCase,
    private val markPrivateMessagesDeliveredUseCase: MarkPrivateMessagesDeliveredUseCase,
    private val markPrivateMessagesReadUseCase: MarkPrivateMessagesReadUseCase,
    private val syncPrivateChatsUseCase: SyncPrivateChatsUseCase,
    private val observeUserPresenceUseCase: ObserveUserPresenceUseCase,
    private val setUserOnlineUseCase: SetUserOnlineUseCase,
    private val uploadImageUseCase: UploadImageUseCase,
    private val uploadDocumentUseCase: UploadDocumentUseCase,
    private val wallpaperPreferences: ChatWallpaperPreferences
) : ViewModel() {

    private val chatId: String = savedStateHandle.get<String>(Screen.PrivateChat.ARG_CHAT_ID).orEmpty()
    private val initialPartnerName: String =
        savedStateHandle.get<String>(Screen.PrivateChat.ARG_PARTNER_NAME).orEmpty()
    private val initialPartnerPhoto: String =
        savedStateHandle.get<String>(Screen.PrivateChat.ARG_PARTNER_PHOTO).orEmpty()
    private val currentUid: String = getCurrentUserIdUseCase().orEmpty()
    private val wallpaperScopeKey: String = "dm_$chatId"

    private val cachedChat = syncPrivateChatsUseCase.getCachedPrivateChat(chatId)
    private val cachedMessages = syncPrivateChatsUseCase.getCachedPrivateMessages(chatId)

    private val _uiState = MutableStateFlow(
        PrivateChatUiState(
            chatId = chatId,
            partnerName = cachedChat?.partnerDisplayName(currentUid)?.ifBlank { initialPartnerName }
                ?: initialPartnerName,
            partnerEmail = cachedChat?.partnerEmail(currentUid).orEmpty(),
            partnerPhotoUrl = cachedChat?.partnerPhotoUrl(currentUid)?.ifBlank { initialPartnerPhoto }
                ?: initialPartnerPhoto,
            privateChat = cachedChat,
            currentUserId = currentUid,
            messages = cachedMessages,
            isPartnerTyping = cachedChat?.typingUsers?.any { it != currentUid } == true,
            capsuleUnlockAt = System.currentTimeMillis() + 3_600_000L,
            wallpaper = wallpaperPreferences.getWallpaper(currentUid, wallpaperScopeKey)
        )
    )
    val uiState: StateFlow<PrivateChatUiState> = _uiState.asStateFlow()

    private val chatFlow = MutableStateFlow(cachedChat)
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
        observePrivateChatDetails()
        observeMessages()
        observePartnerPresence()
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
                    _uiState.update { it.copy(currentUser = user) }
                }
        }
    }

    private fun observePrivateChatDetails() {
        if (chatId.isBlank()) return
        viewModelScope.launch {
            observePrivateChatUseCase(chatId)
                .catch { error ->
                    if (isFirestorePermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    } else {
                        showSnackbar(formatFirestoreError(error, R.string.error_load_private_chat_detail))
                    }
                }
                .collect { chat ->
                    chatFlow.value = chat
                    _uiState.update { state ->
                        if (chat == null) {
                            state.copy(privateChat = null)
                        } else {
                            state.copy(
                                privateChat = chat,
                                partnerName = chat.partnerDisplayName(currentUid).ifBlank { state.partnerName },
                                partnerEmail = chat.partnerEmail(currentUid).ifBlank { state.partnerEmail },
                                partnerPhotoUrl = chat.partnerPhotoUrl(currentUid).ifBlank { state.partnerPhotoUrl },
                                isPartnerTyping = chat.typingUsers.any { it != currentUid },
                                permissionDeniedBanner = false
                            )
                        }
                    }
                }
        }
    }

    private fun observeMessages() {
        if (chatId.isBlank()) return
        viewModelScope.launch {
            combine(
                observePrivateMessagesUseCase(chatId).catch { error ->
                    if (isFirestorePermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    } else {
                        showSnackbar(formatFirestoreError(error, R.string.error_load_messages))
                    }
                    emit(emptyList())
                },
                pagedOlderMessages
            ) { liveMessages, olderMessages ->
                (olderMessages + liveMessages)
                    .distinctBy { it.messageId.ifBlank { "${it.senderId}_${it.timestamp}_${it.content}" } }
                    .sortedBy { it.timestamp }
            }.collect { mergedMessages ->
                _uiState.update { it.copy(messages = mergedMessages) }
            }
        }
    }

    private fun observeReadAndDeliveryReceipts() {
        if (chatId.isBlank() || currentUid.isBlank()) return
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
                        markPrivateMessagesDeliveredUseCase(chatId, undeliveredIds, currentUid)
                    }
                }

                if (isActive && user != null) {
                    val unreadIds = messages.mapNotNull { msg ->
                        val id = msg.messageId
                        val isReadableType = when (msg.type) {
                            MessageType.WHISPER -> false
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
                                AppLanguageManager.wrapContext(appContext).getString(R.string.label_user)
                            },
                            userPhotoUrl = user.photoUrl,
                            readAt = now
                        )
                        launch {
                            markPrivateMessagesReadUseCase(chatId, unreadIds, receipt)
                        }
                    }
                }
            }
        }
    }

    private fun observePartnerPresence() {
        viewModelScope.launch {
            chatFlow
                .map { chat -> chat?.partnerUid(currentUid).orEmpty() }
                .distinctUntilChanged()
                .flatMapLatest { partnerUid ->
                    if (partnerUid.isBlank()) {
                        flowOf(null)
                    } else {
                        observeUserPresenceUseCase(partnerUid)
                            .catch { emit(UserPresence(userId = partnerUid, isOnline = false)) }
                    }
                }
                .collect { presence ->
                    _uiState.update { it.copy(partnerPresence = presence) }
                }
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
        if (chatId.isBlank()) return

        typingTimeoutJob?.cancel()
        if (newText.isNotBlank()) {
            if (!isCurrentlyTyping) {
                isCurrentlyTyping = true
                viewModelScope.launch { setPrivateTypingStatusUseCase(chatId, true) }
            }
            typingTimeoutJob = viewModelScope.launch {
                delay(2_500L)
                if (isCurrentlyTyping) {
                    isCurrentlyTyping = false
                    setPrivateTypingStatusUseCase(chatId, false)
                }
            }
        } else {
            stopTyping()
        }
    }

    fun stopTyping() {
        typingTimeoutJob?.cancel()
        if (isCurrentlyTyping && chatId.isNotBlank()) {
            isCurrentlyTyping = false
            viewModelScope.launch { setPrivateTypingStatusUseCase(chatId, false) }
        }
    }

    fun selectComposerMode(mode: ChatComposerMode) {
        _uiState.update { state ->
            val nextUnlockAt = if (mode == ChatComposerMode.CAPSULE && state.capsuleUnlockAt <= System.currentTimeMillis()) {
                System.currentTimeMillis() + 3_600_000L
            } else {
                state.capsuleUnlockAt
            }
            val adjustedAttachment = when (mode) {
                ChatComposerMode.WHISPER -> null
                ChatComposerMode.CAPSULE -> state.pendingAttachment as? PendingAttachment.Image
                ChatComposerMode.TEXT -> state.pendingAttachment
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
                pendingAttachment = PendingAttachment.Image(uri = uri, bytes = bytes, fileName = fileName)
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
        if (chatId.isBlank() || currentUid.isBlank()) return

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
                    roomId = chatId,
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
                    roomId = chatId,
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

        _uiState.update { it.copy(inputText = "", composerMode = ChatComposerMode.TEXT) }
        stopTyping()

        val messageType = when (mode) {
            ChatComposerMode.TEXT -> MessageType.TEXT
            ChatComposerMode.WHISPER -> MessageType.WHISPER
            ChatComposerMode.CAPSULE -> MessageType.CAPSULE
        }
        val message = Message(
            roomId = chatId,
            senderId = currentUid,
            senderName = senderName,
            senderPhotoUrl = senderPhotoUrl,
            content = text,
            type = messageType,
            timestamp = System.currentTimeMillis(),
            unlockAt = if (messageType == MessageType.CAPSULE) state.capsuleUnlockAt else 0L
        )

        viewModelScope.launch {
            sendPrivateMessageUseCase(chatId, message)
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
        if (_uiState.value.pendingOutgoingMessages.any { it.localId == localId }) {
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
                    it.copy(status = OutgoingStatus.UPLOADING, progress = 0f, errorMessage = null)
                }

                val uploadResult: Result<String> = when {
                    initialItem.document != null -> {
                        val doc = initialItem.document
                        uploadDocumentUseCase(
                            bytes = doc.bytes,
                            fileName = doc.fileName,
                            mimeType = doc.mimeType,
                            folder = "ruangkita/documents",
                            onProgress = { p -> updatePendingItem(localId) { it.copy(progress = p) } }
                        )
                    }

                    initialItem.imageBytes != null -> {
                        uploadImageUseCase(
                            bytes = initialItem.imageBytes,
                            fileName = initialItem.fileName.ifBlank { "dm_${System.currentTimeMillis()}.jpg" },
                            folder = "ruangkita/private_chats",
                            onProgress = { p -> updatePendingItem(localId) { it.copy(progress = p) } }
                        )
                    }

                    else -> Result.failure(LocalizedAppException(R.string.error_attachment_not_found))
                }

                val uploaded = uploadResult.getOrElse { error ->
                    val errText = formatFirestoreError(error, R.string.error_upload_server)
                    updatePendingItem(localId) {
                        it.copy(status = OutgoingStatus.FAILED, errorMessage = errText)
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

            sendPrivateMessageUseCase(initialItem.roomId, message)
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
                        it.copy(status = OutgoingStatus.FAILED, errorMessage = errText)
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
                val fallbackUser = AppLanguageManager.wrapContext(appContext).getString(R.string.label_user)
                val receipt = ReadReceipt(
                    userId = currentUid,
                    userName = user?.displayName?.ifBlank { fallbackUser } ?: fallbackUser,
                    userPhotoUrl = user?.photoUrl.orEmpty(),
                    readAt = System.currentTimeMillis()
                )
                launch {
                    markPrivateMessagesReadUseCase(chatId, listOf(message.messageId), receipt)
                }
            }
            _uiState.update {
                it.copy(activeWhisperMessageId = message.messageId, whisperRemainingSeconds = 5)
            }
            for (sec in 4 downTo 0) {
                delay(1_000L)
                _uiState.update { it.copy(whisperRemainingSeconds = sec) }
            }
            deletePrivateMessageUseCase(chatId, message.messageId)
                .onFailure { error ->
                    showSnackbar(error.toUiText(R.string.error_delete_whisper))
                }
            _uiState.update {
                it.copy(activeWhisperMessageId = null, whisperRemainingSeconds = 0)
            }
        }
    }

    fun deleteMessage(message: Message) {
        if (chatId.isBlank() || message.messageId.isBlank()) return
        if (message.senderId != currentUid) {
            showSnackbar(UiText.StringResource(R.string.error_unsend_own_only))
            return
        }
        viewModelScope.launch {
            deletePrivateMessageUseCase(chatId, message.messageId)
                .onSuccess {
                    pagedOlderMessages.update { older ->
                        older.filterNot { it.messageId == message.messageId }
                    }
                    showSnackbar(UiText.StringResource(R.string.msg_unsent_private))
                }
                .onFailure { error ->
                    showSnackbar(formatFirestoreError(error, R.string.error_unsend_message))
                }
        }
    }

    fun deleteWhisperNow(messageId: String) {
        if (chatId.isBlank() || messageId.isBlank()) return
        whisperCountdownJob?.cancel()
        viewModelScope.launch {
            deletePrivateMessageUseCase(chatId, messageId)
                .onSuccess {
                    _uiState.update {
                        it.copy(activeWhisperMessageId = null, whisperRemainingSeconds = 0)
                    }
                }
                .onFailure { error ->
                    showSnackbar(error.toUiText(R.string.error_delete_whisper))
                }
        }
    }

    fun loadOlderMessages() {
        val state = _uiState.value
        if (state.isLoadingOlder || !state.hasMoreOlderMessages || chatId.isBlank()) return
        val oldestTimestamp = state.messages.firstOrNull()?.timestamp ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOlder = true) }
            getPrivateMessagesPageUseCase(
                chatId = chatId,
                pageSize = 20,
                lastVisibleTimestamp = oldestTimestamp
            ).onSuccess { older ->
                pagedOlderMessages.update { existing ->
                    (existing + older).distinctBy { it.messageId }
                }
                _uiState.update {
                    it.copy(isLoadingOlder = false, hasMoreOlderMessages = older.size >= 20)
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoadingOlder = false) }
                showSnackbar(formatFirestoreError(error, R.string.error_load_older_messages))
            }
        }
    }

    fun deleteCurrentPrivateChat(onChatDeleted: () -> Unit) {
        val state = _uiState.value
        if (state.isDeletingChat || chatId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingChat = true) }
            deletePrivateChatUseCase(chatId)
                .onSuccess {
                    _uiState.update { it.copy(isDeletingChat = false) }
                    onChatDeleted()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isDeletingChat = false) }
                    showSnackbar(formatFirestoreError(error, R.string.error_delete_private_chat))
                }
        }
    }

    fun setWallpaperPreset(preset: ChatWallpaperPreset) {
        if (chatId.isBlank()) return
        wallpaperPreferences.setPreset(currentUid, wallpaperScopeKey, preset)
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
        if (chatId.isBlank()) return
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                wallpaperPreferences.saveCustomImage(currentUid, wallpaperScopeKey, uri)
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
        if (chatId.isBlank()) return
        wallpaperPreferences.resetWallpaper(currentUid, wallpaperScopeKey)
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
        if (isCurrentlyTyping && chatId.isNotBlank()) {
            isCurrentlyTyping = false
            kotlinx.coroutines.CoroutineScope(NonCancellable).launch {
                runCatching { setPrivateTypingStatusUseCase(chatId, false) }
            }
        }
    }
}
