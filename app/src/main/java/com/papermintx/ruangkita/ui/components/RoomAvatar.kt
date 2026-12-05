package com.papermintx.ruangkita.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papermintx.ruangkita.R
import kotlin.math.absoluteValue

private val roomAvatarPalettes = listOf(
    Color(0xFF6366F1) to Color(0xFF8B5CF6),
    Color(0xFF0EA5E9) to Color(0xFF06B6D4),
    Color(0xFF10B981) to Color(0xFF14B8A6),
    Color(0xFFF59E0B) to Color(0xFFEF4444),
    Color(0xFFEC4899) to Color(0xFF8B5CF6),
    Color(0xFF3B82F6) to Color(0xFF2563EB)
)

@Composable
fun RoomAvatar(
    roomName: String,
    photoUrl: String,
    size: Dp = 48.dp,
    showOnlineDot: Boolean = false,
    isOnline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val paletteIndex = roomName.hashCode().absoluteValue % roomAvatarPalettes.size
    val (startColor, endColor) = roomAvatarPalettes[paletteIndex]
    val initials = roomName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomEnd
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(startColor, endColor))),
            contentAlignment = Alignment.Center
        ) {
            if (photoUrl.isNotBlank()) {
                CachedNetworkImage(
                    imageUrl = photoUrl,
                    contentDescription = stringResource(R.string.cd_room_photo, roomName),
                    contentScale = ContentScale.Crop,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxSize(),
                    errorContent = {
                        RoomInitialContent(initials = initials, size = size)
                    }
                )
            } else {
                RoomInitialContent(initials = initials, size = size)
            }
        }

        if (showOnlineDot) {
            val dotSize = (size * 0.28f).coerceIn(9.dp, 16.dp)
            Surface(
                shape = CircleShape,
                color = if (isOnline) Color(0xFF22C55E) else Color(0xFF9CA3AF),
                modifier = Modifier
                    .size(dotSize)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            ) {}
        }
    }
}

@Composable
private fun RoomInitialContent(initials: String, size: Dp) {
    if (initials.isNotBlank()) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp
        )
    } else {
        Icon(
            imageVector = Icons.Default.Forum,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}
