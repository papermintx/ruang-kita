package com.papermintx.ruangkita.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.papermintx.ruangkita.R

enum class BottomBarItem(
    val route: String,
    @StringRes val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ChatRooms(
        route = "tab_chat_rooms",
        titleRes = R.string.nav_chat_rooms,
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat
    ),
    Feed(
        route = "tab_feed",
        titleRes = R.string.nav_feed,
        selectedIcon = Icons.Default.DynamicFeed,
        unselectedIcon = Icons.Outlined.DynamicFeed
    ),
    Profile(
        route = "tab_profile",
        titleRes = R.string.nav_profile,
        selectedIcon = Icons.Default.Person,
        unselectedIcon = Icons.Outlined.Person
    );

    val icon: ImageVector get() = selectedIcon

    companion object {
        val items: List<BottomBarItem>
            get() = entries
    }
}
