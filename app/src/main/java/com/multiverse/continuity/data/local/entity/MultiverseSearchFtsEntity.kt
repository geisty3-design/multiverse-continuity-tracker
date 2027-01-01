package com.multiverse.continuity.data.local.entity

import androidx.room.Entity
import androidx.room.Fts4

/**
 * Major Wave 15 (v8.0.0) #7:
 * Room v7 Non-Destructive Full-Text Search Virtual Table indexing all catalog overviews,
 * 1,500+ offline & TMDB TV episode synopses, 111 Codex entries, Relic/Cameo/World lore,
 * and personal continuity reviews/episode notes.
 */
@Fts4
@Entity(tableName = "multiverse_search_fts")
data class MultiverseSearchFtsEntity(
    val docKey: String,
    val category: String,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val bodyText: String,
    val earthName: String
)
