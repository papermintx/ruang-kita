package com.papermintx.ruangkita.core.data.mapper

import com.papermintx.ruangkita.core.data.source.remote.dto.MemoryDto
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.model.MemoryStyleConfig

fun MemoryDto.toDomain(): Memory = Memory(
    id = id,
    title = title,
    content = content.ifEmpty { markdownContent },
    coverImageUrl = coverImageUrl,
    styleConfig = MemoryStyleConfig(
        theme = styleConfig["theme"] ?: "default",
        fontFamily = styleConfig["font_family"] ?: "sans-serif",
        bgColor = styleConfig["bg_color"] ?: "#FFFFFF"
    ),
    locationTag = locationTag,
    memoryDate = memoryDate,
    createdBy = createdBy,
    likes = likes,
    commentCount = commentCount,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Memory.toDto(): MemoryDto = MemoryDto(
    id = id,
    title = title,
    content = content,
    markdownContent = content,
    coverImageUrl = coverImageUrl,
    styleConfig = mapOf(
        "theme" to styleConfig.theme,
        "font_family" to styleConfig.fontFamily,
        "bg_color" to styleConfig.bgColor
    ),
    locationTag = locationTag,
    memoryDate = memoryDate,
    createdBy = createdBy,
    likes = likes,
    commentCount = commentCount,
    createdAt = createdAt,
    updatedAt = updatedAt
)
