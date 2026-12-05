package com.papermintx.ruangkita.ui.chat.components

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.ui.chat.ChatWallpaper
import com.papermintx.ruangkita.ui.chat.PendingOutgoingMessage
import java.io.File

@Composable
fun ChatPermissionDeniedBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth()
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
                onClick = onDismiss,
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

@Composable
fun ChatMessageThreadList(
    listState: LazyListState,
    reversedMessages: List<Message>,
    reversedPending: List<PendingOutgoingMessage>,
    currentUserId: String,
    nowMillis: Long,
    activeWhisperMessageId: String?,
    whisperRemainingSeconds: Int,
    openingDocumentMessageId: String?,
    hasMoreOlderMessages: Boolean,
    isLoadingOlder: Boolean,
    isDarkOrPhotoWallpaper: Boolean,
    showScrollToBottom: Boolean,
    onScrollToBottomClick: () -> Unit,
    onRetryPendingMessage: (String) -> Unit,
    onRemovePendingMessage: (String) -> Unit,
    onImageClick: (Message) -> Unit,
    onDocumentClick: (Message) -> Unit,
    onWhisperClick: (Message) -> Unit,
    onDeleteWhisperNow: (Message) -> Unit,
    onOpenMessageOptions: (Message) -> Unit,
    onLoadOlderMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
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
            items(
                items = reversedPending,
                key = { "pending_${it.localId}" }
            ) { pending ->
                PendingOutgoingMessageBubble(
                    item = pending,
                    onRetry = { onRetryPendingMessage(pending.localId) },
                    onRemove = { onRemovePendingMessage(pending.localId) },
                    modifier = Modifier.animateItem()
                )
            }

            itemsIndexed(
                items = reversedMessages,
                key = { index, msg ->
                    msg.messageId.ifBlank { "${msg.senderId}_${msg.timestamp}_$index" }
                }
            ) { index, message ->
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
                        isMine = message.senderId == currentUserId,
                        isFirstInGroup = isFirstInGroup,
                        isLastInGroup = isLastInGroup,
                        nowMillis = nowMillis,
                        isWhisperRevealed = activeWhisperMessageId == message.messageId,
                        whisperRemainingSeconds = whisperRemainingSeconds,
                        isDownloadingDocument = openingDocumentMessageId == message.messageId,
                        onImageClick = onImageClick,
                        onDocumentClick = onDocumentClick,
                        onWhisperClick = onWhisperClick,
                        onDeleteWhisperNow = onDeleteWhisperNow,
                        onOpenMessageOptions = onOpenMessageOptions
                    )
                }
            }

            if (reversedMessages.size >= 20 && hasMoreOlderMessages) {
                item(key = "load_older") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoadingOlder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                TextButton(onClick = onLoadOlderMessages) {
                                    Text(stringResource(R.string.chat_load_older))
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showScrollToBottom,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 10.dp)
        ) {
            SmallFloatingActionButton(
                onClick = onScrollToBottomClick,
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
}

@Composable
fun ChatWallpaperBackground(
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
fun TypingStatusLabel(text: String) {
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
