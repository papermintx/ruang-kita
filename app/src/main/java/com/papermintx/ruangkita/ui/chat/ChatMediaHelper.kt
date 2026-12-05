package com.papermintx.ruangkita.ui.chat

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.ui.common.LocalizedAppException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class PickedDocument(
    val bytes: ByteArray,
    val fileName: String,
    val sizeBytes: Long,
    val mimeType: String
)

object ChatMediaHelper {

    private const val MAX_CHAT_IMAGE_DIMENSION = 1600
    private const val CHAT_IMAGE_JPEG_QUALITY = 82

    fun readImageBytes(context: Context, uri: Uri): ByteArray? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val maxDim = maxOf(width, height)
            if (maxDim > MAX_CHAT_IMAGE_DIMENSION && maxDim > 0) {
                val scale = MAX_CHAT_IMAGE_DIMENSION.toFloat() / maxDim.toFloat()
                decoder.setTargetSize(
                    (width * scale).roundToInt().coerceAtLeast(1),
                    (height * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
        try {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, CHAT_IMAGE_JPEG_QUALITY, out)
                out.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }.getOrElse {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    fun readDocument(context: Context, uri: Uri): PickedDocument? = runCatching {
        val resolver = context.contentResolver
        var fileName = "${context.getString(R.string.media_default_doc_prefix)}_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) {
                    val queriedName = cursor.getString(nameIdx)
                    if (!queriedName.isNullOrBlank()) {
                        fileName = queriedName
                    }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val mimeType = resolver.getType(uri)
            ?: guessMimeType(fileName)
            ?: "application/octet-stream"

        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (sizeBytes <= 0L) {
            sizeBytes = bytes.size.toLong()
        }

        PickedDocument(
            bytes = bytes,
            fileName = fileName,
            sizeBytes = sizeBytes,
            mimeType = mimeType
        )
    }.getOrNull()

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes < kb -> "$bytes B"
            bytes < mb -> String.format(Locale.getDefault(), "%.1f KB", bytes / kb)
            bytes < gb -> String.format(Locale.getDefault(), "%.2f MB", bytes / mb)
            else -> String.format(Locale.getDefault(), "%.2f GB", bytes / gb)
        }
    }

    fun fileExtensionLabel(fileName: String, mimeType: String): String {
        val ext = fileName.substringAfterLast('.', "").trim().uppercase(Locale.getDefault())
        if (ext.isNotBlank() && ext.length <= 6) return ext
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        return fromMime?.uppercase(Locale.getDefault()) ?: "FILE"
    }

    suspend fun downloadAndOpenDocument(
        context: Context,
        documentUrl: String,
        documentName: String,
        mimeType: String
    ): Result<Unit> = runCatching {
        val safeName = documentName
            .ifBlank { "${context.getString(R.string.media_default_doc_prefix)}_${System.currentTimeMillis()}" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val docsDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val cacheKey = documentUrl.hashCode().toUInt().toString(16)
        val localFile = File(docsDir, "${cacheKey}_$safeName")

        if (!localFile.exists() || localFile.length() == 0L) {
            withContext(Dispatchers.IO) {
                val connection = (URL(documentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                }
                try {
                    if (connection.responseCode !in 200..299) {
                        throw LocalizedAppException(
                            R.string.error_download_document,
                            connection.responseCode
                        )
                    }
                    connection.inputStream.use { input ->
                        localFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                } finally {
                    connection.disconnect()
                }
            }
        }

        val resolvedMime = mimeType.ifBlank { guessMimeType(safeName) ?: "*/*" }
        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            localFile
        )

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            viewIntent,
            context.getString(R.string.media_open_doc_chooser)
        )
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            // Fallback: buka URL langsung lewat browser jika tidak ada aplikasi pembaca dokumen
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(documentUrl))
            context.startActivity(browserIntent)
        }.getOrThrow()
    }

    fun createCameraPhotoFile(context: Context): Pair<File, Uri> {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return photoFile to uri
    }

    private fun guessMimeType(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.getDefault())
        if (ext.isBlank()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }
}
