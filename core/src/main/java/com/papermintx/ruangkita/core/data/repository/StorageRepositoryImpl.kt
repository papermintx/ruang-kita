package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.source.remote.cloudinary.CloudinaryStorageDataSource
import com.papermintx.ruangkita.core.domain.repository.StorageRepository
import java.io.File
import javax.inject.Inject

class StorageRepositoryImpl @Inject constructor(
    private val cloudinaryDataSource: CloudinaryStorageDataSource
) : StorageRepository {

    override suspend fun uploadImage(
        file: File,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> =
        cloudinaryDataSource.uploadImage(file, folder, onProgress)

    override suspend fun uploadImageBytes(
        bytes: ByteArray,
        fileName: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> =
        cloudinaryDataSource.uploadImageBytes(bytes, fileName, folder, onProgress)

    override suspend fun uploadDocument(
        file: File,
        mimeType: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> =
        cloudinaryDataSource.uploadDocument(file, mimeType, folder, onProgress)

    override suspend fun uploadDocumentBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> =
        cloudinaryDataSource.uploadDocumentBytes(bytes, fileName, mimeType, folder, onProgress)
}
