package com.multiverse.continuity.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * User-created custom rewatch track / watchlist stored in its own decoupled table (`custom_watchlists`).
 */
@Serializable
@Entity(tableName = "custom_watchlists")
data class CustomWatchlistEntity(
    @PrimaryKey
    val listId: String,
    val name: String,
    val description: String = "",
    val tmdbIds: List<String> = emptyList(),
    val createdAtEpochMs: Long = 0L
)
