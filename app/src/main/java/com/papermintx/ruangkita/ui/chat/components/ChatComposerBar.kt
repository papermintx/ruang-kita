package com.papermintx.ruangkita.ui.chat.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.ui.chat.ChatComposerMode
import com.papermintx.ruangkita.ui.chat.ChatMediaHelper
import com.papermintx.ruangkita.ui.chat.PendingAttachment

@Composable
fun ChatComposerBar(
    inputText: String,
    composerMode: ChatComposerMode,
    capsuleUnlockAt: Long,
    pendingAttachment: PendingAttachment?,
    isSending: Boolean,
    onInputChanged: (String) -> Unit,
    onOpenAttachmentMenu: () -> Unit,
    onPickImageClick: () -> Unit,
    onPickDocumentClick: () -> Unit,
    onClearMode: () -> Unit,
    onEditCapsuleTime: () -> Unit,
    onClearAttachment: () -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = inputText.isNotBlank() || pendingAttachment != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (composerMode != ChatComposerMode.TEXT) {
            FloatingModeBanner(
                mode = composerMode,
                capsuleUnlockAt = capsuleUnlockAt,
                onEditCapsuleTime = onEditCapsuleTime,
                onClearMode = onClearMode
            )
        }

        if (pendingAttachment != null) {
            FloatingAttachmentPreview(
                attachment = pendingAttachment,
                onClear = onClearAttachment
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pill input container melayang (gaya aplikasi chat modern)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                tonalElevation = 2.dp,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onOpenAttachmentMenu,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.composer_cd_attachment),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    TextField(
                        value = inputText,
                        onValueChange = onInputChanged,
                        placeholder = {
                            Text(
                                text = when {
                                    pendingAttachment != null -> stringResource(R.string.composer_hint_caption)
                                    composerMode == ChatComposerMode.WHISPER -> stringResource(R.string.composer_hint_whisper)
                                    composerMode == ChatComposerMode.CAPSULE -> stringResource(R.string.composer_hint_capsule)
                                    else -> stringResource(R.string.composer_hint_message)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        // Selalu aktif agar fokus & keyboard tidak tertutup saat pesan dikirim
                        enabled = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { if (canSend) onSendClick() }
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onPickDocumentClick,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = stringResource(R.string.composer_cd_send_doc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onPickImageClick,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = stringResource(R.string.composer_cd_send_image),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FilledIconButton(
                onClick = onSendClick,
                enabled = canSend,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .size(50.dp)
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.composer_cd_send_message)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingModeBanner(
    mode: ChatComposerMode,
    capsuleUnlockAt: Long,
    onEditCapsuleTime: () -> Unit,
    onClearMode: () -> Unit
) {
    val isWhisper = mode == ChatComposerMode.WHISPER
    val bgColor = if (isWhisper) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        Color(0xFFFEF3C7)
    }
    val fgColor = if (isWhisper) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        Color(0xFF92400E)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        contentColor = fgColor,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(if (!isWhisper) Modifier.clickable(onClick = onEditCapsuleTime) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isWhisper) Icons.Default.VisibilityOff else Icons.Default.LockClock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = stringResource(
                            if (isWhisper) R.string.composer_mode_whisper else R.string.composer_mode_capsule
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isWhisper) {
                            stringResource(R.string.composer_mode_whisper_desc)
                        } else {
                            stringResource(R.string.composer_mode_capsule_desc, formatDateTime(capsuleUnlockAt))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isWhisper) {
                TextButton(onClick = onEditCapsuleTime) {
                    Text(stringResource(R.string.action_change), style = MaterialTheme.typography.labelMedium)
                }
            }

            IconButton(
                onClick = onClearMode,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.composer_cd_cancel_mode),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingAttachmentPreview(
    attachment: PendingAttachment,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (attachment) {
                is PendingAttachment.Image -> {
                    AsyncImage(
                        model = attachment.uri,
                        contentDescription = stringResource(R.string.composer_cd_image_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.composer_image_ready),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = attachment.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                is PendingAttachment.Document -> {
                    val doc = attachment.document
                    val ext = ChatMediaHelper.fileExtensionLabel(doc.fileName, doc.mimeType)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = ext,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.fileName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$ext • ${ChatMediaHelper.formatFileSize(doc.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.composer_cd_remove_attachment)
                )
            }
        }
    }
}
