package com.papermintx.ruangkita.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FriendPostWidgetSyncHelper {

    suspend fun syncFromAppState(
        context: Context,
        currentUserId: String?,
        friendMemories: List<RoomMemory>,
        knownAuthorProfiles: Map<String, Pair<String, String>>
    ) {
        if (currentUserId.isNullOrBlank()) {
            FriendPostWidgetStore.clear(context)
            FriendPostWidgetProvider.refreshAllWidgets(context, fetchRemote = false)
            return
        }

        val fallbackAuthor = context.getString(R.string.label_circle_member)
        val fallbackRoom = context.getString(R.string.room_unnamed)

        val posts = friendMemories
            .asSequence()
            .filter { it.memory.createdBy.isNotBlank() && it.memory.createdBy != currentUserId }
            .sortedByDescending { it.postedTimestamp }
            .take(6)
            .map { item ->
                val profile = knownAuthorProfiles[item.memory.createdBy]
                WidgetFriendPost(
                    roomId = item.room.roomId,
                    roomName = item.room.roomName.ifBlank { fallbackRoom },
                    memoryId = item.memory.id,
                    authorId = item.memory.createdBy,
                    authorName = profile?.first?.takeIf { it.isNotBlank() } ?: fallbackAuthor,
                    authorPhotoUrl = profile?.second.orEmpty(),
                    title = item.memory.title,
                    content = item.memory.content,
                    coverImageUrl = item.memory.coverImageUrl,
                    locationTag = item.memory.locationTag,
                    likeCount = item.memory.likeCount,
                    commentCount = item.memory.commentCount,
                    postedAt = item.postedTimestamp
                )
            }
            .toList()

        FriendPostWidgetStore.savePosts(
            context = context,
            isLoggedIn = true,
            posts = posts,
            resetIndexIfChanged = true
        )
        cacheBitmapsForPosts(context, posts)
        FriendPostWidgetStore.pruneUnusedBitmaps(context, posts)
        FriendPostWidgetProvider.refreshAllWidgets(context, fetchRemote = false)
    }

    suspend fun cacheBitmapsForPosts(context: Context, posts: List<WidgetFriendPost>) {
        withContext(Dispatchers.IO) {
            val imageLoader = SingletonImageLoader.get(context.applicationContext)
            posts.forEach { post ->
                if (post.coverImageUrl.isNotBlank() &&
                    FriendPostWidgetStore.getCoverBitmap(context, post.memoryId) == null
                ) {
                    val request = ImageRequest.Builder(context)
                        .data(post.coverImageUrl)
                        .size(360, 360)
                        .allowHardware(false)
                        .build()
                    val result = runCatching { imageLoader.execute(request) }.getOrNull()
                    if (result is SuccessResult) {
                        FriendPostWidgetStore.saveCoverBitmap(
                            context = context,
                            memoryId = post.memoryId,
                            source = result.image.toBitmap()
                        )
                    }
                }
                if (post.authorPhotoUrl.isNotBlank()) {
                    val request = ImageRequest.Builder(context)
                        .data(post.authorPhotoUrl)
                        .size(128, 128)
                        .allowHardware(false)
                        .build()
                    val result = runCatching { imageLoader.execute(request) }.getOrNull()
                    if (result is SuccessResult) {
                        FriendPostWidgetStore.saveAvatarBitmap(
                            context = context,
                            authorId = post.authorId,
                            source = result.image.toBitmap()
                        )
                    }
                }
            }
        }
    }

    fun clearOnLogout(context: Context) {
        FriendPostWidgetStore.clear(context)
        FriendPostWidgetProvider.refreshAllWidgets(context, fetchRemote = false)
    }

    fun notifyPostChanged(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, FriendPostWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val intent = Intent(context, FriendPostWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    }

    fun requestPinWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, FriendPostWidgetProvider::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }
}
