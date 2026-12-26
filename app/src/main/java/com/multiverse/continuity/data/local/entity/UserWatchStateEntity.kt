package com.multiverse.continuity.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Personal user watch state stored in a separate table linked by [tmdbId].
 *
 * Uses [ForeignKey.NO_ACTION] on delete (deferred inside transactions) combined with `@Upsert`
 * / targeted `UPDATE` queries on [MediaCatalogEntity] so catalog syncs NEVER cascade-delete or
 * overwrite personal watch logs.
 */
@Serializable
@Entity(
    tableName = "user_watch_state",
    foreignKeys = [
        ForeignKey(
            entity = MediaCatalogEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["tmdbId"],
            onDelete = ForeignKey.NO_ACTION,
            onUpdate = ForeignKey.CASCADE,
            deferred = true
        )
    ]
)
data class UserWatchStateEntity(
    @PrimaryKey
    val tmdbId: String,
    val isWatched: Boolean = false,
    val watchedDate: String? = null,
    val watchedWithTags: List<String> = emptyList(),
    val personalRating: Float? = null,
    val continuityNotes: String = "",
    val customSortOverrideKey: Double? = null,
    @ColumnInfo(defaultValue = "0")
    val watchedEpisodesCount: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val midCreditsWatched: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val postCreditsWatched: Boolean = false,
    @ColumnInfo(defaultValue = "'[]'")
    val checkedEpisodeNumbers: List<Int> = emptyList(),
    @ColumnInfo(defaultValue = "0")
    val rewatchCount: Int = 0,
    @ColumnInfo(defaultValue = "'[]'")
    val rewatchHistoryDates: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "'[]'")
    val starredEpisodeNumbers: List<Int> = emptyList(),
    @ColumnInfo(defaultValue = "'{}'")
    val episodeNotesJson: String = "{}",
    @ColumnInfo(defaultValue = "'[]'")
    val ownedFormats: List<String> = emptyList()
)
