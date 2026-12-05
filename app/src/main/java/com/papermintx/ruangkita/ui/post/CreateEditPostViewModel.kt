package com.papermintx.ruangkita.ui.post

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.MemoryStyleConfig
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveUserRoomsUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.CreateMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.DeleteMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.GetMemoriesPageUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ObserveMemoriesUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.UpdateMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadImageUseCase
import com.papermintx.ruangkita.navigation.Screen
import com.papermintx.ruangkita.ui.chat.formatFirestoreError
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import com.papermintx.ruangkita.ui.post.components.MemoryFontOption
import com.papermintx.ruangkita.ui.post.components.MemoryThemePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateEditPostUiState(
    val isEditMode: Boolean = false,
    val postId: String = "",
    val rooms: List<Room> = emptyList(),
    val selectedRoomId: String = "",
    val currentUserId: String = "",
    val currentUserName: String = "",
    val currentUserPhotoUrl: String = "",
    val existingMemory: Memory? = null,
    val title: String = "",
    val content: String = "",
    val coverImageUrl: String = "",
    val pendingCoverImageBytes: ByteArray? = null,
    val removeCoverImage: Boolean = false,
    val styleConfig: MemoryStyleConfig = MemoryStyleConfig(),
    val locationTag: String = "",
    val memoryDate: Long = System.currentTimeMillis(),
    val isLoadingPost: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val snackbarMessage: UiText? = null,
    val savedSuccessfully: Boolean = false,
    val deletedSuccessfully: Boolean = false
) {
    val hasCoverPreview: Boolean
        get() = !removeCoverImage && (pendingCoverImageBytes != null || coverImageUrl.isNotBlank())

    val activeCoverModel: Any?
        get() = when {
            removeCoverImage -> null
            pendingCoverImageBytes != null -> pendingCoverImageBytes
            coverImageUrl.isNotBlank() -> coverImageUrl
            else -> null
        }

    val canSubmit: Boolean
        get() = !isSaving && !isDeleting && !isLoadingPost && selectedRoomId.isNotBlank() &&
            (title.isNotBlank() || content.isNotBlank() || hasCoverPreview)
}

