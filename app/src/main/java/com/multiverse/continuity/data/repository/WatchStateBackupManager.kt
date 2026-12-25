package com.multiverse.continuity.data.repository

import android.content.Context
import android.net.Uri
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class UserWatchStateBackupEnvelope(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val watchStates: List<UserWatchStateEntity>
)

/**
 * Exports and imports [UserWatchStateEntity] JSON backups via Android Storage Access Framework
 * (`CreateDocument` / `OpenDocument` URIs) without modifying catalog sync data.
 */
class WatchStateBackupManager(
    private val context: Context,
    private val mediaCatalogDao: MediaCatalogDao,
    private val userWatchStateDao: UserWatchStateDao
) {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToUri(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val allStates = userWatchStateDao.getAllWatchStatesSnapshot()
            val envelope = UserWatchStateBackupEnvelope(
                exportedAtEpochMs = System.currentTimeMillis(),
                watchStates = allStates
            )
            val payload = prettyJson.encodeToString(envelope)
            val stream = context.contentResolver.openOutputStream(destinationUri, "wt")
                ?: error("Unable to open selected document for writing.")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload)
            }
            allStates.size
        }
    }

    suspend fun importFromUri(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read selected JSON backup file.")

            val importedStates = if (raw.trimStart().startsWith("[")) {
                prettyJson.decodeFromString<List<UserWatchStateEntity>>(raw)
            } else {
                prettyJson.decodeFromString<UserWatchStateBackupEnvelope>(raw).watchStates
            }

            // Ensure every imported tmdbId has a parent catalog row so the FK constraint holds
            // even if the backup includes a newly discovered TMDB entry not yet synced on this device.
            val now = System.currentTimeMillis()
            for (state in importedStates) {
                if (mediaCatalogDao.getById(state.tmdbId) == null) {
                    val sortFallback = state.customSortOverrideKey ?: 9999.0
                    mediaCatalogDao.insertIgnore(
                        MediaCatalogEntity(
                            tmdbId = state.tmdbId,
                            mediaType = inferMediaTypeFromKey(state.tmdbId),
                            title = "Imported Title (${state.tmdbId})",
                            posterUrl = null,
                            releaseDate = null,
                            productionStudio = "Pending TMDB Sync",
                            earthId = EarthId.EARTH_616,
                            inUniverseYearStart = 2028,
                            chronologicalSortKey = sortFallback,
                            narrativeMultiverseSortKey = sortFallback,
                            placementSource = if (state.customSortOverrideKey != null) {
                                PlacementSource.USER_PINNED
                            } else {
                                PlacementSource.AUTO_HEURISTIC
                            },
                            placementReasoning = "Placeholder created during watch-state import; run Sync Now to populate TMDB metadata.",
                            isPlacementConfirmed = state.customSortOverrideKey != null,
                            lastUpdatedEpochMs = now
                        )
                    )
                }
                if (state.customSortOverrideKey != null) {
                    mediaCatalogDao.pinCustomPlacement(
                        tmdbId = state.tmdbId,
                        newChronologicalKey = state.customSortOverrideKey,
                        newNarrativeKey = state.customSortOverrideKey,
                        pinReason = "Restored custom pinned position from imported watch-log backup.",
                        updatedAtEpochMs = now
                    )
                }
            }

            userWatchStateDao.upsertAllWatchStates(importedStates)
            com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            importedStates.size
        }
    }

    private fun inferMediaTypeFromKey(tmdbId: String): MediaType = when {
        tmdbId.startsWith("tv:", ignoreCase = true) -> MediaType.TV
        tmdbId.startsWith("special:", ignoreCase = true) -> MediaType.SPECIAL
        tmdbId.startsWith("short:", ignoreCase = true) -> MediaType.SHORT
        else -> MediaType.MOVIE
    }
}
