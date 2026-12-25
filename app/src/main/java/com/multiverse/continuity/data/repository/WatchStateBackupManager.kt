package com.multiverse.continuity.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.dao.CustomWatchlistDao
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

@Serializable
data class UserWatchStateBackupEnvelope(
    val schemaVersion: Int = 3,
    val exportedAtEpochMs: Long,
    val watchStates: List<UserWatchStateEntity>,
    val customWatchlists: List<CustomWatchlistEntity> = emptyList()
)

data class CoWatchComparisonReport(
    val partnerWatchedTotal: Int,
    val bothWatchedCount: Int,
    val onlyYouWatchedCount: Int,
    val onlyPartnerWatchedCount: Int,
    val neitherWatchedCount: Int,
    val compatibilityPercent: Int,
    val upNextTogetherQueue: List<TimelineEntryRelation>,
    val partnerCatchUpForDoomsday: List<TimelineEntryRelation>
)

/**
 * Exports, shares (Save to Google Drive / Nearby Share / Messages), compares (Family & Watch-Party
 * Co-Watch Matcher), and restores [UserWatchStateEntity] + [CustomWatchlistEntity] JSON backups.
 */
class WatchStateBackupManager(
    private val context: Context,
    private val mediaCatalogDao: MediaCatalogDao,
    private val userWatchStateDao: UserWatchStateDao,
    private val customWatchlistDao: CustomWatchlistDao
) {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private suspend fun buildCurrentEnvelopeJson(): Pair<String, Int> {
        val allStates = userWatchStateDao.getAllWatchStatesSnapshot()
        val allLists = customWatchlistDao.getAllSnapshot()
        val envelope = UserWatchStateBackupEnvelope(
            exportedAtEpochMs = System.currentTimeMillis(),
            watchStates = allStates,
            customWatchlists = allLists
        )
        return prettyJson.encodeToString(envelope) to allStates.size
    }

    suspend fun exportToUri(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val (payload, count) = buildCurrentEnvelopeJson()
            val stream = context.contentResolver.openOutputStream(destinationUri, "wt")
                ?: error("Unable to open selected document for writing.")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload)
            }
            count
        }
    }

    /**
     * Generates a timestamped Cloud Vault backup file and launches Android's Share Sheet so the
     * user can tap "Save to Drive" in 1 tap or beam their watch log to a family member / friend
     * for Co-Watch matching.
     */
    suspend fun shareCloudBackupViaSheet(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val (payload, count) = buildCurrentEnvelopeJson()
            val vaultDir = File(context.cacheDir, "cloud_vault").apply { mkdirs() }
            val outFile = File(vaultDir, "multiverse_cloud_vault_${LocalDate.now()}.json")
            outFile.writeText(payload, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Multiverse Continuity Cloud Vault (${LocalDate.now()})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                "Save to Google Drive or Share Watch-Party Log"
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            count
        }
    }

    /**
     * Read-only Family / Watch-Party Co-Watch Matcher:
     * Compares an imported partner/friend/kid JSON watch log against your Room watch state WITHOUT
     * overwriting your personal database, returning shared stats and your top "Up Next Together"
     * unwatched continuity queue.
     */
    suspend fun compareCoWatcherFromUri(sourceUri: Uri): Result<CoWatchComparisonReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(sourceUri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read partner watch-log JSON.")
                compareCoWatcherFromJson(
                    rawJson = raw,
                    allLocalEntries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
                )
            }
        }

    fun compareCoWatcherFromJson(
        rawJson: String,
        allLocalEntries: List<TimelineEntryRelation>
    ): CoWatchComparisonReport = decodeAndCompareCoWatcher(rawJson, allLocalEntries)

    companion object {
        private val sharedJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun decodeAndCompareCoWatcher(
            rawJson: String,
            allLocalEntries: List<TimelineEntryRelation>
        ): CoWatchComparisonReport {
            val partnerStates = if (rawJson.trimStart().startsWith("[")) {
                sharedJson.decodeFromString<List<UserWatchStateEntity>>(rawJson)
            } else {
                sharedJson.decodeFromString<UserWatchStateBackupEnvelope>(rawJson).watchStates
            }
            val partnerWatchedIds = partnerStates
                .filter { it.isWatched }
                .map { it.tmdbId }
                .toSet()

            val sortedCatalog = allLocalEntries.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )

            var bothWatched = 0
            var onlyYou = 0
            var onlyPartner = 0
            var neither = 0
            val togetherQueue = mutableListOf<TimelineEntryRelation>()

            for (entry in sortedCatalog) {
                val youWatched = entry.isWatched
                val theyWatched = entry.catalog.tmdbId in partnerWatchedIds
                when {
                    youWatched && theyWatched -> bothWatched++
                    youWatched && !theyWatched -> onlyYou++
                    !youWatched && theyWatched -> onlyPartner++
                    else -> {
                        neither++
                        if (togetherQueue.size < 12) {
                            togetherQueue += entry
                        }
                    }
                }
            }

            val unionActive = (bothWatched + onlyYou + onlyPartner).coerceAtLeast(1)
            val overlapPct = if (bothWatched + onlyYou + onlyPartner == 0) {
                100
            } else {
                ((bothWatched * 100f) / unionActive).toInt().coerceIn(0, 100)
            }

            val doomsdayPrereqs = sortedCatalog
                .firstOrNull { it.catalog.tmdbId == "movie:1003596" }
                ?.catalog?.prerequisiteTmdbIds
                .orEmpty()
                .toSet()

            val catchUpDoomsday = sortedCatalog.filter { entry ->
                entry.catalog.tmdbId in doomsdayPrereqs &&
                    (!entry.isWatched || entry.catalog.tmdbId !in partnerWatchedIds)
            }

            return CoWatchComparisonReport(
                partnerWatchedTotal = partnerWatchedIds.size,
                bothWatchedCount = bothWatched,
                onlyYouWatchedCount = onlyYou,
                onlyPartnerWatchedCount = onlyPartner,
                neitherWatchedCount = neither,
                compatibilityPercent = overlapPct,
                upNextTogetherQueue = togetherQueue,
                partnerCatchUpForDoomsday = catchUpDoomsday
            )
        }
    }

    suspend fun importFromUri(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read selected JSON backup file.")

            val (importedStates, importedLists) = if (raw.trimStart().startsWith("[")) {
                prettyJson.decodeFromString<List<UserWatchStateEntity>>(raw) to emptyList()
            } else {
                val env = prettyJson.decodeFromString<UserWatchStateBackupEnvelope>(raw)
                env.watchStates to env.customWatchlists
            }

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
            if (importedLists.isNotEmpty()) {
                customWatchlistDao.upsertAll(importedLists)
            }
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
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
