package com.papermintx.ruangkita.core.data.source.remote.cloudinary

import java.security.MessageDigest

object CloudinarySignatureHelper {

    /**
     * Menghasilkan tanda tangan digital SHA-1 sesuai spesifikasi Cloudinary:
     * 1. Urutkan parameter berdasarkan nama kunci (alfabetis).
     * 2. Gabungkan dalam format `key=value&key2=value2`.
     * 3. Tempelkan `apiSecret` di akhir string.
     * 4. Hashing dengan SHA-1 dan ubah ke format heksadesimal lowercase.
     */
    fun generateSignature(params: Map<String, Any>, apiSecret: String): String {
        val sortedParams = params.toSortedMap()
        val toSign = sortedParams.entries.joinToString("&") { "${it.key}=${it.value}" } + apiSecret
        val md = MessageDigest.getInstance("SHA-1")
        val digest = md.digest(toSign.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
