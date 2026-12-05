package com.papermintx.ruangkita.core.domain.model

enum class SyncStep {
    LOADING_ROOMS,
    READY,
    SYNCING_ROOMS,
    ALL_READY
}

data class SyncProgress(
    val step: SyncStep,
    val completedRooms: Int = 0,
    val totalRooms: Int = 0
) {
    val fraction: Float
        get() = if (totalRooms <= 0) {
            0.15f
        } else {
            (completedRooms.toFloat() / totalRooms.toFloat()).coerceIn(0.15f, 1f)
        }
}
