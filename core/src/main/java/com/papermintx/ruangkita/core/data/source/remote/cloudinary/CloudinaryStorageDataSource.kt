package com.papermintx.ruangkita.core.data.source.remote.cloudinary

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudinaryStorageDataSource @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val config: CloudinaryConfig
) {
    companion object {
        private const val BASE_URL = "https://api.cloudinary.com/v1_1"
        private const val RESOURCE_IMAGE = "image"
        private const val RESOURCE_RAW = "raw"
        private const val CHUNK_SIZE = 8192
    }

    suspend fun uploadImage(
        file: File,
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String> = uploadFile(
        file = file,
        resourceType = RESOURCE_IMAGE,
        mimeType = "image/*",
        folder = folder,
        onProgress = onProgress
    )

    suspend fun uploadImageBytes(
        bytes: ByteArray,
        fileName: String,
        folder: String = "ruangkita",
        onProgress: (Float) -> Unit = {}
    ): Result<String> = uploadBytes(
        bytes = bytes,
        fileName = fileName,
        resourceType = RESOURCE_IMAGE,
        mimeType = "image/*",
        folder = folder,
        onProgress = onProgress
    )

    suspend fun uploadDocument(
        file: File,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String> = uploadFile(
        file = file,
        resourceType = RESOURCE_RAW,
        mimeType = mimeType.ifBlank { "application/octet-stream" },
        folder = folder,
        onProgress = onProgress
    )

    suspend fun uploadDocumentBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String = "application/octet-stream",
        folder: String = "ruangkita/documents",
        onProgress: (Float) -> Unit = {}
    ): Result<String> = uploadBytes(
        bytes = bytes,
        fileName = fileName,
        resourceType = RESOURCE_RAW,
        mimeType = mimeType.ifBlank { "application/octet-stream" },
        folder = folder,
        onProgress = onProgress
    )

    private suspend fun uploadFile(
        file: File,
        resourceType: String,
        mimeType: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileBody = ProgressRequestBody(
                mediaType = mimeType.toMediaTypeOrNull(),
                totalBytes = file.length(),
                openStream = { file.inputStream() },
                onProgress = onProgress
            )
            executeSignedUpload(
                resourceType = resourceType,
                fileName = file.name,
                fileBody = fileBody,
                folder = folder
            )
        }
    }

    private suspend fun uploadBytes(
        bytes: ByteArray,
        fileName: String,
        resourceType: String,
        mimeType: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val byteBody = ProgressRequestBody(
                mediaType = mimeType.toMediaTypeOrNull(),
                totalBytes = bytes.size.toLong(),
                openStream = { ByteArrayInputStream(bytes) },
                onProgress = onProgress
            )
            executeSignedUpload(
                resourceType = resourceType,
                fileName = fileName,
                fileBody = byteBody,
                folder = folder
            )
        }
    }

    private fun executeSignedUpload(
        resourceType: String,
        fileName: String,
        fileBody: RequestBody,
        folder: String
    ): String {
        val uploadUrl = "$BASE_URL/${config.cloudName}/$resourceType/upload"
        val timestamp = System.currentTimeMillis() / 1000

        val paramsToSign = mutableMapOf<String, Any>(
            "timestamp" to timestamp
        )
        if (folder.isNotBlank()) {
            paramsToSign["folder"] = folder
        }

        val signature = CloudinarySignatureHelper.generateSignature(
            params = paramsToSign,
            apiSecret = config.apiSecret
        )

        val multipartBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("api_key", config.apiKey)
            .addFormDataPart("timestamp", timestamp.toString())
            .addFormDataPart("signature", signature)
            .addFormDataPart("file", fileName, fileBody)

        if (folder.isNotBlank()) {
            multipartBuilder.addFormDataPart("folder", folder)
        }

        val request = Request.Builder()
            .url(uploadUrl)
            .post(multipartBuilder.build())
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val responseBody = response.body.string()
            if (!response.isSuccessful) {
                throw IOException("Cloudinary upload failed (HTTP ${response.code}): $responseBody")
            }
            return JSONObject(responseBody).getString("secure_url")
        }
    }

    private class ProgressRequestBody(
        private val mediaType: MediaType?,
        private val totalBytes: Long,
        private val openStream: () -> InputStream,
        private val onProgress: (Float) -> Unit
    ) : RequestBody() {

        override fun contentType(): MediaType? = mediaType

        override fun contentLength(): Long = totalBytes

        override fun writeTo(sink: BufferedSink) {
            val buffer = ByteArray(CHUNK_SIZE)
            var uploaded = 0L
            var lastReportedPct = -1

            openStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    sink.write(buffer, 0, read)
                    uploaded += read
                    if (totalBytes > 0L) {
                        val progress = (uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        val pct = (progress * 100).toInt()
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            onProgress(progress)
                        }
                    }
                }
            }
        }
    }
}
