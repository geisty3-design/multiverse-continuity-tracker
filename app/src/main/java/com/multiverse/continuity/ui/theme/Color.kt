package com.multiverse.continuity.ui.theme

import androidx.compose.ui.graphics.Color
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization

val CosmicBackground = Color(0xFF0B0E17)
val CosmicSurface = Color(0xFF131826)
val CosmicSurfaceContainer = Color(0xFF1B2235)
val CosmicSurfaceBright = Color(0xFF252E47)

val YggdrasilEmerald = Color(0xFF5EEAD4)
val YggdrasilOnPrimary = Color(0xFF003731)
val YggdrasilPrimaryContainer = Color(0xFF005048)

val QuantumViolet = Color(0xFFC4B5FD)
val QuantumSecondaryContainer = Color(0xFF362C5E)

val SacredAmber = Color(0xFFFBBF24)
val SacredTertiaryContainer = Color(0xFF543C00)

fun EarthId.badgeColor(): Color = when (this) {
    EarthId.EARTH_616 -> Color(0xFF38BDF8)      // Sacred Timeline Sky Blue
    EarthId.EARTH_828 -> Color(0xFF22D3EE)      // First Steps Retro-Futuristic Cyan
    EarthId.EARTH_10005 -> Color(0xFFFACC15)    // X-Men / Wolverine Gold
    EarthId.EARTH_96283 -> Color(0xFFF87171)    // Raimi Crimson
    EarthId.EARTH_120703 -> Color(0xFF60A5FA)   // Webb Electric Blue
    EarthId.EARTH_1610B -> Color(0xFFFB7185)    // Miles Morales Glitch Coral
    EarthId.SPIDER_VERSE -> Color(0xFFF472B6)   // Spider-Verse Neon Magenta
    EarthId.EARTH_92131 -> Color(0xFFF59E0B)    // 90s Animated / X-Men '97 Retro Gold
    EarthId.EARTH_8096 -> Color(0xFF4ADE80)     // Yost-Verse EMH Emerald
    EarthId.EARTH_26496 -> Color(0xFF818CF8)    // Spectacular Spider-Man Indigo
    EarthId.TVA_VOID -> Color(0xFFFB923C)       // TVA TemPad Amber-Orange
    EarthId.ALTERNATE -> Color(0xFFA78BFA)      // Branched Reality Violet
}

fun MarvelOrganization.badgeColor(): Color = when (this) {
    MarvelOrganization.MARVEL_STUDIOS -> Color(0xFFEF4444)      // Marvel Studios Crimson
    MarvelOrganization.MARVEL_ANIMATION -> Color(0xFFA78BFA)    // Watcher / Animation Cosmic Violet
    MarvelOrganization.ABC_MARVEL_TV -> Color(0xFF38BDF8)       // S.H.I.E.L.D. Tactical Cyan
    MarvelOrganization.NETFLIX_DEFENDERS -> Color(0xFFFB7185)   // Hell's Kitchen Scarlet
    MarvelOrganization.HULU_FREEFORM_TV -> Color(0xFF34D399)    // Runaways / Cloak & Dagger Emerald
    MarvelOrganization.FOX_MUTANTS_FF -> Color(0xFFFACC15)      // 20th Century Fox Mutant Gold
    MarvelOrganization.SONY_SPIDER_VERSE -> Color(0xFFF472B6)   // Spider-Verse Magenta
    MarvelOrganization.LEGACY_PARTNERS -> Color(0xFFFB923C)     // Legacy Cinema Amber
}
