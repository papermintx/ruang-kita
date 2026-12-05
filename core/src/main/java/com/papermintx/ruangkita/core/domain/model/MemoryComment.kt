package com.papermintx.ruangkita.core.domain.model

data class MemoryComment(
    val commentId: String = "",
    val memoryId: String = "",
    val roomId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String = "",
    val content: String = "",
    val createdAt: Long = 0L
)
