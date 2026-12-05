package com.papermintx.ruangkita.core.domain.model

data class Room(
    val roomId: String = "",
    val roomName: String = "",
    val photoUrl: String = "",
    val inviteCode: String = "",
    val createdBy: String = "",
    val members: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val typingUsers: List<String> = emptyList()
)
