package com.papermintx.ruangkita.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.ui.chat.components.AttachmentChooserSheet
import com.papermintx.ruangkita.ui.chat.components.CapsuleScheduleDialog
import com.papermintx.ruangkita.ui.chat.components.ChatComposerBar
import com.papermintx.ruangkita.ui.chat.components.ChatMessageBubble
import com.papermintx.ruangkita.ui.chat.components.DateSeparatorChip
import com.papermintx.ruangkita.ui.chat.components.FullScreenImageDialog
import com.papermintx.ruangkita.ui.chat.components.MessageReadersAndActionsSheet
import com.papermintx.ruangkita.ui.chat.components.PendingOutgoingMessageBubble
import com.papermintx.ruangkita.ui.chat.components.RoomInfoBottomSheet
import com.papermintx.ruangkita.ui.chat.components.WallpaperPickerSheet
import com.papermintx.ruangkita.ui.chat.components.isSameCalendarDay
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import com.papermintx.ruangkita.ui.components.ImageSourcePickerSheet
import com.papermintx.ruangkita.ui.components.RoomAvatar
import com.papermintx.ruangkita.ui.components.rememberPhotoCaptureController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    roomId: String,
    roomName: String,
    onNavigateBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val inputMethodManager = remember(context) {
        context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showRoomInfoSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showCapsuleScheduleDialog by remember { mutableStateOf(false) }
    var previewImageMessage by remember { mutableStateOf<Message?>(null) }
    var selectedMessageIdForOptions by remember { mutableStateOf<String?>(null) }

    // Ticker real-time untuk kapsul waktu yang masih terkunci
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasLockedCapsules = remember(uiState.messages, nowMillis) {
        uiState.messages.any { it.type == MessageType.CAPSULE && nowMillis < it.unlockAt }
    }
    LaunchedEffect(hasLockedCapsules) {
        while (hasLockedCapsules) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    // Pastikan status online aktif, read receipts aktif saat chat dibuka, dan typing berhenti saat keluar layar
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setOnline()
                Lifecycle.Event.ON_RESUME -> viewModel.setChatActive(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setChatActive(false)
                Lifecycle.Event.ON_STOP -> {
                    viewModel.setChatActive(false)
                    viewModel.stopTyping()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setChatActive(false)
            viewModel.stopTyping()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
        viewModel.clearSnackbar()
    }

    val reversedMessages = remember(uiState.messages) { uiState.messages.asReversed() }
    val reversedPending = remember(uiState.pendingOutgoingMessages) {
        uiState.pendingOutgoingMessages.asReversed()
    }

    // Tetap di bagian bawah (index 0 pada reverseLayout) saat ada pesan baru masuk & pengguna sedang di bawah
    val totalItemCount = reversedMessages.size + reversedPending.size
    LaunchedEffect(totalItemCount) {
        if (totalItemCount > 0 && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1
        }
    }

    // Muat pesan lebih lama otomatis saat user menggulir mendekati pesan paling atas
    val shouldLoadOlder by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total >= 20 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadOlder, uiState.hasMoreOlderMessages, uiState.isLoadingOlder) {
        if (shouldLoadOlder && uiState.hasMoreOlderMessages && !uiState.isLoadingOlder) {
            viewModel.loadOlderMessages()
        }
    }

    val (chatPhotoController, showChatPhotoSourceSheet) = rememberPhotoCaptureController(
        onPhotoCaptured = { uri, bytes ->
            val fileName = "chat_${System.currentTimeMillis()}.jpg"
            viewModel.attachImage(uri = uri, bytes = bytes, fileName = fileName)
        },
        onError = viewModel::showSnackbar
    )

    val (roomPhotoController, showRoomPhotoSourceSheet) = rememberPhotoCaptureController(
        onPhotoCaptured = { _, bytes ->
            viewModel.updateRoomPhoto(bytes)
        },
        onError = viewModel::showSnackbar
    )

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.setCustomWallpaper(uri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val pickedDoc = withContext(Dispatchers.IO) {
                ChatMediaHelper.readDocument(context, uri)
            }
            if (pickedDoc != null) {
                viewModel.attachDocument(pickedDoc)
            } else {
                viewModel.showSnackbar(UiText.StringResource(R.string.error_read_selected_document))
            }
        }
    }

    val runAfterHidingKeyboard: (() -> Unit) -> Unit = { action ->
        val isImeVisible = ViewCompat.getRootWindowInsets(view)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        focusManager.clearFocus(force = true)
        if (isImeVisible) {
            inputMethodManager?.hideSoftInputFromWindow(view.windowToken, 0)
            coroutineScope.launch {
                delay(160L)
                action()
            }
        } else {
            action()
        }
    }

    val launchImagePicker = {
        runAfterHidingKeyboard {
            chatPhotoController.openSourcePicker()
        }
    }

    val launchRoomPhotoPicker = {
        runAfterHidingKeyboard {
            roomPhotoController.openSourcePicker()
        }
    }

    val launchWallpaperPicker = {
        runAfterHidingKeyboard {
            wallpaperPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val launchDocumentPicker = {
        runAfterHidingKeyboard {
            documentPickerLauncher.launch(arrayOf("*/*"))
        }
    }

    val copyInviteCode: (String) -> Unit = { code ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.clipboard_invite_code), code)
        )
        viewModel.showSnackbar(UiText.StringResource(R.string.msg_invite_code_copied, code))
    }

    val shareInviteCode: (String, String) -> Unit = { title, code ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.chat_share_invite_text, title, code)
            )
        }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.chat_share_room_chooser))
        )
    }

    val displayRoomName = uiState.roomName.ifBlank {
        roomName.ifBlank { stringResource(R.string.chat_default_room_name) }
    }
    val roomPhotoUrl = uiState.room?.photoUrl.orEmpty()
    val memberCount = (uiState.room?.members?.size ?: 1).coerceAtLeast(1)
    val isDarkOrPhotoWallpaper = when (val wp = uiState.wallpaper) {
        is ChatWallpaper.CustomImage -> true
        is ChatWallpaper.Preset -> wp.preset.isDarkBackground
        ChatWallpaper.Default -> false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(shadowElevation = 2.dp) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(onClick = { runAfterHidingKeyboard(onNavigateBack) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    runAfterHidingKeyboard { showRoomInfoSheet = true }
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RoomAvatar(
                                roomName = displayRoomName,
                                photoUrl = roomPhotoUrl,
                                size = 40.dp,
                                showOnlineDot = true,
                                isOnline = uiState.onlineMemberCount > 0
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayRoomName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val typingText = uiState.typingDisplayText?.asString()
                                if (!typingText.isNullOrBlank()) {
                                    TypingStatusLabel(text = typingText)
                                } else {
                                    val statusSummary = if (uiState.onlineMemberCount > 0) {
                                        stringResource(
                                            R.string.chat_members_online,
                                            memberCount,
                                            uiState.onlineMemberCount
                                        )
                                    } else {
                                        stringResource(R.string.chat_members_count, memberCount)
                                    }
                                    Text(
                                        text = statusSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.onlineMemberCount > 0) {
                                            Color(0xFF16A34A)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            runAfterHidingKeyboard { showWallpaperSheet = true }
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = stringResource(R.string.chat_cd_wallpaper)
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            // 1. Layer Wallpaper Privat (hanya terlihat di perangkat pengguna sendiri)
            ChatWallpaperBackground(
                wallpaper = uiState.wallpaper,
                modifier = Modifier.fillMaxSize()
            )

            // 2. Layer Daftar Pesan + Composer Melayang
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (uiState.permissionDeniedBanner) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.firestore_permission_banner_desc),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = viewModel::dismissPermissionBanner,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (reversedMessages.isEmpty() && reversedPending.isEmpty()) {
                        EmptyChatState(
                            roomName = displayRoomName,
                            roomPhotoUrl = roomPhotoUrl,
                            inviteCode = uiState.room?.inviteCode.orEmpty(),
                            onDarkOrPhotoBackground = isDarkOrPhotoWallpaper,
                            onCopyCode = copyInviteCode,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            reverseLayout = true,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 10.dp,
                                bottom = 12.dp
                            )
                        ) {
                            // Pesan yang sedang diunggah selalu tampil paling bawah (index 0 pada reverseLayout)
                            items(
                                items = reversedPending,
                                key = { "pending_${it.localId}" }
                            ) { pending ->
                                PendingOutgoingMessageBubble(
                                    item = pending,
                                    onRetry = { viewModel.retryPendingMessage(pending.localId) },
                                    onRemove = { viewModel.removePendingMessage(pending.localId) },
                                    modifier = Modifier.animateItem()
                                )
                            }

                            itemsIndexed(
                                items = reversedMessages,
                                key = { index, msg ->
                                    msg.messageId.ifBlank { "${msg.senderId}_${msg.timestamp}_$index" }
                                }
                            ) { index, message ->
                                // Pada reverseLayout = true: index + 1 adalah pesan lebih lama (di atasnya),
                                // index - 1 adalah pesan lebih baru (di bawahnya)
                                val olderMessage = reversedMessages.getOrNull(index + 1)
                                val newerMessage = reversedMessages.getOrNull(index - 1)

                                val showDateSeparator = olderMessage == null ||
                                    !isSameCalendarDay(olderMessage.timestamp, message.timestamp)
                                val newerIsNewDay = newerMessage != null &&
                                    !isSameCalendarDay(message.timestamp, newerMessage.timestamp)

                                val isFirstInGroup = olderMessage == null ||
                                    showDateSeparator ||
                                    olderMessage.senderId != message.senderId
                                val isLastInGroup = newerMessage == null ||
                                    newerIsNewDay ||
                                    newerMessage.senderId != message.senderId

                                Column(modifier = Modifier.animateItem()) {
                                    if (showDateSeparator) {
                                        DateSeparatorChip(
                                            timestamp = message.timestamp,
                                            onDarkOrPhotoBackground = isDarkOrPhotoWallpaper
                                        )
                                    }

                                    ChatMessageBubble(
                                        message = message,
                                        isMine = message.senderId == uiState.currentUserId,
                                        isFirstInGroup = isFirstInGroup,
                                        isLastInGroup = isLastInGroup,
                                        nowMillis = nowMillis,
                                        isWhisperRevealed = uiState.activeWhisperMessageId == message.messageId,
                                        whisperRemainingSeconds = uiState.whisperRemainingSeconds,
                                        isDownloadingDocument = uiState.openingDocumentMessageId == message.messageId,
                                        onImageClick = { previewImageMessage = it },
                                        onDocumentClick = { docMsg ->
                                            if (docMsg.documentUrl.isBlank()) {
                                                viewModel.showSnackbar(
                                                    UiText.StringResource(R.string.error_document_url_unavailable)
                                                )
                                                return@ChatMessageBubble
                                            }
                                            coroutineScope.launch {
                                                viewModel.setOpeningDocument(docMsg.messageId)
                                                ChatMediaHelper.downloadAndOpenDocument(
                                                    context = context,
                                                    documentUrl = docMsg.documentUrl,
                                                    documentName = docMsg.documentName,
                                                    mimeType = docMsg.documentMimeType
                                                ).onFailure { error ->
                                                    viewModel.showSnackbar(
                                                        error.toUiText(R.string.error_open_document)
                                                    )
                                                }
                                                viewModel.setOpeningDocument(null)
                                            }
                                        },
                                        onWhisperClick = viewModel::revealWhisperMessage,
                                        onDeleteWhisperNow = { viewModel.deleteWhisperNow(it.messageId) },
                                        onOpenMessageOptions = { msg ->
                                            if (msg.messageId.isNotBlank()) {
                                                runAfterHidingKeyboard {
                                                    selectedMessageIdForOptions = msg.messageId
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            if (reversedMessages.size >= 20 && uiState.hasMoreOlderMessages) {
                                item(key = "load_older") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.isLoadingOlder) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                            ) {
                                                TextButton(onClick = viewModel::loadOlderMessages) {
                                                    Text(stringResource(R.string.chat_load_older))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottom,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                coroutineScope.launch {
                                    if (totalItemCount > 0) {
                                        listState.animateScrollToItem(0)
                                    }
                                }
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.chat_cd_scroll_latest)
                            )
                        }
                    }
                }

                ChatComposerBar(
                    inputText = uiState.inputText,
                    composerMode = uiState.composerMode,
                    capsuleUnlockAt = uiState.capsuleUnlockAt,
                    pendingAttachment = uiState.pendingAttachment,
                    isSending = uiState.isSending,
                    onInputChanged = viewModel::onInputTextChanged,
                    onOpenAttachmentMenu = {
                        runAfterHidingKeyboard { showAttachmentSheet = true }
                    },
                    onPickImageClick = launchImagePicker,
                    onPickDocumentClick = launchDocumentPicker,
                    onClearMode = { viewModel.selectComposerMode(ChatComposerMode.TEXT) },
                    onEditCapsuleTime = { showCapsuleScheduleDialog = true },
                    onClearAttachment = viewModel::clearAttachment,
                    onSendClick = viewModel::sendMessage
                )
            }
        }
    }

    if (showAttachmentSheet) {
        AttachmentChooserSheet(
            onDismiss = { showAttachmentSheet = false },
            onCapturePhoto = {
                runAfterHidingKeyboard { chatPhotoController.launchCamera() }
            },
            onPickImage = {
                runAfterHidingKeyboard { chatPhotoController.launchGallery() }
            },
            onPickDocument = launchDocumentPicker,
            onSelectWhisper = { viewModel.selectComposerMode(ChatComposerMode.WHISPER) },
            onSelectCapsule = {
                viewModel.selectComposerMode(ChatComposerMode.CAPSULE)
                showCapsuleScheduleDialog = true
            }
        )
    }

    if (showChatPhotoSourceSheet) {
        ImageSourcePickerSheet(
            onDismiss = chatPhotoController::dismissSourcePicker,
            onTakePhoto = chatPhotoController::launchCamera,
            onChooseGallery = chatPhotoController::launchGallery
        )
    }

    if (showRoomPhotoSourceSheet) {
        ImageSourcePickerSheet(
            onDismiss = roomPhotoController::dismissSourcePicker,
            onTakePhoto = roomPhotoController::launchCamera,
            onChooseGallery = roomPhotoController::launchGallery
        )
    }

    if (showWallpaperSheet) {
        WallpaperPickerSheet(
            currentWallpaper = uiState.wallpaper,
            onSelectPreset = viewModel::setWallpaperPreset,
            onPickCustomImage = launchWallpaperPicker,
            onResetDefault = viewModel::resetWallpaper,
            onDismiss = { showWallpaperSheet = false }
        )
    }

    if (showCapsuleScheduleDialog) {
        CapsuleScheduleDialog(
            initialUnlockAt = uiState.capsuleUnlockAt,
            onDismiss = { showCapsuleScheduleDialog = false },
            onConfirm = { unlockAt ->
                viewModel.setCapsuleUnlockAt(unlockAt)
                showCapsuleScheduleDialog = false
            }
        )
    }

    if (showRoomInfoSheet) {
        RoomInfoBottomSheet(
            room = uiState.room,
            roomNameFallback = displayRoomName,
            currentUserId = uiState.currentUserId,
            knownNames = uiState.knownSenderNames,
            memberPresences = uiState.memberPresences,
            messages = uiState.messages,
            isUpdatingRoomPhoto = uiState.isUpdatingRoomPhoto,
            isDeletingRoom = uiState.isDeletingRoom,
            onChangeRoomPhotoClick = launchRoomPhotoPicker,
            onOpenWallpaperPicker = { showWallpaperSheet = true },
            onCopyCode = copyInviteCode,
            onShareCode = shareInviteCode,
            onDeleteRoom = {
                viewModel.deleteCurrentRoom {
                    showRoomInfoSheet = false
                    onNavigateBack()
                }
            },
            onDismiss = { showRoomInfoSheet = false }
        )
    }

    previewImageMessage?.let { imgMsg ->
        FullScreenImageDialog(
            message = imgMsg,
            onDismiss = { previewImageMessage = null }
        )
    }

    val selectedMessageForOptions = remember(selectedMessageIdForOptions, uiState.messages) {
        val id = selectedMessageIdForOptions ?: return@remember null
        uiState.messages.firstOrNull { it.messageId == id }
    }
    selectedMessageForOptions?.let { targetMsg ->
        MessageReadersAndActionsSheet(
            message = targetMsg,
            isMine = targetMsg.senderId == uiState.currentUserId,
            onCopyText = { textToCopy ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText(context.getString(R.string.clipboard_message), textToCopy)
                )
                viewModel.showSnackbar(UiText.StringResource(R.string.label_text_copied))
            },
            onDeleteMessage = viewModel::deleteMessage,
            onDismiss = { selectedMessageIdForOptions = null }
        )
    }
}

@Composable
private fun ChatWallpaperBackground(
    wallpaper: ChatWallpaper,
    modifier: Modifier = Modifier
) {
    val defaultTop = MaterialTheme.colorScheme.surfaceContainerLowest
    val defaultBottom = MaterialTheme.colorScheme.surfaceContainerLow
    val patternColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f)

    Box(modifier = modifier) {
        when (wallpaper) {
            ChatWallpaper.Default -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(defaultTop, defaultBottom)))
                )
                SubtleChatPattern(dotColor = patternColor, modifier = Modifier.fillMaxSize())
            }

            is ChatWallpaper.Preset -> {
                val preset = wallpaper.preset
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(preset.startColor, preset.endColor)))
                )
                SubtleChatPattern(
                    dotColor = if (preset.isDarkBackground) {
                        Color.White.copy(alpha = 0.055f)
                    } else {
                        Color.Black.copy(alpha = 0.04f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            is ChatWallpaper.CustomImage -> {
                AsyncImage(
                    model = File(wallpaper.filePath),
                    contentDescription = stringResource(R.string.chat_cd_wallpaper_bg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Scrim lembut agar gelembung pesan tetap kontras dan nyaman dibaca
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                )
            }
        }
    }
}

@Composable
private fun SubtleChatPattern(
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val spacing = 56.dp.toPx()
        val radius = 2.2.dp.toPx()
        var row = 0
        var y = spacing / 2f
        while (y < size.height) {
            val offsetX = if (row % 2 == 0) 0f else spacing / 2f
            var x = offsetX + spacing / 3f
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(x, y)
                )
                x += spacing
            }
            y += spacing
            row++
        }
    }
}

