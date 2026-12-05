package com.papermintx.ruangkita.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.ui.chat.components.AttachmentChooserSheet
import com.papermintx.ruangkita.ui.chat.components.CapsuleScheduleDialog
import com.papermintx.ruangkita.ui.chat.components.ChatComposerBar
import com.papermintx.ruangkita.ui.chat.components.ChatMessageThreadList
import com.papermintx.ruangkita.ui.chat.components.ChatPermissionDeniedBanner
import com.papermintx.ruangkita.ui.chat.components.ChatWallpaperBackground
import com.papermintx.ruangkita.ui.chat.components.FullScreenImageDialog
import com.papermintx.ruangkita.ui.chat.components.MessageReadersAndActionsSheet
import com.papermintx.ruangkita.ui.chat.components.PrivateChatInfoBottomSheet
import com.papermintx.ruangkita.ui.chat.components.TypingStatusLabel
import com.papermintx.ruangkita.ui.chat.components.WallpaperPickerSheet
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import com.papermintx.ruangkita.ui.components.ImageSourcePickerSheet
import com.papermintx.ruangkita.ui.components.rememberPhotoCaptureController
import com.papermintx.ruangkita.ui.components.RoomAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateChatScreen(
    chatId: String,
    initialPartnerName: String,
    initialPartnerPhotoUrl: String,
    onNavigateBack: () -> Unit,
    viewModel: PrivateChatViewModel = hiltViewModel()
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
    var showInfoSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showCapsuleScheduleDialog by remember { mutableStateOf(false) }
    var previewImageMessage by remember { mutableStateOf<Message?>(null) }
    var selectedMessageIdForOptions by remember { mutableStateOf<String?>(null) }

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

    val totalItemCount = reversedMessages.size + reversedPending.size
    LaunchedEffect(totalItemCount) {
        if (totalItemCount > 0 && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

    val showScrollToBottom by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }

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
            viewModel.attachImage(
                uri = uri,
                bytes = bytes,
                fileName = "dm_${System.currentTimeMillis()}.jpg"
            )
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
            val pickedDoc = withContext(Dispatchers.IO) { ChatMediaHelper.readDocument(context, uri) }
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
        runAfterHidingKeyboard { chatPhotoController.openSourcePicker() }
    }
    val launchWallpaperPicker = {
        runAfterHidingKeyboard {
            wallpaperPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    val launchDocumentPicker = {
        runAfterHidingKeyboard { documentPickerLauncher.launch(arrayOf("*/*")) }
    }

    val displayPartnerName = uiState.partnerName.ifBlank {
        initialPartnerName.ifBlank { stringResource(R.string.chat_private_default_title) }
    }
    val displayPartnerPhoto = uiState.partnerPhotoUrl.ifBlank { initialPartnerPhotoUrl }
    val partnerPresence = uiState.partnerPresence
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
                                .clickable { runAfterHidingKeyboard { showInfoSheet = true } }
                                .padding(vertical = 4.dp)
                        ) {
                            RoomAvatar(
                                roomName = displayPartnerName,
                                photoUrl = displayPartnerPhoto,
                                size = 40.dp,
                                showOnlineDot = true,
                                isOnline = partnerPresence?.isOnline == true
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayPartnerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (uiState.isPartnerTyping) {
                                    TypingStatusLabel(text = stringResource(R.string.status_typing))
                                } else {
                                    val statusText = when {
                                        partnerPresence?.isOnline == true -> stringResource(R.string.status_online)
                                        partnerPresence != null && partnerPresence.lastSeen > 0L ->
                                            stringResource(
                                                R.string.status_last_seen,
                                                formatShortLastSeen(partnerPresence.lastSeen)
                                            )
                                        uiState.partnerEmail.isNotBlank() -> uiState.partnerEmail
                                        else -> stringResource(R.string.chat_private_default_title)
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (partnerPresence?.isOnline == true) {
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
                        IconButton(onClick = { runAfterHidingKeyboard { showWallpaperSheet = true } }) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = stringResource(R.string.chat_cd_wallpaper)
                            )
                        }
                        IconButton(onClick = { runAfterHidingKeyboard { showInfoSheet = true } }) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.chat_cd_private_info)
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
            ChatWallpaperBackground(
                wallpaper = uiState.wallpaper,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (uiState.permissionDeniedBanner) {
                    ChatPermissionDeniedBanner(onDismiss = viewModel::dismissPermissionBanner)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (reversedMessages.isEmpty() && reversedPending.isEmpty()) {
                        EmptyPrivateChatState(
                            partnerName = displayPartnerName,
                            partnerEmail = uiState.partnerEmail,
                            partnerPhotoUrl = displayPartnerPhoto,
                            onDarkOrPhotoBackground = isDarkOrPhotoWallpaper,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        ChatMessageThreadList(
                            listState = listState,
                            reversedMessages = reversedMessages,
                            reversedPending = reversedPending,
                            currentUserId = uiState.currentUserId,
                            nowMillis = nowMillis,
                            activeWhisperMessageId = uiState.activeWhisperMessageId,
                            whisperRemainingSeconds = uiState.whisperRemainingSeconds,
                            openingDocumentMessageId = uiState.openingDocumentMessageId,
                            hasMoreOlderMessages = uiState.hasMoreOlderMessages,
                            isLoadingOlder = uiState.isLoadingOlder,
                            isDarkOrPhotoWallpaper = isDarkOrPhotoWallpaper,
                            showScrollToBottom = showScrollToBottom,
                            onScrollToBottomClick = {
                                coroutineScope.launch {
                                    if (totalItemCount > 0) listState.animateScrollToItem(0)
                                }
                            },
                            onRetryPendingMessage = viewModel::retryPendingMessage,
                            onRemovePendingMessage = viewModel::removePendingMessage,
                            onImageClick = { previewImageMessage = it },
                            onDocumentClick = { docMsg ->
                                if (docMsg.documentUrl.isBlank()) {
                                    viewModel.showSnackbar(
                                        UiText.StringResource(R.string.error_document_url_unavailable)
                                    )
                                    return@ChatMessageThreadList
                                }
                                coroutineScope.launch {
                                    viewModel.setOpeningDocument(docMsg.messageId)
                                    ChatMediaHelper.downloadAndOpenDocument(
                                        context = context,
                                        documentUrl = docMsg.documentUrl,
                                        documentName = docMsg.documentName,
                                        mimeType = docMsg.documentMimeType
                                    ).onFailure { error ->
                                        viewModel.showSnackbar(error.toUiText(R.string.error_open_document))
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
                            },
                            onLoadOlderMessages = viewModel::loadOlderMessages,
                            modifier = Modifier.fillMaxSize()
                        )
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

    if (showInfoSheet) {
        PrivateChatInfoBottomSheet(
            partnerName = displayPartnerName,
            partnerEmail = uiState.partnerEmail,
            partnerPhotoUrl = displayPartnerPhoto,
            partnerPresence = partnerPresence,
            messages = uiState.messages,
            isDeletingChat = uiState.isDeletingChat,
            onOpenWallpaperPicker = { showWallpaperSheet = true },
            onDeleteChat = {
                viewModel.deleteCurrentPrivateChat {
                    showInfoSheet = false
                    onNavigateBack()
                }
            },
            onDismiss = { showInfoSheet = false }
        )
    }

    val imageToPreview = previewImageMessage
    if (imageToPreview != null) {
        FullScreenImageDialog(
            message = imageToPreview,
            onDismiss = { previewImageMessage = null }
        )
    }

    val activeOptionsMessage = remember(selectedMessageIdForOptions, uiState.messages) {
        val targetId = selectedMessageIdForOptions ?: return@remember null
        uiState.messages.firstOrNull { it.messageId == targetId }
    }
    if (activeOptionsMessage != null) {
        MessageReadersAndActionsSheet(
            message = activeOptionsMessage,
            isMine = activeOptionsMessage.senderId == uiState.currentUserId,
            isPrivateChat = true,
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
private fun EmptyPrivateChatState(
    partnerName: String,
    partnerEmail: String,
    partnerPhotoUrl: String,
    onDarkOrPhotoBackground: Boolean,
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
            RoomAvatar(
                roomName = partnerName,
                photoUrl = partnerPhotoUrl,
                size = 72.dp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.private_chat_empty_title, partnerName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (onDarkOrPhotoBackground) Color.White else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (partnerEmail.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = partnerEmail,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (onDarkOrPhotoBackground) {
                        Color(0xFF93C5FD)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.private_chat_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = if (onDarkOrPhotoBackground) {
                    Color.White.copy(alpha = 0.82f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun formatShortLastSeen(lastSeen: Long): String {
    if (lastSeen <= 0L) return ""
    val diff = (System.currentTimeMillis() - lastSeen).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    val hours = minutes / 60L
    return when {
        minutes < 1 -> stringResource(R.string.time_just_now)
        minutes < 60 -> stringResource(R.string.time_minutes_ago, minutes.toInt())
        hours < 24 -> stringResource(R.string.time_hours_ago, hours.toInt())
        else -> SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(lastSeen))
    }
}
