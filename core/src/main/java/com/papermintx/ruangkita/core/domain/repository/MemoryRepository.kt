package com.papermintx.ruangkita.core.domain.repository

import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.MemoryComment
import kotlinx.coroutines.flow.Flow

interface MemoryRepository {
    fun observeMemories(roomId: String): Flow<List<Memory>>
    suspend fun fetchRecentMemoriesOnce(
        roomId: String,
        limit: Long = 20,
        cacheOnly: Boolean = false
    ): Result<List<Memory>>
    fun getCachedMemories(roomId: String): List<Memory> = emptyList()
    suspend fun createMemory(roomId: String, memory: Memory): Result<String>
    suspend fun updateMemory(roomId: String, memory: Memory): Result<Unit>
    suspend fun deleteMemory(roomId: String, memoryId: String): Result<Unit>
    suspend fun getMemoriesPage(
        roomId: String,
        pageSize: Long = 20,
        lastVisibleTimestamp: Long? = null
    ): Result<List<Memory>>

    suspend fun toggleMemoryLike(
        roomId: String,
        memoryId: String,
        userId: String
    ): Result<Boolean>

    fun observeComments(
        roomId: String,
        memoryId: String
    ): Flow<List<MemoryComment>>

    suspend fun addComment(
        roomId: String,
        memoryId: String,
        comment: MemoryComment
    ): Result<String>

    suspend fun deleteComment(
        roomId: String,
        memoryId: String,
        commentId: String
    ): Result<Unit>
}
