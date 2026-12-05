package com.papermintx.ruangkita.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.absoluteValue

data class WidgetFriendPost(
    val roomId: String,
    val roomName: String,
    val memoryId: String,
    val authorId: String,
    val authorName: String,
    val authorPhotoUrl: String,
    val title: String,
    val content: String,
    val coverImageUrl: String,
    val locationTag: String,
    val likeCount: Int,
    val commentCount: Int,
    val postedAt: Long
)

data class WidgetSnapshot(
    val isLoggedIn: Boolean,
    val posts: List<WidgetFriendPost>,
    val currentIndex: Int,
    val lastUpdatedAt: Long
) {
    val activePost: WidgetFriendPost?
        get() = posts.getOrNull(currentIndex.coerceIn(0, (posts.size - 1).coerceAtLeast(0)))
}

object FriendPostWidgetStore {
    private const val PREFS_NAME = "ruangkita_friend_post_widget"
    private const val KEY_POSTS_JSON = "posts_json"
    private const val KEY_CURRENT_INDEX = "current_index"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_LAST_UPDATED_AT = "last_updated_at"
    private const val MAX_STORED_POSTS = 6
    private const val CACHE_DIR_NAME = "widget_cache"

    private val avatarColors = listOf(
        Color.parseColor("#6366F1"),
        Color.parseColor("#0EA5E9"),
        Color.parseColor("#10B981"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#EC4899"),
        Color.parseColor("#3B82F6")
    )

    fun readSnapshot(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val lastUpdatedAt = prefs.getLong(KEY_LAST_UPDATED_AT, 0L)
        val jsonText = prefs.getString(KEY_POSTS_JSON, null)
        val posts = parsePosts(jsonText)
        val savedIndex = prefs.getInt(KEY_CURRENT_INDEX, 0)
        val safeIndex = if (posts.isEmpty()) 0 else savedIndex.coerceIn(0, posts.lastIndex)
        return WidgetSnapshot(
            isLoggedIn = isLoggedIn,
            posts = posts,
            currentIndex = safeIndex,
            lastUpdatedAt = lastUpdatedAt
        )
    }

    fun savePosts(
        context: Context,
        isLoggedIn: Boolean,
        posts: List<WidgetFriendPost>,
        resetIndexIfChanged: Boolean = true
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val trimmed = posts.take(MAX_STORED_POSTS)
        val prevPosts = parsePosts(prefs.getString(KEY_POSTS_JSON, null))
        val prevTopId = prevPosts.firstOrNull()?.memoryId
        val newTopId = trimmed.firstOrNull()?.memoryId
        val currentIdx = if (resetIndexIfChanged && prevTopId != newTopId) {
            0
        } else {
            val existing = prefs.getInt(KEY_CURRENT_INDEX, 0)
            if (trimmed.isEmpty()) 0 else existing.coerceIn(0, trimmed.lastIndex)
        }

        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, isLoggedIn)
            .putString(KEY_POSTS_JSON, serializePosts(trimmed))
            .putInt(KEY_CURRENT_INDEX, currentIdx)
            .putLong(KEY_LAST_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun stepIndex(context: Context, delta: Int) {
        val snapshot = readSnapshot(context)
        if (snapshot.posts.size <= 1) return
        val size = snapshot.posts.size
        val next = ((snapshot.currentIndex + delta) % size + size) % size
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CURRENT_INDEX, next)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        runCatching {
            File(context.filesDir, CACHE_DIR_NAME).deleteRecursively()
        }
    }

    fun getCoverBitmap(context: Context, memoryId: String): Bitmap? {
        if (memoryId.isBlank()) return null
        val file = File(cacheDir(context), "cover_${sanitizeKey(memoryId)}.jpg")
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveCoverBitmap(context: Context, memoryId: String, source: Bitmap) {
        if (memoryId.isBlank()) return
        runCatching {
            val scaled = createRoundedCenterCropBitmap(source, 320, 320, 28f)
            val file = File(cacheDir(context), "cover_${sanitizeKey(memoryId)}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (scaled !== source) scaled.recycle()
        }
    }

    fun getAvatarBitmap(context: Context, authorId: String, authorName: String): Bitmap {
        if (authorId.isNotBlank()) {
            val file = File(cacheDir(context), "avatar_${sanitizeKey(authorId)}.png")
            if (file.exists()) {
                val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                if (decoded != null) return decoded
            }
        }
        return createInitialsAvatarBitmap(authorName, 96)
    }

    fun saveAvatarBitmap(context: Context, authorId: String, source: Bitmap) {
        if (authorId.isBlank()) return
        runCatching {
            val circular = createCircularBitmap(source, 96)
            val file = File(cacheDir(context), "avatar_${sanitizeKey(authorId)}.png")
            FileOutputStream(file).use { out ->
                circular.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (circular !== source) circular.recycle()
        }
    }

    fun pruneUnusedBitmaps(context: Context, posts: List<WidgetFriendPost>) {
        runCatching {
            val dir = cacheDir(context)
            val validNames = buildSet {
                posts.forEach { post ->
                    if (post.memoryId.isNotBlank()) add("cover_${sanitizeKey(post.memoryId)}.jpg")
                    if (post.authorId.isNotBlank()) add("avatar_${sanitizeKey(post.authorId)}.png")
                }
            }
            dir.listFiles()?.forEach { file ->
                if (file.name !in validNames) {
                    file.delete()
                }
            }
        }
    }

    private fun cacheDir(context: Context): File =
        File(context.filesDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun createCircularBitmap(source: Bitmap, targetPx: Int): Bitmap {
        val output = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val scaled = centerCropBitmap(source, targetPx, targetPx)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = targetPx / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        if (scaled !== source) scaled.recycle()
        return output
    }

    private fun createRoundedCenterCropBitmap(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        cornerRadius: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cropped = centerCropBitmap(source, targetW, targetH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()),
            cornerRadius,
            cornerRadius,
            paint
        )
        if (cropped !== source) cropped.recycle()
        return output
    }

    private fun centerCropBitmap(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val scale = maxOf(targetW.toFloat() / srcW, targetH.toFloat() / srcH)
        val scaledW = (srcW * scale).toInt().coerceAtLeast(targetW)
        val scaledH = (srcH * scale).toInt().coerceAtLeast(targetH)
        val resized = Bitmap.createScaledBitmap(source, scaledW, scaledH, true)
        val x = ((scaledW - targetW) / 2).coerceAtLeast(0)
        val y = ((scaledH - targetH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(resized, x, y, targetW, targetH)
        if (resized !== source && resized !== cropped) resized.recycle()
        return cropped
    }

    private fun createInitialsAvatarBitmap(name: String, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val color = avatarColors[name.hashCode().absoluteValue % avatarColors.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
        }
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "R" }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = sizePx * 0.38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val baseline = radius - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(initials, radius, baseline, textPaint)
        return output
    }

    private fun serializePosts(posts: List<WidgetFriendPost>): String {
        val array = JSONArray()
        posts.forEach { post ->
            array.put(
                JSONObject().apply {
                    put("roomId", post.roomId)
                    put("roomName", post.roomName)
                    put("memoryId", post.memoryId)
                    put("authorId", post.authorId)
                    put("authorName", post.authorName)
                    put("authorPhotoUrl", post.authorPhotoUrl)
                    put("title", post.title)
                    put("content", post.content)
                    put("coverImageUrl", post.coverImageUrl)
                    put("locationTag", post.locationTag)
                    put("likeCount", post.likeCount)
                    put("commentCount", post.commentCount)
                    put("postedAt", post.postedAt)
                }
            )
        }
        return array.toString()
    }

    private fun parsePosts(raw: String?): List<WidgetFriendPost> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        WidgetFriendPost(
                            roomId = obj.optString("roomId"),
                            roomName = obj.optString("roomName"),
                            memoryId = obj.optString("memoryId"),
                            authorId = obj.optString("authorId"),
                            authorName = obj.optString("authorName"),
                            authorPhotoUrl = obj.optString("authorPhotoUrl"),
                            title = obj.optString("title"),
                            content = obj.optString("content"),
                            coverImageUrl = obj.optString("coverImageUrl"),
                            locationTag = obj.optString("locationTag"),
                            likeCount = obj.optInt("likeCount"),
                            commentCount = obj.optInt("commentCount"),
                            postedAt = obj.optLong("postedAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
