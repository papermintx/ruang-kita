package com.papermintx.ruangkita.core.data.source.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName

@Keep
data class MemoryDto(
    @get:PropertyName("id") @set:PropertyName("id")
    var id: String = "",
    @get:PropertyName("title") @set:PropertyName("title")
    var title: String = "",
    @get:PropertyName("content") @set:PropertyName("content")
    var content: String = "",
    @get:PropertyName("markdown_content") @set:PropertyName("markdown_content")
    var markdownContent: String = "",
    @get:PropertyName("cover_image_url") @set:PropertyName("cover_image_url")
    var coverImageUrl: String = "",
    @get:PropertyName("style_config") @set:PropertyName("style_config")
    var styleConfig: Map<String, String> = emptyMap(),
    @get:PropertyName("location_tag") @set:PropertyName("location_tag")
    var locationTag: String = "",
    @get:PropertyName("memory_date") @set:PropertyName("memory_date")
    var memoryDate: Long = 0L,
    @get:PropertyName("created_by") @set:PropertyName("created_by")
    var createdBy: String = "",
    @get:PropertyName("likes") @set:PropertyName("likes")
    var likes: List<String> = emptyList(),
    @get:PropertyName("comment_count") @set:PropertyName("comment_count")
    var commentCount: Int = 0,
    @get:PropertyName("created_at") @set:PropertyName("created_at")
    var createdAt: Long = 0L,
    @get:PropertyName("updated_at") @set:PropertyName("updated_at")
    var updatedAt: Long = 0L
)
