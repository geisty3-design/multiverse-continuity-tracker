package com.multiverse.continuity.core.model

enum class TimelineViewMode(
    val shortLabel: String,
    val fullTitle: String,
    val description: String
) {
    NARRATIVE_MULTIVERSE(
        shortLabel = "Narrative",
        fullTitle = "Narrative Multiverse",
        description = "Legacy Earths slotted directly before their multiverse incursion or crossover."
    ),
    STRICT_CHRONOLOGICAL(
        shortLabel = "In-Universe",
        fullTitle = "Strict In-Universe Year",
        description = "Ordered purely by in-universe chronology across eras."
    ),
    RELEASE_ORDER(
        shortLabel = "Release",
        fullTitle = "Release Order",
        description = "Real-world theatrical and streaming premiere sequence."
    ),
    BY_EARTH(
        shortLabel = "By Earth",
        fullTitle = "By Earth",
        description = "Grouped by designated multiverse reality and ordered chronologically within each Earth."
    )
}
