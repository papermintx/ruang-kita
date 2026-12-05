package com.papermintx.ruangkita.core.domain.repository

import java.io.File

/**
 * Kontrak domain untuk penyimpanan media/file.
 * 100% Pure Kotlin tanpa dependensi vendor (Cloudinary / Firebase / AWS).
 */
interface StorageRepository {
    suspend fun uploadImage(
        file: File,
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String>

    suspend fun uploadImageBytes(
        bytes: ByteArray,
        fileName: String = "image_${System.currentTimeMillis()}.jpg",
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String>

    suspend fun uploadDocument(
        file: File,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String>

    suspend fun uploadDocumentBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String>
}
