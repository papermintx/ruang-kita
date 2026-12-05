package com.papermintx.ruangkita.core.domain.usecase.chat

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType

internal fun validateOutgoingMessage(message: Message): CoreException? = when (message.type) {
    MessageType.TEXT, MessageType.WHISPER -> {
        if (message.content.isBlank()) {
            CoreException(CoreErrorCode.MESSAGE_TEXT_EMPTY)
        } else null
    }
    MessageType.IMAGE -> {
        if (message.imageUrl.isBlank()) {
            CoreException(CoreErrorCode.IMAGE_URL_EMPTY)
        } else null
    }
    MessageType.DOCUMENT -> {
        when {
            message.documentUrl.isBlank() -> CoreException(CoreErrorCode.DOCUMENT_URL_EMPTY)
            message.documentName.isBlank() -> CoreException(CoreErrorCode.DOCUMENT_NAME_EMPTY)
            else -> null
        }
    }
    MessageType.CAPSULE -> {
        when {
            message.content.isBlank() && message.imageUrl.isBlank() ->
                CoreException(CoreErrorCode.CAPSULE_EMPTY)
            message.unlockAt <= System.currentTimeMillis() ->
                CoreException(CoreErrorCode.CAPSULE_UNLOCK_PAST)
            else -> null
        }
    }
}
