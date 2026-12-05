package com.papermintx.ruangkita.core.domain.model

data class RoomMemory(
    val room: Room,
    val memory: Memory
) {
    val key: String
        get() = "${room.roomId}_${memory.id}"

    val sortTimestamp: Long
        get() = memory.memoryDate.takeIf { it > 0L } ?: memory.createdAt

    val postedTimestamp: Long
        get() = memory.createdAt.takeIf { it > 0L } ?: memory.memoryDate
}
