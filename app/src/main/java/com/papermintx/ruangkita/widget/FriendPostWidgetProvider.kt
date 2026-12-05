package com.papermintx.ruangkita.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.papermintx.ruangkita.MainActivity
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.RoomMemory
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.GetRecentMemoriesOnceUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SyncPrivateChatsUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FriendPostWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun getCurrentUserIdUseCase(): GetCurrentUserIdUseCase
        fun syncUserChatsUseCase(): SyncUserChatsUseCase
        fun syncPrivateChatsUseCase(): SyncPrivateChatsUseCase
        fun getRecentMemoriesOnceUseCase(): GetRecentMemoriesOnceUseCase
    }

    companion object {
        const val ACTION_REFRESH = "com.papermintx.ruangkita.widget.ACTION_REFRESH"
        const val ACTION_PREV = "com.papermintx.ruangkita.widget.ACTION_PREV"
        const val ACTION_NEXT = "com.papermintx.ruangkita.widget.ACTION_NEXT"

        const val EXTRA_WIDGET_ROOM_ID = "extra_widget_room_id"
        const val EXTRA_WIDGET_MEMORY_ID = "extra_widget_memory_id"
        const val EXTRA_WIDGET_TAB = "extra_widget_tab"

        fun refreshAllWidgets(context: Context, fetchRemote: Boolean = false) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FriendPostWidgetProvider::class.java))
            if (ids.isEmpty()) return
            renderWidgetsFromStore(context, manager, ids)
            if (fetchRemote) {
                val intent = Intent(context, FriendPostWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                }
                context.sendBroadcast(intent)
            }
        }

        private fun renderWidgetsFromStore(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = FriendPostWidgetStore.readSnapshot(context)
            appWidgetIds.forEach { widgetId ->
                val views = buildRemoteViews(context, snapshot)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_friend_latest_post)

            val refreshIntent = Intent(context, FriendPostWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_refresh,
                PendingIntent.getBroadcast(
                    context,
                    1001,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val prevIntent = Intent(context, FriendPostWidgetProvider::class.java).apply {
                action = ACTION_PREV
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                PendingIntent.getBroadcast(
                    context,
                    1002,
                    prevIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val nextIntent = Intent(context, FriendPostWidgetProvider::class.java).apply {
                action = ACTION_NEXT
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                PendingIntent.getBroadcast(
                    context,
                    1003,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val activePost = snapshot.activePost
            if (!snapshot.isLoggedIn || activePost == null) {
                views.setViewVisibility(R.id.widget_content_container, View.GONE)
                views.setViewVisibility(R.id.widget_empty_container, View.VISIBLE)
                views.setViewVisibility(R.id.widget_pager_badge, View.GONE)
                views.setViewVisibility(R.id.widget_btn_prev, View.GONE)
                views.setViewVisibility(R.id.widget_btn_next, View.GONE)

                views.setTextViewText(
                    R.id.widget_author_name,
                    context.getString(R.string.app_name)
                )
                views.setTextViewText(
                    R.id.widget_subtitle_meta,
                    context.getString(R.string.widget_header_subtitle)
                )
                views.setImageViewBitmap(
                    R.id.widget_author_avatar,
                    FriendPostWidgetStore.getAvatarBitmap(context, "", context.getString(R.string.app_name))
                )
                views.setTextViewText(
                    R.id.widget_empty_title,
                    context.getString(
                        if (snapshot.isLoggedIn) R.string.widget_empty_title else R.string.widget_signed_out_title
                    )
                )
                views.setTextViewText(
                    R.id.widget_empty_subtitle,
                    context.getString(
                        if (snapshot.isLoggedIn) R.string.widget_empty_subtitle else R.string.widget_signed_out_subtitle
                    )
                )

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_WIDGET_TAB, 1)
                }
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        2001,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                return views
            }

            views.setViewVisibility(R.id.widget_content_container, View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty_container, View.GONE)

            val hasMultiple = snapshot.posts.size > 1
            views.setViewVisibility(R.id.widget_pager_badge, if (hasMultiple) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_btn_prev, if (hasMultiple) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_btn_next, if (hasMultiple) View.VISIBLE else View.GONE)
            if (hasMultiple) {
                views.setTextViewText(
                    R.id.widget_pager_badge,
                    "${snapshot.currentIndex + 1}/${snapshot.posts.size}"
                )
            }

            views.setTextViewText(R.id.widget_author_name, activePost.authorName)
            views.setTextViewText(
                R.id.widget_subtitle_meta,
                "${activePost.roomName} • ${formatWidgetTime(context, activePost.postedAt)}"
            )
            views.setImageViewBitmap(
                R.id.widget_author_avatar,
                FriendPostWidgetStore.getAvatarBitmap(
                    context = context,
                    authorId = activePost.authorId,
                    authorName = activePost.authorName
                )
            )

            if (activePost.title.isNotBlank()) {
                views.setViewVisibility(R.id.widget_post_title, View.VISIBLE)
                views.setTextViewText(R.id.widget_post_title, activePost.title)
            } else {
                views.setViewVisibility(R.id.widget_post_title, View.GONE)
            }

            val bodyText = activePost.content.ifBlank {
                if (activePost.coverImageUrl.isNotBlank()) {
                    context.getString(R.string.widget_photo_only_caption)
                } else {
                    ""
                }
            }
            views.setTextViewText(R.id.widget_post_body, bodyText)

            val footerParts = buildList {
                if (activePost.locationTag.isNotBlank()) {
                    add("📍 ${activePost.locationTag}")
                }
                add("♥ ${activePost.likeCount}")
                add("💬 ${activePost.commentCount}")
            }
            views.setTextViewText(R.id.widget_post_footer, footerParts.joinToString("  •  "))

            val coverBitmap = FriendPostWidgetStore.getCoverBitmap(context, activePost.memoryId)
            if (coverBitmap != null) {
                views.setViewVisibility(R.id.widget_cover_image, View.VISIBLE)
                views.setImageViewBitmap(R.id.widget_cover_image, coverBitmap)
            } else {
                views.setViewVisibility(R.id.widget_cover_image, View.GONE)
            }

            val openStoryIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_WIDGET_ROOM_ID, activePost.roomId)
                putExtra(EXTRA_WIDGET_MEMORY_ID, activePost.memoryId)
            }
            views.setOnClickPendingIntent(
                R.id.widget_content_container,
                PendingIntent.getActivity(
                    context,
                    2002 + snapshot.currentIndex,
                    openStoryIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            return views
        }

        private fun formatWidgetTime(context: Context, timestamp: Long): String {
            if (timestamp <= 0L) return context.getString(R.string.time_just_now_cap)
            val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
            val seconds = diff / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24
            return when {
                seconds < 60 -> context.getString(R.string.time_just_now_cap)
                minutes < 60 -> context.getString(R.string.time_minutes_ago, minutes.toInt())
                hours < 24 -> context.getString(R.string.time_hours_ago, hours.toInt())
                days < 7 -> context.getString(R.string.time_days_ago, days.toInt())
                else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        renderWidgetsFromStore(context, appWidgetManager, appWidgetIds)
        fetchRemoteAndUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV -> {
                FriendPostWidgetStore.stepIndex(context, -1)
                refreshAllWidgets(context, fetchRemote = false)
            }
            ACTION_NEXT -> {
                FriendPostWidgetStore.stepIndex(context, +1)
                refreshAllWidgets(context, fetchRemote = false)
            }
            ACTION_REFRESH -> {
                refreshAllWidgets(context, fetchRemote = false)
                fetchRemoteAndUpdate(context)
            }
        }
    }

    private fun fetchRemoteAndUpdate(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WidgetEntryPoint::class.java
                )
                val uid = entryPoint.getCurrentUserIdUseCase().invoke()
                if (uid.isNullOrBlank()) {
                    FriendPostWidgetStore.clear(appContext)
                    refreshAllWidgets(appContext, fetchRemote = false)
                    return@launch
                }

                val syncChats = entryPoint.syncUserChatsUseCase()
                val syncPrivate = entryPoint.syncPrivateChatsUseCase()
                val getMemoriesOnce = entryPoint.getRecentMemoriesOnceUseCase()

                runCatching { syncChats.syncAll() }
                runCatching { syncPrivate.syncAll() }

                val rooms = syncChats.getCachedRooms()
                val privateChats = syncPrivate.getCachedPrivateChats()

                val profiles = buildMap<String, Pair<String, String>> {
                    privateChats.forEach { chat ->
                        val pUid = chat.partnerUid(uid)
                        val pName = chat.partnerDisplayName(uid)
                        if (pUid.isNotBlank() && pName.isNotBlank()) {
                            put(pUid, pName to chat.partnerPhotoUrl(uid))
                        }
                    }
                    rooms.forEach { room ->
                        syncChats.getCachedMessages(room.roomId).forEach { msg ->
                            if (msg.senderId.isNotBlank() && msg.senderName.isNotBlank()) {
                                val existing = get(msg.senderId)
                                put(
                                    msg.senderId,
                                    msg.senderName to msg.senderPhotoUrl.ifBlank { existing?.second.orEmpty() }
                                )
                            }
                        }
                    }
                }

                val allFriendMemories = coroutineScope {
                    rooms.map { room ->
                        async {
                            val fetched = getMemoriesOnce(room.roomId, limit = 10, cacheOnly = false)
                                .getOrElse { getMemoriesOnce.getCachedMemories(room.roomId) }
                            fetched
                                .filter { it.createdBy.isNotBlank() && it.createdBy != uid }
                                .map { RoomMemory(room = room, memory = it) }
                        }
                    }.awaitAll().flatten()
                }

                FriendPostWidgetSyncHelper.syncFromAppState(
                    context = appContext,
                    currentUserId = uid,
                    friendMemories = allFriendMemories,
                    knownAuthorProfiles = profiles
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
