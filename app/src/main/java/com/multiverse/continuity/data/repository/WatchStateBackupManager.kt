package com.multiverse.continuity.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.dao.CustomWatchlistDao
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.dao.VaultAndLoreDao
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.wear.WearSyncBridge
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.abs

@Serializable
data class UserWatchStateBackupEnvelope(
    val schemaVersion: Int = 4,
    val exportedAtEpochMs: Long,
    val watchStates: List<UserWatchStateEntity>,
    val customWatchlists: List<CustomWatchlistEntity> = emptyList()
)

enum class BackupRestoreMode(val displayName: String) {
    ADDITIVE_MERGE("Selective Merge (Keep Local Notes & Watched)"),
    EXACT_MIRROR("Exact Mirror (Replace Current Profile State)")
}

data class RestoreDiffPreview(
    val sourceUriString: String,
    val incomingTotal: Int,
    val newlyWatchedAdditions: Int,
    val ratingChangesCount: Int,
    val preservedLocalNotesCount: Int,
    val wouldRemoveInMirrorCount: Int
)

enum class WatchPartyTimeBudget(val label: String) {
    ANY("Any Length"),
    EPISODE_UNDER_55M("<55m Episode / Short"),
    MOVIE_NIGHT("Movie Night (90m+)")
}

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

data class CsvImportReport(
    val rowsScanned: Int,
    val matchedMarvelCount: Int,
    val ratingsAppliedCount: Int,
    val sourceFormatDetected: String
)

/**
 * Exports, shares (Save to Google Drive / Nearby Share / Messages), manages Multiple Local Viewer
 * Profiles, Rolling Local Backups, Pre-Restore Diff Previews, Trakt Scrobbling, and Compact/QR
 * Family & Watch-Party Co-Watch Pairing.
 */
