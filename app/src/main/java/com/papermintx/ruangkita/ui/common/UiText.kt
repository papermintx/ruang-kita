package com.papermintx.ruangkita.ui.common

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

@Immutable
sealed interface UiText {
    data class DynamicString(val value: String) : UiText

    class StringResource(
        @StringRes val resId: Int,
        vararg val args: Any
    ) : UiText {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is StringResource) return false
            return resId == other.resId && args.contentEquals(other.args)
        }

        override fun hashCode(): Int = 31 * resId + args.contentHashCode()
    }

    class PluralResource(
        @PluralsRes val resId: Int,
        val quantity: Int,
        vararg val args: Any
    ) : UiText {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PluralResource) return false
            return resId == other.resId && quantity == other.quantity && args.contentEquals(other.args)
        }

        override fun hashCode(): Int {
            var result = resId
            result = 31 * result + quantity
            result = 31 * result + args.contentHashCode()
            return result
        }
    }

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> {
            if (args.isEmpty()) {
                stringResource(resId)
            } else {
                stringResource(resId, *resolveComposableArgs(args))
            }
        }
        is PluralResource -> {
            if (args.isEmpty()) {
                pluralStringResource(resId, quantity)
            } else {
                pluralStringResource(resId, quantity, *resolveComposableArgs(args))
            }
        }
    }

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> {
            if (args.isEmpty()) {
                context.getString(resId)
            } else {
                context.getString(resId, *resolveContextArgs(context, args))
            }
        }
        is PluralResource -> {
            if (args.isEmpty()) {
                context.resources.getQuantityString(resId, quantity)
            } else {
                context.resources.getQuantityString(resId, quantity, *resolveContextArgs(context, args))
            }
        }
    }
}

@Composable
private fun resolveComposableArgs(args: Array<out Any>): Array<Any> =
    Array(args.size) { index ->
        when (val arg = args[index]) {
            is UiText -> arg.asString()
            else -> arg
        }
    }

private fun resolveContextArgs(context: Context, args: Array<out Any>): Array<Any> =
    Array(args.size) { index ->
        when (val arg = args[index]) {
            is UiText -> arg.asString(context)
            else -> arg
        }
    }