@Composable
private fun TypingStatusLabel(text: String) {
    val transition = rememberInfiniteTransition(label = "typing")
    val bob1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "dot1"
    )
    val bob2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(450, delayMillis = 150), RepeatMode.Reverse),
        label = "dot2"
    )
    val bob3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(450, delayMillis = 300), RepeatMode.Reverse),
        label = "dot3"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(bob1, bob2, bob3).forEach { offsetY ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(4.5.dp)
                        .offset(y = offsetY.dp)
                ) {}
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyChatState(
    roomName: String,
    roomPhotoUrl: String,
    inviteCode: String,
    onDarkOrPhotoBackground: Boolean,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (onDarkOrPhotoBackground) {
            Color.Black.copy(alpha = 0.52f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        },
        shadowElevation = 2.dp,
        modifier = modifier.padding(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (roomPhotoUrl.isNotBlank()) {
                RoomAvatar(
                    roomName = roomName,
                    photoUrl = roomPhotoUrl,
                    size = 72.dp
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.chat_empty_room_title, roomName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (onDarkOrPhotoBackground) Color.White else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.chat_empty_room_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = if (onDarkOrPhotoBackground) {
                    Color.White.copy(alpha = 0.82f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
            if (inviteCode.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { onCopyCode(inviteCode) }) {
                    Text(
                        text = stringResource(R.string.chat_empty_copy_invite, inviteCode),
                        color = if (onDarkOrPhotoBackground) Color(0xFF93C5FD) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
