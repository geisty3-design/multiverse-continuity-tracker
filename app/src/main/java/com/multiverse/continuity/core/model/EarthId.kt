package com.multiverse.continuity.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class EarthId(
    val canonicalName: String,
    val subtitle: String,
    val sortRank: Int
) {
    @SerialName("Earth-616")
    EARTH_616(
        canonicalName = "Earth-616",
        subtitle = "Sacred Timeline / Primary MCU",
        sortRank = 1
    ),

    @SerialName("TVA/Void")
    TVA_VOID(
        canonicalName = "TVA/Void",
        subtitle = "Outside Time & The End of Time",
        sortRank = 2
    ),

    @SerialName("Earth-10005")
    EARTH_10005(
        canonicalName = "Earth-10005",
        subtitle = "Fox X-Men, Wolverine & Deadpool",
        sortRank = 3
    ),

    @SerialName("Earth-96283")
    EARTH_96283(
        canonicalName = "Earth-96283",
        subtitle = "Sam Raimi Spider-Man Trilogy",
        sortRank = 4
    ),

    @SerialName("Earth-120703")
    EARTH_120703(
        canonicalName = "Earth-120703",
        subtitle = "Marc Webb Amazing Spider-Man",
        sortRank = 5
    ),

    @SerialName("Spider-Verse")
    SPIDER_VERSE(
        canonicalName = "Spider-Verse",
        subtitle = "Animated Spider-Society (Earth-1610 / Earth-65)",
        sortRank = 6
    ),

    @SerialName("Alternate")
    ALTERNATE(
        canonicalName = "Alternate",
        subtitle = "First Steps Earth-828, Blade, 2000s F4/DD, X-Men '97 & Branches",
        sortRank = 7
    );

    companion object {
        fun fromCanonicalOrName(raw: String?): EarthId {
            if (raw.isNullOrBlank()) return EARTH_616
            val cleaned = raw.trim()
            return entries.firstOrNull {
                it.canonicalName.equals(cleaned, ignoreCase = true) ||
                    it.name.equals(cleaned, ignoreCase = true)
            } ?: when {
                cleaned.contains("616") -> EARTH_616
                cleaned.contains("10005") -> EARTH_10005
                cleaned.contains("96283") -> EARTH_96283
                cleaned.contains("120703") -> EARTH_120703
                cleaned.contains("spider", ignoreCase = true) -> SPIDER_VERSE
                cleaned.contains("tva", ignoreCase = true) ||
                    cleaned.contains("void", ignoreCase = true) -> TVA_VOID
                else -> ALTERNATE
            }
        }
    }
}
