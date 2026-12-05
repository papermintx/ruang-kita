package com.papermintx.ruangkita.core.data.util

import com.papermintx.ruangkita.core.domain.model.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Pola NetworkBoundResource (Offline-First):
 *
 * 1. Selalu memuat data lokal/cache terlebih dahulu (latensi instan, UI tidak kosong).
 * 2. Memeriksa aturan [shouldFetch].
 * 3. Jika [shouldFetch] bernilai true:
 *    - Emit status [Resource.Loading] dengan menyertakan cachedData lama.
 *    - Melakukan [fetch] ke remote (Firebase Firestore/RTDB/REST API).
 *    - Menyimpan hasil remote ke database lokal melalui [saveFetchResult].
 *    - Memancarkan kembali data lokal terbaru dengan status [Resource.Success].
 * 4. Jika [fetch] gagal (misal: HP offline / paket kuota habis):
 *    - Menangkap exception dan memancarkan [Resource.Error] dengan TETAP menyertakan cachedData lama.
 *    - Pengguna tetap dapat melihat riwayat chat/postingan lama yang tersimpan di HP.
 * 5. Jika [shouldFetch] bernilai false:
 *    - Langsung memancarkan data lokal dengan status [Resource.Success].
 */
inline fun <ResultType, RequestType> networkBoundResource(
    crossinline query: () -> Flow<ResultType>,
    crossinline fetch: suspend () -> RequestType,
    crossinline saveFetchResult: suspend (RequestType) -> Unit,
    crossinline shouldFetch: (ResultType) -> Boolean = { true }
): Flow<Resource<ResultType>> = flow {
    val cachedData = query().first()

    if (shouldFetch(cachedData)) {
        emit(Resource.Loading(cachedData))

        try {
            val remoteData = fetch()
            saveFetchResult(remoteData)
            emitAll(query().map { Resource.Success(it) })
        } catch (throwable: Throwable) {
            val errorMessage = throwable.localizedMessage ?: ""
            emitAll(query().map { Resource.Error(errorMessage, it, throwable) })
        }
    } else {
        emitAll(query().map { Resource.Success(it) })
    }
}
