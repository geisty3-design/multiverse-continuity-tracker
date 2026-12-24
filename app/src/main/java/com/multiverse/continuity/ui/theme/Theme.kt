package com.multiverse.continuity.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val FallbackMultiverseDarkScheme = darkColorScheme(
    primary = YggdrasilEmerald,
    onPrimary = YggdrasilOnPrimary,
    primaryContainer = YggdrasilPrimaryContainer,
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = QuantumViolet,
    onSecondary = Color(0xFF211847),
    secondaryContainer = QuantumSecondaryContainer,
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = SacredAmber,
    onTertiary = Color(0xFF3E2C00),
    tertiaryContainer = SacredTertiaryContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = CosmicBackground,
    onBackground = Color(0xFFE5E7EB),
    surface = CosmicSurface,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = CosmicSurfaceContainer,
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainer = CosmicSurfaceContainer,
    surfaceContainerHigh = CosmicSurfaceBright
)

@Composable
fun MultiverseContinuityTheme(
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        FallbackMultiverseDarkScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
