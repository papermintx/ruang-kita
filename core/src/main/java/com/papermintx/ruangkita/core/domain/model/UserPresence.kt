package com.papermintx.ruangkita.core.domain.model

data class UserPresence(
    val userId: String = "",
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L
)
