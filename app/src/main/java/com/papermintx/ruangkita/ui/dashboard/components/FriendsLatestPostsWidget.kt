package com.papermintx.ruangkita.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.ui.components.CachedNetworkImage
import com.papermintx.ruangkita.ui.components.RoomAvatar
import com.papermintx.ruangkita.ui.post.components.formatMemoryRelativeTime
import com.papermintx.ruangkita.ui.post.components.resolveMemoryAppearance

@Composable
fun FriendsLatestPostsWidget(
    friendPosts: List<RoomMemory>,
    knownAuthorProfiles: Map<String, Pair<String, String>>,
    currentUserId: String?,
    onOpenMemoryDetail: (roomId: String, memoryId: String, focusComment: Boolean) -> Unit,
    onToggleLike: (roomId: String, memoryId: String) -> Unit,
    onSeeAllFeedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedPosts = friendPosts.take(6)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.widget_inapp_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onSeeAllFeedClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text(
                    text = stringResource(R.string.widget_inapp_see_all),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (displayedPosts.isEmpty()) {
            Card(
                onClick = onSeeAllFeedClick,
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
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.widget_inapp_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.widget_inapp_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { displayedPosts.size })

            HorizontalPager(
                state = pagerState,
                pageSpacing = 10.dp,
                contentPadding = PaddingValues(end = if (displayedPosts.size > 1) 18.dp else 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val item = displayedPosts[page]
                val profile = knownAuthorProfiles[item.memory.createdBy]
                val authorName = profile?.first?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.label_circle_member)
                val authorPhoto = profile?.second.orEmpty()
                val isLiked = !currentUserId.isNullOrBlank() && item.memory.isLikedBy(currentUserId)

                FriendLatestWidgetCard(
                    item = item,
                    authorName = authorName,
                    authorPhotoUrl = authorPhoto,
                    isLiked = isLiked,
                    pageIndicator = if (displayedPosts.size > 1) "${page + 1}/${displayedPosts.size}" else null,
                    onClick = { onOpenMemoryDetail(item.room.roomId, item.memory.id, false) },
                    onToggleLike = { onToggleLike(item.room.roomId, item.memory.id) },
                    onCommentClick = { onOpenMemoryDetail(item.room.roomId, item.memory.id, true) }
                )
            }
        }
    }
}

@Composable
private fun FriendLatestWidgetCard(
    item: RoomMemory,
    authorName: String,
    authorPhotoUrl: String,
    isLiked: Boolean,
    pageIndicator: String?,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onCommentClick: () -> Unit
) {
    val memory = item.memory
    val appearance = resolveMemoryAppearance(memory.styleConfig)
    val haptic = LocalHapticFeedback.current
    val timeLabel = formatMemoryRelativeTime(memory.createdAt.takeIf { it > 0L } ?: memory.memoryDate)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = appearance.containerColor),
        border = BorderStroke(1.dp, appearance.borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoomAvatar(
                    roomName = authorName,
                    photoUrl = authorPhotoUrl,
                    size = 34.dp
                )
                Spacer(Modifier.width(10.dp))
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
                        text = "${item.room.roomName.ifBlank { stringResource(R.string.room_unnamed) }} • $timeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = appearance.mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (pageIndicator != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = appearance.chipContainerColor
                    ) {
                        Text(
                            text = pageIndicator,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = appearance.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (memory.title.isNotBlank()) {
                        Text(
                            text = memory.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = appearance.fontFamily
                            ),
                            fontWeight = FontWeight.Bold,
                            color = appearance.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                    }

                    val bodyPreview = memory.content.ifBlank {
                        if (memory.hasCoverImage) stringResource(R.string.widget_photo_only_caption) else ""
                    }
                    if (bodyPreview.isNotBlank()) {
                        Text(
                            text = bodyPreview,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = appearance.fontFamily
                            ),
                            color = appearance.mutedColor,
                            maxLines = if (memory.title.isBlank()) 3 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (memory.locationTag.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = appearance.accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = memory.locationTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = appearance.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (memory.hasCoverImage) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(appearance.quoteContainerColor)
                    ) {
                        CachedNetworkImage(
                            imageUrl = memory.coverImageUrl,
                            contentDescription = stringResource(R.string.memory_cd_story_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLike()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLiked) {
                            Color(0xFFEF4444).copy(alpha = 0.14f)
                        } else {
                            appearance.quoteContainerColor
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.memory_cd_like),
                                tint = if (isLiked) Color(0xFFEF4444) else appearance.mutedColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${memory.likeCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLiked) Color(0xFFEF4444) else appearance.contentColor
                            )
                        }
                    }

                    Surface(
                        onClick = onCommentClick,
                        shape = RoundedCornerShape(999.dp),
                        color = appearance.quoteContainerColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Comment,
                                contentDescription = stringResource(R.string.memory_cd_comment),
                                tint = appearance.mutedColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${memory.commentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appearance.contentColor
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.memory_open_story),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = appearance.accentColor,
                    modifier = Modifier.clickable(onClick = onClick)
                )
            }
        }
    }
}
