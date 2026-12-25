package com.multiverse.continuity.data.local

import androidx.room.TypeConverter
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RoomConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.name

    @TypeConverter
    fun toMediaType(raw: String): MediaType = MediaType.fromWireValue(raw)

    @TypeConverter
    fun fromEarthId(value: EarthId): String = value.canonicalName

    @TypeConverter
    fun toEarthId(raw: String): EarthId = EarthId.fromCanonicalOrName(raw)

    @TypeConverter
    fun fromPlacementSource(value: PlacementSource): String = value.name

    @TypeConverter
    fun toPlacementSource(raw: String): PlacementSource = PlacementSource.fromWireValue(raw)

    @TypeConverter
    fun fromTagList(tags: List<String>?): String =
        json.encodeToString(tags ?: emptyList())

    @TypeConverter
    fun toTagList(serialized: String?): List<String> {
        if (serialized.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(serialized) }
            .getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromIntList(values: List<Int>?): String =
        json.encodeToString(values ?: emptyList())

    @TypeConverter
    fun toIntList(serialized: String?): List<Int> {
        if (serialized.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Int>>(serialized) }
            .getOrDefault(emptyList())
    }
}
