package com.papermintx.ruangkita.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.core.domain.model.User
import com.papermintx.ruangkita.core.domain.usecase.auth.EnsureUserDirectoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.FindUserByEmailUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.LogoutUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.UpdateCustomStatusUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.UpdateDisplayNameUseCase
import com.papermintx.ruangkita.core.domain.usecase.auth.UpdateProfilePhotoUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.CreateRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.DeleteRoomUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.JoinRoomByCodeUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveMessagesUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveUserRoomsUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.DeleteMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.GetMemoriesPageUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ObserveMemoriesUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ToggleMemoryLikeUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.SetUserOfflineUseCase
import com.papermintx.ruangkita.core.domain.usecase.presence.SetUserOnlineUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.DeletePrivateChatUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.ObservePrivateChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.StartPrivateChatUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SyncPrivateChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadImageUseCase
import com.papermintx.ruangkita.ui.chat.formatFirestoreError
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import com.papermintx.ruangkita.ui.components.ImagePrefetchHelper
import com.papermintx.ruangkita.widget.FriendPostWidgetSyncHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface EmailCheckUiState {
    data object Idle : EmailCheckUiState
    data object Checking : EmailCheckUiState
    data class Found(val user: User, val alreadyExists: Boolean) : EmailCheckUiState
    data class Error(val message: UiText) : EmailCheckUiState
}

