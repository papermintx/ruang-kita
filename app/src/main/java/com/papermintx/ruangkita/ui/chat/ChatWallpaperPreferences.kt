package com.papermintx.ruangkita.ui.chat

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.ui.common.LocalizedAppException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class ChatWallpaperPreset(
    val id: String,
    @StringRes val titleRes: Int,
    val startColor: Color,
    val endColor: Color,
    val isDarkBackground: Boolean
) {
    MIDNIGHT_AURORA(
        id = "midnight_aurora",
        titleRes = R.string.wallpaper_preset_midnight_aurora,
        startColor = Color(0xFF0F172A),
        endColor = Color(0xFF134E4A),
        isDarkBackground = true
    ),
    DARK_OBSIDIAN(
        id = "dark_obsidian",
        titleRes = R.string.wallpaper_preset_dark_obsidian,
        startColor = Color(0xFF111827),
        endColor = Color(0xFF1E1B4B),
        isDarkBackground = true
    ),
    OCEAN_BREEZE(
        id = "ocean_breeze",
        titleRes = R.string.wallpaper_preset_ocean_breeze,
        startColor = Color(0xFFE0F2FE),
        endColor = Color(0xFFBAE6FD),
        isDarkBackground = false
    ),
    SOFT_SAGE(
        id = "soft_sage",
        titleRes = R.string.wallpaper_preset_soft_sage,
        startColor = Color(0xFFECFDF5),
        endColor = Color(0xFFD1FAE5),
        isDarkBackground = false
    ),
    WARM_SUNSET(
        id = "warm_sunset",
        titleRes = R.string.wallpaper_preset_warm_sunset,
        startColor = Color(0xFFFFF1F2),
        endColor = Color(0xFFFDE68A),
        isDarkBackground = false
    ),
    LAVENDER_DUSK(
        id = "lavender_dusk",
        titleRes = R.string.wallpaper_preset_lavender_dusk,
        startColor = Color(0xFFF3E8FF),
        endColor = Color(0xFFE0E7FF),
        isDarkBackground = false
    );

    companion object {
        fun fromId(id: String): ChatWallpaperPreset? = entries.firstOrNull { it.id == id }
    }
}

sealed interface ChatWallpaper {
    data object Default : ChatWallpaper
    data class Preset(val preset: ChatWallpaperPreset) : ChatWallpaper
    data class CustomImage(val filePath: String) : ChatWallpaper
}

/**
 * Menyimpan latar belakang wallpaper chat secara lokal per pengguna dan per room
 * agar hanya terlihat di perangkat pengguna sendiri (tidak dibagikan ke anggota lain).
 */
@Singleton
class ChatWallpaperPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PREFS_NAME = "ruangkita_chat_wallpapers"
        private const val PREFIX_PRESET = "preset:"
        private const val PREFIX_IMAGE = "image:"
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun keyFor(userId: String, roomId: String): String =
        "wp_${userId.ifBlank { "anon" }}_${roomId}"

    fun getWallpaper(userId: String, roomId: String): ChatWallpaper {
        if (roomId.isBlank()) return ChatWallpaper.Default
        val raw = prefs.getString(keyFor(userId, roomId), null) ?: return ChatWallpaper.Default
        return when {
            raw.startsWith(PREFIX_PRESET) -> {
                val presetId = raw.removePrefix(PREFIX_PRESET)
                ChatWallpaperPreset.fromId(presetId)?.let { ChatWallpaper.Preset(it) }
                    ?: ChatWallpaper.Default
            }

            raw.startsWith(PREFIX_IMAGE) -> {
                val path = raw.removePrefix(PREFIX_IMAGE)
                if (path.isNotBlank() && File(path).exists()) {
                    ChatWallpaper.CustomImage(path)
                } else {
                    ChatWallpaper.Default
                }
            }

            else -> ChatWallpaper.Default
        }
    }

    fun setPreset(userId: String, roomId: String, preset: ChatWallpaperPreset) {
        deletePreviousCustomImage(userId, roomId)
        prefs.edit().putString(keyFor(userId, roomId), "$PREFIX_PRESET${preset.id}").apply()
    }

    fun saveCustomImage(userId: String, roomId: String, sourceUri: Uri): Result<ChatWallpaper.CustomImage> =
        runCatching {
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val safeUser = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val safeRoom = roomId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val targetFile = File(dir, "wp_${safeUser}_${safeRoom}_${System.currentTimeMillis()}.jpg")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw LocalizedAppException(R.string.error_read_wallpaper_image)

            if (!targetFile.exists() || targetFile.length() == 0L) {
                throw LocalizedAppException(R.string.error_wallpaper_file_empty)
            }

            deletePreviousCustomImage(userId, roomId)
            prefs.edit().putString(keyFor(userId, roomId), "$PREFIX_IMAGE${targetFile.absolutePath}").apply()
            ChatWallpaper.CustomImage(targetFile.absolutePath)
        }

    fun resetWallpaper(userId: String, roomId: String) {
        deletePreviousCustomImage(userId, roomId)
        prefs.edit().remove(keyFor(userId, roomId)).apply()
    }

    private fun deletePreviousCustomImage(userId: String, roomId: String) {
        val current = prefs.getString(keyFor(userId, roomId), null) ?: return
        if (current.startsWith(PREFIX_IMAGE)) {
            val oldPath = current.removePrefix(PREFIX_IMAGE)
            runCatching { File(oldPath).delete() }
        }
    }
}
