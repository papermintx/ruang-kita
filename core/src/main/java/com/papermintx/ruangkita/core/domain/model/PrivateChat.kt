package com.papermintx.ruangkita.core.domain.model

data class PrivateChatParticipant(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = ""
)

data class PrivateChat(
    val chatId: String = "",
    val participants: List<String> = emptyList(),
    val participantProfiles: Map<String, PrivateChatParticipant> = emptyMap(),
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L,
    val lastMessageSenderId: String = "",
    val typingUsers: List<String> = emptyList()
) {
    fun partnerUid(currentUid: String): String =
        participants.firstOrNull { it != currentUid }.orEmpty()

    fun partnerProfile(currentUid: String): PrivateChatParticipant? {
        val otherUid = partnerUid(currentUid)
        return participantProfiles[otherUid]
            ?: participantProfiles.values.firstOrNull { it.uid != currentUid }
    }

    fun partnerDisplayName(currentUid: String, fallback: String = ""): String {
        val profile = partnerProfile(currentUid)
        return profile?.displayName?.ifBlank { profile.email }?.ifBlank { fallback } ?: fallback
    }

    fun partnerEmail(currentUid: String): String =
        partnerProfile(currentUid)?.email.orEmpty()

    fun partnerPhotoUrl(currentUid: String): String =
        partnerProfile(currentUid)?.photoUrl.orEmpty()

    fun latestSortTimestamp(): Long = maxOf(lastMessageAt, createdAt)

    companion object {
        const val PREVIEW_IMAGE_TOKEN = "::rk_preview_image::"
        const val PREVIEW_DOCUMENT_TOKEN_PREFIX = "::rk_preview_doc::"
        const val PREVIEW_WHISPER_TOKEN = "::rk_preview_whisper::"
        const val PREVIEW_CAPSULE_TOKEN = "::rk_preview_capsule::"

        /** Menghasilkan ID deterministik unik untuk pasangan 2 UID agar tidak terjadi duplikasi chat. */
        fun buildChatId(uidA: String, uidB: String): String =
            listOf(uidA.trim(), uidB.trim()).sorted().joinToString("_")
    }
}
