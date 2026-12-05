package com.papermintx.ruangkita.ui.components

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest

/**
 * Mengunduh lebih dulu foto profil room dan foto pesan terbaru ke cache disk/memori Coil
 * sehingga saat user membuka daftar room atau layar chat, gambar langsung tampil instan.
 */
object ImagePrefetchHelper {

    fun prefetch(context: Context, urls: List<String>) {
        if (urls.isEmpty()) return
        val imageLoader = SingletonImageLoader.get(context.applicationContext)
        urls.asSequence()
            .filter { it.isNotBlank() && (it.startsWith("http://") || it.startsWith("https://")) }
            .distinct()
            .take(50)
            .forEach { url ->
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(url)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
                imageLoader.enqueue(request)
            }
    }
}
