package com.papermintx.ruangkita.core.domain.model

data class MemoryStyleConfig(
    val theme: String = "default",
    val fontFamily: String = "sans-serif",
    val bgColor: String = "#FFFFFF"
)

data class Memory(
    val id: String = "",
    val title: String = "",                // Opsional: judul postingan (bisa dikosongkan)
    val content: String = "",              // Teks postingan biasa (caption / cerita)
    val coverImageUrl: String = "",        // Opsional: foto postingan (kosong jika hanya teks)
    val styleConfig: MemoryStyleConfig = MemoryStyleConfig(),
    val locationTag: String = "",          // Opsional: tag lokasi (misal: "Bandung", "Cafe Kopi")
    val memoryDate: Long = 0L,
    val createdBy: String = "",
    val likes: List<String> = emptyList(), // Daftar userId yang menyukai postingan ini
    val commentCount: Int = 0,             // Jumlah komentar
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    // Alias untuk kompatibilitas
    val markdownContent: String
        get() = content

    val likeCount: Int
        get() = likes.size

    val hasCoverImage: Boolean
        get() = coverImageUrl.isNotBlank()

    fun isLikedBy(userId: String): Boolean = likes.contains(userId)
}
