package com.papermintx.ruangkita.core.domain.usecase.storage

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.StorageRepository
import java.io.File
import javax.inject.Inject

class UploadImageUseCase @Inject constructor(
    private val storageRepository: StorageRepository
) {
    suspend operator fun invoke(
        file: File,
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        if (!file.exists() || file.length() == 0L) {
            return Result.failure(CoreException(CoreErrorCode.IMAGE_FILE_EMPTY))
        }
        return storageRepository.uploadImage(file, folder, onProgress)
    }

    suspend operator fun invoke(
        bytes: ByteArray,
        fileName: String = "image_${System.currentTimeMillis()}.jpg",
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        if (bytes.isEmpty()) {
            return Result.failure(CoreException(CoreErrorCode.IMAGE_BYTES_EMPTY))
        }
        return storageRepository.uploadImageBytes(bytes, fileName, folder, onProgress)
    }
}
