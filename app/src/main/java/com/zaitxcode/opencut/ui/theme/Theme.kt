package com.zaitxcode.opencut.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Near-black editor palette, in the spirit of CapCut's dark UI (Fase 3,
 * 8 Des 2026): pure black behind the preview, dark grey surfaces, white text,
 * one blue accent. The fork's own blue is kept — no CapCut branding is used.
 */
private val EditorColors = darkColorScheme(
    primary = Color(0xFF3A7AFE),
    onPrimary = Color.White,
    secondary = Color(0xFFFF5A5A),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF1B1B1E),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF2E2E33),
    onSurfaceVariant = Color(0xFFC6C6CF),
)

/** The editor is always dark; the palette is intentionally neutral. */
@Composable
fun OpenCutTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = EditorColors,
        typography = Typography(),
        content = content,
    )
}
