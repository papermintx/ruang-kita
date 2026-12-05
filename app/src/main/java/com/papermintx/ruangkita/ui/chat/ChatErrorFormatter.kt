package com.papermintx.ruangkita.ui.chat

import androidx.annotation.StringRes
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText

internal fun isFirestorePermissionDenied(error: Throwable): Boolean {
    val msg = error.message.orEmpty()
    return msg.contains("PERMISSION_DENIED", ignoreCase = true) ||
        msg.contains("insufficient permissions", ignoreCase = true)
}

internal fun formatFirestoreError(error: Throwable, @StringRes fallbackResId: Int): UiText =
    error.toUiText(fallbackResId)