class WatchStateBackupManager(
    private val context: Context,
    private val mediaCatalogDao: MediaCatalogDao,
    private val userWatchStateDao: UserWatchStateDao,
    private val customWatchlistDao: CustomWatchlistDao,
    private val vaultAndLoreDao: VaultAndLoreDao? = null,
    private val settingsDataStore: AppSettingsDataStore? = null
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
     * Wave 4 #1: Multiple Local Viewer Profiles.
     * Saves the active profile's `user_watch_state` snapshot into `viewer_profiles`, then swaps
     * `user_watch_state` cleanly to [targetProfileId] without touching catalog or custom pins.
     */
    suspend fun switchOrCreateViewerProfile(
        targetProfileId: String,
        targetDisplayName: String,
        avatarBadge: String = "616"
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultDao = vaultAndLoreDao ?: error("Profile vault DAO unavailable.")
            val dataStore = settingsDataStore ?: error("Settings DataStore unavailable.")
            val currentSettings = dataStore.getSnapshot()
            val now = System.currentTimeMillis()

            // 1. Snapshot current active profile first
            val currentStates = userWatchStateDao.getAllWatchStatesSnapshot()
            val existingCurrentProfile = vaultDao.getViewerProfileById(currentSettings.activeViewerProfileId)
            vaultDao.upsertViewerProfile(
                ViewerProfileEntity(
                    profileId = currentSettings.activeViewerProfileId,
                    displayName = currentSettings.activeViewerProfileName,
                    avatarBadge = existingCurrentProfile?.avatarBadge ?: "616",
                    watchStatesJson = prettyJson.encodeToString(currentStates),
                    updatedAtEpochMs = now
                )
            )

            // 2. Load or initialize target profile
            val targetExisting = vaultDao.getViewerProfileById(targetProfileId)
            val targetStates: List<UserWatchStateEntity> = if (targetExisting != null && targetExisting.watchStatesJson.isNotBlank()) {
                runCatching {
                    prettyJson.decodeFromString<List<UserWatchStateEntity>>(targetExisting.watchStatesJson)
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            vaultDao.upsertViewerProfile(
                ViewerProfileEntity(
                    profileId = targetProfileId,
                    displayName = targetDisplayName.trim().ifBlank { "Marvel Profile" },
                    avatarBadge = targetExisting?.avatarBadge ?: avatarBadge,
                    watchStatesJson = prettyJson.encodeToString(targetStates),
                    updatedAtEpochMs = now + 1
                )
            )

            // 3. Swap active `user_watch_state` table cleanly
            userWatchStateDao.clearAllWatchStates()
            if (targetStates.isNotEmpty()) {
                userWatchStateDao.upsertAllWatchStates(targetStates)
            }
            dataStore.setActiveViewerProfile(
                profileId = targetProfileId,
                displayName = targetDisplayName.trim().ifBlank { "Marvel Profile" }
            )
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            WearSyncBridge.pushSnapshotToWatch(context)
            targetStates.count { it.isWatched }
        }
    }

    suspend fun deleteViewerProfile(profileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val activeId = settingsDataStore?.getSnapshot()?.activeViewerProfileId ?: "default"
            require(profileId != activeId) { "Switch to another profile before deleting the active profile." }
            require(profileId != "default") { "Primary Canon profile cannot be deleted." }
            vaultAndLoreDao?.deleteViewerProfile(profileId)
            Unit
        }
    }

    /**
     * Wave 4 #2: Writes a timestamped rolling JSON backup (retaining the latest 5 local snapshots
     * and optionally mirroring into a user-authorized SAF tree folder for Google Drive / Cloud sync).
     */
    suspend fun writeRollingBackupSnapshot(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val (payload, count) = buildCurrentEnvelopeJson()
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"))
            val fileName = "multiverse_rolling_$stamp.json"

            // Always retain latest 5 local rolling snapshots
            val localDir = File(context.filesDir, "rolling_backups").apply { mkdirs() }
            File(localDir, fileName).writeText(payload, Charsets.UTF_8)
            val allRolling = localDir.listFiles()
                ?.filter { it.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                .orEmpty()
            allRolling.drop(5).forEach { it.delete() }

            // Also mirror to user-authorized SAF folder (e.g. Google Drive / Nextcloud folder) if configured
            val folderUriRaw = settingsDataStore?.getSnapshot()?.autoRollingBackupFolderUri.orEmpty()
            var mirroredToFolder = false
            if (folderUriRaw.isNotBlank()) {
                runCatching {
                    val treeUri = Uri.parse(folderUriRaw)
                    val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        DocumentsContract.getTreeDocumentId(treeUri)
                    )
                    val createdDoc = DocumentsContract.createDocument(
                        context.contentResolver,
                        parentDocUri,
                        "application/json",
                        fileName
                    )
                    if (createdDoc != null) {
                        context.contentResolver.openOutputStream(createdDoc, "wt")
                            ?.bufferedWriter(Charsets.UTF_8)
                            ?.use { it.write(payload) }
                        mirroredToFolder = true
                    }
                }
            }

            if (mirroredToFolder) {
                "Saved rolling backup ($count entries) to local vault & synced Cloud/SAF folder."
            } else {
                "Saved rolling local snapshot $fileName ($count entries • last 5 retained)."
            }
        }
    }

    /**
     * Wave 4 #3: Pre-Restore Diff Preview before committing any JSON backup restore.
     */
    suspend fun previewImportDiffFromUri(sourceUri: Uri): Result<RestoreDiffPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(sourceUri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read selected JSON backup file.")
                val incoming = decodeStatesFromRawJson(raw).first
                val existing = userWatchStateDao.getAllWatchStatesSnapshot()
                computeRestoreDiff(
                    sourceUriString = sourceUri.toString(),
                    existing = existing,
                    incoming = incoming
                )
            }
        }

    /**
     * Wave 4 #6: Optional Trakt.tv Scrobble & Watch History Sync Hook.
     */
    suspend fun syncWatchedHistoryToTrakt(traktBearerToken: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanToken = traktBearerToken.trim()
                require(cleanToken.isNotEmpty()) { "Enter your Trakt OAuth Bearer Token first." }
                val watchedEntries = mediaCatalogDao.getAllTimelineEntriesSnapshot().filter { it.isWatched }
                val moviesJson = buildJsonArray {
                    watchedEntries.filter {
                        it.catalog.mediaType == MediaType.MOVIE && it.catalog.rawTmdbNumericId != null
                    }.forEach { entry ->
                        add(
                            buildJsonObject {
                                put("ids", buildJsonObject { put("tmdb", entry.catalog.rawTmdbNumericId) })
                                entry.watchState?.watchedDate?.takeIf { d -> d.length >= 10 }?.let { d ->
                                    put("watched_at", "${d.take(10)}T20:00:00.000Z")
                                }
                            }
                        )
                    }
                }
                val payload = buildJsonObject { put("movies", moviesJson) }.toString()
                val client = OkHttpClient()
                val req = Request.Builder()
                    .url("https://api.trakt.tv/sync/history")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Authorization", "Bearer $cleanToken")
                    .addHeader("trakt-api-version", "2")
                    .addHeader("trakt-api-key", "multiverse-continuity-tracker")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Trakt API returned HTTP ${resp.code}")
                    }
                }
                moviesJson.size
            }
        }

    suspend fun buildMyCoWatchPairingCode(): String = withContext(Dispatchers.IO) {
        val watchedIds = userWatchStateDao.getAllWatchStatesSnapshot()
            .filter { it.isWatched }
            .map { it.tmdbId }
        encodeCoWatchPairingCode(watchedIds)
    }

    suspend fun compareCoWatcherFromCode(code: String): Result<CoWatchComparisonReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val partnerIds = decodeCoWatchPairingCode(code)
                comparePartnerWatchedSet(
                    partnerWatchedIds = partnerIds,
                    allLocalEntries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
                )
            }
        }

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
        private const val PAIRING_PREFIX = "MCT1:"
        private const val WATCHLIST_PREFIX = "MWL1:"

        private val sharedJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        private fun gzipEncodeBase64Url(plainText: String): String {
            val baos = ByteArrayOutputStream()
            GZIPOutputStream(baos).bufferedWriter(Charsets.UTF_8).use { it.write(plainText) }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(baos.toByteArray())
        }

        private fun gzipDecodeBase64Url(encoded: String): String {
            val bytes = Base64.getUrlDecoder().decode(encoded.trim())
            return GZIPInputStream(ByteArrayInputStream(bytes))
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }

        /**
         * Wave 8 #1: Encodes watched `tmdbId` keys into a compact URL-safe pairing string for
         * zero-file living-room QR / copy-paste Co-Watch matching.
         */
        fun encodeCoWatchPairingCode(watchedTmdbIds: Collection<String>): String {
            val body = watchedTmdbIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted().joinToString("|")
            return PAIRING_PREFIX + gzipEncodeBase64Url(body)
        }

        fun decodeCoWatchPairingCode(rawCode: String): Set<String> {
            val trimmed = rawCode.trim()
            require(trimmed.startsWith(PAIRING_PREFIX)) { "Invalid Multiverse Co-Watch code (expected MCT1:...)." }
            val payload = gzipDecodeBase64Url(trimmed.removePrefix(PAIRING_PREFIX))
            if (payload.isBlank()) return emptySet()
            return payload.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }

        /**
         * Wave 8 #4: Compact Share Codes for Custom Watchlists (`MWL1:...`).
         */
        fun encodeCustomWatchlistShareCode(watchlist: CustomWatchlistEntity): String {
            val raw = sharedJson.encodeToString(watchlist)
            return WATCHLIST_PREFIX + gzipEncodeBase64Url(raw)
        }

        fun decodeCustomWatchlistShareCode(rawCode: String): CustomWatchlistEntity {
            val trimmed = rawCode.trim()
            require(trimmed.startsWith(WATCHLIST_PREFIX)) { "Invalid Watchlist Share Code (expected MWL1:...)." }
            val jsonStr = gzipDecodeBase64Url(trimmed.removePrefix(WATCHLIST_PREFIX))
            val parsed = sharedJson.decodeFromString<CustomWatchlistEntity>(jsonStr)
            return parsed.copy(
                listId = "shared_${System.currentTimeMillis()}",
                createdAtEpochMs = System.currentTimeMillis()
            )
        }

        /**
         * Wave 8 #2: "Tonight's Watch-Party Picker" filtering joint unwatched Co-Watch candidates by time budget.
         */
        fun pickWatchPartyCandidate(
            togetherQueue: List<TimelineEntryRelation>,
            budget: WatchPartyTimeBudget,
            seedOffset: Int = 0
        ): TimelineEntryRelation? {
            val filtered = when (budget) {
                WatchPartyTimeBudget.ANY -> togetherQueue
                WatchPartyTimeBudget.EPISODE_UNDER_55M -> togetherQueue.filter { entry ->
                    entry.isTvMultiEpisode || entry.catalog.runtimeMinutes <= 60
                }
                WatchPartyTimeBudget.MOVIE_NIGHT -> togetherQueue.filter { entry ->
                    !entry.isTvMultiEpisode && entry.catalog.runtimeMinutes >= 85
                }
            }.ifEmpty { togetherQueue }

            if (filtered.isEmpty()) return null
            val idx = abs(seedOffset) % filtered.size
            return filtered[idx]
        }

        /**
         * Wave 4 #3: Computes exact pre-restore diff between current Room watch state and an incoming backup.
         */
        fun computeRestoreDiff(
            sourceUriString: String,
            existing: List<UserWatchStateEntity>,
            incoming: List<UserWatchStateEntity>
        ): RestoreDiffPreview {
            val existingById = existing.associateBy { it.tmdbId }
            val incomingById = incoming.associateBy { it.tmdbId }

            var newWatched = 0
            var ratingUpdates = 0
            for (inc in incoming) {
                val cur = existingById[inc.tmdbId]
                if (inc.isWatched && cur?.isWatched != true) {
                    newWatched++
                }
                if (inc.personalRating != null && inc.personalRating != cur?.personalRating) {
                    ratingUpdates++
                }
            }
            val localNotesPreserved = existing.count {
                it.continuityNotes.isNotBlank() && incomingById[it.tmdbId]?.continuityNotes.isNullOrBlank()
            }
            val removedInMirror = existing.count {
                it.isWatched && incomingById[it.tmdbId]?.isWatched != true
            }

            return RestoreDiffPreview(
                sourceUriString = sourceUriString,
                incomingTotal = incoming.size,
                newlyWatchedAdditions = newWatched,
                ratingChangesCount = ratingUpdates,
                preservedLocalNotesCount = localNotesPreserved,
                wouldRemoveInMirrorCount = removedInMirror
            )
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

            return comparePartnerWatchedSet(partnerWatchedIds, allLocalEntries)
        }

        fun comparePartnerWatchedSet(
            partnerWatchedIds: Set<String>,
            allLocalEntries: List<TimelineEntryRelation>
        ): CoWatchComparisonReport {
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
                        if (togetherQueue.size < 16) {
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

        private fun normalizeTitleForMatch(raw: String): String =
            raw.lowercase()
                .replace("&", " and ")
                .replace(Regex("""[^a-z0-9]+"""), " ")
                .trim()

        fun splitCsvRow(line: String): List<String> {
            val fields = mutableListOf<String>()
            val sb = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' -> {
                        if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                            sb.append('"')
                            i++
                        } else {
                            inQuotes = !inQuotes
                        }
                    }
                    ch == ',' && !inQuotes -> {
                        fields += sb.toString().trim()
                        sb.setLength(0)
                    }
                    else -> sb.append(ch)
                }
                i++
            }
            fields += sb.toString().trim()
            return fields
        }

        fun parseExternalWatchHistoryCsv(
            rawCsv: String,
            allCatalog: List<MediaCatalogEntity>,
            existingWatchStates: Map<String, UserWatchStateEntity>
        ): Pair<List<UserWatchStateEntity>, CsvImportReport> {
            val lines = rawCsv
                .lineSequence()
                .map { it.trimEnd('\r') }
                .filter { it.isNotBlank() }
                .toList()
            if (lines.size < 2) {
                return emptyList<UserWatchStateEntity>() to CsvImportReport(0, 0, 0, "Empty CSV")
            }

            val headers = splitCsvRow(lines.first()).map { it.trim().lowercase() }
            val isLetterboxd = headers.any { it.contains("letterboxd") } ||
                (headers.contains("name") && headers.contains("year") && headers.contains("date"))
            val isImdb = headers.any { it.contains("const") || it.contains("your rating") }
            val formatLabel = when {
                isLetterboxd -> "Letterboxd CSV"
                isImdb -> "IMDb CSV"
                else -> "Trakt / Custom CSV"
            }

            val titleIdx = headers.indexOfFirst {
                it in setOf("name", "title", "movie", "show", "original title")
            }.takeIf { it >= 0 } ?: 0

            val yearIdx = headers.indexOfFirst {
                it in setOf("year", "release year")
            }

            val watchedDateIdx = headers.indexOfFirst {
                it in setOf("watched date", "watched_at", "watchedat", "last_watched_at", "date rated")
            }.takeIf { it >= 0 } ?: headers.indexOfFirst { it == "date" }

            val ratingIdx = headers.indexOfFirst {
                it in setOf("rating", "your rating", "user_rating", "personal_rating")
            }

            val tmdbIdx = headers.indexOfFirst {
                it in setOf("tmdb", "tmdb_id", "tmdbid")
            }

            val catalogById = allCatalog.associateBy { it.tmdbId }
            val catalogByNumericMovie = allCatalog
                .filter { it.mediaType != MediaType.TV && it.rawTmdbNumericId != null }
                .associateBy { it.rawTmdbNumericId!! }
            val catalogByNormalizedTitle = allCatalog.groupBy { normalizeTitleForMatch(it.title) }

            val updatesByTmdbId = linkedMapOf<String, UserWatchStateEntity>()
            var scanned = 0
            var ratingsApplied = 0

            for (rowLine in lines.drop(1)) {
                val cols = splitCsvRow(rowLine)
                val rawTitle = cols.getOrNull(titleIdx)?.trim().orEmpty()
                val rawTmdb = if (tmdbIdx >= 0) cols.getOrNull(tmdbIdx)?.trim().orEmpty() else ""
                if (rawTitle.isBlank() && rawTmdb.isBlank()) continue
                scanned++

                val rowYear = if (yearIdx >= 0) {
                    cols.getOrNull(yearIdx)?.trim()?.take(4)?.toIntOrNull()
                } else {
                    null
                }

                var matched: MediaCatalogEntity? = when {
                    rawTmdb.contains(":") -> catalogById[rawTmdb]
                    rawTmdb.toIntOrNull() != null -> catalogByNumericMovie[rawTmdb.toInt()]
                    else -> null
                }

                if (matched == null && rawTitle.isNotBlank()) {
                    val norm = normalizeTitleForMatch(rawTitle)
                    val directCandidates = catalogByNormalizedTitle[norm].orEmpty()
                    matched = if (directCandidates.size == 1) {
                        val candidate = directCandidates.first()
                        val candYear = candidate.releaseDate?.take(4)?.toIntOrNull()
                        if (rowYear == null || candYear == null || abs(candYear - rowYear) <= 1) {
                            candidate
                        } else {
                            null
                        }
                    } else if (directCandidates.size > 1 && rowYear != null) {
                        directCandidates.minByOrNull { cand ->
                            val cy = cand.releaseDate?.take(4)?.toIntOrNull() ?: 9999
                            abs(cy - rowYear)
                        }?.takeIf { cand ->
                            val cy = cand.releaseDate?.take(4)?.toIntOrNull()
                            cy == null || abs(cy - rowYear) <= 1
                        }
                    } else {
                        allCatalog.firstOrNull { cand ->
                            cand.mediaType != MediaType.TV &&
                                normalizeTitleForMatch(cand.title) == norm &&
                                (rowYear == null || cand.releaseDate?.take(4)?.toIntOrNull()?.let { abs(it - rowYear) <= 1 } != false)
                        }
                    }
                }

                val target = matched ?: continue
                val rawDate = if (watchedDateIdx >= 0) {
                    cols.getOrNull(watchedDateIdx)?.trim()?.take(10)?.takeIf {
                        it.matches(Regex("""\d{4}-\d{2}-\d{2}"""))
                    }
                } else {
                    null
                }

                val rawRatingVal = if (ratingIdx >= 0) {
                    cols.getOrNull(ratingIdx)?.trim()?.toFloatOrNull()
                } else {
                    null
                }
                val normalizedRating5: Float? = rawRatingVal?.let { r ->
                    val scaled = if (!isLetterboxd && (isImdb || r > 5.0f)) r / 2.0f else r
                    scaled.coerceIn(0.5f, 5.0f)
                }

                val prior = updatesByTmdbId[target.tmdbId] ?: existingWatchStates[target.tmdbId]
                val totalEps = target.totalEpisodes.coerceAtLeast(1)
                val mergedTags = buildList {
                    prior?.watchedWithTags?.let { addAll(it) }
                    val tag = if (isLetterboxd) "Letterboxd" else "CSV Import"
                    if (none { it.equals(tag, ignoreCase = true) }) add(tag)
                }

                val finalRating = prior?.personalRating ?: normalizedRating5
                if (prior?.personalRating == null && normalizedRating5 != null) {
                    ratingsApplied++
                }

                val isRepeatDiaryRow = updatesByTmdbId.containsKey(target.tmdbId) &&
                    rawDate != null &&
                    rawDate != prior?.watchedDate &&
                    rawDate !in (prior?.rewatchHistoryDates ?: emptyList())

                val updatedRewatchDates = if (isRepeatDiaryRow && rawDate != null) {
                    (prior?.rewatchHistoryDates.orEmpty() + rawDate).distinct().sorted()
                } else {
                    prior?.rewatchHistoryDates.orEmpty()
                }
                val updatedRewatchCount = if (isRepeatDiaryRow) {
                    maxOf((prior?.rewatchCount ?: 0) + 1, updatedRewatchDates.size)
                } else {
                    prior?.rewatchCount ?: 0
                }

                updatesByTmdbId[target.tmdbId] = (prior ?: UserWatchStateEntity(tmdbId = target.tmdbId)).copy(
                    isWatched = true,
                    watchedDate = prior?.watchedDate ?: rawDate,
                    watchedWithTags = mergedTags,
                    personalRating = finalRating,
                    watchedEpisodesCount = maxOf(prior?.watchedEpisodesCount ?: 0, totalEps),
                    rewatchCount = updatedRewatchCount,
                    rewatchHistoryDates = updatedRewatchDates
                )
            }

            val finalUpdates = updatesByTmdbId.values.toList()
            return finalUpdates to CsvImportReport(
                rowsScanned = scanned,
                matchedMarvelCount = finalUpdates.size,
                ratingsAppliedCount = ratingsApplied,
                sourceFormatDetected = formatLabel
            )
        }

        fun formatContinuityReport(
            entries: List<TimelineEntryRelation>,
            asMarkdown: Boolean
        ): String {
            val sorted = entries.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )
            if (!asMarkdown) {
                return buildString {
                    appendLine("TmdbId,Title,EpisodeBlock,MediaType,Earth,InUniverseYear,ReleaseDate,Watched,WatchedDate,Rating5,RewatchCount,OwnedFormats,Tags")
                    for (e in sorted) {
                        val ws = e.watchState
                        fun esc(s: String): String =
                            if (s.contains(',') || s.contains('"') || s.contains('\n')) {
                                "\"" + s.replace("\"", "\"\"") + "\""
                            } else {
                                s
                            }
                        appendLine(
                            listOf(
                                esc(e.catalog.tmdbId),
                                esc(e.catalog.title),
                                esc(e.catalog.episodeRangeLabel),
                                esc(e.catalog.mediaType.name),
                                esc(e.catalog.earthId.canonicalName),
                                e.catalog.inUniverseYearStart.toString(),
                                esc(e.catalog.releaseDate.orEmpty()),
                                e.isWatched.toString(),
                                esc(ws?.watchedDate.orEmpty()),
                                ws?.personalRating?.let { "%.1f".format(it) }.orEmpty(),
                                (ws?.rewatchCount ?: 0).toString(),
                                esc(ws?.ownedFormats?.joinToString("; ").orEmpty()),
                                esc(ws?.watchedWithTags?.joinToString("; ").orEmpty())
                            ).joinToString(",")
                        )
                    }
                }
            }

            val watchedCount = sorted.count { it.isWatched }
            val totalCount = sorted.size
            val rated = sorted.filter { it.watchState?.personalRating != null }
                .sortedByDescending { it.watchState?.personalRating ?: 0f }

            return buildString {
                appendLine("# Marvel Multiverse Continuity Report (${LocalDate.now()})")
                appendLine()
                appendLine("- **Progress**: $watchedCount / $totalCount continuity blocks watched")
                appendLine("- **Rated Titles**: ${rated.size}")
                appendLine()
                if (rated.isNotEmpty()) {
                    appendLine("## Personal Top Rankings")
                    rated.take(15).forEachIndexed { idx, item ->
                        val r = item.watchState?.personalRating ?: 0f
                        appendLine("${idx + 1}. **${item.catalog.title}** (${item.catalog.earthId.canonicalName}) — **${"%.1f".format(r)}/5.0 ★**")
                    }
                    appendLine()
                }
                appendLine("## Full Narrative Multiverse Checklist")
                sorted.forEach { e ->
                    val box = if (e.isWatched) "[x]" else "[ ]"
                    val ep = e.catalog.episodeRangeLabel.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val ratingStr = e.watchState?.personalRating?.let { " • ${"%.1f".format(it)}★" }.orEmpty()
                    val dateStr = e.watchState?.watchedDate?.let { " • Watched $it" }.orEmpty()
                    appendLine("- $box **${e.catalog.title}**$ep — ${e.catalog.earthId.canonicalName} (${e.catalog.inUniverseYearStart})$ratingStr$dateStr")
                }
            }
        }
    }

    private fun decodeStatesFromRawJson(raw: String): Pair<List<UserWatchStateEntity>, List<CustomWatchlistEntity>> {
        return if (raw.trimStart().startsWith("[")) {
            prettyJson.decodeFromString<List<UserWatchStateEntity>>(raw) to emptyList()
        } else {
            val env = prettyJson.decodeFromString<UserWatchStateBackupEnvelope>(raw)
            env.watchStates to env.customWatchlists
        }
    }

    suspend fun importExternalCsvFromUri(sourceUri: Uri): Result<CsvImportReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawCsv = context.contentResolver.openInputStream(sourceUri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read selected CSV file.")

                val catalog = mediaCatalogDao.getAllCatalogItemsSnapshot()
                val existingMap = userWatchStateDao.getAllWatchStatesSnapshot().associateBy { it.tmdbId }
                val (updates, report) = parseExternalWatchHistoryCsv(
                    rawCsv = rawCsv,
                    allCatalog = catalog,
                    existingWatchStates = existingMap
                )
                if (updates.isNotEmpty()) {
                    userWatchStateDao.upsertAllWatchStates(updates)
                    MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
                    WearSyncBridge.pushSnapshotToWatch(context)
                }
                report
            }
        }

    suspend fun shareFormattedWatchReport(asMarkdown: Boolean): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
                val body = formatContinuityReport(entries, asMarkdown = asMarkdown)
                val vaultDir = File(context.cacheDir, "cloud_vault").apply { mkdirs() }
                val ext = if (asMarkdown) "md" else "csv"
                val mime = if (asMarkdown) "text/markdown" else "text/csv"
                val outFile = File(vaultDir, "multiverse_continuity_${LocalDate.now()}.$ext")
                outFile.writeText(body, Charsets.UTF_8)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        "Marvel Multiverse Continuity ${if (asMarkdown) "Markdown Report" else "CSV Log"} (${LocalDate.now()})"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    if (asMarkdown) "Share Markdown Continuity Report" else "Share CSV Spreadsheet"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
                entries.count { it.isWatched }
            }
        }

    /**
     * Wave 4 #4: Supports both Selective Non-Destructive Merge (`ADDITIVE_MERGE`) and
     * Exact Mirror Replacement (`EXACT_MIRROR`).
     */
    suspend fun importFromUri(
        sourceUri: Uri,
        mode: BackupRestoreMode = BackupRestoreMode.ADDITIVE_MERGE
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read selected JSON backup file.")

            val (importedStates, importedLists) = decodeStatesFromRawJson(raw)
            val existingById = userWatchStateDao.getAllWatchStatesSnapshot().associateBy { it.tmdbId }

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

            if (mode == BackupRestoreMode.EXACT_MIRROR) {
                userWatchStateDao.clearAllWatchStates()
                userWatchStateDao.upsertAllWatchStates(importedStates)
            } else {
                val mergedStates = importedStates.map { inc ->
                    val local = existingById[inc.tmdbId]
                    if (local == null) inc
                    else inc.copy(
                        isWatched = inc.isWatched || local.isWatched,
                        watchedDate = inc.watchedDate ?: local.watchedDate,
                        personalRating = inc.personalRating ?: local.personalRating,
                        continuityNotes = inc.continuityNotes.ifBlank { local.continuityNotes },
                        watchedWithTags = (local.watchedWithTags + inc.watchedWithTags).distinct(),
                        ownedFormats = (local.ownedFormats + inc.ownedFormats).distinct(),
                        starredEpisodeNumbers = (local.starredEpisodeNumbers + inc.starredEpisodeNumbers).distinct().sorted(),
                        rewatchCount = maxOf(local.rewatchCount, inc.rewatchCount),
                        watchedEpisodesCount = maxOf(local.watchedEpisodesCount, inc.watchedEpisodesCount)
                    )
                }
                userWatchStateDao.upsertAllWatchStates(mergedStates)
            }

            if (importedLists.isNotEmpty()) {
                customWatchlistDao.upsertAll(importedLists)
            }
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            WearSyncBridge.pushSnapshotToWatch(context)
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
