package com.papermintx.ruangkita.ui.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.navigation.BottomBarItem
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.components.RoomAvatar
import com.papermintx.ruangkita.ui.dashboard.components.CreateRoomDialog
import com.papermintx.ruangkita.ui.dashboard.components.EditDisplayNameDialog
import com.papermintx.ruangkita.ui.dashboard.components.EditStatusDialog
import com.papermintx.ruangkita.ui.dashboard.components.JoinRoomDialog
import com.papermintx.ruangkita.ui.dashboard.components.LogoutConfirmDialog
import com.papermintx.ruangkita.ui.dashboard.components.RoomActionChooserDialog
import com.papermintx.ruangkita.ui.dashboard.components.RoomCreatedDialog
import com.papermintx.ruangkita.ui.dashboard.components.StartPrivateChatDialog
import com.papermintx.ruangkita.ui.dashboard.tabs.ChatRoomsTab
import com.papermintx.ruangkita.ui.dashboard.tabs.FeedTab
import com.papermintx.ruangkita.ui.dashboard.tabs.ProfileTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onOpenChat: (roomId: String, roomName: String) -> Unit,
    onOpenPrivateChat: (chatId: String, partnerName: String, partnerPhotoUrl: String) -> Unit,
    onCreatePost: (roomId: String?) -> Unit,
    onEditPost: (roomId: String, postId: String) -> Unit,
    onOpenMemoryDetail: (roomId: String, memoryId: String, focusComment: Boolean) -> Unit,
    onLogout: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val tabs = BottomBarItem.items
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = tabs[pagerState.currentPage]

    var showRoomChooserDialog by remember { mutableStateOf(false) }
    var showPrivateChatDialog by remember { mutableStateOf(false) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showJoinRoomDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showEditStatusDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var roomPendingDelete by remember { mutableStateOf<Room?>(null) }
    var privateChatPendingDelete by remember { mutableStateOf<PrivateChat?>(null) }

    // Tekan tombol Kembali saat berada di tab Cerita/Profil akan kembali ke tab utama Obrolan dulu
    BackHandler(enabled = pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    LaunchedEffect(requestedTabIndex) {
        val target = requestedTabIndex ?: return@LaunchedEffect
        val safeTarget = target.coerceIn(0, tabs.lastIndex)
        if (pagerState.currentPage != safeTarget) {
            pagerState.animateScrollToPage(safeTarget)
        }
        onConsumeRequestedTab()
    }

    // Sinkronkan status presence online/offline mengikuti lifecycle Activity agar tidak terpicu offline saat navigasi ke ChatScreen
    val activityLifecycleOwner = remember(context) { context.findActivity() } ?: lifecycleOwner
    DisposableEffect(activityLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setOnline()
                Lifecycle.Event.ON_STOP -> viewModel.setOffline()
                else -> Unit
            }
        }
        activityLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { activityLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.asString(context))
        viewModel.clearSnackbar()
    }

    val copyInviteCode: (String) -> Unit = { code ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.clipboard_invite_code), code)
        )
        viewModel.showMessage(UiText.StringResource(R.string.msg_invite_code_copied, code))
    }

    val openPostCreator: () -> Unit = {
        val roomId = uiState.selectedFeedRoomId ?: uiState.rooms.firstOrNull()?.roomId
        if (roomId.isNullOrBlank()) {
            viewModel.showMessage(
                UiText.StringResource(R.string.msg_join_or_create_room_first)
            )
        } else {
            onCreatePost(roomId)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "dashboard_title"
                        ) { tab ->
                            Text(
                                text = when (tab) {
                                    BottomBarItem.ChatRooms -> stringResource(R.string.dashboard_title_chat_rooms)
                                    BottomBarItem.Feed -> stringResource(R.string.dashboard_title_feed)
                                    BottomBarItem.Profile -> stringResource(R.string.dashboard_title_profile)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        if (selectedTab != BottomBarItem.Profile) {
                            val me = uiState.currentUser
                            val profileTabIndex = tabs.indexOf(BottomBarItem.Profile)
                            RoomAvatar(
                                roomName = me?.displayName?.ifBlank { me.email }
                                    ?: stringResource(R.string.label_me),
                                photoUrl = me?.photoUrl.orEmpty(),
                                size = 34.dp,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (profileTabIndex >= 0) {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(profileTabIndex)
                                            }
                                        }
                                    }
                            )
                        }
                    }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, item ->
                    val isSelected = pagerState.currentPage == index
                    val itemTitle = stringResource(item.titleRes)
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (pagerState.currentPage != index) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = itemTitle
                            )
                        },
                        label = { Text(itemTitle) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dashboard_fab"
            ) { tab ->
                when (tab) {
                    BottomBarItem.ChatRooms -> {
                        ExtendedFloatingActionButton(
                            onClick = { showRoomChooserDialog = true },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.fab_new_chat)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    BottomBarItem.Feed -> {
                        ExtendedFloatingActionButton(
                            onClick = openPostCreator,
                            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            text = { Text(stringResource(R.string.fab_write_story)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    BottomBarItem.Profile -> Unit
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 2,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (tabs[page]) {
                BottomBarItem.ChatRooms -> {
                    val feedTabIndex = tabs.indexOf(BottomBarItem.Feed)
                    ChatRoomsTab(
                        rooms = uiState.rooms,
                        privateChats = uiState.privateChats,
                        roomLastMessages = uiState.roomLastMessages,
                        friendLatestPosts = uiState.friendLatestPosts,
                        knownAuthorProfiles = uiState.knownAuthorProfiles,
                        currentUserId = uiState.currentUserId,
                        isRefreshing = uiState.isRefreshingChats,
                        permissionDeniedBanner = uiState.permissionDeniedBanner,
                        onRefresh = viewModel::refreshChats,
                        onRetrySyncRooms = viewModel::retrySyncRooms,
                        onDismissPermissionBanner = viewModel::dismissPermissionBanner,
                        onOpenChat = onOpenChat,
                        onOpenPrivateChat = { chat ->
                            val uid = uiState.currentUserId.orEmpty()
                            onOpenPrivateChat(
                                chat.chatId,
                                chat.partnerDisplayName(uid),
                                chat.partnerPhotoUrl(uid)
                            )
                        },
                        onOpenMemoryDetail = onOpenMemoryDetail,
                        onToggleFriendPostLike = viewModel::toggleMemoryLike,
                        onSeeAllFeedClick = {
                            if (feedTabIndex >= 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(feedTabIndex)
                                }
                            }
                        },
                        onStartPrivateChatClick = {
                            viewModel.resetEmailCheck()
                            showPrivateChatDialog = true
                        },
                        onCreateRoomClick = { showCreateRoomDialog = true },
                        onJoinRoomClick = { showJoinRoomDialog = true },
                        onCopyInviteCode = copyInviteCode,
                        onDeleteRoomClick = { roomPendingDelete = it },
                        onDeletePrivateChatClick = { privateChatPendingDelete = it }
                    )
                }

                BottomBarItem.Feed -> {
                    FeedTab(
                        rooms = uiState.rooms,
                        selectedRoomId = uiState.selectedFeedRoomId,
                        feedFilterAllCircles = uiState.feedFilterAllCircles,
                        feedItems = uiState.feedItems,
                        knownAuthorProfiles = uiState.knownAuthorProfiles,
                        currentUserId = uiState.currentUserId,
                        isRefreshing = uiState.isRefreshingFeed,
                        isLoadingMore = uiState.isLoadingMoreMemories,
                        hasMoreMemories = uiState.hasMoreMemories,
                        onSelectAllCircles = viewModel::selectAllCirclesFeed,
                        onSelectRoom = viewModel::selectFeedRoom,
                        onRefresh = viewModel::refreshFeed,
                        onLoadMore = viewModel::loadMoreMemories,
                        onToggleLike = viewModel::toggleMemoryLike,
                        onOpenMemoryDetail = onOpenMemoryDetail,
                        onEditPost = onEditPost,
                        onDeleteMemory = viewModel::deleteMemory,
                        onCreatePostClick = openPostCreator
                    )
                }

                BottomBarItem.Profile -> {
                    ProfileTab(
                        user = uiState.currentUser,
                        roomsCount = uiState.rooms.size,
                        friendsCount = uiState.privateChats.size,
                        myMemories = uiState.myMemories,
                        isUploadingPhoto = uiState.isUploadingPhoto,
                        onPhotoSelected = viewModel::updateProfilePhoto,
                        onPhotoError = viewModel::showMessage,
                        onEditNameClick = { showEditNameDialog = true },
                        onEditStatusClick = { showEditStatusDialog = true },
                        onOpenMemoryDetail = { roomId, memoryId ->
                            onOpenMemoryDetail(roomId, memoryId, false)
                        },
                        onCreatePostClick = openPostCreator,
                        onShowMessage = viewModel::showMessage,
                        onLogoutClick = { showLogoutDialog = true }
                    )
                }
            }
        }
    }

    if (showRoomChooserDialog) {
        RoomActionChooserDialog(
            onDismiss = { showRoomChooserDialog = false },
            onSelectPrivateChat = {
                showRoomChooserDialog = false
                viewModel.resetEmailCheck()
                showPrivateChatDialog = true
            },
            onSelectCreate = {
                showRoomChooserDialog = false
                showCreateRoomDialog = true
            },
            onSelectJoin = {
                showRoomChooserDialog = false
                showJoinRoomDialog = true
            }
        )
    }

    if (showPrivateChatDialog) {
        StartPrivateChatDialog(
            emailCheckState = uiState.emailCheckState,
            isStartingChat = uiState.isStartingPrivateChat,
            onEmailChanged = viewModel::resetEmailCheck,
            onCheckEmail = viewModel::checkUserByEmail,
            onStartChat = { partner ->
                viewModel.startPrivateChat(partner) { chat ->
                    showPrivateChatDialog = false
                    val uid = uiState.currentUserId.orEmpty()
                    onOpenPrivateChat(
                        chat.chatId,
                        chat.partnerDisplayName(uid),
                        chat.partnerPhotoUrl(uid)
                    )
                }
            },
            onDismiss = {
                showPrivateChatDialog = false
                viewModel.resetEmailCheck()
            }
        )
    }

    if (showCreateRoomDialog) {
        CreateRoomDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showCreateRoomDialog = false },
            onCreateRoom = { roomName ->
                viewModel.createRoom(roomName) {
                    showCreateRoomDialog = false
                }
            }
        )
    }

    uiState.newlyCreatedRoom?.let { createdRoom ->
        RoomCreatedDialog(
            room = createdRoom,
            onCopyCode = copyInviteCode,
            onOpenChat = { room ->
                viewModel.dismissCreatedRoomDialog()
                onOpenChat(room.roomId, room.roomName)
            },
            onDismiss = viewModel::dismissCreatedRoomDialog
        )
    }

    if (showJoinRoomDialog) {
        JoinRoomDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showJoinRoomDialog = false },
            onJoinRoom = { code ->
                viewModel.joinRoomByCode(code) { joinedRoom ->
                    showJoinRoomDialog = false
                    onOpenChat(joinedRoom.roomId, joinedRoom.roomName)
                }
            }
        )
    }

    if (showEditNameDialog) {
        EditDisplayNameDialog(
            currentName = uiState.currentUser?.displayName.orEmpty(),
            isLoading = uiState.isLoading,
            onDismiss = { showEditNameDialog = false },
            onSaveName = { newName ->
                viewModel.updateDisplayName(newName) {
                    showEditNameDialog = false
                }
            }
        )
    }

    if (showEditStatusDialog) {
        EditStatusDialog(
            currentStatus = uiState.currentUser?.customStatus.orEmpty(),
            isLoading = uiState.isLoading,
            onDismiss = { showEditStatusDialog = false },
            onSaveStatus = { newStatus ->
                viewModel.updateCustomStatus(newStatus) {
                    showEditStatusDialog = false
                }
            }
        )
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showLogoutDialog = false },
            onConfirmLogout = {
                viewModel.logout {
                    showLogoutDialog = false
                    onLogout()
                }
            }
        )
    }

    val targetRoomToDelete = roomPendingDelete
    if (targetRoomToDelete != null) {
        AlertDialog(
            onDismissRequest = { roomPendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_room_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_delete_room_message,
                        targetRoomToDelete.roomName.ifBlank { stringResource(R.string.label_this) }
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomPendingDelete = null
                        viewModel.deleteRoom(targetRoomToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { roomPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    val targetPrivateChatToDelete = privateChatPendingDelete
    if (targetPrivateChatToDelete != null) {
        val uid = uiState.currentUserId.orEmpty()
        val partnerName = targetPrivateChatToDelete.partnerDisplayName(
            uid,
            stringResource(R.string.label_friend)
        )
        AlertDialog(
            onDismissRequest = { privateChatPendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_private_chat_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_private_chat_message, partnerName)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        privateChatPendingDelete = null
                        viewModel.deletePrivateChat(targetPrivateChatToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { privateChatPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
