package com.victorenache.habito.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Parses a "#RRGGBB" string into a Color, falling back to a neutral tone.
 */
fun parseHexColor(hex: String): Color {
    val cleaned = hex.removePrefix("#")
    return runCatching {
        Color(cleaned.toLong(16) or 0xFF000000L)
    }.getOrDefault(InkMuted)
}