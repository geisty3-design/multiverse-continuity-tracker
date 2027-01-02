package com.multiverse.continuity.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.core.qr.CanonicalSeedQrIndex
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
import com.multiverse.continuity.domain.lore.WatcherMoodVibe
import com.multiverse.continuity.wear.WearSyncBridge
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    val schemaVersion: Int = 5,
    val exportedAtEpochMs: Long,
    val profileName: String = "Primary Canon",
    val watchStates: List<UserWatchStateEntity>,
    val customWatchlists: List<CustomWatchlistEntity> = emptyList()
)

enum class ProfileAvatarCrest(val code: String, val label: String) {
    EARTH_616("616", "Earth-616"),
    TVA("TVA", "TVA Analyst"),
    XMEN_97("X-97", "X-Men '97"),
    SPIDER("SPDR", "Spider-Verse"),
    SHIELD("SHLD", "S.H.I.E.L.D."),
    FANTASTIC("F4", "First Steps"),
    KIDS("KIDS", "Kids ≤PG-13")
}

data class RollingSnapshotSummary(
    val fileName: String,
    val modifiedEpochMs: Long,
    val sizeBytes: Long,
    val watchedCount: Int
)

enum class BackupRestoreMode(val displayName: String) {
    ADDITIVE_MERGE("Selective Merge (Keep Local Notes, Episodes & Watched)"),
    EXACT_MIRROR("Exact Mirror (Auto-Saves Safety Backup First)")
}

data class RestoreDiffPreview(
    val sourceUriString: String,
    val sourceLabel: String = "Backup File",
    val rawJsonPayload: String = "",
    val incomingTotal: Int,
    val newlyWatchedAdditions: Int,
    val episodeProgressAdvancesCount: Int = 0,
    val ratingChangesCount: Int,
    val preservedLocalNotesCount: Int,
    val mergedNotesCount: Int = 0,
    val incomingWatchlistsCount: Int = 0,
    val wouldRemoveInMirrorCount: Int,
    val newlyWatchedTitlesSample: List<String> = emptyList()
)

data class TraktSyncSummary(
    val moviesSynced: Int,
    val episodesSynced: Int
)

enum class WatchPartyTimeBudget(val label: String) {
    ANY("Any Length"),
    EPISODE_UNDER_55M("<55m Episode / Short"),
    COMPACT_UNDER_105M("≤105m Compact"),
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
 * Wave 4 & Wave 8 Vault Engine:
 * - Multiple Local Household Viewer Profiles (Avatar Crests, Clone/Fork for Rewatch, Rename, Auto Kids Mode)
 * - Scheduled & On-Demand Rolling Local Backups (retaining latest 5 snapshots + SAF folder mirror)
 * - Granular Pre-Restore Diff Preview + Episode-Note-Safe Additive Merge vs. Auto-Safety Exact Mirror
 * - Two-Device Private GitHub Gist & Google Drive / SAF Folder Bi-Directional Sync (Phone <-> Tablet)
 * - Trakt.tv Movies + Individual TV Episodes Sync & Automatic Background Scrobbling
 * - Living-Room Compact `MCT1:` Co-Watch Pairing & `MWL1:` Watchlist Share Codes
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

    private val httpClient = OkHttpClient()

