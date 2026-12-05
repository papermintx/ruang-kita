package com.papermintx.ruangkita.ui.post.components

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.model.MemoryStyleConfig

enum class MemoryThemePreset(
    val id: String,
    @StringRes val labelRes: Int,
    val defaultBgHex: String,
    val accentColor: Color
) {
    DEFAULT(
        id = "default",
        labelRes = R.string.style_theme_default,
        defaultBgHex = "#FFFFFF",
        accentColor = Color(0xFF6366F1)
    ),
    VINTAGE(
        id = "vintage",
        labelRes = R.string.style_theme_vintage,
        defaultBgHex = "#FFFDF0",
        accentColor = Color(0xFFB45309)
    ),
    PASTEL(
        id = "pastel",
        labelRes = R.string.style_theme_pastel,
        defaultBgHex = "#FDF2F8",
        accentColor = Color(0xFFDB2777)
    ),
    SAGE(
        id = "sage",
        labelRes = R.string.style_theme_sage,
        defaultBgHex = "#F0FDF4",
        accentColor = Color(0xFF059669)
    ),
    SKY(
        id = "sky",
        labelRes = R.string.style_theme_sky,
        defaultBgHex = "#EFF6FF",
        accentColor = Color(0xFF2563EB)
    ),
    MIDNIGHT(
        id = "midnight",
        labelRes = R.string.style_theme_midnight,
        defaultBgHex = "#1E1B2E",
        accentColor = Color(0xFFA78BFA)
    );

    companion object {
        fun fromId(id: String): MemoryThemePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class MemoryFontOption(
    val id: String,
    @StringRes val labelRes: Int,
    val fontFamily: FontFamily
) {
    SANS(
        id = "sans-serif",
        labelRes = R.string.style_font_sans,
        fontFamily = FontFamily.SansSerif
    ),
    SERIF(
        id = "serif",
        labelRes = R.string.style_font_serif,
        fontFamily = FontFamily.Serif
    ),
    MONO(
        id = "monospace",
        labelRes = R.string.style_font_mono,
        fontFamily = FontFamily.Monospace
    );

    companion object {
        fun fromId(id: String): MemoryFontOption =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SANS
    }
}

data class MemoryBgSwatch(
    val hex: String,
    @StringRes val labelRes: Int
)

val memoryBgSwatches = listOf(
    MemoryBgSwatch("#FFFFFF", R.string.style_swatch_white),
    MemoryBgSwatch("#FFFDF0", R.string.style_swatch_cream),
    MemoryBgSwatch("#FEF3C7", R.string.style_swatch_warm),
    MemoryBgSwatch("#FDF2F8", R.string.style_swatch_rose),
    MemoryBgSwatch("#F5F3FF", R.string.style_swatch_lavender),
    MemoryBgSwatch("#EFF6FF", R.string.style_swatch_sky),
    MemoryBgSwatch("#F0FDF4", R.string.style_swatch_sage),
    MemoryBgSwatch("#1E1B2E", R.string.style_swatch_indigo),
    MemoryBgSwatch("#18181B", R.string.style_swatch_charcoal)
)

data class MemoryAppearance(
    val containerColor: Color,
    val contentColor: Color,
    val mutedColor: Color,
    val accentColor: Color,
    val quoteContainerColor: Color,
    val borderColor: Color,
    val chipContainerColor: Color,
    val fontFamily: FontFamily,
    val themePreset: MemoryThemePreset,
    val isDarkSurface: Boolean
)

@Composable
fun resolveMemoryAppearance(
    styleConfig: MemoryStyleConfig,
    isSystemDark: Boolean = isSystemInDarkTheme()
): MemoryAppearance {
    val preset = MemoryThemePreset.fromId(styleConfig.theme)
    val fontOption = MemoryFontOption.fromId(styleConfig.fontFamily)

    val isDefaultUnstyled = preset == MemoryThemePreset.DEFAULT &&
        (styleConfig.bgColor.isBlank() || styleConfig.bgColor.equals("#FFFFFF", ignoreCase = true))

    if (isDefaultUnstyled && isSystemDark) {
        val colorScheme = MaterialTheme.colorScheme
        return MemoryAppearance(
            containerColor = colorScheme.surfaceContainerLow,
            contentColor = colorScheme.onSurface,
            mutedColor = colorScheme.onSurfaceVariant,
            accentColor = colorScheme.primary,
            quoteContainerColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            borderColor = colorScheme.outlineVariant.copy(alpha = 0.5f),
            chipContainerColor = colorScheme.secondaryContainer.copy(alpha = 0.7f),
            fontFamily = fontOption.fontFamily,
            themePreset = preset,
            isDarkSurface = true
        )
    }

    val parsedBg = parseHexColorOrNull(styleConfig.bgColor)
        ?: parseHexColorOrNull(preset.defaultBgHex)
        ?: MaterialTheme.colorScheme.surfaceContainerLow

    val isDarkBg = parsedBg.luminance() < 0.4f
    val accent = preset.accentColor

    return if (isDarkBg) {
        MemoryAppearance(
            containerColor = parsedBg,
            contentColor = Color(0xFFF3F4F6),
            mutedColor = Color(0xFFCBD5E1),
            accentColor = if (preset == MemoryThemePreset.MIDNIGHT) accent else Color(0xFFC4B5FD),
            quoteContainerColor = Color.White.copy(alpha = 0.08f),
            borderColor = Color.White.copy(alpha = 0.14f),
            chipContainerColor = Color.White.copy(alpha = 0.12f),
            fontFamily = fontOption.fontFamily,
            themePreset = preset,
            isDarkSurface = true
        )
    } else {
        val inkColor = if (preset == MemoryThemePreset.VINTAGE) {
            Color(0xFF292524)
        } else {
            Color(0xFF1F2937)
        }
        val mutedInk = if (preset == MemoryThemePreset.VINTAGE) {
            Color(0xFF78716C)
        } else {
            Color(0xFF6B7280)
        }
        val surfaceContainer = if (isDefaultUnstyled) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            parsedBg
        }

        MemoryAppearance(
            containerColor = surfaceContainer,
            contentColor = inkColor,
            mutedColor = mutedInk,
            accentColor = accent,
            quoteContainerColor = accent.copy(alpha = 0.08f),
            borderColor = if (isDefaultUnstyled) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            } else {
                accent.copy(alpha = 0.22f)
            },
            chipContainerColor = accent.copy(alpha = 0.11f),
            fontFamily = fontOption.fontFamily,
            themePreset = preset,
            isDarkSurface = false
        )
    }
}

fun parseHexColorOrNull(hex: String): Color? {
    val trimmed = hex.trim()
    if (trimmed.isBlank()) return null
    return runCatching {
        val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrNull()
}
