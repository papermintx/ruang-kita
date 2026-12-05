package com.papermintx.ruangkita.ui.post.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Close
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.ui.components.CachedNetworkImage
import com.papermintx.ruangkita.ui.components.RoomAvatar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryCard(
    memory: Memory,
    authorName: String,
    authorPhotoUrl: String,
    isLiked: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    onCardClick: () -> Unit,
    onImageClick: (String) -> Unit,
    onToggleLike: () -> Unit,
    onCommentClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    roomNameBadge: String? = null,
    localPreviewImageModel: Any? = null,
    isInteractive: Boolean = true
) {
    val appearance = resolveMemoryAppearance(memory.styleConfig)
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val likeTint by animateColorAsState(
        targetValue = if (isLiked) Color(0xFFEF4444) else appearance.mutedColor,
        label = "memory_like_tint"
    )

    val memoryDateLabel = remember(memory.memoryDate) {
        if (memory.memoryDate > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(memory.memoryDate))
        } else {
            ""
        }
    }
    val relativeTimeLabel = formatMemoryRelativeTime(memory.createdAt.takeIf { it > 0L } ?: memory.memoryDate)

    val isLongStory = remember(memory.content) {
        memory.content.length > 340 || memory.content.count { it == '\n' } >= 6
    }
    val readingMinutes = remember(memory.content) {
        estimateReadingMinutes(memory.content)
    }

    Card(
        onClick = { if (isInteractive) onCardClick() },
        enabled = isInteractive,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = appearance.containerColor,
            disabledContainerColor = appearance.containerColor
        ),
        border = BorderStroke(1.dp, appearance.borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header penulis & waktu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoomAvatar(
                    roomName = authorName,
                    photoUrl = authorPhotoUrl,
                    size = 40.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = appearance.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!roomNameBadge.isNullOrBlank()) {
                            "$roomNameBadge • $relativeTimeLabel"
                        } else {
                            relativeTimeLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = appearance.mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (appearance.themePreset != MemoryThemePreset.DEFAULT) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = appearance.chipContainerColor
                    ) {
                        Text(
                            text = stringResource(appearance.themePreset.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = appearance.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (isInteractive && (canEdit || canDelete)) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.memory_cd_options),
                                tint = appearance.mutedColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (canEdit) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.memory_action_edit)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditClick()
                                    }
                                )
                            }
                            if (canDelete) {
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
                                        onDeleteClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Cover foto (lokal preview atau URL Cloudinary)
            if (localPreviewImageModel != null) {
                Spacer(Modifier.height(14.dp))
                val context = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(localPreviewImageModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.memory_cd_memory_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(appearance.quoteContainerColor)
                )
            } else if (memory.hasCoverImage) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = isInteractive) { onImageClick(memory.coverImageUrl) }
                ) {
                    CachedNetworkImage(
                        imageUrl = memory.coverImageUrl,
                        contentDescription = stringResource(R.string.memory_cd_story_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Metadata lokasi & tanggal momen
            if (memory.locationTag.isNotBlank() || memoryDateLabel.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (memoryDateLabel.isNotBlank()) {
                        MetadataPill(
                            icon = Icons.Default.CalendarToday,
                            text = memoryDateLabel,
                            containerColor = appearance.chipContainerColor,
                            contentColor = appearance.accentColor
                        )
                    }
                    if (memory.locationTag.isNotBlank()) {
                        MetadataPill(
                            icon = Icons.Default.LocationOn,
                            text = memory.locationTag,
                            containerColor = appearance.quoteContainerColor,
                            contentColor = appearance.mutedColor
                        )
                    }
                    if (isLongStory) {
                        MetadataPill(
                            icon = Icons.Outlined.AutoStories,
                            text = stringResource(R.string.memory_reading_time, readingMinutes),
                            containerColor = appearance.quoteContainerColor,
                            contentColor = appearance.mutedColor
                        )
                    }
                }
            }

            // Judul cerita
            if (memory.title.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = memory.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = appearance.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                        color = appearance.contentColor
                    )
                )
            }

            // Isi cerita biasa
            if (memory.content.isNotBlank()) {
                Spacer(Modifier.height(if (memory.title.isNotBlank()) 8.dp else 12.dp))
                Text(
                    text = memory.content,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = appearance.fontFamily,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = appearance.contentColor
                    ),
                    maxLines = if (isLongStory && isInteractive) 6 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
                if (isLongStory && isInteractive) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.memory_read_more),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = appearance.accentColor
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = appearance.borderColor)
            Spacer(Modifier.height(8.dp))

            // Bar aksi interaksi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = {
                            if (isInteractive) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleLike()
                            }
                        },
                        enabled = isInteractive,
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLiked) {
                            Color(0xFFEF4444).copy(alpha = 0.12f)
                        } else {
                            appearance.quoteContainerColor
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.memory_cd_like),
                                tint = likeTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${memory.likeCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLiked) Color(0xFFEF4444) else appearance.contentColor
                            )
                        }
                    }

                    Surface(
                        onClick = { if (isInteractive) onCommentClick() },
                        enabled = isInteractive,
                        shape = RoundedCornerShape(999.dp),
                        color = appearance.quoteContainerColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Comment,
                                contentDescription = stringResource(R.string.memory_cd_comment),
                                tint = appearance.mutedColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${memory.commentCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = appearance.contentColor
                            )
                        }
                    }
                }

                if (isInteractive) {
                    Text(
                        text = stringResource(R.string.memory_open_story),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = appearance.mutedColor
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataPill(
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
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun estimateReadingMinutes(content: String): Int {
    val words = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    return ((words + 179) / 180).coerceAtLeast(1)
}

@Composable
fun formatMemoryRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return stringResource(R.string.time_just_now_cap)
    val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60 -> stringResource(R.string.time_just_now_cap)
        minutes < 60 -> stringResource(R.string.time_minutes_ago, minutes.toInt())
        hours < 24 -> stringResource(R.string.time_hours_ago, hours.toInt())
        days < 7 -> stringResource(R.string.time_days_ago, days.toInt())
        else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

@Composable
fun FullScreenMemoryImageDialog(
    imageUrl: String,
    title: String = "",
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            CachedNetworkImage(
                imageUrl = imageUrl,
                contentDescription = title.ifBlank { stringResource(R.string.memory_fullscreen_photo_title) },
                contentScale = ContentScale.Fit,
                containerColor = Color.Black,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title.ifBlank { stringResource(R.string.memory_fullscreen_photo_title) },
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
            }
        }
    }
}
