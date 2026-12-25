package com.multiverse.continuity.core.model

/**
 * Seven historical timeline eras allowing 1-tap jumping/filtering across centuries of Marvel
 * in-universe chronology without scrolling through 180+ entries.
 */
enum class McuHistoricalEra(
    val shortChipLabel: String,
    val fullTitle: String,
    val yearRange: IntRange
) {
    ORIGINS_WWII(
        shortChipLabel = "Origins & WWII (≤1959)",
        fullTitle = "Ancient Origins, WWII & SSR Era",
        yearRange = Int.MIN_VALUE..1959
    ),
    COLD_WAR_90S(
        shortChipLabel = "60s–90s",
        fullTitle = "Cold War, Retro-60s & 1990s Foundations",
        yearRange = 1960..1999
    ),
    LEGACY_2000S(
        shortChipLabel = "2000–2007",
        fullTitle = "2000s Pre-Iron Man Multiverse Era",
        yearRange = 2000..2007
    ),
    AVENGERS_DAWN(
        shortChipLabel = "2008–2015",
        fullTitle = "Dawn of the Avengers (Phases 1–2)",
        yearRange = 2008..2015
    ),
    CIVIL_WAR_PRE_SNAP(
        shortChipLabel = "2016–2018",
        fullTitle = "Civil War, Defenders & Road to Infinity War",
        yearRange = 2016..2018
    ),
    BLIP_AFTERMATH(
        shortChipLabel = "2019–2024",
        fullTitle = "The Blip, Endgame & Early Multiverse",
        yearRange = 2019..2024
    ),
    DOOMSDAY_HORIZON(
        shortChipLabel = "2025–2029",
        fullTitle = "Incursions, Doomsday & Secret Wars Horizon",
        yearRange = 2025..Int.MAX_VALUE
    );

    fun containsYear(year: Int): Boolean = year in yearRange

    companion object {
        fun fromYear(year: Int): McuHistoricalEra =
            entries.firstOrNull { it.containsYear(year) } ?: DOOMSDAY_HORIZON
    }
}
