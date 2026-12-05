package com.papermintx.ruangkita.ui.post

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.MemoryComment
import com.papermintx.ruangkita.core.domain.model.MemoryStyleConfig
import com.papermintx.ruangkita.ui.components.CachedNetworkImage
import com.papermintx.ruangkita.ui.components.RoomAvatar
import com.papermintx.ruangkita.ui.post.components.FullScreenMemoryImageDialog
import com.papermintx.ruangkita.ui.post.components.MemoryAppearance
import com.papermintx.ruangkita.ui.post.components.MemoryThemePreset
import com.papermintx.ruangkita.ui.post.components.estimateReadingMinutes
import com.papermintx.ruangkita.ui.post.components.formatMemoryRelativeTime
import com.papermintx.ruangkita.ui.post.components.resolveMemoryAppearance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemoryDetailScreen(
    focusComment: Boolean = false,
    onNavigateBack: () -> Unit,
    onEditPost: (roomId: String, postId: String) -> Unit,
    viewModel: MemoryDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val commentFocusRequester = remember { FocusRequester() }

    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var commentPendingDelete by remember { mutableStateOf<MemoryComment?>(null) }
    var fullscreenImageUrl by remember { mutableStateOf<String?>(null) }

    val memory = uiState.memory
    val appearance = resolveMemoryAppearance(memory?.styleConfig ?: MemoryStyleConfig())
    val animatedBg by animateColorAsState(appearance.containerColor, label = "detail_bg")
    val animatedInk by animateColorAsState(appearance.contentColor, label = "detail_ink")

    LaunchedEffect(uiState.memoryDeleted) {
        if (uiState.memoryDeleted) {
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
        viewModel.clearSnackbar()
    }

    LaunchedEffect(focusComment, memory?.id) {
        if (focusComment && memory != null) {
            listState.animateScrollToItem(1)
            runCatching { commentFocusRequester.requestFocus() }
        }
    }

    Scaffold(
        containerColor = animatedBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = animatedBg,
                    titleContentColor = animatedInk,
                    navigationIconContentColor = animatedInk,
                    actionIconContentColor = animatedInk
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = uiState.room?.roomName?.ifBlank { stringResource(R.string.dashboard_title_feed) }
                                ?: stringResource(R.string.dashboard_title_feed),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (memory != null && appearance.themePreset != MemoryThemePreset.DEFAULT) {
                            Text(
                                text = stringResource(appearance.themePreset.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = appearance.accentColor
                            )
                        }
                    }
                },
                actions = {
                    if (memory != null) {
                        val isLiked = uiState.currentUserId.isNotBlank() &&
                            memory.isLikedBy(uiState.currentUserId)

                        IconButton(onClick = viewModel::toggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.memory_cd_like),
                                tint = if (isLiked) Color(0xFFEF4444) else animatedInk
                            )
                        }

                        IconButton(
                            onClick = {
                                val textToCopy = buildString {
                                    if (memory.title.isNotBlank()) {
                                        append(memory.title)
                                        append("\n\n")
                                    }
                                    append(memory.content)
                                }.trim()
                                if (textToCopy.isNotBlank()) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.clipboard_story), textToCopy))
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.memory_cd_copy)
                            )
                        }

                        if (uiState.isOwner || uiState.canDeleteMemory) {
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.cd_options)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (uiState.isOwner) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.memory_action_edit)) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onEditPost(uiState.roomId, memory.id)
                                            }
                                        )
                                    }
                                    if (uiState.canDeleteMemory) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(R.string.memory_action_delete),
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                showDeleteConfirm = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = appearance.accentColor)
                        }
                    }

                    memory == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.memory_not_found),
                                style = MaterialTheme.typography.bodyLarge,
                                color = appearance.mutedColor
                            )
                        }
                    }

                    else -> {
                        val authorProfile = uiState.knownAuthorProfiles[memory.createdBy]
                        val authorName = authorProfile?.first?.takeIf { it.isNotBlank() }
                            ?: if (uiState.isOwner) stringResource(R.string.label_you) else stringResource(R.string.label_circle_member)
                        val authorPhoto = authorProfile?.second.orEmpty()
                        val isLiked = uiState.currentUserId.isNotBlank() && memory.isLikedBy(uiState.currentUserId)
                        val memoryDateFull = remember(memory.memoryDate) {
                            val ts = memory.memoryDate.takeIf { it > 0L } ?: memory.createdAt
                            if (ts > 0L) {
                                SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(ts))
                            } else ""
                        }
                        val readingMinutes = remember(memory.content) {
                            estimateReadingMinutes(memory.content)
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Konten cerita lengkap
                            item(key = "story_body") {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Penulis & waktu
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        RoomAvatar(
                                            roomName = authorName,
                                            photoUrl = authorPhoto,
                                            size = 44.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = authorName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = animatedInk
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.memory_uploaded_at,
                                                    formatMemoryRelativeTime(
                                                        memory.createdAt.takeIf { it > 0L } ?: memory.memoryDate
                                                    )
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = appearance.mutedColor
                                            )
                                        }
                                    }

                                    // Cover image besar
                                    if (memory.hasCoverImage) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 10f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { fullscreenImageUrl = memory.coverImageUrl }
                                        ) {
                                            CachedNetworkImage(
                                                imageUrl = memory.coverImageUrl,
                                                contentDescription = stringResource(R.string.memory_cd_story_photo),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    // Metadata tanggal momen, lokasi, waktu baca
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (memoryDateFull.isNotBlank()) {
                                            DetailMetaChip(
                                                icon = Icons.Default.CalendarToday,
                                                text = memoryDateFull,
                                                containerColor = appearance.chipContainerColor,
                                                contentColor = appearance.accentColor
                                            )
                                        }
                                        if (memory.locationTag.isNotBlank()) {
                                            DetailMetaChip(
                                                icon = Icons.Default.LocationOn,
                                                text = memory.locationTag,
                                                containerColor = appearance.quoteContainerColor,
                                                contentColor = appearance.mutedColor
                                            )
                                        }
                                        if (memory.content.isNotBlank()) {
                                            DetailMetaChip(
                                                icon = Icons.Outlined.AutoStories,
                                                text = stringResource(R.string.memory_reading_time, readingMinutes),
                                                containerColor = appearance.quoteContainerColor,
                                                contentColor = appearance.mutedColor
                                            )
                                        }
                                    }

                                    // Judul lengkap
                                    if (memory.title.isNotBlank()) {
                                        Text(
                                            text = memory.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = appearance.fontFamily,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 32.sp,
                                                color = animatedInk
                                            )
                                        )
                                    }

                                    // Isi cerita teks biasa penuh
                                    if (memory.content.isNotBlank()) {
                                        Text(
                                            text = memory.content,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = appearance.fontFamily,
                                                fontSize = 16.sp,
                                                lineHeight = 26.sp,
                                                color = animatedInk
                                            )
                                        )
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    HorizontalDivider(color = appearance.borderColor)

                                    // Bar Like & Komentar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = viewModel::toggleLike,
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isLiked) {
                                                Color(0xFFEF4444).copy(alpha = 0.14f)
                                            } else {
                                                appearance.quoteContainerColor
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLiked) Color(0xFFEF4444).copy(alpha = 0.35f) else appearance.borderColor
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                                    contentDescription = stringResource(R.string.memory_cd_like),
                                                    tint = if (isLiked) Color(0xFFEF4444) else appearance.mutedColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isLiked) {
                                                        stringResource(R.string.memory_liked_count, memory.likeCount)
                                                    } else {
                                                        stringResource(R.string.memory_like_count, memory.likeCount)
                                                    },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isLiked) Color(0xFFEF4444) else animatedInk
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Comment,
                                                contentDescription = null,
                                                tint = appearance.mutedColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.memory_comments_count, uiState.comments.size),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = animatedInk
                                            )
                                        }
                                    }
                                }
                            }

                            // Header / Empty state komentar
                            if (uiState.comments.isEmpty()) {
                                item(key = "comments_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = appearance.quoteContainerColor,
                                        border = BorderStroke(1.dp, appearance.borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.memory_comments_empty),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = appearance.mutedColor,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(uiState.comments, key = { it.commentId }) { comment ->
                                    val canDeleteComment = uiState.currentUserId.isNotBlank() &&
                                        (comment.userId == uiState.currentUserId || uiState.isRoomCreator)

                                    CommentItemCard(
                                        comment = comment,
                                        canDelete = canDeleteComment,
                                        appearance = appearance,
                                        onDeleteClick = { commentPendingDelete = comment }
                                    )
                                }
                            }

                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }

            if (memory != null) {
                CommentComposerBar(
                    value = uiState.commentInput,
                    onValueChange = viewModel::onCommentInputChange,
                    isSubmitting = uiState.isSubmittingComment,
                    appearance = appearance,
                    focusRequester = commentFocusRequester,
                    onSendClick = viewModel::submitComment
                )
            }
        }
    }

    fullscreenImageUrl?.let { url ->
        FullScreenMemoryImageDialog(
            imageUrl = url,
            title = memory?.title.orEmpty(),
            onDismiss = { fullscreenImageUrl = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.dialog_delete_story_title)) },
            text = { Text(stringResource(R.string.memory_delete_confirm_desc)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteMemory()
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
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    commentPendingDelete?.let { targetComment ->
        AlertDialog(
            onDismissRequest = { commentPendingDelete = null },
            title = { Text(stringResource(R.string.memory_delete_comment_title)) },
            text = { Text(stringResource(R.string.memory_delete_comment_desc, targetComment.userName)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteComment(targetComment.commentId)
                        commentPendingDelete = null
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
                TextButton(onClick = { commentPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun DetailMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun CommentItemCard(
    comment: MemoryComment,
    canDelete: Boolean,
    appearance: MemoryAppearance,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = appearance.quoteContainerColor,
        border = BorderStroke(1.dp, appearance.borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoomAvatar(
                roomName = comment.userName.ifBlank { stringResource(R.string.label_member) },
                photoUrl = comment.userPhotoUrl,
                size = 34.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = comment.userName.ifBlank { stringResource(R.string.label_member) },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = appearance.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatMemoryRelativeTime(comment.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = appearance.mutedColor
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.memory_cd_delete_comment),
                                tint = appearance.mutedColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = comment.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appearance.contentColor
                )
            }
        }
    }
}

@Composable
private fun CommentComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    isSubmitting: Boolean,
    appearance: MemoryAppearance,
    focusRequester: FocusRequester,
    onSendClick: () -> Unit
) {
    Surface(
        color = appearance.containerColor,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = appearance.borderColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.memory_comment_placeholder),
                            color = appearance.mutedColor
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = appearance.contentColor,
                        unfocusedTextColor = appearance.contentColor,
                        focusedContainerColor = appearance.quoteContainerColor,
                        unfocusedContainerColor = appearance.quoteContainerColor,
                        focusedBorderColor = appearance.accentColor.copy(alpha = 0.6f),
                        unfocusedBorderColor = appearance.borderColor,
                        cursorColor = appearance.accentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )

                Surface(
                    onClick = onSendClick,
                    enabled = value.isNotBlank() && !isSubmitting,
                    shape = CircleShape,
                    color = if (value.isNotBlank()) appearance.accentColor else appearance.quoteContainerColor,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.memory_cd_send_comment),
                                tint = if (value.isNotBlank()) Color.White else appearance.mutedColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