data class DashboardUiState(
    val currentUserId: String? = null,
    val currentUser: User? = null,
    val rooms: List<Room> = emptyList(),
    val privateChats: List<PrivateChat> = emptyList(),
    val roomLastMessages: Map<String, Message> = emptyMap(),
    val selectedFeedRoomId: String? = null,
    val feedFilterAllCircles: Boolean = true,
    val memories: List<Memory> = emptyList(),
    val feedItems: List<RoomMemory> = emptyList(),
    val friendLatestPosts: List<RoomMemory> = emptyList(),
    val myMemories: List<RoomMemory> = emptyList(),
    val knownAuthorProfiles: Map<String, Pair<String, String>> = emptyMap(),
    val isLoadingMoreMemories: Boolean = false,
    val hasMoreMemories: Boolean = false,
    val isRefreshingFeed: Boolean = false,
    val isRefreshingChats: Boolean = false,
    val isLoading: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val permissionDeniedBanner: Boolean = false,
    val newlyCreatedRoom: Room? = null,
    val emailCheckState: EmailCheckUiState = EmailCheckUiState.Idle,
    val isStartingPrivateChat: Boolean = false,
    val snackbarMessage: UiText? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val setUserOnlineUseCase: SetUserOnlineUseCase,
    private val setUserOfflineUseCase: SetUserOfflineUseCase,
    private val createRoomUseCase: CreateRoomUseCase,
    private val deleteRoomUseCase: DeleteRoomUseCase,
    private val joinRoomByCodeUseCase: JoinRoomByCodeUseCase,
    private val observeUserRoomsUseCase: ObserveUserRoomsUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val syncUserChatsUseCase: SyncUserChatsUseCase,
    private val observePrivateChatsUseCase: ObservePrivateChatsUseCase,
    private val syncPrivateChatsUseCase: SyncPrivateChatsUseCase,
    private val findUserByEmailUseCase: FindUserByEmailUseCase,
    private val startPrivateChatUseCase: StartPrivateChatUseCase,
    private val deletePrivateChatUseCase: DeletePrivateChatUseCase,
    private val ensureUserDirectoryUseCase: EnsureUserDirectoryUseCase,
    private val observeMemoriesUseCase: ObserveMemoriesUseCase,
    private val getMemoriesPageUseCase: GetMemoriesPageUseCase,
    private val deleteMemoryUseCase: DeleteMemoryUseCase,
    private val toggleMemoryLikeUseCase: ToggleMemoryLikeUseCase,
    private val updateCustomStatusUseCase: UpdateCustomStatusUseCase,
    private val updateDisplayNameUseCase: UpdateDisplayNameUseCase,
    private val updateProfilePhotoUseCase: UpdateProfilePhotoUseCase,
    private val uploadImageUseCase: UploadImageUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    companion object {
        private const val MEMORY_PAGE_SIZE = 20L
    }

    private val initialCachedRooms = syncUserChatsUseCase.getCachedRooms()
    private val initialCachedPrivateChats = syncPrivateChatsUseCase.getCachedPrivateChats()
    private val initialAllCircles = initialCachedRooms.size > 1

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            currentUserId = getCurrentUserIdUseCase(),
            rooms = initialCachedRooms,
            privateChats = initialCachedPrivateChats,
            selectedFeedRoomId = if (initialAllCircles) null else initialCachedRooms.firstOrNull()?.roomId,
            feedFilterAllCircles = initialAllCircles
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val roomsFlow = MutableStateFlow(initialCachedRooms)
    private val selectedRoomIdFlow = MutableStateFlow(
        if (initialAllCircles) null else initialCachedRooms.firstOrNull()?.roomId
    )
    private val feedFilterAllCirclesFlow = MutableStateFlow(initialAllCircles)
    private val pagedMemoriesByRoom = MutableStateFlow<Map<String, List<Memory>>>(emptyMap())
    private val hasMoreByRoom = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val allCircleMemoriesFlow = MutableStateFlow<List<RoomMemory>>(emptyList())
    private var hasSyncedDirectory = false
    private var widgetSyncJob: Job? = null

    init {
        observeCurrentUser()
        observeUserRooms()
        observePrivateChats()
        observeAllRoomLastMessages()
        observeAllCircleMemories()
        observeDisplayedFeed()
        backgroundSyncChats()
    }

    private fun backgroundSyncChats() {
        viewModelScope.launch {
            syncUserChatsUseCase.syncAll()
                .onSuccess { imageUrls ->
                    ImagePrefetchHelper.prefetch(appContext, imageUrls)
                }
            syncPrivateChatsUseCase.syncAll()
                .onSuccess { imageUrls ->
                    ImagePrefetchHelper.prefetch(appContext, imageUrls)
                }
            refreshKnownProfilesAndWidget()
        }
    }

    fun refreshChats() {
        if (_uiState.value.isRefreshingChats) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingChats = true) }
            syncUserChatsUseCase.syncAll()
                .onSuccess { imageUrls ->
                    ImagePrefetchHelper.prefetch(appContext, imageUrls)
                }
            syncPrivateChatsUseCase.syncAll()
                .onSuccess { imageUrls ->
                    ImagePrefetchHelper.prefetch(appContext, imageUrls)
                }
            refreshKnownProfilesAndWidget()
            _uiState.update { it.copy(isRefreshingChats = false) }
        }
    }

    private fun observeCurrentUser() {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            observeUserProfileUseCase(uid)
                .catch { /* Abaikan error stream sementara */ }
                .collect { user ->
                    _uiState.update { state ->
                        val updated = state.copy(currentUser = user, currentUserId = uid)
                        updated.copy(
                            knownAuthorProfiles = buildKnownAuthorProfiles(
                                rooms = updated.rooms,
                                currentUser = updated.currentUser,
                                privateChats = updated.privateChats
                            )
                        )
                    }
                    if (user != null && user.email.isNotBlank() && !hasSyncedDirectory) {
                        hasSyncedDirectory = true
                        launch { runCatching { ensureUserDirectoryUseCase(user) } }
                    }
                }
        }
    }

    private fun observePrivateChats() {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            observePrivateChatsUseCase(uid)
                .catch { error ->
                    if (isPermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    }
                }
                .collect { chats ->
                    ImagePrefetchHelper.prefetch(
                        appContext,
                        chats.map { it.partnerPhotoUrl(uid) }.filter { it.isNotBlank() }
                    )
                    _uiState.update { state ->
                        val updated = state.copy(privateChats = chats)
                        updated.copy(
                            knownAuthorProfiles = buildKnownAuthorProfiles(
                                rooms = updated.rooms,
                                currentUser = updated.currentUser,
                                privateChats = updated.privateChats
                            )
                        )
                    }
                    scheduleWidgetSync()
                }
        }
    }

    private fun observeUserRooms() {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            observeUserRoomsUseCase(uid)
                .catch { error ->
                    if (isPermissionDenied(error)) {
                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                    } else {
                        _uiState.update {
                            it.copy(snackbarMessage = error.toUiText(R.string.error_load_room_list))
                        }
                    }
                }
                .collect { userRooms ->
                    ImagePrefetchHelper.prefetch(appContext, userRooms.map { it.photoUrl })
                    roomsFlow.value = userRooms
                    _uiState.update { state ->
                        val useAllCircles = when {
                            userRooms.size <= 1 -> false
                            state.selectedFeedRoomId != null &&
                                userRooms.any { it.roomId == state.selectedFeedRoomId } &&
                                !state.feedFilterAllCircles -> false
                            else -> true
                        }
                        val activeFeedRoomId = if (useAllCircles) {
                            null
                        } else {
                            state.selectedFeedRoomId
                                ?.takeIf { id -> userRooms.any { it.roomId == id } }
                                ?: userRooms.firstOrNull()?.roomId
                        }
                        selectedRoomIdFlow.value = activeFeedRoomId
                        feedFilterAllCirclesFlow.value = useAllCircles
                        state.copy(
                            rooms = userRooms,
                            selectedFeedRoomId = activeFeedRoomId,
                            feedFilterAllCircles = useAllCircles,
                            knownAuthorProfiles = buildKnownAuthorProfiles(
                                rooms = userRooms,
                                currentUser = state.currentUser,
                                privateChats = state.privateChats
                            ),
                            permissionDeniedBanner = false
                        )
                    }
                }
        }
    }

    private fun observeAllRoomLastMessages() {
        viewModelScope.launch {
            roomsFlow.flatMapLatest { rooms ->
                if (rooms.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(
                        rooms.map { room ->
                            observeMessagesUseCase(room.roomId)
                                .catch { emit(emptyList()) }
                                .map { messages -> room.roomId to messages.lastOrNull() }
                        }
                    ) { pairs ->
                        buildMap {
                            pairs.forEach { (roomId, lastMessage) ->
                                if (lastMessage != null) put(roomId, lastMessage)
                            }
                        }
                    }
                }
            }.collect { lastMessagesMap ->
                _uiState.update { state ->
                    state.copy(
                        roomLastMessages = lastMessagesMap,
                        knownAuthorProfiles = buildKnownAuthorProfiles(
                            rooms = state.rooms,
                            currentUser = state.currentUser,
                            privateChats = state.privateChats
                        )
                    )
                }
                scheduleWidgetSync()
            }
        }
    }

    private fun observeAllCircleMemories() {
        viewModelScope.launch {
            roomsFlow.flatMapLatest { rooms ->
                if (rooms.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(
                        rooms.map { room ->
                            observeMemoriesUseCase(room.roomId)
                                .catch { error ->
                                    if (isPermissionDenied(error)) {
                                        _uiState.update { it.copy(permissionDeniedBanner = true) }
                                    }
                                    emit(emptyList())
                                }
                                .map { list ->
                                    list.map { memory -> RoomMemory(room = room, memory = memory) }
                                }
                        }
                    ) { arrays ->
                        arrays.toList().flatten()
                    }
                }
            }.collect { combinedMemories ->
                allCircleMemoriesFlow.value = combinedMemories
                val uid = getCurrentUserIdUseCase().orEmpty()
                val friendPosts = combinedMemories
                    .filter { it.memory.createdBy.isNotBlank() && it.memory.createdBy != uid }
                    .sortedByDescending { it.postedTimestamp }
                val myPosts = combinedMemories
                    .filter { it.memory.createdBy == uid }
                    .sortedByDescending { it.sortTimestamp }

                ImagePrefetchHelper.prefetch(
                    appContext,
                    combinedMemories.map { it.memory.coverImageUrl }.filter { it.isNotBlank() }.take(30)
                )

                _uiState.update { state ->
                    state.copy(
                        friendLatestPosts = friendPosts,
                        myMemories = myPosts,
                        knownAuthorProfiles = buildKnownAuthorProfiles(
                            rooms = state.rooms,
                            currentUser = state.currentUser,
                            privateChats = state.privateChats
                        )
                    )
                }
                scheduleWidgetSync()
            }
        }
    }

    private fun observeDisplayedFeed() {
        viewModelScope.launch {
            combine(
                allCircleMemoriesFlow,
                selectedRoomIdFlow,
                feedFilterAllCirclesFlow,
                pagedMemoriesByRoom,
                hasMoreByRoom
            ) { allItems, selectedRoomId, allCircles, pagedMap, moreMap ->
                if (allCircles || selectedRoomId.isNullOrBlank()) {
                    val sorted = allItems.sortedByDescending { it.sortTimestamp }
                    Triple(sorted, false, sorted.map { it.memory })
                } else {
                    val roomItems = allItems.filter { it.room.roomId == selectedRoomId }
                    val roomObj = roomItems.firstOrNull()?.room
                        ?: _uiState.value.rooms.firstOrNull { it.roomId == selectedRoomId }
                    val pagedOlder = pagedMap[selectedRoomId].orEmpty()
                    val mergedMemories = (roomItems.map { it.memory } + pagedOlder)
                        .distinctBy { it.id }
                        .sortedByDescending { it.memoryDate.takeIf { d -> d > 0L } ?: it.createdAt }
                    val mergedItems = if (roomObj != null) {
                        mergedMemories.map { RoomMemory(roomObj, it) }
                    } else {
                        emptyList()
                    }
                    val canLoadMore = moreMap[selectedRoomId] ?: (mergedMemories.size >= MEMORY_PAGE_SIZE.toInt())
                    Triple(mergedItems, canLoadMore, mergedMemories)
                }
            }.collect { (feedItems, hasMore, rawMemories) ->
                _uiState.update {
                    it.copy(
                        feedItems = feedItems,
                        memories = rawMemories,
                        hasMoreMemories = hasMore
                    )
                }
            }
        }
    }

    private fun refreshKnownProfilesAndWidget() {
        _uiState.update { state ->
            state.copy(
                knownAuthorProfiles = buildKnownAuthorProfiles(
                    rooms = state.rooms,
                    currentUser = state.currentUser,
                    privateChats = state.privateChats
                )
            )
        }
        scheduleWidgetSync()
    }

    private fun scheduleWidgetSync() {
        widgetSyncJob?.cancel()
        widgetSyncJob = viewModelScope.launch {
            delay(250)
            val snapshot = _uiState.value
            FriendPostWidgetSyncHelper.syncFromAppState(
                context = appContext,
                currentUserId = snapshot.currentUserId,
                friendMemories = snapshot.friendLatestPosts,
                knownAuthorProfiles = snapshot.knownAuthorProfiles
            )
        }
    }

    fun retrySyncRooms() {
        _uiState.update { it.copy(permissionDeniedBanner = false) }
        backgroundSyncChats()
        observeUserRooms()
        observePrivateChats()
    }

    fun checkUserByEmail(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(emailCheckState = EmailCheckUiState.Checking) }
            findUserByEmailUseCase(email)
                .onSuccess { foundUser ->
                    if (foundUser == null) {
                        _uiState.update {
                            it.copy(
                                emailCheckState = EmailCheckUiState.Error(
                                    UiText.StringResource(R.string.error_user_not_found_email)
                                )
                            )
                        }
                    } else {
                        val uid = getCurrentUserIdUseCase().orEmpty()
                        val expectedChatId = if (uid.isNotBlank()) {
                            PrivateChat.buildChatId(uid, foundUser.uid)
                        } else ""
                        val exists = _uiState.value.privateChats.any { it.chatId == expectedChatId }
                        _uiState.update {
                            it.copy(emailCheckState = EmailCheckUiState.Found(foundUser, exists))
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            emailCheckState = EmailCheckUiState.Error(
                                formatFirestoreError(error, R.string.error_check_user)
                            )
                        )
                    }
                }
        }
    }

    fun resetEmailCheck() {
        _uiState.update {
            it.copy(
                emailCheckState = EmailCheckUiState.Idle,
                isStartingPrivateChat = false
            )
        }
    }

    fun startPrivateChat(partner: User, onChatReady: (PrivateChat) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStartingPrivateChat = true) }
            startPrivateChatUseCase(partner = partner, currentUserHint = _uiState.value.currentUser)
                .onSuccess { chat ->
                    _uiState.update { state ->
                        val updated = (listOf(chat) + state.privateChats.filterNot { it.chatId == chat.chatId })
                            .sortedByDescending { it.latestSortTimestamp() }
                        state.copy(
                            privateChats = updated,
                            isStartingPrivateChat = false,
                            emailCheckState = EmailCheckUiState.Idle
                        )
                    }
                    onChatReady(chat)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isStartingPrivateChat = false,
                            snackbarMessage = formatFirestoreError(error, R.string.error_start_private_chat)
                        )
                    }
                }
        }
    }

    fun deletePrivateChat(chat: PrivateChat) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            deletePrivateChatUseCase(chat.chatId)
                .onSuccess {
                    val uid = getCurrentUserIdUseCase().orEmpty()
                    val partnerName = chat.partnerDisplayName(uid)
                        .ifBlank { UiText.StringResource(R.string.label_friend) }
                    _uiState.update { state ->
                        state.copy(
                            privateChats = state.privateChats.filterNot { it.chatId == chat.chatId },
                            isLoading = false,
                            snackbarMessage = UiText.StringResource(R.string.msg_private_chat_deleted, partnerName)
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = formatFirestoreError(error, R.string.error_delete_private_chat)
                        )
                    }
                }
        }
    }

    fun dismissPermissionBanner() {
        _uiState.update { it.copy(permissionDeniedBanner = false) }
    }

    private fun isPermissionDenied(error: Throwable): Boolean {
        val msg = error.message.orEmpty()
        return msg.contains("PERMISSION_DENIED", ignoreCase = true) ||
            msg.contains("insufficient permissions", ignoreCase = true)
    }

    private fun buildKnownAuthorProfiles(
        rooms: List<Room> = _uiState.value.rooms,
        currentUser: User? = _uiState.value.currentUser,
        privateChats: List<PrivateChat> = _uiState.value.privateChats
    ): Map<String, Pair<String, String>> = buildMap {
        val uid = getCurrentUserIdUseCase().orEmpty()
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
        rooms.forEach { room ->
            syncUserChatsUseCase.getCachedMessages(room.roomId).forEach { msg ->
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
    }

    fun setOnline() {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            runCatching { setUserOnlineUseCase(uid) }
        }
    }

    fun setOffline() {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            runCatching { setUserOfflineUseCase(uid) }
        }
    }

    fun createRoom(roomName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            createRoomUseCase(roomName)
                .onSuccess { room ->
                    addOrUpdateRoom(room)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            newlyCreatedRoom = room
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = error.toUiText(R.string.error_create_room)
                        )
                    }
                }
        }
    }

    fun joinRoomByCode(inviteCode: String, onJoined: (Room) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            joinRoomByCodeUseCase(inviteCode)
                .onSuccess { room ->
                    addOrUpdateRoom(room)
                    _uiState.update { it.copy(isLoading = false) }
                    onJoined(room)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = error.toUiText(R.string.error_invalid_invite_code)
                        )
                    }
                }
        }
    }

    fun deleteRoom(room: Room) {
        val uid = getCurrentUserIdUseCase()
        if (uid.isNullOrBlank() || room.createdBy != uid) {
            _uiState.update {
                it.copy(snackbarMessage = UiText.StringResource(R.string.error_only_creator_delete_room))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            deleteRoomUseCase(room.roomId)
                .onSuccess {
                    val remainingRooms = _uiState.value.rooms.filterNot { it.roomId == room.roomId }
                    roomsFlow.value = remainingRooms
                    _uiState.update { state ->
                        val useAll = remainingRooms.size > 1 && state.feedFilterAllCircles
                        val nextFeedRoomId = if (useAll) {
                            null
                        } else if (state.selectedFeedRoomId == room.roomId) {
                            remainingRooms.firstOrNull()?.roomId
                        } else {
                            state.selectedFeedRoomId
                        }
                        selectedRoomIdFlow.value = nextFeedRoomId
                        feedFilterAllCirclesFlow.value = useAll
                        state.copy(
                            rooms = remainingRooms,
                            selectedFeedRoomId = nextFeedRoomId,
                            feedFilterAllCircles = useAll,
                            isLoading = false,
                            snackbarMessage = UiText.StringResource(R.string.msg_room_deleted, room.roomName)
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = error.toUiText(R.string.error_delete_room)
                        )
                    }
                }
        }
    }

    private fun addOrUpdateRoom(room: Room) {
        _uiState.update { state ->
            val updatedRooms = (listOf(room) + state.rooms.filterNot { it.roomId == room.roomId })
            roomsFlow.value = updatedRooms
            val feedRoomId = if (state.feedFilterAllCircles && updatedRooms.size > 1) {
                null
            } else {
                state.selectedFeedRoomId ?: room.roomId
            }
            selectedRoomIdFlow.value = feedRoomId
            state.copy(
                rooms = updatedRooms,
                selectedFeedRoomId = feedRoomId
            )
        }
    }

    fun selectAllCirclesFeed() {
        feedFilterAllCirclesFlow.value = true
        selectedRoomIdFlow.value = null
        _uiState.update {
            it.copy(
                feedFilterAllCircles = true,
                selectedFeedRoomId = null
            )
        }
    }

    fun selectFeedRoom(roomId: String) {
        feedFilterAllCirclesFlow.value = false
        selectedRoomIdFlow.value = roomId
        _uiState.update {
            it.copy(
                feedFilterAllCircles = false,
                selectedFeedRoomId = roomId
            )
        }
    }

    fun refreshFeed() {
        val state = _uiState.value
        val targetRooms = if (state.feedFilterAllCircles || state.selectedFeedRoomId == null) {
            state.rooms
        } else {
            state.rooms.filter { it.roomId == state.selectedFeedRoomId }
        }
        if (targetRooms.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingFeed = true) }
            var firstFailure: Throwable? = null
            targetRooms.forEach { room ->
                getMemoriesPageUseCase(
                    roomId = room.roomId,
                    pageSize = MEMORY_PAGE_SIZE,
                    lastVisibleTimestamp = null
                ).onSuccess { freshPage ->
                    pagedMemoriesByRoom.update { it + (room.roomId to freshPage) }
                    hasMoreByRoom.update { it + (room.roomId to (freshPage.size >= MEMORY_PAGE_SIZE.toInt())) }
                }.onFailure { error ->
                    if (firstFailure == null) firstFailure = error
                }
            }
            _uiState.update {
                it.copy(
                    isRefreshingFeed = false,
                    knownAuthorProfiles = buildKnownAuthorProfiles(),
                    snackbarMessage = firstFailure?.let { err ->
                        formatFirestoreError(err, R.string.error_refresh_feed)
                    }
                )
            }
            scheduleWidgetSync()
        }
    }

    fun loadMoreMemories() {
        if (_uiState.value.feedFilterAllCircles) return
        val roomId = _uiState.value.selectedFeedRoomId ?: return
        if (_uiState.value.isLoadingMoreMemories || !_uiState.value.hasMoreMemories) return
        val oldestTimestamp = _uiState.value.memories.lastOrNull()?.memoryDate
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreMemories = true) }
            getMemoriesPageUseCase(
                roomId = roomId,
                pageSize = MEMORY_PAGE_SIZE,
                lastVisibleTimestamp = oldestTimestamp
            ).onSuccess { older ->
                pagedMemoriesByRoom.update { current ->
                    val existing = current[roomId].orEmpty()
                    current + (roomId to (existing + older).distinctBy { it.id })
                }
                hasMoreByRoom.update { current ->
                    current + (roomId to (older.size >= MEMORY_PAGE_SIZE.toInt()))
                }
                _uiState.update { it.copy(isLoadingMoreMemories = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingMoreMemories = false,
                        snackbarMessage = formatFirestoreError(error, R.string.error_load_older_stories)
                    )
                }
            }
        }
    }

    fun deleteMemory(roomId: String, memory: Memory) {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            deleteMemoryUseCase(roomId = roomId, memoryId = memory.id)
                .onSuccess {
                    pagedMemoriesByRoom.update { current ->
                        val existing = current[roomId].orEmpty()
                        current + (roomId to existing.filterNot { it.id == memory.id })
                    }
                    _uiState.update { it.copy(snackbarMessage = UiText.StringResource(R.string.msg_story_deleted)) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(snackbarMessage = formatFirestoreError(error, R.string.error_delete_story))
                    }
                }
        }
    }

    fun toggleMemoryLike(roomId: String, memoryId: String) {
        if (roomId.isBlank()) return
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            toggleMemoryLikeUseCase(roomId = roomId, memoryId = memoryId, userId = uid)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(snackbarMessage = error.toUiText(R.string.error_toggle_like))
                    }
                }
        }
    }

    fun updateCustomStatus(status: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            updateCustomStatusUseCase(status)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = UiText.StringResource(R.string.msg_status_updated)
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = error.toUiText(R.string.error_update_status)
                        )
                    }
                }
        }
    }

    fun updateDisplayName(displayName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            updateDisplayNameUseCase(displayName)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = UiText.StringResource(R.string.msg_display_name_updated)
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = error.toUiText(R.string.error_update_display_name)
                        )
                    }
                }
        }
    }

    fun updateProfilePhoto(bytes: ByteArray) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true) }
            uploadImageUseCase(bytes = bytes, folder = "ruangkita/avatars")
                .onSuccess { secureUrl ->
                    updateProfilePhotoUseCase(secureUrl)
                        .onSuccess {
                            _uiState.update {
                                it.copy(
                                    isUploadingPhoto = false,
                                    snackbarMessage = UiText.StringResource(R.string.msg_profile_photo_updated)
                                )
                            }
                        }
                        .onFailure { error ->
                            _uiState.update {
                                it.copy(
                                    isUploadingPhoto = false,
                                    snackbarMessage = error.toUiText(R.string.error_save_profile_photo)
                                )
                            }
                        }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            snackbarMessage = error.toUiText(R.string.error_upload_photo)
                        )
                    }
                }
        }
    }

    fun dismissCreatedRoomDialog() {
        _uiState.update { it.copy(newlyCreatedRoom = null) }
    }

    fun showMessage(message: UiText) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val uid = getCurrentUserIdUseCase()
            if (!uid.isNullOrBlank()) {
                runCatching { setUserOfflineUseCase(uid) }
            }
            FriendPostWidgetSyncHelper.clearOnLogout(appContext)
            logoutUseCase()
            _uiState.update { it.copy(isLoading = false) }
            onLoggedOut()
        }
    }
}
