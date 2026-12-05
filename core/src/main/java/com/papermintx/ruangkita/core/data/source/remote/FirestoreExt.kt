package com.papermintx.ruangkita.core.data.source.remote

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.papermintx.ruangkita.core.data.source.remote.dto.MessageDto
import com.papermintx.ruangkita.core.data.source.remote.dto.ReadReceiptDto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Mengubah query Firestore menjadi Kotlin Flow real-time.
 * Berkat Firebase Offline Persistence, data langsung dimuat dari disk cache
 * lokal perangkat terlebih dahulu (offline-ready), lalu disinkronkan saat terhubung kembali.
 */
inline fun <reified T : Any> Query.snapshotListFlow(
    includeMetadataChanges: Boolean = false
): Flow<List<T>> = callbackFlow {
    val metadataOption = if (includeMetadataChanges) {
        MetadataChanges.INCLUDE
    } else {
        MetadataChanges.EXCLUDE
    }
    val registration = addSnapshotListener(metadataOption) { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        val list = snapshot?.toObjects(T::class.java) ?: emptyList()
        trySend(list)
    }
    awaitClose { registration.remove() }
}

inline fun <reified T : Any> DocumentReference.snapshotFlow(
    includeMetadataChanges: Boolean = false
): Flow<T?> = callbackFlow {
    val metadataOption = if (includeMetadataChanges) {
        MetadataChanges.INCLUDE
    } else {
        MetadataChanges.EXCLUDE
    }
    val registration = addSnapshotListener(metadataOption) { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        trySend(snapshot?.toObject(T::class.java))
    }
    awaitClose { registration.remove() }
}

suspend fun <T> Task<T>.awaitResult(): Result<T> = runCatching { await() }

suspend fun Task<Void>.awaitUnit(): Result<Unit> = runCatching {
    await()
    Unit
}

suspend fun deleteFirestoreCollectionInBatches(
    firestore: FirebaseFirestore,
    collection: CollectionReference
) {
    while (true) {
        val snapshot = collection.limit(400).get().await()
        if (snapshot.isEmpty) break
        val batch = firestore.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
        if (snapshot.size() < 400) break
    }
}

suspend fun markCollectionMessagesDelivered(
    firestore: FirebaseFirestore,
    messagesRef: CollectionReference,
    messageIds: List<String>,
    userId: String
): Result<Unit> = runCatching {
    if (messageIds.isEmpty() || userId.isBlank()) return@runCatching
    messageIds.distinct().chunked(400).forEach { chunk ->
        val batch = firestore.batch()
        chunk.forEach { msgId ->
            batch.update(
                messagesRef.document(msgId),
                "delivered_to",
                FieldValue.arrayUnion(userId)
            )
        }
        batch.commit().await()
    }
}

suspend fun markCollectionMessagesRead(
    firestore: FirebaseFirestore,
    messagesRef: CollectionReference,
    messageIds: List<String>,
    receipt: ReadReceiptDto
): Result<Unit> = runCatching {
    if (messageIds.isEmpty() || receipt.userId.isBlank()) return@runCatching
    messageIds.distinct().chunked(400).forEach { chunk ->
        val batch = firestore.batch()
        chunk.forEach { msgId ->
            batch.update(
                messagesRef.document(msgId),
                FieldPath.of("read_by", receipt.userId),
                receipt,
                FieldPath.of("delivered_to"),
                FieldValue.arrayUnion(receipt.userId),
                FieldPath.of("is_read"),
                true
            )
        }
        batch.commit().await()
    }
}

suspend fun fetchCollectionMessagesPage(
    messagesRef: CollectionReference,
    pageSize: Long = 20,
    lastVisibleTimestamp: Long? = null
): Result<List<MessageDto>> = runCatching {
    var query = messagesRef
        .orderBy("timestamp", Query.Direction.DESCENDING)
        .limit(pageSize)

    if (lastVisibleTimestamp != null && lastVisibleTimestamp > 0L) {
        query = query.startAfter(lastVisibleTimestamp)
    }

    query.get().await().toObjects(MessageDto::class.java)
}
