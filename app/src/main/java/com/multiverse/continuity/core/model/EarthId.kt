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

    @SerialName("Earth-828")
    EARTH_828(
        canonicalName = "Earth-828",
        subtitle = "Retro-Futuristic Fantastic Four: First Steps Reality",
        sortRank = 3
    ),

    @SerialName("Earth-10005")
    EARTH_10005(
        canonicalName = "Earth-10005",
        subtitle = "Fox X-Men, Wolverine & Deadpool",
        sortRank = 4
    ),

    @SerialName("Earth-96283")
    EARTH_96283(
        canonicalName = "Earth-96283",
        subtitle = "Sam Raimi Spider-Man Trilogy",
        sortRank = 5
    ),

    @SerialName("Earth-120703")
    EARTH_120703(
        canonicalName = "Earth-120703",
        subtitle = "Marc Webb Amazing Spider-Man",
        sortRank = 6
    ),

    @SerialName("Earth-1610B")
    EARTH_1610B(
        canonicalName = "Earth-1610B",
        subtitle = "Miles Morales Animated Spider-Verse Origin",
        sortRank = 7
    ),

    @SerialName("Spider-Verse")
    SPIDER_VERSE(
        canonicalName = "Spider-Verse",
        subtitle = "Animated Spider-Society (Earth-65 / Earth-928 / Noir)",
        sortRank = 8
    ),

    @SerialName("Earth-92131")
    EARTH_92131(
        canonicalName = "Earth-92131",
        subtitle = "1990s Marvel Animated Universe & X-Men '97",
        sortRank = 9
    ),

    @SerialName("Earth-8096")
    EARTH_8096(
        canonicalName = "Earth-8096",
        subtitle = "2000s Yost-Verse (Avengers: EMH, Wolverine & X-Men, Hulk Vs.)",
        sortRank = 10
    ),

    @SerialName("Earth-26496")
    EARTH_26496(
        canonicalName = "Earth-26496",
        subtitle = "The Spectacular Spider-Man Animated Reality",
        sortRank = 11
    ),

    @SerialName("Alternate")
    ALTERNATE(
        canonicalName = "Alternate",
        subtitle = "Blade, 2000s F4/DD, Sony SSU, What If...? & Branched Realities",
        sortRank = 12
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
                cleaned.contains("828") -> EARTH_828
                cleaned.contains("10005") -> EARTH_10005
                cleaned.contains("96283") -> EARTH_96283
                cleaned.contains("120703") -> EARTH_120703
                cleaned.contains("1610") -> EARTH_1610B
                cleaned.contains("92131") || cleaned.contains("534834") -> EARTH_92131
                cleaned.contains("8096") -> EARTH_8096
                cleaned.contains("26496") -> EARTH_26496
                cleaned.contains("spider", ignoreCase = true) -> SPIDER_VERSE
                cleaned.contains("tva", ignoreCase = true) ||
                    cleaned.contains("void", ignoreCase = true) -> TVA_VOID
                else -> ALTERNATE
            }
        }
    }
}
