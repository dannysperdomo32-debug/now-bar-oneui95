package com.antigravity.nowbar95.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkPalette = darkColorScheme(
    primary = Color(0xFF4F8DFF),
    secondary = Color(0xFF22D3EE),
    tertiary = Color(0xFF10B981),
    background = Color(0xFF090B10),
    surface = Color(0xFF11151E),
    surfaceVariant = Color(0xFF181E2B),
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color(0xFFF3F6FB),
    onSurface = Color(0xFFF3F6FB),
    onSurfaceVariant = Color(0xFF9AA5B8),
    outline = Color(0x2EFFFFFF)
)

@Composable
fun NowBar95Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        content = content
    )
}
