package com.multiverse.continuity.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.multiverse.continuity.data.preferences.MultiverseThemePalette

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DisneyPlusMidnightNavyScheme = darkColorScheme(
    primary = DisneyPlusCyan,
    onPrimary = Color(0xFF042530),
    primaryContainer = Color(0xFF133648),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = DisneyPlusIceWhite,
    onSecondary = Color(0xFF0E111D),
    secondaryContainer = Color(0xFF23283B),
    onSecondaryContainer = DisneyPlusIceWhite,
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Color(0xFF062538),
    tertiaryContainer = Color(0xFF16324A),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = DisneyPlusBgDeep,
    onBackground = DisneyPlusIceWhite,
    surface = Color(0xFF131724),
    onSurface = DisneyPlusIceWhite,
    surfaceVariant = Color(0xFF1D2233),
    onSurfaceVariant = DisneyPlusSlate,
    surfaceContainerLowest = Color(0xFF090B13),
    surfaceContainerLow = Color(0xFF121522),
    surfaceContainer = DisneyPlusCardBg,
    surfaceContainerHigh = DisneyPlusCardHover,
    surfaceContainerHighest = Color(0xFF282E42),
    outline = Color(0xFF343C54),
    outlineVariant = Color(0xFF23293B)
)

private val DisneyPlusStreamingTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

private val FallbackMultiverseDarkScheme = DisneyPlusMidnightNavyScheme

private val Earth616CrimsonScheme = darkColorScheme(
    primary = Color(0xFFF87171),
    onPrimary = Color(0xFF450A0A),
    primaryContainer = Color(0xFF7F1D1D),
    onPrimaryContainer = Color(0xFFFECACA),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF3E2C00),
    secondaryContainer = Color(0xFF543C00),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF002F47),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF120B0E),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF1A1014),
    onSurface = Color(0xFFF9FAFB),
    surfaceVariant = Color(0xFF27171D),
    onSurfaceVariant = Color(0xFFE2E8F0),
    surfaceContainer = Color(0xFF23141A),
    surfaceContainerHigh = Color(0xFF311C24)
)

private val TvaAmberScheme = darkColorScheme(
    primary = Color(0xFFFB923C),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFACC15),
    onSecondary = Color(0xFF3F2E00),
    secondaryContainer = Color(0xFF594100),
    onSecondaryContainer = Color(0xFFFEF08A),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF120E0A),
    onBackground = Color(0xFFF5F5F4),
    surface = Color(0xFF1C150F),
    onSurface = Color(0xFFFAFAF9),
    surfaceVariant = Color(0xFF291F16),
    onSurfaceVariant = Color(0xFFD6D3D1),
    surfaceContainer = Color(0xFF241B13),
    surfaceContainerHigh = Color(0xFF33261B)
)

private val SpiderVerseNeonScheme = darkColorScheme(
    primary = Color(0xFFF472B6),
    onPrimary = Color(0xFF500724),
    primaryContainer = Color(0xFF831843),
    onPrimaryContainer = Color(0xFFFCE7F3),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF083344),
    secondaryContainer = Color(0xFF155E75),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Color(0xFF0B0914),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131022),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E1936),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainer = Color(0xFF1A1530),
    surfaceContainerHigh = Color(0xFF261F46)
)

private val XMen97RetroScheme = darkColorScheme(
    primary = Color(0xFFFACC15),
    onPrimary = Color(0xFF3B2A00),
    primaryContainer = Color(0xFF6B4E00),
    onPrimaryContainer = Color(0xFFFEF08A),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0B2545),
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFF87171),
    onTertiary = Color(0xFF450A0A),
    tertiaryContainer = Color(0xFF7F1D1D),
    onTertiaryContainer = Color(0xFFFECACA),
    background = Color(0xFF0A1020),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111A30),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1A2747),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainer = Color(0xFF16223D),
    surfaceContainerHigh = Color(0xFF203156)
)

private val WakandaVibraniumScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF581C87),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF3E2C00),
    secondaryContainer = Color(0xFF5C4200),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF94A3B8),
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = Color(0xFF334155),
    onTertiaryContainer = Color(0xFFF1F5F9),
    background = Color(0xFF0E0918),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF160E26),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF23163B),
    onSurfaceVariant = Color(0xFFDDD6FE),
    surfaceContainer = Color(0xFF1D1330),
    surfaceContainerHigh = Color(0xFF2B1C47)
)

private val DoomLatveriaScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = Color(0xFFFACC15),
    onTertiary = Color(0xFF3B2A00),
    tertiaryContainer = Color(0xFF6B4E00),
    onTertiaryContainer = Color(0xFFFEF08A),
    background = Color(0xFF08100C),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F1A14),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF18281F),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainer = Color(0xFF14221A),
    surfaceContainerHigh = Color(0xFF1E3327)
)

private fun ColorScheme.withPureAmoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF07090F),
    surfaceContainer = Color(0xFF0C1018),
    surfaceContainerHigh = Color(0xFF151B28),
    surfaceVariant = Color(0xFF121722)
)

private fun ColorScheme.withHighContrastAccessibility(pureAmoled: Boolean): ColorScheme = copy(
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFF1F5F9),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFF94A3B8),
    background = if (pureAmoled) Color.Black else Color(0xFF05070C),
    surface = if (pureAmoled) Color.Black else Color(0xFF090D16),
    surfaceContainerLow = Color(0xFF0E1422),
    surfaceContainer = Color(0xFF141C2E),
    surfaceContainerHigh = Color(0xFF1F2B44)
)

@Composable
fun MultiverseContinuityTheme(
    dynamicColor: Boolean = false,
    palette: MultiverseThemePalette = MultiverseThemePalette.DISNEY_PLUS_NAVY,
    pureAmoledBlack: Boolean = false,
    highContrastAccessibility: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = when (palette) {
        MultiverseThemePalette.DISNEY_PLUS_NAVY -> DisneyPlusMidnightNavyScheme
        MultiverseThemePalette.DYNAMIC -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                DisneyPlusMidnightNavyScheme
            }
        }
        MultiverseThemePalette.EARTH_616_CRIMSON -> Earth616CrimsonScheme
        MultiverseThemePalette.TVA_AMBER -> TvaAmberScheme
        MultiverseThemePalette.SPIDER_VERSE_NEON -> SpiderVerseNeonScheme
        MultiverseThemePalette.XMEN_97_RETRO -> XMen97RetroScheme
        MultiverseThemePalette.WAKANDA_VIBRANIUM -> WakandaVibraniumScheme
        MultiverseThemePalette.DOOM_LATVERIA -> DoomLatveriaScheme
    }

    val amoledScheme = if (pureAmoledBlack) baseScheme.withPureAmoledBlack() else baseScheme
    val finalScheme = if (highContrastAccessibility) {
        amoledScheme.withHighContrastAccessibility(pureAmoledBlack)
    } else {
        amoledScheme
    }

    MaterialTheme(
        colorScheme = finalScheme,
        typography = DisneyPlusStreamingTypography,
        content = content
    )
}
