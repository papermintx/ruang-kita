package com.papermintx.ruangkita.ui.dashboard.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.model.PrivateChat
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.ui.components.RoomAvatar
import com.papermintx.ruangkita.ui.dashboard.components.FriendsLatestPostsWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChatTabFilter {
    ALL,
    PRIVATE,
    GROUPS
}

private sealed interface ChatListItem {
    val key: String
    val sortTimestamp: Long

    data class Private(val chat: PrivateChat) : ChatListItem {
        override val key: String = "dm_${chat.chatId}"
        override val sortTimestamp: Long = chat.latestSortTimestamp()
    }

    data class GroupRoom(val room: Room, override val sortTimestamp: Long) : ChatListItem {
        override val key: String = "room_${room.roomId}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomsTab(
    rooms: List<Room>,
    privateChats: List<PrivateChat> = emptyList(),
    roomLastMessages: Map<String, Message> = emptyMap(),
    friendLatestPosts: List<RoomMemory> = emptyList(),
    knownAuthorProfiles: Map<String, Pair<String, String>> = emptyMap(),
    currentUserId: String? = null,
    isRefreshing: Boolean = false,
    permissionDeniedBanner: Boolean = false,
    onRefresh: () -> Unit = {},
    onRetrySyncRooms: () -> Unit = {},
    onDismissPermissionBanner: () -> Unit = {},
    onOpenChat: (roomId: String, roomName: String) -> Unit,
    onOpenPrivateChat: (PrivateChat) -> Unit = {},
    onOpenMemoryDetail: (roomId: String, memoryId: String, focusComment: Boolean) -> Unit = { _, _, _ -> },
    onToggleFriendPostLike: (roomId: String, memoryId: String) -> Unit = { _, _ -> },
    onSeeAllFeedClick: () -> Unit = {},
    onStartPrivateChatClick: () -> Unit = {},
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onCopyInviteCode: (String) -> Unit,
    onDeleteRoomClick: (Room) -> Unit = {},
    onDeletePrivateChatClick: (PrivateChat) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uid = currentUserId.orEmpty()
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatTabFilter.ALL) }

    val filteredPrivateChats = remember(privateChats, searchQuery, uid, activeFilter) {
        if (activeFilter == ChatTabFilter.GROUPS) {
            emptyList()
        } else if (searchQuery.isBlank()) {
            privateChats
        } else {
            val q = searchQuery.trim().lowercase()
            privateChats.filter {
                it.partnerDisplayName(uid).lowercase().contains(q) ||
                    it.partnerEmail(uid).lowercase().contains(q) ||
                    it.lastMessage.lowercase().contains(q)
            }
        }
    }

    val filteredRooms = remember(rooms, searchQuery, activeFilter) {
        if (activeFilter == ChatTabFilter.PRIVATE) {
            emptyList()
        } else if (searchQuery.isBlank()) {
            rooms
        } else {
            val q = searchQuery.trim().lowercase()
            rooms.filter {
                it.roomName.lowercase().contains(q) || it.inviteCode.lowercase().contains(q)
            }
        }
    }

    val unifiedItems = remember(filteredPrivateChats, filteredRooms, roomLastMessages) {
        (filteredPrivateChats.map(ChatListItem::Private) +
            filteredRooms.map { room ->
                val lastTs = roomLastMessages[room.roomId]?.timestamp ?: 0L
                ChatListItem.GroupRoom(room = room, sortTimestamp = maxOf(lastTs, room.createdAt))
            })
            .sortedByDescending { it.sortTimestamp }
    }

    val hasAnyChats = rooms.isNotEmpty() || privateChats.isNotEmpty()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (permissionDeniedBanner) {
                item(key = "permission_banner") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.firestore_permission_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissPermissionBanner,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_close),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.firestore_permission_banner_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = onRetrySyncRooms) {
                                Text(stringResource(R.string.action_retry_reload))
                            }
                        }
                    }
                }
            }

            if (hasAnyChats && searchQuery.isBlank()) {
                item(key = "friends_latest_widget") {
                    FriendsLatestPostsWidget(
                        friendPosts = friendLatestPosts,
                        knownAuthorProfiles = knownAuthorProfiles,
                        currentUserId = currentUserId,
                        onOpenMemoryDetail = onOpenMemoryDetail,
                        onToggleLike = onToggleFriendPostLike,
                        onSeeAllFeedClick = onSeeAllFeedClick
                    )
                }
            }

            if (hasAnyChats) {
                item(key = "chat_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.search_chats_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item(key = "chat_filters") {
                    val filterItems = listOf(
                        ChatTabFilter.ALL to stringResource(R.string.chat_filter_all),
                        ChatTabFilter.PRIVATE to stringResource(R.string.chat_filter_private),
                        ChatTabFilter.GROUPS to stringResource(R.string.chat_filter_groups)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterItems, key = { it.first.name }) { (filter, label) ->
                            val selected = activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else null,
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (!hasAnyChats) {
                item(key = "empty_rooms") {
                    EmptyRoomsState(
                        onStartPrivateChatClick = onStartPrivateChatClick,
                        onCreateRoomClick = onCreateRoomClick,
                        onJoinRoomClick = onJoinRoomClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 36.dp)
                    )
                }
            } else if (unifiedItems.isEmpty()) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.search_chats_empty, searchQuery)
                            } else {
                                stringResource(R.string.search_chats_filter_empty)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (searchQuery.isNotBlank() || activeFilter != ChatTabFilter.ALL) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    activeFilter = ChatTabFilter.ALL
                                }
                            ) {
                                Text(stringResource(R.string.action_reset_filter))
                            }
                        }
                    }
                }
            } else {
                items(unifiedItems, key = { it.key }) { item ->
                    when (item) {
                        is ChatListItem.Private -> {
                            PrivateChatCard(
                                chat = item.chat,
                                currentUserId = uid,
                                onClick = { onOpenPrivateChat(item.chat) },
                                onDeleteClick = { onDeletePrivateChatClick(item.chat) }
                            )
                        }

                        is ChatListItem.GroupRoom -> {
                            RoomCard(
                                room = item.room,
                                lastMessage = roomLastMessages[item.room.roomId],
                                currentUserId = uid,
                                canDelete = !currentUserId.isNullOrBlank() && item.room.createdBy == currentUserId,
                                onClick = { onOpenChat(item.room.roomId, item.room.roomName) },
                                onCopyInviteCode = { onCopyInviteCode(item.room.inviteCode) },
                                onDeleteClick = { onDeleteRoomClick(item.room) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateChatCard(
    chat: PrivateChat,
    currentUserId: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val partnerName = chat.partnerDisplayName(currentUserId, stringResource(R.string.label_friend))
    val partnerEmail = chat.partnerEmail(currentUserId)
    val partnerPhoto = chat.partnerPhotoUrl(currentUserId)
    val preview = formatPrivateChatPreview(chat.lastMessage, partnerEmail)
    val timeLabel = remember(chat.lastMessageAt, chat.createdAt) {
        val ts = chat.latestSortTimestamp()
        if (ts > 0L) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts)) else ""
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoomAvatar(
                roomName = partnerName,
                photoUrl = partnerPhoto,
                size = 52.dp
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = partnerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (timeLabel.isNotBlank()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_delete_private),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomCard(
    room: Room,
    lastMessage: Message?,
    currentUserId: String,
    canDelete: Boolean,
    onClick: () -> Unit,
    onCopyInviteCode: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val timeLabel = remember(lastMessage?.timestamp, room.createdAt) {
        val ts = lastMessage?.timestamp?.takeIf { it > 0L } ?: 0L
        if (ts > 0L) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts)) else ""
    }

    val lastMessagePreview = formatRoomLastMessagePreview(
        message = lastMessage,
        currentUserId = currentUserId
    )

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoomAvatar(
                roomName = room.roomName.ifBlank { stringResource(R.string.app_name) },
                photoUrl = room.photoUrl,
                size = 52.dp
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.roomName.ifBlank { stringResource(R.string.room_unnamed) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = stringResource(
                                R.string.room_member_count,
                                room.members.size.coerceAtLeast(1)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = lastMessagePreview.ifBlank {
                        stringResource(R.string.room_invite_code_subtitle, room.inviteCode)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (timeLabel.isNotBlank()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (room.inviteCode.isNotBlank()) {
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(R.string.room_action_copy_code, room.inviteCode))
                            },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyInviteCode()
                            }
                        )
                    }
                    if (canDelete) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.room_action_delete),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomsState(
    onStartPrivateChatClick: () -> Unit,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_rooms_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_rooms_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onStartPrivateChatClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.dialog_room_chooser_private))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCreateRoomClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.dialog_room_chooser_create))
            }
            OutlinedButton(
                onClick = onJoinRoomClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.dialog_join_room_title))
            }
        }
    }
}

