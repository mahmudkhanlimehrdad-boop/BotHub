package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BotFormDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    secondary = MintGlow,
    onSecondary = ObsidianBlack,
    tertiary = ElectricLavender,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = ObsidianBlack,
    onSurface = PureWhite,
    surfaceVariant = ObsidianOverlay,
    onSurfaceVariant = MutedWhite,
    outline = BorderWhite
)

@Composable
fun BotFormTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BotFormDarkColorScheme,
        typography = Typography,
        content = content
    )
}
