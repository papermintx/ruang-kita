package com.papermintx.ruangkita.ui.dashboard.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.Room
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.ui.post.components.FullScreenMemoryImageDialog
import com.papermintx.ruangkita.ui.post.components.MemoryCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedTab(
    rooms: List<Room>,
    selectedRoomId: String?,
    feedFilterAllCircles: Boolean,
    feedItems: List<RoomMemory>,
    knownAuthorProfiles: Map<String, Pair<String, String>> = emptyMap(),
    currentUserId: String?,
    isRefreshing: Boolean = false,
    isLoadingMore: Boolean = false,
    hasMoreMemories: Boolean = false,
    onSelectAllCircles: () -> Unit,
    onSelectRoom: (String) -> Unit,
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onToggleLike: (roomId: String, memoryId: String) -> Unit,
    onOpenMemoryDetail: (roomId: String, memoryId: String, focusComment: Boolean) -> Unit,
    onEditPost: (roomId: String, postId: String) -> Unit,
    onDeleteMemory: (roomId: String, memory: Memory) -> Unit = { _, _ -> },
    onCreatePostClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (rooms.isEmpty()) {
        EmptyFeedState(
            title = stringResource(R.string.feed_empty_rooms_title),
            subtitle = stringResource(R.string.feed_empty_rooms_subtitle),
            modifier = modifier.fillMaxSize()
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var fullscreenImageUrl by remember { mutableStateOf<String?>(null) }
    var itemPendingDelete by remember { mutableStateOf<RoomMemory?>(null) }

    val filteredItems = remember(feedItems, searchQuery, knownAuthorProfiles) {
        if (searchQuery.isBlank()) {
            feedItems
        } else {
            val q = searchQuery.trim().lowercase()
            feedItems.filter { item ->
                val authorName = knownAuthorProfiles[item.memory.createdBy]?.first.orEmpty()
                item.memory.title.lowercase().contains(q) ||
                    item.memory.content.lowercase().contains(q) ||
                    item.memory.locationTag.lowercase().contains(q) ||
                    item.room.roomName.lowercase().contains(q) ||
                    authorName.lowercase().contains(q)
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (rooms.size > 1) {
                item(key = "room_chips") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "all_circles_chip") {
                            FilterChip(
                                selected = feedFilterAllCircles,
                                onClick = onSelectAllCircles,
                                leadingIcon = if (feedFilterAllCircles) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else null,
                                label = { Text(stringResource(R.string.feed_filter_all_circles)) }
                            )
                        }
                        items(rooms, key = { it.roomId }) { room ->
                            val isSelected = !feedFilterAllCircles && room.roomId == selectedRoomId
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectRoom(room.roomId) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else null,
                                label = { Text(room.roomName) }
                            )
                        }
                    }
                }
            }

            if (feedItems.isNotEmpty() || searchQuery.isNotBlank()) {
                item(key = "feed_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.feed_search_placeholder)) },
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
            }

            if (feedItems.isEmpty()) {
                item(key = "empty_feed") {
                    EmptyFeedState(
                        title = stringResource(R.string.feed_empty_circle_title),
                        subtitle = stringResource(R.string.feed_empty_circle_subtitle),
                        actionLabel = stringResource(R.string.fab_write_story),
                        onActionClick = onCreatePostClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp)
                    )
                }
            } else if (filteredItems.isEmpty()) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.feed_search_empty, searchQuery),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { searchQuery = "" }) {
                            Text(stringResource(R.string.action_reset_filter))
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.key }) { item ->
                    val memory = item.memory
                    val room = item.room
                    val isLiked = !currentUserId.isNullOrBlank() && memory.isLikedBy(currentUserId)
                    val isOwner = !currentUserId.isNullOrBlank() && memory.createdBy == currentUserId
                    val isRoomCreator = !currentUserId.isNullOrBlank() && room.createdBy == currentUserId
                    val authorProfile = knownAuthorProfiles[memory.createdBy]
                    val authorName = authorProfile?.first?.takeIf { it.isNotBlank() }
                        ?: if (isOwner) stringResource(R.string.label_you)
                        else stringResource(R.string.label_circle_member)
                    val authorPhotoUrl = authorProfile?.second.orEmpty()

                    MemoryCard(
                        memory = memory,
                        authorName = authorName,
                        authorPhotoUrl = authorPhotoUrl,
                        isLiked = isLiked,
                        canEdit = isOwner,
                        canDelete = isOwner || isRoomCreator,
                        roomNameBadge = if (feedFilterAllCircles && rooms.size > 1) {
                            room.roomName.ifBlank { stringResource(R.string.room_unnamed) }
                        } else null,
                        onCardClick = {
                            onOpenMemoryDetail(room.roomId, memory.id, false)
                        },
                        onImageClick = { url -> fullscreenImageUrl = url },
                        onToggleLike = { onToggleLike(room.roomId, memory.id) },
                        onCommentClick = {
                            onOpenMemoryDetail(room.roomId, memory.id, true)
                        },
                        onEditClick = {
                            onEditPost(room.roomId, memory.id)
                        },
                        onDeleteClick = { itemPendingDelete = item }
                    )
                }

                if (!feedFilterAllCircles && searchQuery.isBlank() && (hasMoreMemories || isLoadingMore)) {
                    item(key = "load_more_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(stringResource(R.string.feed_load_more))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fullscreenImageUrl?.let { url ->
        FullScreenMemoryImageDialog(
            imageUrl = url,
            onDismiss = { fullscreenImageUrl = null }
        )
    }

    val targetItemToDelete = itemPendingDelete
    if (targetItemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_story_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val label = targetItemToDelete.memory.title.ifBlank { stringResource(R.string.story_untitled) }
                Text(stringResource(R.string.dialog_delete_story_feed_message, label))
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemPendingDelete = null
                        onDeleteMemory(targetItemToDelete.room.roomId, targetItemToDelete.memory)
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
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EmptyFeedState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.DynamicFeed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(999.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(actionLabel)
            }
        }
    }
}
