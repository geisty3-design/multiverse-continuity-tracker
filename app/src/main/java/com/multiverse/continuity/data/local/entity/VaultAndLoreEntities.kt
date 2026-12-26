package com.multiverse.continuity.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Stores isolated watch-state snapshots per local household profile (e.g., "Primary Canon",
 * "Partner Rewatch", "Kids Marathon") so switching profiles swaps `user_watch_state` cleanly
 * without breaking `tmdbId` primary keys or foreign keys.
 */
@Serializable
@Entity(tableName = "viewer_profiles")
data class ViewerProfileEntity(
    @PrimaryKey
    val profileId: String,
    val displayName: String,
    val avatarBadge: String = "616",
    val watchStatesJson: String = "[]",
    val updatedAtEpochMs: Long = 0L
)

/**
 * Persists favorite "Ask The Watcher" Q&A continuity briefings offline in Room.
 */
@Serializable
@Entity(tableName = "saved_watcher_threads")
data class SavedWatcherThreadEntity(
    @PrimaryKey
    val threadId: String,
    val question: String,
    val headline: String,
    val answerMarkdown: String,
    val isPoweredByGemini: Boolean,
    val createdAtEpochMs: Long,
    val isPinned: Boolean = false
)

/**
 * Permanent changelog recording TMDB release-date shifts, newly discovered Marvel announcements,
 * and custom user-created continuity blocks.
 */
@Serializable
@Entity(tableName = "sync_changelog")
data class SyncChangelogEntity(
    @PrimaryKey(autoGenerate = true)
    val logId: Long = 0L,
    val timestampEpochMs: Long,
    val changeType: String,
    val tmdbId: String,
    val title: String,
    val detailMessage: String
)
