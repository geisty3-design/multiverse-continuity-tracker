package com.multiverse.continuity.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PlacementSource(val badgeLabel: String) {
    @SerialName("CURATED")
    CURATED("Curated"),

    @SerialName("AUTO_GEMINI")
    AUTO_GEMINI("Auto-Placed • Gemini"),

    @SerialName("AUTO_HEURISTIC")
    AUTO_HEURISTIC("Auto-Placed • Heuristic"),

    @SerialName("USER_PINNED")
    USER_PINNED("Pinned by You");

    val isAutoPlaced: Boolean
        get() = this == AUTO_GEMINI || this == AUTO_HEURISTIC

    companion object {
        fun fromWireValue(raw: String?): PlacementSource =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CURATED
    }
}