    private suspend fun buildCurrentEnvelopeJson(): Pair<String, Int> {
        val allStates = userWatchStateDao.getAllWatchStatesSnapshot()
        val allLists = customWatchlistDao.getAllSnapshot()
        val profileName = settingsDataStore?.getSnapshot()?.activeViewerProfileName ?: "Primary Canon"
        val envelope = UserWatchStateBackupEnvelope(
            exportedAtEpochMs = System.currentTimeMillis(),
            profileName = profileName,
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
     * Major Wave 20 (`v9.0.0`) #7:
     * Exports a unified `.mctvault` Master Archive across ALL household profiles, watchlists,
     * Watcher threads, `.mctpack` Chronology Cuts, review journals, comic checklists, and ratings.
     * Uses AES-256-GCM encryption automatically whenever a Vault Encryption Passphrase (4+ chars) is set!
     */
    suspend fun exportMasterVaultToUri(
        destinationUri: Uri,
        passphraseOverride: String? = null
    ): Result<Pair<Int, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsDataStore?.getSnapshot()
            val pass = passphraseOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: settings?.vaultEncryptionPassphrase?.trim().orEmpty()

            val activeStates = userWatchStateDao.getAllWatchStatesSnapshot()
            val watchlists = customWatchlistDao.getAllSnapshot()
            val savedThreads = vaultAndLoreDao?.observeSavedWatcherThreads()?.first().orEmpty()
            val now = System.currentTimeMillis()

            // Ensure active profile snapshot in viewer_profiles is completely fresh before archiving
            if (vaultAndLoreDao != null && settings != null) {
                val existingCurrent = vaultAndLoreDao.getViewerProfileById(settings.activeViewerProfileId)
                vaultAndLoreDao.upsertViewerProfile(
                    ViewerProfileEntity(
                        profileId = settings.activeViewerProfileId,
                        displayName = settings.activeViewerProfileName,
                        avatarBadge = existingCurrent?.avatarBadge ?: settings.activeViewerProfileBadge,
                        watchStatesJson = prettyJson.encodeToString(activeStates),
                        updatedAtEpochMs = now
                    )
                )
            }
            val allProfiles = vaultAndLoreDao?.getAllViewerProfilesSnapshot().orEmpty()

            val masterPayload = MasterVaultPayload(
                exportedAtEpochMs = now,
                activeProfileId = settings?.activeViewerProfileId ?: "default",
                activeProfileName = settings?.activeViewerProfileName ?: "Primary Canon",
                activeProfileBadge = settings?.activeViewerProfileBadge ?: "616",
                activeWatchStates = activeStates,
                allViewerProfiles = allProfiles,
                customWatchlists = watchlists,
                savedWatcherThreads = savedThreads,
                ticketStubMemoriesJson = settings?.ticketStubMemoriesJson.orEmpty(),
                eloRankingsJson = settings?.eloRankingsJson.orEmpty(),
                tierOverridesJson = settings?.tierOverridesJson.orEmpty(),
                fourPillarRatingsJson = settings?.fourPillarRatingsJson.orEmpty(),
                selectedAlternateCutsJson = settings?.selectedAlternateCutsJson.orEmpty(),
                disabledMultiverseBranchesCsv = settings?.disabledMultiverseBranchesCsv.orEmpty(),
                readComicIssuesJson = settings?.readComicIssuesJson.orEmpty(),
                reviewJournalEntriesJson = settings?.reviewJournalEntriesJson.orEmpty(),
                bookmarkedMomentsJson = settings?.bookmarkedMomentsJson.orEmpty(),
                watchedCommentaryIdsCsv = settings?.watchedCommentaryIdsCsv.orEmpty(),
                customChronologyPacksJson = settings?.customChronologyPacksJson.orEmpty(),
                activeChronologyCutPackId = settings?.activeChronologyCutPackId.orEmpty(),
                spottedCreatorCameoIdsCsv = settings?.spottedCreatorCameoIds.orEmpty().joinToString(","),
                completedQuizIdsCsv = settings?.completedQuizIds.orEmpty().joinToString(","),
                bestAllTimeQuizStreak = settings?.bestAllTimeQuizStreak ?: 0
            )

            val archiveJson = MasterVaultArchiveEngine.encodeMasterVaultArchive(
                payload = masterPayload,
                passphrase = pass
            )
            val stream = context.contentResolver.openOutputStream(destinationUri, "wt")
                ?: error("Unable to open .mctvault destination for writing.")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(archiveJson)
            }
            val isEncrypted = pass.length >= 4
            settingsDataStore?.recordAutoBackupOutcome(
                now,
                if (isEncrypted) {
                    "Exported AES-256-GCM Encrypted .mctvault Master Archive (${maxOf(1, allProfiles.size)} profiles)."
                } else {
                    "Exported .mctvault Master Archive (${maxOf(1, allProfiles.size)} profiles)."
                }
            )
            maxOf(1, allProfiles.size) to isEncrypted
        }
    }

    /**
     * Major Wave 20 (`v9.0.0`) #7:
     * Restores an encrypted or compressed `.mctvault` Master Archive (auto-saving a local safety snapshot first!).
     */
    suspend fun importMasterVaultFromUri(
        sourceUri: Uri,
        passphraseOverride: String? = null
    ): Result<MasterVaultRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val rawText = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read selected .mctvault file.")

            val settings = settingsDataStore?.getSnapshot()
            val pass = passphraseOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: settings?.vaultEncryptionPassphrase?.trim().orEmpty()

            val (payload, wasEncrypted) = MasterVaultArchiveEngine.decodeMasterVaultArchive(
                rawArchiveText = rawText,
                passphrase = pass
            )

            // Save safety backup before overwriting active profile state
            runCatching { writeRollingBackupSnapshot(prefix = "pre_mctvault_restore") }

            // Filter watch states against current catalog FKs so unknown future IDs never violate FK constraints
            val validCatalogIds = mediaCatalogDao.getAllCatalogItemsSnapshot().map { it.tmdbId }.toHashSet()
            val validActiveStates = payload.activeWatchStates.filter { it.tmdbId in validCatalogIds }
            userWatchStateDao.upsertAllWatchStates(validActiveStates)

            if (payload.customWatchlists.isNotEmpty()) {
                customWatchlistDao.upsertAll(payload.customWatchlists)
            }
            payload.allViewerProfiles.forEach { profile ->
                vaultAndLoreDao?.upsertViewerProfile(profile)
            }
            payload.savedWatcherThreads.forEach { thread ->
                vaultAndLoreDao?.upsertWatcherThread(thread)
            }

            settingsDataStore?.setActiveViewerProfile(
                profileId = payload.activeProfileId.ifBlank { "default" },
                displayName = payload.activeProfileName.ifBlank { "Primary Canon" },
                avatarBadge = payload.activeProfileBadge.ifBlank { "616" }
            )
            settingsDataStore?.restoreMasterVaultMetadata(
                ticketStubMemoriesJson = payload.ticketStubMemoriesJson,
                eloRankingsJson = payload.eloRankingsJson,
                tierOverridesJson = payload.tierOverridesJson,
                fourPillarRatingsJson = payload.fourPillarRatingsJson,
                selectedAlternateCutsJson = payload.selectedAlternateCutsJson,
                disabledMultiverseBranchesCsv = payload.disabledMultiverseBranchesCsv,
                readComicIssuesJson = payload.readComicIssuesJson,
                reviewJournalEntriesJson = payload.reviewJournalEntriesJson,
                bookmarkedMomentsJson = payload.bookmarkedMomentsJson,
                watchedCommentaryIdsCsv = payload.watchedCommentaryIdsCsv,
                customChronologyPacksJson = payload.customChronologyPacksJson,
                activeChronologyCutPackId = payload.activeChronologyCutPackId,
                spottedCreatorCameoIdsCsv = payload.spottedCreatorCameoIdsCsv,
                completedQuizIdsCsv = payload.completedQuizIdsCsv,
                bestAllTimeQuizStreak = payload.bestAllTimeQuizStreak
            )

            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            WearSyncBridge.pushSnapshotToWatch(context)

            MasterVaultRestoreSummary(
                wasEncrypted = wasEncrypted,
                restoredProfilesCount = maxOf(1, payload.allViewerProfiles.size),
                activeWatchStatesCount = validActiveStates.size,
                watchlistsCount = payload.customWatchlists.size,
                watcherThreadsCount = payload.savedWatcherThreads.size
            )
        }
    }

    /**
     * Wave 4 #1: Multiple Local Viewer Profiles with Clone-Current-Progress ("Fork for Rewatch"),
     * Marvel Avatar Crests, and automatic Kid-Safe Family Mode activation for `KIDS` profiles.
     */
    suspend fun switchOrCreateViewerProfile(
        targetProfileId: String,
        targetDisplayName: String,
        avatarBadge: String = "616",
        cloneCurrentWatchState: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultDao = vaultAndLoreDao ?: error("Profile vault DAO unavailable.")
            val dataStore = settingsDataStore ?: error("Settings DataStore unavailable.")
            val currentSettings = dataStore.getSnapshot()
            val now = System.currentTimeMillis()

            // 1. Snapshot current active profile into `viewer_profiles`
            val currentStates = userWatchStateDao.getAllWatchStatesSnapshot()
            val existingCurrentProfile = vaultDao.getViewerProfileById(currentSettings.activeViewerProfileId)
            vaultDao.upsertViewerProfile(
                ViewerProfileEntity(
                    profileId = currentSettings.activeViewerProfileId,
                    displayName = currentSettings.activeViewerProfileName,
                    avatarBadge = existingCurrentProfile?.avatarBadge ?: currentSettings.activeViewerProfileBadge,
                    watchStatesJson = prettyJson.encodeToString(currentStates),
                    updatedAtEpochMs = now
                )
            )

            // 2. Load existing target profile or initialize (empty vs. cloned from current)
            val targetExisting = vaultDao.getViewerProfileById(targetProfileId)
            val targetStates: List<UserWatchStateEntity> = when {
                targetExisting != null && targetExisting.watchStatesJson.isNotBlank() -> {
                    runCatching {
                        prettyJson.decodeFromString<List<UserWatchStateEntity>>(targetExisting.watchStatesJson)
                    }.getOrDefault(emptyList())
                }
                cloneCurrentWatchState -> currentStates
                else -> emptyList()
            }

            val resolvedBadge = (targetExisting?.avatarBadge ?: avatarBadge).ifBlank { "616" }
            val resolvedName = targetDisplayName.trim().ifBlank { "Marvel Profile" }

            vaultDao.upsertViewerProfile(
                ViewerProfileEntity(
                    profileId = targetProfileId,
                    displayName = resolvedName,
                    avatarBadge = resolvedBadge,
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
                displayName = resolvedName,
                badge = resolvedBadge
            )
            if (resolvedBadge == ProfileAvatarCrest.KIDS.code) {
                dataStore.setKidSafeFamilyMode(true)
            }

            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            WearSyncBridge.pushSnapshotToWatch(context)
            targetStates.count { it.isWatched }
        }
    }

    /**
     * Wave 4 #1: Renames or updates the Marvel Avatar Crest on an existing local viewer profile.
     */
    suspend fun renameViewerProfile(
        profileId: String,
        newDisplayName: String,
        newAvatarBadge: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultDao = vaultAndLoreDao ?: error("Profile vault DAO unavailable.")
            val dataStore = settingsDataStore ?: error("Settings DataStore unavailable.")
            val cleanName = newDisplayName.trim()
            require(cleanName.isNotEmpty()) { "Profile name cannot be blank." }
            val cleanBadge = newAvatarBadge.trim().ifBlank { "616" }
            val settings = dataStore.getSnapshot()

            val existing = vaultDao.getViewerProfileById(profileId)
            val snapshotJson = if (profileId == settings.activeViewerProfileId) {
                prettyJson.encodeToString(userWatchStateDao.getAllWatchStatesSnapshot())
            } else {
                existing?.watchStatesJson ?: "[]"
            }
            vaultDao.upsertViewerProfile(
                ViewerProfileEntity(
                    profileId = profileId,
                    displayName = cleanName,
                    avatarBadge = cleanBadge,
                    watchStatesJson = snapshotJson,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            if (profileId == settings.activeViewerProfileId) {
                dataStore.setActiveViewerProfile(profileId, cleanName, cleanBadge)
            }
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
     * Wave 4 #2: Lists the retained local rolling JSON snapshots (up to 5) sorted newest-first.
     */
    suspend fun listLocalRollingSnapshots(): List<RollingSnapshotSummary> = withContext(Dispatchers.IO) {
        val localDir = File(context.filesDir, "rolling_backups")
        if (!localDir.exists()) return@withContext emptyList()
        localDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.take(5)
            ?.map { f ->
                val raw = runCatching { f.readText(Charsets.UTF_8) }.getOrDefault("")
                val watched = runCatching {
                    decodeStatesFromRawJson(raw).first.count { it.isWatched }
                }.getOrDefault(0)
                RollingSnapshotSummary(
                    fileName = f.name,
                    modifiedEpochMs = f.lastModified(),
                    sizeBytes = f.length(),
                    watchedCount = watched
                )
            }
            .orEmpty()
    }

    /**
     * Wave 4 #2: Writes a timestamped rolling JSON backup (retaining the latest 5 local snapshots
     * and optionally mirroring into a user-authorized SAF tree folder for Google Drive / Cloud sync).
     */
    suspend fun writeRollingBackupSnapshot(prefix: String = "multiverse_rolling"): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (payload, count) = buildCurrentEnvelopeJson()
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"))
                val fileName = "${prefix}_$stamp.json"

                val localDir = File(context.filesDir, "rolling_backups").apply { mkdirs() }
                File(localDir, fileName).writeText(payload, Charsets.UTF_8)
                val allRolling = localDir.listFiles()
                    ?.filter { it.name.endsWith(".json") }
                    ?.sortedByDescending { it.lastModified() }
                    .orEmpty()
                allRolling.drop(5).forEach { it.delete() }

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

                val summary = if (mirroredToFolder) {
                    "Saved $fileName ($count entries) to local vault & synced Cloud/SAF folder."
                } else {
                    "Saved rolling snapshot $fileName ($count entries • last 5 retained)."
                }
                settingsDataStore?.recordAutoBackupOutcome(System.currentTimeMillis(), summary)
                summary
            }
        }

    private suspend fun buildPreviewFromRawPayload(
        sourceUriOrKey: String,
        sourceLabel: String,
        rawJson: String
    ): RestoreDiffPreview {
        val (incoming, incomingLists) = decodeStatesFromRawJson(rawJson)
        val existing = userWatchStateDao.getAllWatchStatesSnapshot()
        val catalogTitleMap = mediaCatalogDao.getAllCatalogItemsSnapshot()
            .associate { it.tmdbId to it.title }
        return computeRestoreDiff(
            sourceUriString = sourceUriOrKey,
            existing = existing,
            incoming = incoming,
            incomingWatchlistsCount = incomingLists.size,
            sourceLabel = sourceLabel,
            rawJsonPayload = rawJson,
            catalogTitlesById = catalogTitleMap
        )
    }

    /**
     * Wave 4 #3: Pre-Restore Diff Preview from a SAF file URI.
     */
    suspend fun previewImportDiffFromUri(sourceUri: Uri): Result<RestoreDiffPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(sourceUri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read selected JSON backup file.")
                buildPreviewFromRawPayload(
                    sourceUriOrKey = sourceUri.toString(),
                    sourceLabel = "Selected JSON File",
                    rawJson = raw
                )
            }
        }

    /**
     * Wave 4 #2 & #3: Pre-Restore Diff Preview from one of the 5 retained local rolling snapshots.
     */
    suspend fun previewImportDiffFromLocalSnapshot(fileName: String): Result<RestoreDiffPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(File(context.filesDir, "rolling_backups"), fileName)
                require(file.exists()) { "Rolling snapshot $fileName no longer exists." }
                val raw = file.readText(Charsets.UTF_8)
                buildPreviewFromRawPayload(
                    sourceUriOrKey = "rolling://$fileName",
                    sourceLabel = "Rolling Snapshot ($fileName)",
                    rawJson = raw
                )
            }
        }

    /**
     * Wave 4 #5: Pulls the newest `.json` snapshot from the user's bound SAF / Google Drive sync
     * folder on a second device (e.g. Android tablet) straight into the Pre-Restore Diff Preview!
     */
    suspend fun pullLatestDiffFromBoundFolder(): Result<RestoreDiffPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folderUriRaw = settingsDataStore?.getSnapshot()?.autoRollingBackupFolderUri.orEmpty()
                require(folderUriRaw.isNotBlank()) { "Bind a Google Drive / SAF Auto-Sync Folder first." }
                val treeUri = Uri.parse(folderUriRaw)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri)
                )
                var newestDocId: String? = null
                var newestName = ""
                var newestMod = -1L

                context.contentResolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_LAST_MODIFIED
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(0).orEmpty()
                        val name = cursor.getString(1).orEmpty()
                        val mod = cursor.getLong(2)
                        if (name.endsWith(".json", ignoreCase = true) && mod >= newestMod) {
                            newestMod = mod
                            newestDocId = docId
                            newestName = name
                        }
                    }
                }

                val targetDocId = newestDocId
                    ?: error("No .json backup snapshots found in the bound sync folder yet.")
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, targetDocId)
                val raw = context.contentResolver.openInputStream(docUri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read $newestName from bound sync folder.")

                buildPreviewFromRawPayload(
                    sourceUriOrKey = docUri.toString(),
                    sourceLabel = "Synced Folder ($newestName)",
                    rawJson = raw
                )
            }
        }

    /**
     * Wave 4 #5 & Major Wave 15 (`v8.0.0`) #5:
     * Multi-Device Private GitHub Gist Push — automatically encrypts with AES-256-GCM when
     * `encryptedVaultSyncEnabled` + passphrase are active so GitHub never sees plaintext watch logs.
     */
    suspend fun pushVaultToPrivateGist(
        githubToken: String,
        existingGistId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = githubToken.trim()
            require(cleanToken.isNotEmpty()) { "Enter a GitHub Personal Access Token (with `gist` scope) first." }
            val cleanGistId = existingGistId.trim()
            val settings = settingsDataStore?.getSnapshot()
            val useEncryption = settings?.encryptedVaultSyncEnabled == true &&
                settings.vaultEncryptionPassphrase.trim().length >= 4

            val (vaultPayload, count) = if (useEncryption && settings != null) {
                val allStates = userWatchStateDao.getAllWatchStatesSnapshot()
                val allLists = customWatchlistDao.getAllSnapshot()
                val delta = EncryptedDeltaVaultSyncEngine.buildDeltaPayload(
                    allLocalWatchStates = allStates,
                    customWatchlists = allLists,
                    sourceDeviceLabel = "Android Phone",
                    profileId = settings.activeViewerProfileId,
                    profileName = settings.activeViewerProfileName,
                    profileBadge = settings.activeViewerProfileBadge,
                    baseSyncEpochMs = settings.lastDeltaSyncEpochMs,
                    includeFullCheckpoint = true,
                    eloRankingsJson = settings.eloRankingsJson,
                    tierOverridesJson = settings.tierOverridesJson,
                    fourPillarRatingsJson = settings.fourPillarRatingsJson,
                    ticketStubMemoriesJson = settings.ticketStubMemoriesJson
                )
                val encryptedJson = EncryptedDeltaVaultSyncEngine.encryptDeltaPayload(
                    payload = delta,
                    passphrase = settings.vaultEncryptionPassphrase,
                    asCompactSingleLine = false
                )
                encryptedJson to delta.deltaWatchStates.size
            } else {
                buildCurrentEnvelopeJson()
            }

            val bodyJson = buildJsonObject {
                put(
                    "description",
                    if (useEncryption) {
                        "Multiverse Continuity Tracker AES-256-GCM Encrypted Multi-Device Delta Vault"
                    } else {
                        "Multiverse Continuity Tracker Private Two-Device Sync Vault"
                    }
                )
                if (cleanGistId.isEmpty()) {
                    put("public", false)
                }
                put(
                    "files",
                    buildJsonObject {
                        put(
                            GIST_VAULT_FILENAME,
                            buildJsonObject {
                                put("content", vaultPayload)
                            }
                        )
                    }
                )
            }.toString()

            val url = if (cleanGistId.isEmpty()) {
                "https://api.github.com/gists"
            } else {
                "https://api.github.com/gists/$cleanGistId"
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")

            val req = if (cleanGistId.isEmpty()) {
                reqBuilder.post(bodyJson.toRequestBody("application/json".toMediaType())).build()
            } else {
                reqBuilder.patch(bodyJson.toRequestBody("application/json".toMediaType())).build()
            }

            val returnedGistId = httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("GitHub Gist API returned HTTP ${resp.code}")
                }
                val parsed = prettyJson.parseToJsonElement(respBody).jsonObject
                parsed["id"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    ?: cleanGistId.ifBlank { error("GitHub Gist response missing gist ID.") }
            }

            val now = System.currentTimeMillis()
            settingsDataStore?.updatePrivateGistConfig(cleanToken, returnedGistId)
            if (useEncryption) {
                settingsDataStore?.recordDeltaSyncEpoch(now)
            }
            settingsDataStore?.recordAutoBackupOutcome(
                now,
                if (useEncryption) {
                    "Encrypted $count delta entries (AES-256-GCM) to Secret Gist ($returnedGistId)."
                } else {
                    "Synced $count entries to Private GitHub Gist ($returnedGistId)."
                }
            )
            returnedGistId
        }
    }

    /**
     * Major Wave 15 (`v8.0.0`) #5:
     * Generates a compact single-line `MCTENC1:<base64>` AES-256-GCM encrypted delta sync packet
     * for instant Phone ↔ Tablet ↔ Android TV (`:tv`) transfer.
     */
    suspend fun buildEncryptedDeltaToken(passphraseOverride: String? = null): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = settingsDataStore?.getSnapshot()
                val pass = passphraseOverride?.trim()?.takeIf { it.isNotEmpty() }
                    ?: settings?.vaultEncryptionPassphrase?.trim().orEmpty()
                require(pass.length >= 4) { "Set a Vault Encryption Passphrase (4+ chars) first." }

                val allStates = userWatchStateDao.getAllWatchStatesSnapshot()
                val allLists = customWatchlistDao.getAllSnapshot()
                val delta = EncryptedDeltaVaultSyncEngine.buildDeltaPayload(
                    allLocalWatchStates = allStates,
                    customWatchlists = allLists,
                    sourceDeviceLabel = "Android Phone",
                    profileId = settings?.activeViewerProfileId ?: "default",
                    profileName = settings?.activeViewerProfileName ?: "Primary Canon",
                    profileBadge = settings?.activeViewerProfileBadge ?: "616",
                    baseSyncEpochMs = settings?.lastDeltaSyncEpochMs ?: 0L,
                    includeFullCheckpoint = true,
                    eloRankingsJson = settings?.eloRankingsJson.orEmpty(),
                    tierOverridesJson = settings?.tierOverridesJson.orEmpty(),
                    fourPillarRatingsJson = settings?.fourPillarRatingsJson.orEmpty(),
                    ticketStubMemoriesJson = settings?.ticketStubMemoriesJson.orEmpty()
                )
                val token = EncryptedDeltaVaultSyncEngine.encryptDeltaPayload(
                    payload = delta,
                    passphrase = pass,
                    asCompactSingleLine = true
                )
                settingsDataStore?.recordDeltaSyncEpoch(System.currentTimeMillis())
                token
            }
        }

    /**
     * Major Wave 15 (`v8.0.0`) #5:
     * Decrypts an incoming `MCTENC1:` packet or encrypted JSON envelope and merges deltas conflict-free.
     */
    suspend fun importEncryptedDeltaToken(
        rawEncryptedPacket: String,
        passphraseOverride: String? = null
    ): Result<DeltaMergeSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsDataStore?.getSnapshot()
            val pass = passphraseOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: settings?.vaultEncryptionPassphrase?.trim().orEmpty()
            require(pass.isNotEmpty()) { "Enter your Vault Encryption Passphrase to decrypt." }

            val delta = EncryptedDeltaVaultSyncEngine.decryptDeltaPayload(rawEncryptedPacket, pass)
            val existingStates = userWatchStateDao.getAllWatchStatesSnapshot()
            val existingLists = customWatchlistDao.getAllSnapshot()
            val (mergedStates, mergedLists, summary) = EncryptedDeltaVaultSyncEngine.mergeIncomingDelta(
                existingStates = existingStates,
                existingWatchlists = existingLists,
                deltaPayload = delta
            )
            userWatchStateDao.upsertAllWatchStates(mergedStates)
            if (mergedLists.isNotEmpty()) {
                customWatchlistDao.upsertAll(mergedLists)
            }
            if (delta.eloRankingsJson.isNotBlank() && settings?.eloRankingsJson.isNullOrBlank()) {
                settingsDataStore?.setEloRankingsJson(delta.eloRankingsJson)
            }
            if (delta.tierOverridesJson.isNotBlank() && settings?.tierOverridesJson.isNullOrBlank()) {
                settingsDataStore?.setTierOverridesJson(delta.tierOverridesJson)
            }
            if (delta.fourPillarRatingsJson.isNotBlank() && settings?.fourPillarRatingsJson.isNullOrBlank()) {
                settingsDataStore?.setFourPillarRatingsJson(delta.fourPillarRatingsJson)
            }
            settingsDataStore?.recordDeltaSyncEpoch(summary.syncedAtEpochMs)
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            WearSyncBridge.pushSnapshotToWatch(context)
            summary
        }
    }

    /**
     * Wave 4 #5: Two-Device Private GitHub Gist Pull -> opens straight into Pre-Restore Diff Preview!
     */
    suspend fun pullVaultDiffFromPrivateGist(
        githubToken: String,
        gistId: String
    ): Result<RestoreDiffPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = githubToken.trim()
            val cleanGistId = gistId.trim()
            require(cleanGistId.isNotEmpty()) { "Enter your Private GitHub Gist ID to pull." }

            val reqBuilder = Request.Builder()
                .url("https://api.github.com/gists/$cleanGistId")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
            if (cleanToken.isNotEmpty()) {
                reqBuilder.addHeader("Authorization", "Bearer $cleanToken")
            }

            val vaultJson = httpClient.newCall(reqBuilder.get().build()).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("GitHub Gist pull returned HTTP ${resp.code}")
                }
                val root = prettyJson.parseToJsonElement(respBody).jsonObject
                val filesObj = root["files"]?.jsonObject
                    ?: error("Gist contains no files.")
                val targetFileObj = (filesObj[GIST_VAULT_FILENAME] ?: filesObj.values.firstOrNull())?.jsonObject
                    ?: error("No JSON vault file found inside Gist.")
                targetFileObj["content"]?.jsonPrimitive?.content
                    ?: error("Gist file content was empty.")
            }

            if (cleanToken.isNotEmpty()) {
                settingsDataStore?.updatePrivateGistConfig(cleanToken, cleanGistId)
            }
            buildPreviewFromRawPayload(
                sourceUriOrKey = "gist://$cleanGistId",
                sourceLabel = "Private GitHub Gist ($cleanGistId)",
                rawJson = vaultJson
            )
        }
    }

    /**
     * Wave 4 #6: Pushes BOTH watched Marvel Movies AND individual checked Marvel TV Episodes
     * to Trakt.tv `/sync/history`.
     */
    suspend fun syncWatchedHistoryToTrakt(traktBearerToken: String): Result<TraktSyncSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanToken = traktBearerToken.trim()
                require(cleanToken.isNotEmpty()) { "Enter your Trakt OAuth Bearer Token first." }
                val allEntries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
                val (payload, summary) = buildTraktHistoryPayload(allEntries)
                postPayloadToTraktHistory(cleanToken, payload)
                summary
            }
        }

    /**
     * Wave 4 #6: Automatic real-time background Trakt scrobble hook triggered when the user checks
     * off a Marvel movie or TV episode while `traktAutoScrobbleEnabled` is active.
     */
    suspend fun autoScrobbleSingleEntryIfEnabled(tmdbId: String) = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsDataStore?.getSnapshot() ?: return@runCatching
            val token = settings.traktAccessToken.trim()
            if (!settings.traktAutoScrobbleEnabled || token.isEmpty()) return@runCatching

            val catalog = mediaCatalogDao.getById(tmdbId) ?: return@runCatching
            val ws = userWatchStateDao.getById(tmdbId) ?: return@runCatching
            val relation = TimelineEntryRelation(catalog = catalog, watchState = ws)
            if (!relation.isWatched && relation.effectiveWatchedEpisodes <= 0) return@runCatching

            val (payload, summary) = buildTraktHistoryPayload(listOf(relation))
            if (summary.moviesSynced > 0 || summary.episodesSynced > 0) {
                postPayloadToTraktHistory(token, payload)
            }
        }
    }

    private fun postPayloadToTraktHistory(cleanToken: String, payload: String) {
        val req = Request.Builder()
            .url("https://api.trakt.tv/sync/history")
            .addHeader("Content-Type", "application/json")
            .addHeader("Authorization", "Bearer $cleanToken")
            .addHeader("trakt-api-version", "2")
            .addHeader("trakt-api-key", "multiverse-continuity-tracker")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Trakt API returned HTTP ${resp.code}")
            }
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
        private const val PAIRING_PREFIX_V1 = "MCT1:"
        private const val PAIRING_PREFIX_V2 = "MCT2:"
        private const val WATCHLIST_PREFIX_V1 = "MWL1:"
        private const val WATCHLIST_PREFIX_V2 = "MWL2:"
        const val DEEP_LINK_SCHEME = "multiverse"
        const val GIST_VAULT_FILENAME = "multiverse_continuity_vault.json"

        private val sharedJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun countWatchedInProfileJson(watchStatesJson: String): Int {
            if (watchStatesJson.isBlank() || watchStatesJson == "[]") return 0
            return runCatching {
                sharedJson.decodeFromString<List<UserWatchStateEntity>>(watchStatesJson)
                    .count { it.isWatched }
            }.getOrDefault(0)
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

        fun buildCoWatchDeepLink(pairingCode: String): String =
            "$DEEP_LINK_SCHEME://cowatch?code=${pairingCode.trim()}"

        fun buildWatchlistDeepLink(shareCode: String): String =
            "$DEEP_LINK_SCHEME://watchlist?code=${shareCode.trim()}"

        /**
         * Pure-JVM helper that extracts the raw `MCT*:` / `MWL*:` token whether the user pasted
         * a raw share code OR scanned/pasted a `multiverse://cowatch?code=...` / `multiverse://watchlist?code=...` URL.
         */
        fun extractShareCodeToken(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.startsWith("$DEEP_LINK_SCHEME://", ignoreCase = true)) {
                val queryIdx = trimmed.indexOf('?')
                if (queryIdx >= 0 && queryIdx + 1 < trimmed.length) {
                    val query = trimmed.substring(queryIdx + 1).substringBefore('#')
                    for (param in query.split('&')) {
                        val eq = param.indexOf('=')
                        if (eq > 0 && param.substring(0, eq).equals("code", ignoreCase = true)) {
                            val rawVal = param.substring(eq + 1)
                            return java.net.URLDecoder.decode(rawVal, "UTF-8").trim()
                        }
                    }
                }
            }
            return trimmed
        }

        /**
         * Wave 8 #1: Ultra-compact 36-char `MCT2:` bitset Co-Watch Pairing Code (fits inside a crisp
         * `33x33` Version 4 QR code for instant living-room camera scanning), with optional `.extra`
         * delta suffix for newly-discovered TMDB titles outside the 184-entry v1 seed catalog.
         */
        fun encodeCoWatchPairingCode(watchedTmdbIds: Collection<String>): String {
            val (bitsetB64, extras) = CanonicalSeedQrIndex.encodeBitsetAndExtras(watchedTmdbIds)
            return if (extras.isEmpty()) {
                PAIRING_PREFIX_V2 + bitsetB64
            } else {
                PAIRING_PREFIX_V2 + bitsetB64 + "." + gzipEncodeBase64Url(extras.joinToString("|"))
            }
        }

        fun decodeCoWatchPairingCode(rawCodeOrUrl: String): Set<String> {
            val token = extractShareCodeToken(rawCodeOrUrl)
            return when {
                token.startsWith(PAIRING_PREFIX_V2) -> {
                    val body = token.removePrefix(PAIRING_PREFIX_V2)
                    val dotIdx = body.indexOf('.')
                    val bitsetPart = if (dotIdx >= 0) body.substring(0, dotIdx) else body
                    val extraPart = if (dotIdx >= 0) body.substring(dotIdx + 1) else ""
                    val decoded = LinkedHashSet<String>()
                    decoded.addAll(CanonicalSeedQrIndex.decodeBitset(bitsetPart))
                    if (extraPart.isNotBlank()) {
                        val extraRaw = gzipDecodeBase64Url(extraPart)
                        extraRaw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.forEach(decoded::add)
                    }
                    decoded
                }
                token.startsWith(PAIRING_PREFIX_V1) -> {
                    val payload = gzipDecodeBase64Url(token.removePrefix(PAIRING_PREFIX_V1))
                    if (payload.isBlank()) emptySet()
                    else payload.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                }
                else -> throw IllegalArgumentException(
                    "Invalid Multiverse Co-Watch code (expected MCT2:... or MCT1:...)."
                )
            }
        }

        /**
         * Wave 8 #4: Compact `MWL2:` Watchlist QR Share Code using `#base36` seed index tokens so
         * full 12–20 item custom watchlists & curated tracks fit comfortably inside a scannable QR code.
         */
        fun encodeCustomWatchlistShareCode(watchlist: CustomWatchlistEntity): String {
            val cleanName = watchlist.name.replace('\n', ' ').trim()
            val cleanDesc = watchlist.description.replace('\n', ' ').trim()
            val compactTokens = watchlist.tmdbIds.joinToString(",") {
                CanonicalSeedQrIndex.encodeOrderedIdToken(it)
            }
            val compactPayload = "$cleanName\n$cleanDesc\n$compactTokens"
            return WATCHLIST_PREFIX_V2 + gzipEncodeBase64Url(compactPayload)
        }

        fun decodeCustomWatchlistShareCode(rawCodeOrUrl: String): CustomWatchlistEntity {
            val token = extractShareCodeToken(rawCodeOrUrl)
            val now = System.currentTimeMillis()
            return when {
                token.startsWith(WATCHLIST_PREFIX_V2) -> {
                    val decoded = gzipDecodeBase64Url(token.removePrefix(WATCHLIST_PREFIX_V2))
                    val lines = decoded.split('\n')
                    val name = lines.getOrNull(0)?.trim().orEmpty().ifBlank { "Shared Watchlist" }
                    val desc = lines.getOrNull(1)?.trim().orEmpty()
                    val idsRaw = lines.getOrNull(2)?.trim().orEmpty()
                    val tmdbIds = if (idsRaw.isBlank()) {
                        emptyList()
                    } else {
                        idsRaw.split(',').map { CanonicalSeedQrIndex.decodeOrderedIdToken(it) }
                            .filter { it.isNotBlank() }
                    }
                    CustomWatchlistEntity(
                        listId = "shared_$now",
                        name = name,
                        description = desc,
                        tmdbIds = tmdbIds,
                        createdAtEpochMs = now
                    )
                }
                token.startsWith(WATCHLIST_PREFIX_V1) -> {
                    val jsonStr = gzipDecodeBase64Url(token.removePrefix(WATCHLIST_PREFIX_V1))
                    val parsed = sharedJson.decodeFromString<CustomWatchlistEntity>(jsonStr)
                    parsed.copy(
                        listId = "shared_$now",
                        createdAtEpochMs = now
                    )
                }
                else -> throw IllegalArgumentException(
                    "Invalid Watchlist Share Code (expected MWL2:... or MWL1:...)."
                )
            }
        }

        private fun matchesWatchPartyVibe(entry: TimelineEntryRelation, vibe: WatcherMoodVibe): Boolean {
            if (vibe == WatcherMoodVibe.ANY) return true
            val haystack = buildString {
                append(entry.catalog.title).append(' ')
                append(entry.catalog.overview).append(' ')
                append(entry.catalog.productionStudio).append(' ')
                append(entry.catalog.sagaName).append(' ')
                append(entry.catalog.earthId.canonicalName).append(' ')
                append(entry.catalog.placementReasoning)
            }.lowercase()
            return vibe.keywords.any { kw -> haystack.contains(kw) }
        }

        fun filterWatchPartyCandidates(
            togetherQueue: List<TimelineEntryRelation>,
            budget: WatchPartyTimeBudget,
            vibe: WatcherMoodVibe = WatcherMoodVibe.ANY,
            familySafeOnly: Boolean = false
        ): List<TimelineEntryRelation> {
            // Family-Safe is a strict content guardrail when enabled (never falls back to R/TV-MA!)
            val safetyPool = if (familySafeOnly) {
                togetherQueue.filter { ContentAdvisoryCatalog.isFamilySafe(it.catalog) }
            } else {
                togetherQueue
            }
            if (safetyPool.isEmpty()) return emptyList()

            val budgetPool = when (budget) {
                WatchPartyTimeBudget.ANY -> safetyPool
                WatchPartyTimeBudget.EPISODE_UNDER_55M -> safetyPool.filter { entry ->
                    entry.isTvMultiEpisode || entry.catalog.runtimeMinutes <= 60
                }
                WatchPartyTimeBudget.COMPACT_UNDER_105M -> safetyPool.filter { entry ->
                    entry.isTvMultiEpisode || entry.catalog.runtimeMinutes in 1..105
                }
                WatchPartyTimeBudget.MOVIE_NIGHT -> safetyPool.filter { entry ->
                    !entry.isTvMultiEpisode && entry.catalog.runtimeMinutes >= 85
                }
            }.ifEmpty { safetyPool }

            return if (vibe == WatcherMoodVibe.ANY) {
                budgetPool
            } else {
                budgetPool.filter { matchesWatchPartyVibe(it, vibe) }.ifEmpty { budgetPool }
            }
        }

        fun pickWatchPartyCandidate(
            togetherQueue: List<TimelineEntryRelation>,
            budget: WatchPartyTimeBudget,
            seedOffset: Int = 0,
            vibe: WatcherMoodVibe = WatcherMoodVibe.ANY,
            familySafeOnly: Boolean = false
        ): TimelineEntryRelation? {
            val filtered = filterWatchPartyCandidates(
                togetherQueue = togetherQueue,
                budget = budget,
                vibe = vibe,
                familySafeOnly = familySafeOnly
            )
            if (filtered.isEmpty()) return null
            val idx = abs(seedOffset) % filtered.size
            return filtered[idx]
        }

        /**
         * Wave 4 #4: Pure non-destructive additive merge preserving watched status, unioning
         * checked episode checklists, per-episode notes maps, starred episodes, tags, owned formats,
         * rewatch history dates, and distinct personal continuity notes.
         */
        fun mergeWatchStatesNonDestructive(
            existing: List<UserWatchStateEntity>,
            incoming: List<UserWatchStateEntity>
        ): List<UserWatchStateEntity> {
            val existingById = existing.associateBy { it.tmdbId }
            return incoming.map { inc ->
                val local = existingById[inc.tmdbId]
                if (local == null) {
                    inc
                } else {
                    val localEpNotes = runCatching {
                        if (local.episodeNotesJson.isBlank() || local.episodeNotesJson == "{}") emptyMap()
                        else sharedJson.decodeFromString<Map<String, String>>(local.episodeNotesJson)
                    }.getOrDefault(emptyMap())
                    val incEpNotes = runCatching {
                        if (inc.episodeNotesJson.isBlank() || inc.episodeNotesJson == "{}") emptyMap()
                        else sharedJson.decodeFromString<Map<String, String>>(inc.episodeNotesJson)
                    }.getOrDefault(emptyMap())

                    val mergedEpNotesMap = LinkedHashMap<String, String>()
                    for ((k, v) in localEpNotes) {
                        if (v.isNotBlank()) mergedEpNotesMap[k] = v
                    }
                    for ((k, v) in incEpNotes) {
                        if (v.isBlank()) continue
                        val cur = mergedEpNotesMap[k]
                        mergedEpNotesMap[k] = when {
                            cur.isNullOrBlank() -> v
                            cur.contains(v, ignoreCase = true) -> cur
                            v.contains(cur, ignoreCase = true) -> v
                            else -> "$cur | $v"
                        }
                    }

                    val mergedContinuityNote = when {
                        local.continuityNotes.isBlank() -> inc.continuityNotes
                        inc.continuityNotes.isBlank() -> local.continuityNotes
                        local.continuityNotes.contains(inc.continuityNotes, ignoreCase = true) -> local.continuityNotes
                        inc.continuityNotes.contains(local.continuityNotes, ignoreCase = true) -> inc.continuityNotes
                        else -> "${local.continuityNotes}\n---\n${inc.continuityNotes}"
                    }

                    val mergedCheckedEps = (local.checkedEpisodeNumbers + inc.checkedEpisodeNumbers)
                        .distinct()
                        .sorted()

                    inc.copy(
                        isWatched = inc.isWatched || local.isWatched,
                        watchedDate = local.watchedDate ?: inc.watchedDate,
                        personalRating = inc.personalRating ?: local.personalRating,
                        continuityNotes = mergedContinuityNote,
                        customSortOverrideKey = local.customSortOverrideKey ?: inc.customSortOverrideKey,
                        watchedWithTags = (local.watchedWithTags + inc.watchedWithTags).distinct(),
                        ownedFormats = (local.ownedFormats + inc.ownedFormats).distinct(),
                        starredEpisodeNumbers = (local.starredEpisodeNumbers + inc.starredEpisodeNumbers).distinct().sorted(),
                        checkedEpisodeNumbers = mergedCheckedEps,
                        episodeNotesJson = if (mergedEpNotesMap.isEmpty()) "{}" else sharedJson.encodeToString(mergedEpNotesMap),
                        midCreditsWatched = local.midCreditsWatched || inc.midCreditsWatched,
                        postCreditsWatched = local.postCreditsWatched || inc.postCreditsWatched,
                        rewatchHistoryDates = (local.rewatchHistoryDates + inc.rewatchHistoryDates).distinct().sorted(),
                        rewatchCount = maxOf(local.rewatchCount, inc.rewatchCount),
                        watchedEpisodesCount = maxOf(
                            maxOf(local.watchedEpisodesCount, inc.watchedEpisodesCount),
                            mergedCheckedEps.size
                        )
                    )
                }
            }
        }

        /**
         * Wave 4 #3: Computes exact itemized pre-restore diff between current Room watch state and an incoming backup.
         */
        fun computeRestoreDiff(
            sourceUriString: String,
            existing: List<UserWatchStateEntity>,
            incoming: List<UserWatchStateEntity>,
            incomingWatchlistsCount: Int = 0,
            sourceLabel: String = "Backup File",
            rawJsonPayload: String = "",
            catalogTitlesById: Map<String, String> = emptyMap()
        ): RestoreDiffPreview {
            val existingById = existing.associateBy { it.tmdbId }
            val incomingById = incoming.associateBy { it.tmdbId }

            var newWatched = 0
            var epAdvances = 0
            var ratingUpdates = 0
            var notesMerged = 0
            val sampleNewTitles = mutableListOf<String>()

            for (inc in incoming) {
                val cur = existingById[inc.tmdbId]
                if (inc.isWatched && cur?.isWatched != true) {
                    newWatched++
                    if (sampleNewTitles.size < 5) {
                        sampleNewTitles += (catalogTitlesById[inc.tmdbId] ?: inc.tmdbId)
                    }
                } else if (!inc.isWatched && inc.watchedEpisodesCount > (cur?.watchedEpisodesCount ?: 0)) {
                    epAdvances++
                }
                if (inc.personalRating != null && inc.personalRating != cur?.personalRating) {
                    ratingUpdates++
                }
                if (inc.continuityNotes.isNotBlank() && inc.continuityNotes != cur?.continuityNotes) {
                    notesMerged++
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
                sourceLabel = sourceLabel,
                rawJsonPayload = rawJsonPayload,
                incomingTotal = incoming.size,
                newlyWatchedAdditions = newWatched,
                episodeProgressAdvancesCount = epAdvances,
                ratingChangesCount = ratingUpdates,
                preservedLocalNotesCount = localNotesPreserved,
                mergedNotesCount = notesMerged,
                incomingWatchlistsCount = incomingWatchlistsCount,
                wouldRemoveInMirrorCount = removedInMirror,
                newlyWatchedTitlesSample = sampleNewTitles
            )
        }

        /**
         * Wave 4 #6: Builds Trakt `/sync/history` JSON payload covering BOTH watched Marvel Movies
         * AND individual checked Marvel TV Episodes (including interleaved split blocks).
         */
        fun buildTraktHistoryPayload(entries: List<TimelineEntryRelation>): Pair<String, TraktSyncSummary> {
            var movieCount = 0
            val moviesJson = buildJsonArray {
                entries.filter {
                    it.isWatched && it.catalog.mediaType != MediaType.TV && it.catalog.rawTmdbNumericId != null
                }.forEach { entry ->
                    movieCount++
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

            // Aggregate checked episode numbers across split blocks belonging to the same (seriesTmdbId, seasonNumber)
            data class EpStamp(val epNum: Int, val watchedDateIso: String?)
            val tvBySeriesAndSeason = linkedMapOf<Int, MutableMap<Int, MutableMap<Int, EpStamp>>>()

            entries.filter { it.catalog.mediaType == MediaType.TV }.forEach { entry ->
                val seriesId = entry.catalog.parentSeriesTmdbId
                    ?: entry.catalog.rawTmdbNumericId
                    ?: entry.catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                    ?: return@forEach
                val seasonNum = entry.catalog.seasonNumber
                    ?: entry.catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                    ?: 1
                val checkedEps = entry.effectiveCheckedEpisodeSet
                if (checkedEps.isEmpty()) return@forEach

                val watchedAt = entry.watchState?.watchedDate?.takeIf { it.length >= 10 }?.take(10)
                val seasonMap = tvBySeriesAndSeason.getOrPut(seriesId) { linkedMapOf() }
                val epMap = seasonMap.getOrPut(seasonNum) { linkedMapOf() }
                for (epNum in checkedEps) {
                    val prev = epMap[epNum]
                    if (prev == null || (prev.watchedDateIso == null && watchedAt != null)) {
                        epMap[epNum] = EpStamp(epNum, watchedAt)
                    }
                }
            }

            var episodeCount = 0
            val showsJson = buildJsonArray {
                for ((seriesTmdbId, seasonsMap) in tvBySeriesAndSeason) {
                    add(
                        buildJsonObject {
                            put("ids", buildJsonObject { put("tmdb", seriesTmdbId) })
                            put(
                                "seasons",
                                buildJsonArray {
                                    for ((seasonNum, epsMap) in seasonsMap.entries.sortedBy { it.key }) {
                                        add(
                                            buildJsonObject {
                                                put("number", seasonNum)
                                                put(
                                                    "episodes",
                                                    buildJsonArray {
                                                        for (ep in epsMap.values.sortedBy { it.epNum }) {
                                                            episodeCount++
                                                            add(
                                                                buildJsonObject {
                                                                    put("number", ep.epNum)
                                                                    ep.watchedDateIso?.let { d ->
                                                                        put("watched_at", "${d}T20:00:00.000Z")
                                                                    }
                                                                }
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    )
                }
            }

            val payload = buildJsonObject {
                put("movies", moviesJson)
                put("shows", showsJson)
            }.toString()

            return payload to TraktSyncSummary(
                moviesSynced = movieCount,
                episodesSynced = episodeCount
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
                        togetherQueue += entry
                    }
                }
            }

            val activeUnion = (bothWatched + onlyYou + onlyPartner).coerceAtLeast(1)
            val overlapPct = ((bothWatched * 100.0) / activeUnion).toInt().coerceIn(0, 100)

            val doomsdayEntry = sortedCatalog.firstOrNull { it.catalog.tmdbId == "movie:1003596" }
            val prereqIds = doomsdayEntry?.catalog?.prerequisiteTmdbIds.orEmpty().toSet()
            val catchUpDoomsday = sortedCatalog.filter { entry ->
                entry.catalog.tmdbId in prereqIds &&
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
                (headers.contains("name") && headers.contains("year") && headers.contains("date")) ||
                (headers.contains("tmdbid") && headers.contains("watcheddate"))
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
                it in setOf("watched date", "watcheddate", "watched_at", "watchedat", "last_watched_at", "date rated")
            }.takeIf { it >= 0 } ?: headers.indexOfFirst { it == "date" }

            val ratingIdx = headers.indexOfFirst {
                it in setOf("rating", "your rating", "user_rating", "personal_rating")
            }

            val tmdbIdx = headers.indexOfFirst {
                it in setOf("tmdb", "tmdb_id", "tmdbid")
            }

            val tagsIdx = headers.indexOfFirst {
                it in setOf("tags", "watchedwithtags")
            }

            val reviewIdx = headers.indexOfFirst {
                it in setOf("review", "reviews", "comments", "notes")
            }

            val rewatchIdx = headers.indexOfFirst {
                it == "rewatch"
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

                val csvTags = if (tagsIdx >= 0) {
                    cols.getOrNull(tagsIdx)
                        ?.split(",", ";")
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        .orEmpty()
                } else {
                    emptyList()
                }

                val csvReview = if (reviewIdx >= 0) {
                    cols.getOrNull(reviewIdx)?.trim().orEmpty()
                } else {
                    ""
                }

                val explicitRewatchFlag = if (rewatchIdx >= 0) {
                    cols.getOrNull(rewatchIdx)?.trim()?.lowercase() in setOf("yes", "true", "1")
                } else {
                    false
                }

                val prior = updatesByTmdbId[target.tmdbId] ?: existingWatchStates[target.tmdbId]
                val totalEps = target.totalEpisodes.coerceAtLeast(1)
                val mergedTags = buildList {
                    prior?.watchedWithTags?.let { addAll(it) }
                    csvTags.forEach { t ->
                        if (none { it.equals(t, ignoreCase = true) }) add(t)
                    }
                    val tag = if (isLetterboxd) "Letterboxd" else "CSV Import"
                    if (none { it.equals(tag, ignoreCase = true) }) add(tag)
                }

                val finalRating = prior?.personalRating ?: normalizedRating5
                if (prior?.personalRating == null && normalizedRating5 != null) {
                    ratingsApplied++
                }

                val finalNotes = when {
                    !prior?.continuityNotes.isNullOrBlank() -> prior!!.continuityNotes
                    csvReview.isNotBlank() -> csvReview
                    else -> ""
                }

                val isRepeatDiaryRow = (updatesByTmdbId.containsKey(target.tmdbId) || explicitRewatchFlag) &&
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
                    continuityNotes = finalNotes,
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

        /**
         * Series II Wave 4 #3: Official Letterboxd Import Format (`Title,Year,tmdbID,WatchedDate,Rating,Rewatch,Tags,Review`).
         * Exports all watched Marvel films, specials, and shorts (plus dated rewatch rows) ready for
         * 1-click upload at https://letterboxd.com/import/.
         */
        fun formatLetterboxdExportCsv(entries: List<TimelineEntryRelation>): Pair<String, Int> {
            val watchedFilms = entries
                .filter { it.isWatched && it.catalog.mediaType != MediaType.TV }
                .sortedWith(
                    compareBy<TimelineEntryRelation> { it.watchState?.watchedDate ?: "9999-12-31" }
                        .thenBy { it.effectiveNarrativeSortKey }
                )

            fun esc(s: String): String =
                if (s.contains(',') || s.contains('"') || s.contains('\n') || s.contains('\r')) {
                    "\"" + s.replace("\"", "\"\"") + "\""
                } else {
                    s
                }

            var exportedRows = 0
            val csv = buildString {
                appendLine("Title,Year,tmdbID,WatchedDate,Rating,Rewatch,Tags,Review")
                for (entry in watchedFilms) {
                    val ws = entry.watchState
                    val year = entry.catalog.releaseDate?.take(4).orEmpty()
                    val numericTmdb = entry.catalog.rawTmdbNumericId?.toString()
                        ?: entry.catalog.tmdbId.substringAfter(":").takeWhile { it.isDigit() }
                    val primaryDate = ws?.watchedDate?.take(10).orEmpty()
                    val ratingStr = ws?.personalRating?.let { "%.1f".format(it) }.orEmpty()
                    val cleanTags = ws?.watchedWithTags
                        ?.filterNot { it.equals("Letterboxd", ignoreCase = true) || it.equals("CSV Import", ignoreCase = true) }
                        ?.joinToString(", ")
                        .orEmpty()
                    val review = ws?.continuityNotes?.trim().orEmpty()

                    appendLine(
                        listOf(
                            esc(entry.catalog.title),
                            esc(year),
                            esc(numericTmdb),
                            esc(primaryDate),
                            ratingStr,
                            "false",
                            esc(cleanTags),
                            esc(review)
                        ).joinToString(",")
                    )
                    exportedRows++

                    ws?.rewatchHistoryDates
                        ?.map { it.take(10) }
                        ?.filter { it.length == 10 && it != primaryDate }
                        ?.distinct()
                        ?.sorted()
                        ?.forEach { rwDate ->
                            appendLine(
                                listOf(
                                    esc(entry.catalog.title),
                                    esc(year),
                                    esc(numericTmdb),
                                    esc(rwDate),
                                    ratingStr,
                                    "true",
                                    esc(cleanTags),
                                    ""
                                ).joinToString(",")
                            )
                            exportedRows++
                        }
                }
            }
            return csv to exportedRows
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

    private suspend fun decodeStatesFromRawJson(raw: String): Pair<List<UserWatchStateEntity>, List<CustomWatchlistEntity>> {
        val trimmed = raw.trim()
        if (EncryptedDeltaVaultSyncEngine.isEncryptedPayload(trimmed)) {
            val pass = settingsDataStore?.getSnapshot()?.vaultEncryptionPassphrase.orEmpty()
            val delta = EncryptedDeltaVaultSyncEngine.decryptDeltaPayload(trimmed, pass)
            return delta.deltaWatchStates to delta.customWatchlists
        }
        return if (trimmed.startsWith("[")) {
            prettyJson.decodeFromString<List<UserWatchStateEntity>>(trimmed) to emptyList()
        } else {
            val env = prettyJson.decodeFromString<UserWatchStateBackupEnvelope>(trimmed)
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

    suspend fun shareLetterboxdExportCsv(): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
                val (csvBody, exportedRows) = formatLetterboxdExportCsv(entries)
                val vaultDir = File(context.cacheDir, "cloud_vault").apply { mkdirs() }
                val outFile = File(vaultDir, "letterboxd_marvel_diary_${LocalDate.now()}.csv")
                outFile.writeText(csvBody, Charsets.UTF_8)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        "Letterboxd Marvel Multiverse Diary Export (${LocalDate.now()})"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    "Export Letterboxd-Ready Marvel Diary (.csv)"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
                exportedRows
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
     * Wave 4 #4: Restores from a [RestoreDiffPreview] (supporting SAF files, local 5-snapshot
     * rolling backups, synced SAF folders, and Private GitHub Gists) using either non-destructive
     * [BackupRestoreMode.ADDITIVE_MERGE] or auto-safety-snapshotted [BackupRestoreMode.EXACT_MIRROR].
     */
    suspend fun applyRestorePreview(
        preview: RestoreDiffPreview,
        mode: BackupRestoreMode
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (preview.rawJsonPayload.isNotBlank()) {
            importFromRawJson(preview.rawJsonPayload, mode)
        } else {
            importFromUri(Uri.parse(preview.sourceUriString), mode)
        }
    }

    suspend fun importFromUri(
        sourceUri: Uri,
        mode: BackupRestoreMode = BackupRestoreMode.ADDITIVE_MERGE
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read selected JSON backup file.")
            importFromRawJson(raw, mode).getOrThrow()
        }
    }

    suspend fun importFromRawJson(
        rawJson: String,
        mode: BackupRestoreMode = BackupRestoreMode.ADDITIVE_MERGE
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val (importedStates, importedLists) = decodeStatesFromRawJson(rawJson)
            val existingList = userWatchStateDao.getAllWatchStatesSnapshot()

            // Wave 4 #2 & #4: Automatically save a pre-restore safety snapshot before any Exact Mirror replacement!
            if (mode == BackupRestoreMode.EXACT_MIRROR && existingList.isNotEmpty()) {
                writeRollingBackupSnapshot(prefix = "multiverse_pre_mirror_safety")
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

            if (mode == BackupRestoreMode.EXACT_MIRROR) {
                userWatchStateDao.clearAllWatchStates()
                userWatchStateDao.upsertAllWatchStates(importedStates)
            } else {
                val mergedStates = mergeWatchStatesNonDestructive(existingList, importedStates)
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