@Composable
private fun formatRoomLastMessagePreview(
    message: Message?,
    currentUserId: String
): String {
    message ?: return ""
    val senderPrefix = when {
        message.senderId == currentUserId -> "${stringResource(R.string.label_you)}: "
        message.senderName.isNotBlank() -> "${message.senderName}: "
        else -> ""
    }
    val body = when (message.type) {
        MessageType.IMAGE -> message.content.ifBlank { stringResource(R.string.preview_image) }
        MessageType.DOCUMENT -> stringResource(
            R.string.preview_document,
            message.documentName.ifBlank { stringResource(R.string.label_document) }
        )
        MessageType.WHISPER -> stringResource(R.string.preview_whisper)
        MessageType.CAPSULE -> stringResource(R.string.preview_capsule)
        MessageType.TEXT -> message.content
    }
    return if (body.isBlank()) "" else "$senderPrefix$body"
}

@Composable
private fun formatPrivateChatPreview(lastMessage: String, partnerEmail: String): String {
    if (lastMessage.isBlank()) {
        return partnerEmail.ifBlank { stringResource(R.string.private_chat_tap_to_start) }
    }
    return when {
        lastMessage == PrivateChat.PREVIEW_IMAGE_TOKEN || lastMessage == "📷 Foto" ->
            stringResource(R.string.preview_image)
        lastMessage.startsWith(PrivateChat.PREVIEW_DOCUMENT_TOKEN_PREFIX) -> {
            val docName = lastMessage.removePrefix(PrivateChat.PREVIEW_DOCUMENT_TOKEN_PREFIX)
                .ifBlank { stringResource(R.string.label_document) }
            stringResource(R.string.preview_document, docName)
        }
        lastMessage == PrivateChat.PREVIEW_WHISPER_TOKEN || lastMessage == "🔒 Pesan Rahasia" ->
            stringResource(R.string.preview_whisper)
        lastMessage == PrivateChat.PREVIEW_CAPSULE_TOKEN || lastMessage == "⏳ Kapsul Waktu" ->
            stringResource(R.string.preview_capsule)
        else -> lastMessage
    }
}
