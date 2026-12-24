package com.multiverse.continuity.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MediaType(val displayLabel: String) {
    @SerialName("MOVIE")
    MOVIE("Movie"),

    @SerialName("TV")
    TV("TV Series"),

    @SerialName("SPECIAL")
    SPECIAL("Special"),

    @SerialName("SHORT")
    SHORT("One-Shot / Short");

    companion object {
        fun fromWireValue(raw: String?): MediaType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MOVIE
    }
}
