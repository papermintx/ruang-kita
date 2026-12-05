package com.papermintx.ruangkita.ui.post

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.MemoryComment
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.AddCommentUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.DeleteCommentUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.DeleteMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ObserveCommentsUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ObserveMemoriesUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ToggleMemoryLikeUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.ObservePrivateChatsUseCase
import com.papermintx.ruangkita.navigation.Screen
import com.papermintx.ruangkita.ui.chat.formatFirestoreError
import com.papermintx.ruangkita.ui.common.AppLanguageManager
import com.papermintx.ruangkita.ui.common.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MemoryDetailUiState(
    val roomId: String = "",
    val memoryId: String = "",
    val currentUserId: String = "",
    val currentUser: User? = null,
    val room: Room? = null,
    val memory: Memory? = null,
    val comments: List<MemoryComment> = emptyList(),
    val knownAuthorProfiles: Map<String, Pair<String, String>> = emptyMap(),
    val commentInput: String = "",
    val isLoading: Boolean = true,
    val isSubmittingComment: Boolean = false,
    val isDeletingMemory: Boolean = false,
    val memoryDeleted: Boolean = false,
    val snackbarMessage: UiText? = null
) {
    val isOwner: Boolean
        get() = currentUserId.isNotBlank() && memory?.createdBy == currentUserId

    val isRoomCreator: Boolean
        get() = currentUserId.isNotBlank() && room?.createdBy == currentUserId

    val canDeleteMemory: Boolean
        get() = isOwner || isRoomCreator
}

