package com.papermintx.ruangkita.core.domain.usecase.storage

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.StorageRepository
import java.io.File
import javax.inject.Inject

/**
 * Mengunggah file dokumen (PDF, Word, Excel, TXT, ZIP, dll.) ke penyimpanan Cloudinary (raw).
 */
class UploadDocumentUseCase @Inject constructor(
    private val storageRepository: StorageRepository
) {
    companion object {
        const val MAX_DOCUMENT_SIZE_BYTES = 10L * 1024L * 1024L // 10 MB
    }

    suspend operator fun invoke(
        file: File,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        if (!file.exists() || file.length() == 0L) {
            return Result.failure(CoreException(CoreErrorCode.DOCUMENT_FILE_EMPTY))
        }
        if (file.length() > MAX_DOCUMENT_SIZE_BYTES) {
            return Result.failure(CoreException(CoreErrorCode.DOCUMENT_SIZE_EXCEEDED))
        }
        return storageRepository.uploadDocument(file, mimeType, folder, onProgress)
    }

    suspend operator fun invoke(
        bytes: ByteArray,
        fileName: String,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        if (bytes.isEmpty()) {
            return Result.failure(CoreException(CoreErrorCode.DOCUMENT_BYTES_EMPTY))
        }
        if (fileName.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.DOCUMENT_FILE_NAME_EMPTY))
        }
        if (bytes.size.toLong() > MAX_DOCUMENT_SIZE_BYTES) {
            return Result.failure(CoreException(CoreErrorCode.DOCUMENT_SIZE_EXCEEDED))
        }
        return storageRepository.uploadDocumentBytes(bytes, fileName, mimeType, folder, onProgress)
    }
}
