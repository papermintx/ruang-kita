package com.papermintx.ruangkita.ui.common

import androidx.annotation.StringRes
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.SyncProgress
import com.papermintx.ruangkita.core.domain.model.SyncStep
import com.papermintx.ruangkita.ui.chat.isFirestorePermissionDenied

class LocalizedAppException(
    @StringRes val resId: Int,
    vararg val args: Any
) : RuntimeException()

fun Throwable.toUiText(@StringRes fallbackResId: Int): UiText {
    if (this is LocalizedAppException) {
        return UiText.StringResource(resId, *args)
    }
    if (this is CoreException) {
        return code.toUiText(args)
    }
    if (isFirestorePermissionDenied(this)) {
        return UiText.StringResource(R.string.error_firestore_permission_denied)
    }
    val msg = message.orEmpty()
    return if (msg.isNotBlank()) UiText.DynamicString(msg) else UiText.StringResource(fallbackResId)
}

fun CoreErrorCode.toUiText(args: List<Any> = emptyList()): UiText = when (this) {
    CoreErrorCode.USER_NOT_LOGGED_IN -> UiText.StringResource(R.string.error_user_not_logged_in)
    CoreErrorCode.ROOM_NOT_FOUND_BY_CODE -> UiText.StringResource(
        R.string.error_room_not_found_by_code,
        *args.toTypedArray()
    )
    CoreErrorCode.ROOM_DATA_PROCESS_FAILED -> UiText.StringResource(R.string.error_room_data_process_failed)
    CoreErrorCode.ONLY_ROOM_CREATOR_CAN_DELETE -> UiText.StringResource(R.string.error_only_creator_delete_room)
    CoreErrorCode.TARGET_USER_INVALID -> UiText.StringResource(R.string.error_target_user_invalid)
    CoreErrorCode.CANNOT_PRIVATE_CHAT_SELF -> UiText.StringResource(R.string.error_cannot_private_chat_self)
    CoreErrorCode.PRIVATE_CHAT_LOAD_FAILED -> UiText.StringResource(R.string.error_private_chat_load_failed)
    CoreErrorCode.PRIVATE_CHAT_PROCESS_FAILED -> UiText.StringResource(R.string.error_private_chat_process_failed)
    CoreErrorCode.NOT_PRIVATE_CHAT_PARTICIPANT -> UiText.StringResource(R.string.error_not_private_chat_participant)
    CoreErrorCode.EMAIL_EMPTY -> UiText.StringResource(R.string.error_email_empty)
    CoreErrorCode.EMAIL_INVALID -> UiText.StringResource(R.string.error_email_invalid)
    CoreErrorCode.GOOGLE_TOKEN_EMPTY -> UiText.StringResource(R.string.error_google_token_empty)
    CoreErrorCode.CUSTOM_STATUS_TOO_LONG -> UiText.StringResource(R.string.error_custom_status_too_long)
    CoreErrorCode.DISPLAY_NAME_EMPTY -> UiText.StringResource(R.string.error_display_name_empty)
    CoreErrorCode.DISPLAY_NAME_TOO_LONG -> UiText.StringResource(R.string.error_display_name_too_long)
    CoreErrorCode.PROFILE_PHOTO_URL_EMPTY -> UiText.StringResource(R.string.error_profile_photo_url_empty)
    CoreErrorCode.ROOM_NAME_EMPTY -> UiText.StringResource(R.string.error_room_name_empty)
    CoreErrorCode.ROOM_AND_MESSAGE_ID_EMPTY -> UiText.StringResource(R.string.error_room_and_message_id_empty)
    CoreErrorCode.ROOM_ID_EMPTY -> UiText.StringResource(R.string.error_room_id_empty)
    CoreErrorCode.INVITE_CODE_INVALID_LENGTH -> UiText.StringResource(R.string.error_invite_code_invalid_length)
    CoreErrorCode.MESSAGE_TEXT_EMPTY -> UiText.StringResource(R.string.error_message_text_empty)
    CoreErrorCode.IMAGE_URL_EMPTY -> UiText.StringResource(R.string.error_image_url_empty)
    CoreErrorCode.DOCUMENT_URL_EMPTY -> UiText.StringResource(R.string.error_document_url_empty)
    CoreErrorCode.DOCUMENT_NAME_EMPTY -> UiText.StringResource(R.string.error_document_name_empty)
    CoreErrorCode.CAPSULE_EMPTY -> UiText.StringResource(R.string.error_capsule_empty)
    CoreErrorCode.CAPSULE_UNLOCK_PAST -> UiText.StringResource(R.string.error_capsule_unlock_past)
    CoreErrorCode.ROOM_PHOTO_URL_EMPTY -> UiText.StringResource(R.string.error_room_photo_url_empty)
    CoreErrorCode.ROOM_AND_MEMORY_ID_EMPTY -> UiText.StringResource(R.string.error_room_and_memory_id_empty)
    CoreErrorCode.COMMENT_USER_INVALID -> UiText.StringResource(R.string.error_comment_user_invalid)
    CoreErrorCode.COMMENT_EMPTY -> UiText.StringResource(R.string.error_comment_empty)
    CoreErrorCode.COMMENT_TOO_LONG -> UiText.StringResource(R.string.error_comment_too_long)
    CoreErrorCode.POST_EMPTY -> UiText.StringResource(R.string.error_memory_post_empty)
    CoreErrorCode.COMMENT_IDS_EMPTY -> UiText.StringResource(R.string.error_comment_ids_empty)
    CoreErrorCode.MEMORY_IDS_EMPTY -> UiText.StringResource(R.string.error_memory_ids_empty)
    CoreErrorCode.LIKE_IDS_EMPTY -> UiText.StringResource(R.string.error_like_ids_empty)
    CoreErrorCode.POST_ID_EMPTY -> UiText.StringResource(R.string.error_post_id_empty)
    CoreErrorCode.CHAT_ID_EMPTY -> UiText.StringResource(R.string.error_chat_id_empty)
    CoreErrorCode.CHAT_AND_MESSAGE_ID_EMPTY -> UiText.StringResource(R.string.error_chat_and_message_id_empty)
    CoreErrorCode.DOCUMENT_FILE_EMPTY -> UiText.StringResource(R.string.error_document_file_empty)
    CoreErrorCode.DOCUMENT_SIZE_EXCEEDED -> UiText.StringResource(R.string.error_document_max_size)
    CoreErrorCode.DOCUMENT_BYTES_EMPTY -> UiText.StringResource(R.string.error_document_bytes_empty)
    CoreErrorCode.DOCUMENT_FILE_NAME_EMPTY -> UiText.StringResource(R.string.error_document_file_name_empty)
    CoreErrorCode.IMAGE_FILE_EMPTY -> UiText.StringResource(R.string.error_image_file_empty)
    CoreErrorCode.IMAGE_BYTES_EMPTY -> UiText.StringResource(R.string.error_image_bytes_empty)
    CoreErrorCode.GENERIC_LOAD_FAILED -> UiText.StringResource(R.string.error_generic_load_failed)
}

fun SyncProgress.toUiText(): UiText = when (step) {
    SyncStep.LOADING_ROOMS -> UiText.StringResource(R.string.sync_loading_rooms)
    SyncStep.READY -> UiText.StringResource(R.string.sync_ready)
    SyncStep.SYNCING_ROOMS -> UiText.StringResource(
        R.string.sync_syncing_rooms,
        completedRooms,
        totalRooms
    )
    SyncStep.ALL_READY -> UiText.StringResource(R.string.sync_all_ready)
}
