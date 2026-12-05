package com.papermintx.ruangkita.ui.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.ui.chat.ChatMediaHelper
import com.papermintx.ruangkita.ui.chat.OutgoingStatus
import com.papermintx.ruangkita.ui.chat.PendingOutgoingMessage
import com.papermintx.ruangkita.ui.components.CachedNetworkImage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

private val senderNamePalette = listOf(
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFFDB2777),
    Color(0xFF7C3AED),
    Color(0xFF0891B2)
)

private fun senderAccentColor(senderId: String): Color =
    senderNamePalette[senderId.hashCode().absoluteValue % senderNamePalette.size]

@Composable
fun DateSeparatorChip(
    timestamp: Long,
    onDarkOrPhotoBackground: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (onDarkOrPhotoBackground) {
                Color.Black.copy(alpha = 0.48f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f)
            },
            shadowElevation = if (onDarkOrPhotoBackground) 0.dp else 1.dp
        ) {
            Text(
                text = formatDateHeader(timestamp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (onDarkOrPhotoBackground) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageBubble(
    message: Message,
    isMine: Boolean,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    nowMillis: Long,
    isWhisperRevealed: Boolean,
    whisperRemainingSeconds: Int,
    isDownloadingDocument: Boolean,
    onImageClick: (Message) -> Unit,
    onDocumentClick: (Message) -> Unit,
    onWhisperClick: (Message) -> Unit,
    onDeleteWhisperNow: (Message) -> Unit,
    onOpenMessageOptions: (Message) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = isSystemInDarkTheme()
    val readers = message.readersExcludingSender()
    val isDelivered = message.isDeliveredToOthers()

    val bubbleShape = RoundedCornerShape(
        topStart = if (!isMine && !isFirstInGroup) 8.dp else 20.dp,
        topEnd = if (isMine && !isFirstInGroup) 8.dp else 20.dp,
        bottomStart = if (!isMine && isLastInGroup) 5.dp else if (!isMine) 8.dp else 20.dp,
        bottomEnd = if (isMine && isLastInGroup) 5.dp else if (isMine) 8.dp else 20.dp
    )

    val containerColor = when (message.type) {
        MessageType.WHISPER -> if (isMine) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }

        MessageType.CAPSULE -> if (nowMillis < message.unlockAt) {
            if (isDarkTheme) Color(0xFF292524) else Color(0xFFFFFBEB)
        } else if (isMine) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            if (isDarkTheme) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
        }

        else -> if (isMine) {
            MaterialTheme.colorScheme.primary
        } else {
            if (isDarkTheme) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
        }
    }

    val contentColor = when {
        message.type == MessageType.WHISPER && isMine -> MaterialTheme.colorScheme.onTertiaryContainer
        message.type == MessageType.WHISPER && !isMine -> MaterialTheme.colorScheme.onSecondaryContainer
        message.type == MessageType.CAPSULE && nowMillis < message.unlockAt ->
            if (isDarkTheme) Color(0xFFFEF3C7) else Color(0xFF78350F)
        message.type == MessageType.CAPSULE && isMine -> MaterialTheme.colorScheme.onPrimaryContainer
        isMine -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val isPureImageWithoutCaption =
        message.type == MessageType.IMAGE && message.content.isBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = if (isFirstInGroup) 6.dp else 1.5.dp,
                bottom = if (isLastInGroup) 3.dp else 1.5.dp
            ),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
            if (!isMine) {
                if (isLastInGroup) {
                    SenderAvatar(
                        photoUrl = message.senderPhotoUrl,
                        senderName = message.senderName,
                        senderId = message.senderId
                    )
                } else {
                    Spacer(Modifier.width(34.dp))
                }
                Spacer(Modifier.width(8.dp))
            }

            Surface(
                shape = bubbleShape,
                color = containerColor,
                contentColor = contentColor,
                shadowElevation = 1.5.dp,
                border = if (message.type == MessageType.CAPSULE) {
                    BorderStroke(
                        width = 1.dp,
                        color = if (nowMillis < message.unlockAt) {
                            Color(0xFFD97706).copy(alpha = 0.45f)
                        } else {
                            Color(0xFF16A34A).copy(alpha = 0.45f)
                        }
                    )
                } else null,
                modifier = Modifier
                    .widthIn(min = 78.dp, max = 294.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = {
                            when (message.type) {
                                MessageType.IMAGE -> onImageClick(message)
                                MessageType.DOCUMENT -> onDocumentClick(message)
                                MessageType.WHISPER -> if (!isMine && !isWhisperRevealed) {
                                    onWhisperClick(message)
                                } else {
                                    onOpenMessageOptions(message)
                                }
                                else -> onOpenMessageOptions(message)
                            }
                        },
                        onLongClick = { onOpenMessageOptions(message) }
                    )
            ) {
                if (isPureImageWithoutCaption) {
                    Box(
                        modifier = Modifier.padding(4.dp)
                    ) {
                        CachedNetworkImage(
                            imageUrl = message.imageUrl,
                            contentDescription = stringResource(R.string.bubble_cd_chat_image),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { onImageClick(message) },
                                    onLongClick = { onOpenMessageOptions(message) }
                                )
                        )

                        if (!isMine && isFirstInGroup) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = message.senderName.ifBlank { stringResource(R.string.label_member) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = formatMessageTime(message.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                if (isMine) {
                                    MessageTickIcon(
                                        isReadByOthers = readers.isNotEmpty(),
                                        isDeliveredToOthers = isDelivered,
                                        onDarkOverlay = true,
                                        defaultTint = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = if (!isMine && isFirstInGroup) 8.dp else 9.dp,
                            bottom = 7.dp
                        )
                    ) {
                        if (!isMine && isFirstInGroup) {
                            Text(
                                text = message.senderName.ifBlank { stringResource(R.string.label_member) },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = senderAccentColor(message.senderId),
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }

                        when (message.type) {
                            MessageType.TEXT -> {
                                Text(
                                    text = message.content,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            MessageType.IMAGE -> {
                                ImageMessageContent(
                                    imageUrl = message.imageUrl,
                                    caption = message.content,
                                    onClick = { onImageClick(message) }
                                )
                            }

                            MessageType.DOCUMENT -> {
                                DocumentMessageContent(
                                    message = message,
                                    isMine = isMine,
                                    isDownloading = isDownloadingDocument,
                                    onClick = { onDocumentClick(message) }
                                )
                            }

                            MessageType.WHISPER -> {
                                WhisperMessageContent(
                                    message = message,
                                    isMine = isMine,
                                    isRevealed = isWhisperRevealed,
                                    remainingSeconds = whisperRemainingSeconds,
                                    onRevealClick = { onWhisperClick(message) },
                                    onDeleteNow = { onDeleteWhisperNow(message) }
                                )
                            }

                            MessageType.CAPSULE -> {
                                CapsuleMessageContent(
                                    message = message,
                                    nowMillis = nowMillis,
                                    onImageClick = { onImageClick(message) }
                                )
                            }
                        }

                        Spacer(Modifier.height(3.dp))

                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = formatMessageTime(message.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.72f)
                            )
                            if (isMine) {
                                MessageTickIcon(
                                    isReadByOthers = readers.isNotEmpty(),
                                    isDeliveredToOthers = isDelivered,
                                    onDarkOverlay = isMine && containerColor == MaterialTheme.colorScheme.primary,
                                    defaultTint = contentColor.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun MessageTickIcon(
    isReadByOthers: Boolean,
    isDeliveredToOthers: Boolean,
    onDarkOverlay: Boolean,
    defaultTint: Color
) {
    val icon = if (isReadByOthers || isDeliveredToOthers) {
        Icons.Default.DoneAll
    } else {
        Icons.Default.Done
    }
    val tint = when {
        isReadByOthers -> if (onDarkOverlay) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        else -> defaultTint
    }
    Icon(
        imageVector = icon,
        contentDescription = stringResource(
            when {
                isReadByOthers -> R.string.bubble_status_read
                isDeliveredToOthers -> R.string.bubble_status_delivered
                else -> R.string.bubble_status_sent
            }
        ),
        tint = tint,
        modifier = Modifier.size(14.dp)
    )
}

@Composable
private fun SenderAvatar(
    photoUrl: String,
    senderName: String,
    senderId: String
) {
    val accent = senderAccentColor(senderId)
    if (photoUrl.isNotBlank()) {
        CachedNetworkImage(
            imageUrl = photoUrl,
            contentDescription = senderName,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape),
            errorContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = accent
                    )
                }
            }
        )
    } else {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accent, accent.copy(alpha = 0.7f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val initial = senderName.trim().firstOrNull()?.uppercase()
            if (initial != null) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun ImageMessageContent(
    imageUrl: String,
    caption: String,
    onClick: () -> Unit
) {
    Column {
        CachedNetworkImage(
            imageUrl = imageUrl,
            contentDescription = caption.ifBlank { stringResource(R.string.bubble_cd_chat_image) },
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        )
        if (caption.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DocumentMessageContent(
    message: Message,
    isMine: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit
) {
    val ext = ChatMediaHelper.fileExtensionLabel(message.documentName, message.documentMimeType)
    val (docIcon, badgeColor) = documentVisuals(ext)
    val sizeText = ChatMediaHelper.formatFileSize(message.documentSize)

    Column {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isMine) {
                Color.Black.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isDownloading, onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMine) Color.White.copy(alpha = 0.9f) else badgeColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = docIcon,
                            contentDescription = ext,
                            tint = badgeColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message.documentName.ifBlank { stringResource(R.string.label_document) },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (message.documentSize > 0L) "$ext • $sizeText" else ext,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) {
                            Color.White.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(Modifier.width(8.dp))

                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(R.string.bubble_cd_open_doc),
                        tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (message.content.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun WhisperMessageContent(
    message: Message,
    isMine: Boolean,
    isRevealed: Boolean,
    remainingSeconds: Int,
    onRevealClick: () -> Unit,
    onDeleteNow: () -> Unit
) {
    if (isMine) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.bubble_whisper_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.bubble_whisper_waiting),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f)
                )
                TextButton(
                    onClick = onDeleteNow,
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(stringResource(R.string.bubble_action_unsend_short), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    } else if (isRevealed) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(R.string.bubble_whisper_deleting_in, remainingSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium
            )
            LinearProgressIndicator(
                progress = { (remainingSeconds / 5f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRevealClick)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.bubble_whisper_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(R.string.bubble_whisper_tap_to_open),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun CapsuleMessageContent(
    message: Message,
    nowMillis: Long,
    onImageClick: () -> Unit
) {
    val isLocked = nowMillis < message.unlockAt

    if (isLocked) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.bubble_capsule_locked),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD97706)
                )
            }
            Text(
                text = stringResource(R.string.bubble_capsule_opens_at, formatDateTime(message.unlockAt)),
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formatRemainingDuration(message.unlockAt - nowMillis),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.bubble_capsule_unlocked),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF16A34A)
                )
            }

            if (message.imageUrl.isNotBlank()) {
                CachedNetworkImage(
                    imageUrl = message.imageUrl,
                    contentDescription = stringResource(R.string.bubble_cd_capsule_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onImageClick)
                )
            }

            if (message.content.isNotBlank()) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

private fun documentVisuals(ext: String): Pair<ImageVector, Color> = when (ext.uppercase(Locale.getDefault())) {
    "PDF" -> Icons.Default.PictureAsPdf to Color(0xFFDC2626)
    "XLS", "XLSX", "CSV" -> Icons.Default.TableChart to Color(0xFF16A34A)
    "ZIP", "RAR", "7Z" -> Icons.Default.FolderZip to Color(0xFFD97706)
    "DOC", "DOCX", "TXT", "RTF" -> Icons.Default.Description to Color(0xFF2563EB)
    else -> Icons.Default.Description to Color(0xFF6366F1)
}

fun isSameCalendarDay(ts1: Long, ts2: Long): Boolean {
    if (ts1 <= 0L || ts2 <= 0L) return false
    val c1 = Calendar.getInstance().apply { timeInMillis = ts1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = ts2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
        c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

@Composable
private fun formatDateHeader(timestamp: Long): String {
    if (timestamp <= 0L) return stringResource(R.string.date_today)
    val now = System.currentTimeMillis()
    if (isSameCalendarDay(timestamp, now)) return stringResource(R.string.date_today)
    val yesterday = now - 86_400_000L
    if (isSameCalendarDay(timestamp, yesterday)) return stringResource(R.string.date_yesterday)
    return SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(timestamp))
}

private fun formatMessageTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Composable
fun formatDateTime(timestamp: Long): String {
    if (timestamp <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Composable
private fun formatRemainingDuration(diffMillis: Long): String {
    val totalSeconds = (diffMillis / 1000L).coerceAtLeast(0L)
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L

    return when {
        days > 0 -> stringResource(R.string.capsule_countdown_days_hours, days, hours)
        hours > 0 -> stringResource(R.string.capsule_countdown_hours_minutes, hours, minutes)
        minutes > 0 -> stringResource(R.string.capsule_countdown_minutes_seconds, minutes, seconds)
        else -> stringResource(R.string.capsule_countdown_seconds, seconds)
    }
}

@Composable
fun PendingOutgoingMessageBubble(
    item: PendingOutgoingMessage,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFailed = item.status == OutgoingStatus.FAILED
    val pct = (item.progress * 100).toInt().coerceIn(0, 100)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 5.dp),
            color = if (isFailed) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primary
            },
            contentColor = if (isFailed) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onPrimary
            },
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(min = 160.dp, max = 294.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                if (item.localImageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AsyncImage(
                            model = item.localImageUri,
                            contentDescription = stringResource(R.string.outgoing_cd_uploading_image),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (isFailed) 0.58f else 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isFailed) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = stringResource(R.string.outgoing_cd_failed),
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.outgoing_failed_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (item.status == OutgoingStatus.UPLOADING && item.progress > 0f) {
                                            CircularProgressIndicator(
                                                progress = { item.progress },
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.28f),
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(46.dp)
                                            )
                                        } else {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(46.dp)
                                            )
                                        }
                                        if (item.status == OutgoingStatus.UPLOADING) {
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (item.status == OutgoingStatus.UPLOADING) {
                                                    R.string.outgoing_uploading_image
                                                } else {
                                                    R.string.outgoing_saving_to_room
                                                }
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (item.document != null) {
                    val doc = item.document
                    val ext = ChatMediaHelper.fileExtensionLabel(doc.fileName, doc.mimeType)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isFailed) Icons.Default.ErrorOutline else Icons.Default.Description,
                                    contentDescription = ext,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.fileName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when (item.status) {
                                            OutgoingStatus.UPLOADING -> stringResource(
                                                R.string.outgoing_uploading_doc,
                                                pct,
                                                ChatMediaHelper.formatFileSize(doc.sizeBytes)
                                            )
                                            OutgoingStatus.SENDING_TO_SERVER ->
                                                stringResource(R.string.outgoing_sending_to_room)
                                            OutgoingStatus.FAILED ->
                                                stringResource(R.string.outgoing_failed_label)
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            if (!isFailed) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { if (item.status == OutgoingStatus.SENDING_TO_SERVER) 1f else item.progress },
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (item.content.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (isFailed) {
                    val errText = item.errorMessage?.asString()
                    if (!errText.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onRetry,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_delete),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(stringResource(R.string.action_delete), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
