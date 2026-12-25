package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FireVaultColorScheme = darkColorScheme(
    primary = FlamePrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = FlameContainer,
    onPrimaryContainer = OnFlameContainer,
    secondary = GoldSecondary,
    onSecondary = Color(0xFF1A1200),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = CyanTertiary,
    onTertiary = Color(0xFF001F26),
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = OnCyanContainer,
    background = VaultVoid,
    onBackground = TextPrimary,
    surface = VaultSurface,
    onSurface = TextPrimary,
    surfaceVariant = VaultSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VaultVoid,
    surfaceContainerLow = Color(0xFF10141C),
    surfaceContainer = VaultSurface,
    surfaceContainerHigh = VaultSurfaceHigh,
    surfaceContainerHighest = VaultSurfaceHighest,
    outline = VaultOutline,
    outlineVariant = VaultOutlineSubtle,
    error = StatusDanger,
    onError = Color(0xFFFFFFFF),
    errorContainer = StatusDangerBg,
    onErrorContainer = Color(0xFFFFDAD9),
)

val FireVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FireVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FireVaultColorScheme,
        typography = FireVaultTypography,
        shapes = FireVaultShapes,
        content = content,
    )
}