@HiltViewModel
class MemoryDetailViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val observeRoomUseCase: ObserveRoomUseCase,
    private val syncUserChatsUseCase: SyncUserChatsUseCase,
    private val observePrivateChatsUseCase: ObservePrivateChatsUseCase,
    private val observeMemoriesUseCase: ObserveMemoriesUseCase,
    private val toggleMemoryLikeUseCase: ToggleMemoryLikeUseCase,
    private val observeCommentsUseCase: ObserveCommentsUseCase,
    private val addCommentUseCase: AddCommentUseCase,
    private val deleteCommentUseCase: DeleteCommentUseCase,
    private val deleteMemoryUseCase: DeleteMemoryUseCase
) : ViewModel() {

    companion object {
        const val MAX_COMMENT_LENGTH = 500
    }

    private val roomId: String = savedStateHandle.get<String>(Screen.MemoryDetail.ARG_ROOM_ID).orEmpty()
    private val memoryId: String = savedStateHandle.get<String>(Screen.MemoryDetail.ARG_MEMORY_ID).orEmpty()
    private val uid: String = getCurrentUserIdUseCase().orEmpty()

    private var cachedPrivateChats: List<PrivateChat> = emptyList()

    private val _uiState = MutableStateFlow(
        MemoryDetailUiState(
            roomId = roomId,
            memoryId = memoryId,
            currentUserId = uid,
            room = syncUserChatsUseCase.getCachedRoom(roomId),
            knownAuthorProfiles = buildProfiles(currentUser = null, privateChats = emptyList(), comments = emptyList())
        )
    )
    val uiState: StateFlow<MemoryDetailUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
        observeRoom()
        observePrivateChats()
        observeTargetMemory()
        observeComments()
    }

    private fun observeCurrentUser() {
        if (uid.isBlank()) return
        viewModelScope.launch {
            observeUserProfileUseCase(uid)
                .catch { /* Abaikan error sementara */ }
                .collect { user ->
                    _uiState.update { state ->
                        state.copy(
                            currentUser = user,
                            knownAuthorProfiles = buildProfiles(user, cachedPrivateChats, state.comments)
                        )
                    }
                }
        }
    }

    private fun observeRoom() {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            observeRoomUseCase(roomId)
                .catch { /* Abaikan error sementara */ }
                .collect { room ->
                    _uiState.update { it.copy(room = room) }
                }
        }
    }

    private fun observePrivateChats() {
        if (uid.isBlank()) return
        viewModelScope.launch {
            observePrivateChatsUseCase(uid)
                .catch { /* Abaikan error sementara */ }
                .collect { chats ->
                    cachedPrivateChats = chats
                    _uiState.update { state ->
                        state.copy(
                            knownAuthorProfiles = buildProfiles(state.currentUser, chats, state.comments)
                        )
                    }
                }
        }
    }

    private fun observeTargetMemory() {
        if (roomId.isBlank() || memoryId.isBlank()) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        viewModelScope.launch {
            observeMemoriesUseCase(roomId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = formatFirestoreError(error, R.string.error_load_story)
                        )
                    }
                }
                .collect { memories ->
                    val found = memories.firstOrNull { it.id == memoryId }
                    _uiState.update {
                        it.copy(
                            memory = found,
                            isLoading = false
                        )
                    }
                }
        }
    }

    private fun observeComments() {
        if (roomId.isBlank() || memoryId.isBlank()) return
        viewModelScope.launch {
            observeCommentsUseCase(roomId, memoryId)
                .catch { /* Abaikan error stream komentar sementara */ }
                .collect { comments ->
                    _uiState.update { state ->
                        state.copy(
                            comments = comments,
                            knownAuthorProfiles = buildProfiles(state.currentUser, cachedPrivateChats, comments)
                        )
                    }
                }
        }
    }

    private fun buildProfiles(
        currentUser: User?,
        privateChats: List<PrivateChat>,
        comments: List<MemoryComment>
    ): Map<String, Pair<String, String>> = buildMap {
        currentUser?.let { me ->
            val name = me.displayName.ifBlank { me.email }
            if (name.isNotBlank()) {
                put(me.uid, name to me.photoUrl)
            }
        }
        privateChats.forEach { chat ->
            val partnerUid = chat.partnerUid(uid)
            val partnerName = chat.partnerDisplayName(uid)
            if (partnerUid.isNotBlank() && partnerName.isNotBlank()) {
                put(partnerUid, partnerName to chat.partnerPhotoUrl(uid))
            }
        }
        val allRoomIds = (listOf(roomId) + syncUserChatsUseCase.getCachedRooms().map { it.roomId }).distinct()
        allRoomIds.forEach { targetRoomId ->
            syncUserChatsUseCase.getCachedMessages(targetRoomId).forEach { msg ->
                if (msg.senderId.isNotBlank() && msg.senderName.isNotBlank()) {
                    val existing = get(msg.senderId)
                    put(
                        msg.senderId,
                        msg.senderName to msg.senderPhotoUrl.ifBlank { existing?.second.orEmpty() }
                    )
                }
                msg.readBy.values.forEach { receipt ->
                    if (receipt.userId.isNotBlank() && receipt.userName.isNotBlank() && !containsKey(receipt.userId)) {
                        put(receipt.userId, receipt.userName to receipt.userPhotoUrl)
                    }
                }
            }
        }
        comments.forEach { comment ->
            if (comment.userId.isNotBlank() && comment.userName.isNotBlank()) {
                val existing = get(comment.userId)
                put(
                    comment.userId,
                    comment.userName to comment.userPhotoUrl.ifBlank { existing?.second.orEmpty() }
                )
            }
        }
    }

    fun toggleLike() {
        if (roomId.isBlank() || memoryId.isBlank() || uid.isBlank()) return
        viewModelScope.launch {
            toggleMemoryLikeUseCase(roomId = roomId, memoryId = memoryId, userId = uid)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(snackbarMessage = formatFirestoreError(error, R.string.error_toggle_like))
                    }
                }
        }
    }

    fun onCommentInputChange(text: String) {
        if (text.length <= MAX_COMMENT_LENGTH) {
            _uiState.update { it.copy(commentInput = text) }
        }
    }

    fun submitComment() {
        val state = _uiState.value
        val trimmed = state.commentInput.trim()
        if (trimmed.isBlank() || state.isSubmittingComment) return
        if (uid.isBlank() || roomId.isBlank() || memoryId.isBlank()) return

        val fallbackMemberName = AppLanguageManager.wrapContext(appContext)
            .getString(R.string.label_circle_member)
        val userName = state.currentUser?.displayName
            ?.ifBlank { state.currentUser.email }
            ?.ifBlank { fallbackMemberName }
            ?: fallbackMemberName
        val userPhotoUrl = state.currentUser?.photoUrl.orEmpty()

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingComment = true) }
            addCommentUseCase(
                roomId = roomId,
                memoryId = memoryId,
                userId = uid,
                userName = userName,
                userPhotoUrl = userPhotoUrl,
                content = trimmed
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        commentInput = "",
                        isSubmittingComment = false
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmittingComment = false,
                        snackbarMessage = formatFirestoreError(error, R.string.error_send_comment)
                    )
                }
            }
        }
    }

    fun deleteComment(commentId: String) {
        if (roomId.isBlank() || memoryId.isBlank() || commentId.isBlank()) return
        viewModelScope.launch {
            deleteCommentUseCase(roomId = roomId, memoryId = memoryId, commentId = commentId)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(snackbarMessage = formatFirestoreError(error, R.string.error_delete_comment))
                    }
                }
        }
    }

    fun deleteMemory() {
        if (roomId.isBlank() || memoryId.isBlank() || _uiState.value.isDeletingMemory) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingMemory = true) }
            deleteMemoryUseCase(roomId = roomId, memoryId = memoryId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isDeletingMemory = false,
                            memoryDeleted = true
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDeletingMemory = false,
                            snackbarMessage = formatFirestoreError(error, R.string.error_delete_story)
                        )
                    }
                }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
