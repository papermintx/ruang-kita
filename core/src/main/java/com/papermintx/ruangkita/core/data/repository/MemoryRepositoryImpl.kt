package com.papermintx.ruangkita.core.data.repository

import com.papermintx.ruangkita.core.data.cache.ChatWarmCache
import com.papermintx.ruangkita.core.data.mapper.toDomain
import com.papermintx.ruangkita.core.data.mapper.toDto
import com.papermintx.ruangkita.core.data.source.remote.FirestoreMemoryDataSource
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.MemoryComment
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

class MemoryRepositoryImpl @Inject constructor(
    private val memoryDataSource: FirestoreMemoryDataSource,
    private val chatWarmCache: ChatWarmCache
) : MemoryRepository {

    override fun observeMemories(roomId: String): Flow<List<Memory>> =
        memoryDataSource.observeMemories(roomId)
            .map { dtoList -> dtoList.map { it.toDomain() } }
            .onEach { list -> chatWarmCache.putMemories(roomId, list) }
            .onStart {
                chatWarmCache.getMemories(roomId)?.let { emit(it) }
            }

    override suspend fun fetchRecentMemoriesOnce(
        roomId: String,
        limit: Long,
        cacheOnly: Boolean
    ): Result<List<Memory>> =
        memoryDataSource.fetchRecentMemoriesOnce(roomId, limit, cacheOnly)
            .map { list -> list.map { it.toDomain() } }
            .onSuccess { list ->
                if (list.isNotEmpty() || chatWarmCache.getMemories(roomId) == null) {
                    chatWarmCache.putMemories(roomId, list)
                }
            }

    override fun getCachedMemories(roomId: String): List<Memory> =
        chatWarmCache.getMemories(roomId).orEmpty()

    override suspend fun createMemory(roomId: String, memory: Memory): Result<String> =
        memoryDataSource.createMemory(roomId, memory.toDto())

    override suspend fun updateMemory(roomId: String, memory: Memory): Result<Unit> =
        memoryDataSource.updateMemory(roomId, memory.toDto())

    override suspend fun deleteMemory(roomId: String, memoryId: String): Result<Unit> =
        memoryDataSource.deleteMemory(roomId, memoryId)

    override suspend fun getMemoriesPage(
        roomId: String,
        pageSize: Long,
        lastVisibleTimestamp: Long?
    ): Result<List<Memory>> =
        memoryDataSource.getMemoriesPage(roomId, pageSize, lastVisibleTimestamp).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun toggleMemoryLike(
        roomId: String,
        memoryId: String,
        userId: String
    ): Result<Boolean> =
        memoryDataSource.toggleMemoryLike(roomId, memoryId, userId)

    override fun observeComments(
        roomId: String,
        memoryId: String
    ): Flow<List<MemoryComment>> =
        memoryDataSource.observeComments(roomId, memoryId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }

    override suspend fun addComment(
        roomId: String,
        memoryId: String,
        comment: MemoryComment
    ): Result<String> =
        memoryDataSource.addComment(roomId, memoryId, comment.toDto())

    override suspend fun deleteComment(
        roomId: String,
        memoryId: String,
        commentId: String
    ): Result<Unit> =
        memoryDataSource.deleteComment(roomId, memoryId, commentId)
}