@HiltViewModel
class CreateEditPostViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val observeUserRoomsUseCase: ObserveUserRoomsUseCase,
    private val observeMemoriesUseCase: ObserveMemoriesUseCase,
    private val getMemoriesPageUseCase: GetMemoriesPageUseCase,
    private val createMemoryUseCase: CreateMemoryUseCase,
    private val updateMemoryUseCase: UpdateMemoryUseCase,
    private val deleteMemoryUseCase: DeleteMemoryUseCase,
    private val uploadImageUseCase: UploadImageUseCase
) : ViewModel() {

    companion object {
        const val MAX_TITLE_LENGTH = 200
        const val MAX_CONTENT_LENGTH = 20_000
        const val MAX_LOCATION_LENGTH = 150
    }

    private val initialRoomId: String =
        savedStateHandle.get<String>(Screen.CreateEditPost.ARG_ROOM_ID).orEmpty()
    private val initialPostId: String =
        savedStateHandle.get<String>(Screen.CreateEditPost.ARG_POST_ID).orEmpty()
    private val uid: String = getCurrentUserIdUseCase().orEmpty()

    private val _uiState = MutableStateFlow(
        CreateEditPostUiState(
            isEditMode = initialPostId.isNotBlank(),
            postId = initialPostId,
            selectedRoomId = initialRoomId,
            currentUserId = uid,
            isLoadingPost = initialPostId.isNotBlank()
        )
    )
    val uiState: StateFlow<CreateEditPostUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
        observeRooms()
        if (initialPostId.isNotBlank() && initialRoomId.isNotBlank()) {
            loadExistingPost(initialRoomId, initialPostId)
        }
    }

    private fun observeCurrentUser() {
        if (uid.isBlank()) return
        viewModelScope.launch {
            observeUserProfileUseCase(uid)
                .catch { /* Abaikan error sementara */ }
                .collect { user ->
                    if (user != null) {
                        _uiState.update {
                            it.copy(
                                currentUserName = user.displayName.ifBlank { user.email },
                                currentUserPhotoUrl = user.photoUrl
                            )
                        }
                    }
                }
        }
    }

    private fun observeRooms() {
        if (uid.isBlank()) return
        viewModelScope.launch {
            observeUserRoomsUseCase(uid)
                .catch { /* Abaikan error sementara */ }
                .collect { rooms ->
                    _uiState.update { state ->
                        val resolvedRoomId = state.selectedRoomId.ifBlank {
                            rooms.firstOrNull()?.roomId.orEmpty()
                        }
                        state.copy(
                            rooms = rooms,
                            selectedRoomId = resolvedRoomId
                        )
                    }
                }
        }
    }

    private fun loadExistingPost(roomId: String, postId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPost = true) }
            val cachedMatch = observeMemoriesUseCase(roomId)
                .catch { emit(emptyList()) }
                .firstOrNull()
                ?.firstOrNull { it.id == postId }

            val targetMemory = cachedMatch ?: run {
                var cursor: Long? = null
                var found: Memory? = null
                repeat(5) {
                    if (found != null) return@repeat
                    val page = getMemoriesPageUseCase(roomId, pageSize = 50, lastVisibleTimestamp = cursor)
                        .getOrNull()
                        .orEmpty()
                    found = page.firstOrNull { it.id == postId }
                    if (page.size < 50) return@repeat
                    cursor = page.lastOrNull()?.memoryDate
                }
                found
            }

            if (targetMemory == null) {
                _uiState.update {
                    it.copy(
                        isLoadingPost = false,
                        snackbarMessage = UiText.StringResource(R.string.error_story_not_found)
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    existingMemory = targetMemory,
                    title = targetMemory.title,
                    content = targetMemory.content,
                    coverImageUrl = targetMemory.coverImageUrl,
                    pendingCoverImageBytes = null,
                    removeCoverImage = false,
                    styleConfig = targetMemory.styleConfig,
                    locationTag = targetMemory.locationTag,
                    memoryDate = targetMemory.memoryDate.takeIf { d -> d > 0L }
                        ?: targetMemory.createdAt.takeIf { c -> c > 0L }
                        ?: System.currentTimeMillis(),
                    isLoadingPost = false
                )
            }
        }
    }

    fun selectRoom(roomId: String) {
        if (_uiState.value.isEditMode) return
        _uiState.update { it.copy(selectedRoomId = roomId) }
    }

    fun onTitleChange(newTitle: String) {
        if (newTitle.length <= MAX_TITLE_LENGTH) {
            _uiState.update { it.copy(title = newTitle) }
        }
    }

    fun onContentChange(newContent: String) {
        if (newContent.length <= MAX_CONTENT_LENGTH) {
            _uiState.update { it.copy(content = newContent) }
        }
    }

    fun onLocationChange(newLocation: String) {
        if (newLocation.length <= MAX_LOCATION_LENGTH) {
            _uiState.update { it.copy(locationTag = newLocation) }
        }
    }

    fun onMemoryDateSelected(dateMillis: Long) {
        _uiState.update { it.copy(memoryDate = dateMillis) }
    }

    fun onCoverImageSelected(bytes: ByteArray) {
        _uiState.update {
            it.copy(
                pendingCoverImageBytes = bytes,
                removeCoverImage = false
            )
        }
    }

    fun removeCoverImage() {
        _uiState.update {
            it.copy(
                pendingCoverImageBytes = null,
                coverImageUrl = "",
                removeCoverImage = true
            )
        }
    }

    fun selectTheme(preset: MemoryThemePreset) {
        _uiState.update { state ->
            state.copy(
                styleConfig = state.styleConfig.copy(
                    theme = preset.id,
                    bgColor = preset.defaultBgHex
                )
            )
        }
    }

    fun selectFont(fontOption: MemoryFontOption) {
        _uiState.update { state ->
            state.copy(
                styleConfig = state.styleConfig.copy(fontFamily = fontOption.id)
            )
        }
    }

    fun selectBgColor(hex: String) {
        _uiState.update { state ->
            state.copy(
                styleConfig = state.styleConfig.copy(bgColor = hex)
            )
        }
    }

    fun savePost() {
        val state = _uiState.value
        if (state.isSaving || state.isDeleting) return
        if (state.selectedRoomId.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = UiText.StringResource(R.string.error_select_room_first)) }
            return
        }
        if (uid.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = UiText.StringResource(R.string.error_user_session_not_found)) }
            return
        }

        val cleanTitle = state.title.trim().take(MAX_TITLE_LENGTH)
        val cleanContent = state.content.trimEnd().take(MAX_CONTENT_LENGTH)
        val cleanLocation = state.locationTag.trim().take(MAX_LOCATION_LENGTH)

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            val finalCoverUrl = when {
                state.removeCoverImage -> ""
                state.pendingCoverImageBytes != null -> {
                    val uploadResult = uploadImageUseCase(
                        bytes = state.pendingCoverImageBytes,
                        folder = "ruangkita/memories"
                    )
                    if (uploadResult.isFailure) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                snackbarMessage = uploadResult.exceptionOrNull()
                                    ?.toUiText(R.string.error_upload_cover_photo)
                                    ?: UiText.StringResource(R.string.error_upload_cover_photo)
                            )
                        }
                        return@launch
                    }
                    uploadResult.getOrDefault("")
                }
                else -> state.coverImageUrl
            }

            if (cleanTitle.isBlank() && cleanContent.isBlank() && finalCoverUrl.isBlank()) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        snackbarMessage = UiText.StringResource(R.string.error_post_empty)
                    )
                }
                return@launch
            }

            if (state.isEditMode) {
                val base = state.existingMemory
                if (base == null) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            snackbarMessage = UiText.StringResource(R.string.error_story_not_ready)
                        )
                    }
                    return@launch
                }
                val updated = base.copy(
                    title = cleanTitle,
                    content = cleanContent,
                    coverImageUrl = finalCoverUrl,
                    styleConfig = state.styleConfig,
                    locationTag = cleanLocation,
                    memoryDate = state.memoryDate
                )
                updateMemoryUseCase(state.selectedRoomId, updated)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                savedSuccessfully = true
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                snackbarMessage = formatFirestoreError(error, R.string.error_save_changes)
                            )
                        }
                    }
            } else {
                val now = System.currentTimeMillis()
                val newMemory = Memory(
                    title = cleanTitle,
                    content = cleanContent,
                    coverImageUrl = finalCoverUrl,
                    styleConfig = state.styleConfig,
                    locationTag = cleanLocation,
                    memoryDate = state.memoryDate,
                    createdBy = uid,
                    likes = emptyList(),
                    commentCount = 0,
                    createdAt = now,
                    updatedAt = now
                )
                createMemoryUseCase(state.selectedRoomId, newMemory)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                savedSuccessfully = true
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                snackbarMessage = formatFirestoreError(error, R.string.error_publish_post)
                            )
                        }
                    }
            }
        }
    }

    fun deletePost() {
        val state = _uiState.value
        if (!state.isEditMode || state.postId.isBlank() || state.selectedRoomId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            deleteMemoryUseCase(roomId = state.selectedRoomId, memoryId = state.postId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deletedSuccessfully = true
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            snackbarMessage = formatFirestoreError(error, R.string.error_delete_story)
                        )
                    }
                }
        }
    }

    fun buildPreviewMemory(): Memory {
        val state = _uiState.value
        return Memory(
            id = state.postId.ifBlank { "preview" },
            title = state.title.trim(),
            content = state.content.trimEnd(),
            coverImageUrl = state.coverImageUrl,
            styleConfig = state.styleConfig,
            locationTag = state.locationTag.trim(),
            memoryDate = state.memoryDate,
            createdBy = uid,
            likes = state.existingMemory?.likes.orEmpty(),
            commentCount = state.existingMemory?.commentCount ?: 0,
            createdAt = state.existingMemory?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    fun showError(message: UiText) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
