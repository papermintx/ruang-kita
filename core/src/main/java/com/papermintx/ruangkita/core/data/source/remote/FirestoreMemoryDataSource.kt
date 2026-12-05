package com.papermintx.ruangkita.core.data.source.remote

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.papermintx.ruangkita.core.data.source.remote.dto.MemoryCommentDto
import com.papermintx.ruangkita.core.data.source.remote.dto.MemoryDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreMemoryDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val COLLECTION_ROOMS = "rooms"
        private const val COLLECTION_MEMORIES = "memories"
        private const val COLLECTION_COMMENTS = "comments"
        private const val FIELD_MEMORY_DATE = "memory_date"
        private const val FIELD_LIKES = "likes"
        private const val FIELD_COMMENT_COUNT = "comment_count"
        private const val FIELD_CREATED_AT = "created_at"
    }

    fun observeMemories(roomId: String): Flow<List<MemoryDto>> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .orderBy(FIELD_MEMORY_DATE, Query.Direction.DESCENDING)
            .snapshotListFlow<MemoryDto>()

    suspend fun fetchRecentMemoriesOnce(
        roomId: String,
        limit: Long = 20,
        cacheOnly: Boolean = false
    ): Result<List<MemoryDto>> = runCatching {
        val source = if (cacheOnly) Source.CACHE else Source.DEFAULT
        val snapshot = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .orderBy(FIELD_MEMORY_DATE, Query.Direction.DESCENDING)
            .limit(limit)
            .get(source)
            .await()
        snapshot.toObjects(MemoryDto::class.java)
    }

    suspend fun createMemory(roomId: String, memory: MemoryDto): Result<String> = runCatching {
        val memoryRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document()
        val currentTime = System.currentTimeMillis()
        val finalMemory = memory.copy(
            id = memoryRef.id,
            createdAt = if (memory.createdAt == 0L) currentTime else memory.createdAt,
            updatedAt = currentTime
        )
        memoryRef.set(finalMemory).await()
        memoryRef.id
    }

    suspend fun updateMemory(roomId: String, memory: MemoryDto): Result<Unit> = runCatching {
        val finalMemory = memory.copy(updatedAt = System.currentTimeMillis())
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memory.id)
            .set(finalMemory, SetOptions.merge())
            .await()
        Unit
    }

    suspend fun deleteMemory(roomId: String, memoryId: String): Result<Unit> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memoryId)
            .delete()
            .awaitUnit()

    suspend fun getMemoriesPage(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<MemoryDto>> = runCatching {
        var query = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .orderBy(FIELD_MEMORY_DATE, Query.Direction.DESCENDING)
            .limit(pageSize)

        if (lastVisibleTimestamp != null && lastVisibleTimestamp > 0L) {
            query = query.startAfter(lastVisibleTimestamp)
        }

        val snapshot = query.get().await()
        snapshot.toObjects(MemoryDto::class.java)
    }

    /**
     * Menyukai atau membatalkan suka (toggle like) pada postingan kenangan.
     * Mengembalikan true jika menyukai (liked), false jika membatalkan (unliked).
     */
    suspend fun toggleMemoryLike(
        roomId: String,
        memoryId: String,
        userId: String
    ): Result<Boolean> = runCatching {
        val memoryRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memoryId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(memoryRef)
            val currentLikes = (snapshot.get(FIELD_LIKES) as? List<*>)
                ?.mapNotNull { it?.toString() }
                ?: emptyList()
            val isCurrentlyLiked = currentLikes.contains(userId)

            if (isCurrentlyLiked) {
                transaction.update(memoryRef, FIELD_LIKES, FieldValue.arrayRemove(userId))
                false
            } else {
                transaction.update(memoryRef, FIELD_LIKES, FieldValue.arrayUnion(userId))
                true
            }
        }.await()
    }

    /**
     * Memantau daftar komentar pada suatu kenangan secara real-time.
     */
    fun observeComments(roomId: String, memoryId: String): Flow<List<MemoryCommentDto>> =
        firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memoryId)
            .collection(COLLECTION_COMMENTS)
            .orderBy(FIELD_CREATED_AT, Query.Direction.ASCENDING)
            .snapshotListFlow<MemoryCommentDto>()

    /**
     * Menambahkan komentar ke postingan kenangan sekaligus menaikkan comment_count secara atomik.
     */
    suspend fun addComment(
        roomId: String,
        memoryId: String,
        comment: MemoryCommentDto
    ): Result<String> = runCatching {
        val memoryRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memoryId)

        val commentRef = memoryRef.collection(COLLECTION_COMMENTS).document()
        val finalComment = comment.copy(
            commentId = commentRef.id,
            memoryId = memoryId,
            roomId = roomId,
            createdAt = if (comment.createdAt == 0L) System.currentTimeMillis() else comment.createdAt
        )

        val batch = firestore.batch()
        batch.set(commentRef, finalComment)
        batch.update(memoryRef, FIELD_COMMENT_COUNT, FieldValue.increment(1))
        batch.commit().await()

        commentRef.id
    }

    /**
     * Menghapus komentar dan menurunkan comment_count secara atomik.
     */
    suspend fun deleteComment(
        roomId: String,
        memoryId: String,
        commentId: String
    ): Result<Unit> = runCatching {
        val memoryRef = firestore.collection(COLLECTION_ROOMS)
            .document(roomId)
            .collection(COLLECTION_MEMORIES)
            .document(memoryId)

        val commentRef = memoryRef.collection(COLLECTION_COMMENTS).document(commentId)

        val batch = firestore.batch()
        batch.delete(commentRef)
        batch.update(memoryRef, FIELD_COMMENT_COUNT, FieldValue.increment(-1))
        batch.commit().await()
    }
}
