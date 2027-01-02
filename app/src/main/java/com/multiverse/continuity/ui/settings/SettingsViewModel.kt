package com.multiverse.continuity.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.preferences.MultiverseThemePalette
import com.multiverse.continuity.data.repository.BackupRestoreMode
import com.multiverse.continuity.data.repository.CoWatchComparisonReport
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.RestoreDiffPreview
import com.multiverse.continuity.data.repository.RollingSnapshotSummary
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.sync.SyncScheduler
import com.multiverse.continuity.update.AppUpdater
import com.multiverse.continuity.update.InstallPromptOutcome
import com.multiverse.continuity.update.ReleaseUpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class AppUpdateUiState(
    val isCheckingRelease: Boolean = false,
    val isDownloadingApk: Boolean = false,
    val downloadProgressPercent: Int = 0,
    val latestRelease: ReleaseUpdateInfo? = null,
    val cachedReadyApkPath: String? = null,
    val updateStatusMessage: String? = null
)

data class SettingsUiState(
    val savedSettings: AppSettingsSnapshot = AppSettingsSnapshot(),
    val viewerProfiles: List<ViewerProfileEntity> = emptyList(),
    val rollingSnapshots: List<RollingSnapshotSummary> = emptyList(),
    val isSyncRunning: Boolean = false,
    val isVaultNetworkBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val appUpdate: AppUpdateUiState = AppUpdateUiState(),
    val coWatchReport: CoWatchComparisonReport? = null,
    val myCoWatchPairingCode: String? = null,
    val pendingRestoreDiff: RestoreDiffPreview? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsDataStore: AppSettingsDataStore,
    private val repository: MultiverseRepository,
    private val backupManager: WatchStateBackupManager
) : ViewModel() {

    private val isSyncRunning = MutableStateFlow(false)
    private val isVaultNetworkBusy = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val appUpdateState = MutableStateFlow(AppUpdateUiState())
    private val coWatchReport = MutableStateFlow<CoWatchComparisonReport?>(null)
    private val myCoWatchPairingCode = MutableStateFlow<String?>(null)
    private val pendingRestoreDiff = MutableStateFlow<RestoreDiffPreview?>(null)
    private val rollingSnapshots = MutableStateFlow<List<RollingSnapshotSummary>>(emptyList())

    private data class TransientAux(
        val coWatch: CoWatchComparisonReport?,
        val pairingCode: String?,
        val restoreDiff: RestoreDiffPreview?,
        val snapshots: List<RollingSnapshotSummary>,
        val vaultBusy: Boolean
    )

    private val auxFlow = combine(
        coWatchReport,
        myCoWatchPairingCode,
        pendingRestoreDiff,
        rollingSnapshots,
        isVaultNetworkBusy
    ) { report, code, diff, snaps, busy ->
        TransientAux(report, code, diff, snaps, busy)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(settingsDataStore.settingsFlow, repository.viewerProfilesFlow) { s, p -> s to p },
        isSyncRunning,
        feedbackMessage,
        appUpdateState,
        auxFlow
    ) { (settings, profiles), syncing, message, updateState, aux ->
        SettingsUiState(
            savedSettings = settings,
            viewerProfiles = profiles,
            rollingSnapshots = aux.snapshots,
            isSyncRunning = syncing,
            isVaultNetworkBusy = aux.vaultBusy,
            feedbackMessage = message,
            appUpdate = updateState,
            coWatchReport = aux.coWatch,
            myCoWatchPairingCode = aux.pairingCode,
            pendingRestoreDiff = aux.restoreDiff
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch {
            refreshLocalRollingSnapshots()
            val repoSlug = settingsDataStore.getSnapshot().githubUpdateRepo
            checkForAppUpdate(repoSlug, silentIfNoReleaseYet = true)
        }
    }

    fun refreshLocalRollingSnapshots() {
        viewModelScope.launch {
            rollingSnapshots.value = backupManager.listLocalRollingSnapshots()
        }
    }

    fun saveSettings(
        tmdbToken: String,
        geminiKey: String,
        manifestUrl: String,
        githubRepo: String,
        traktToken: String = ""
    ) {
        viewModelScope.launch {
            settingsDataStore.updateCredentials(
                tmdbReadAccessToken = tmdbToken,
                geminiApiKey = geminiKey,
                remoteManifestUrl = manifestUrl,
                githubUpdateRepo = githubRepo,
                traktAccessToken = traktToken
            )
            feedbackMessage.value = "Settings saved."
        }
    }

    fun setTraktAutoScrobbleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setTraktAutoScrobbleEnabled(enabled)
        }
    }

    fun savePrivateGistConfig(gistToken: String, gistId: String) {
        viewModelScope.launch {
            settingsDataStore.updatePrivateGistConfig(gistToken, gistId)
            feedbackMessage.value = "Saved Private GitHub Gist credentials."
        }
    }

    fun pushToPrivateGistNow(gistTokenDraft: String, gistIdDraft: String) {
        if (isVaultNetworkBusy.value) return
        viewModelScope.launch {
            isVaultNetworkBusy.value = true
            val res = backupManager.pushVaultToPrivateGist(gistTokenDraft, gistIdDraft)
            feedbackMessage.value = res.fold(
                onSuccess = { id -> "Synced watch vault to Private GitHub Gist ($id)!" },
                onFailure = { err -> "Gist push failed: ${err.localizedMessage}" }
            )
            isVaultNetworkBusy.value = false
        }
    }

    fun pullFromPrivateGistNow(gistTokenDraft: String, gistIdDraft: String) {
        if (isVaultNetworkBusy.value) return
        viewModelScope.launch {
            isVaultNetworkBusy.value = true
            val res = backupManager.pullVaultDiffFromPrivateGist(gistTokenDraft, gistIdDraft)
            res.fold(
                onSuccess = { preview -> pendingRestoreDiff.value = preview },
                onFailure = { err -> feedbackMessage.value = "Gist pull failed: ${err.localizedMessage}" }
            )
            isVaultNetworkBusy.value = false
        }
    }

    fun updateEncryptedVaultSyncConfig(passphrase: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateEncryptedVaultSyncConfig(passphrase, enabled)
            feedbackMessage.value = if (enabled) {
                "AES-256-GCM End-to-End Encrypted Delta Sync enabled."
            } else {
                "Encrypted Delta Sync disabled (standard JSON vault mode)."
            }
        }
    }

    fun copyEncryptedDeltaTokenToClipboard(passphraseDraft: String, onTokenReady: (String) -> Unit) {
        viewModelScope.launch {
            if (passphraseDraft.trim().length >= 4) {
                settingsDataStore.updateEncryptedVaultSyncConfig(
                    passphrase = passphraseDraft,
                    enabled = settingsDataStore.getSnapshot().encryptedVaultSyncEnabled
                )
            }
            backupManager.buildEncryptedDeltaToken(passphraseDraft).fold(
                onSuccess = { token ->
                    onTokenReady(token)
                    feedbackMessage.value = "Copied AES-256-GCM encrypted MCTENC1 delta packet to clipboard!"
                },
                onFailure = { err ->
                    feedbackMessage.value = "Encrypt failed: ${err.localizedMessage}"
                }
            )
        }
    }

    fun importEncryptedDeltaTokenNow(rawEncryptedPacket: String, passphraseDraft: String) {
        viewModelScope.launch {
            isVaultNetworkBusy.value = true
            backupManager.importEncryptedDeltaToken(rawEncryptedPacket, passphraseDraft).fold(
                onSuccess = { summary ->
                    feedbackMessage.value =
                        "Decrypted & merged ${summary.incomingDeltaCount} delta records from ${summary.sourceDeviceLabel} (+${summary.newlyWatchedCount} watched, +${summary.episodeAdvancesCount} episode advances)!"
                },
                onFailure = { err ->
                    feedbackMessage.value = "Delta decrypt failed: ${err.localizedMessage}"
                }
            )
            isVaultNetworkBusy.value = false
        }
    }

    fun exportMasterVaultArchive(destinationUri: Uri, passphraseDraft: String) {
        viewModelScope.launch {
            if (passphraseDraft.trim().length >= 4) {
                settingsDataStore.updateEncryptedVaultSyncConfig(
                    passphrase = passphraseDraft.trim(),
                    enabled = settingsDataStore.getSnapshot().encryptedVaultSyncEnabled
                )
            }
            backupManager.exportMasterVaultToUri(destinationUri, passphraseDraft).fold(
                onSuccess = { (profileCount, isEncrypted) ->
                    feedbackMessage.value = if (isEncrypted) {
                        "Exported AES-256-GCM Encrypted .mctvault Master Archive ($profileCount household profile(s) + .mctpack cuts + journals)!"
                    } else {
                        "Exported .mctvault Master Archive ($profileCount household profile(s) + .mctpack cuts + journals)!"
                    }
                },
                onFailure = { err ->
                    feedbackMessage.value = "Master Vault export failed: ${err.localizedMessage}"
                }
            )
        }
    }

    fun importMasterVaultArchive(sourceUri: Uri, passphraseDraft: String) {
        viewModelScope.launch {
            isVaultNetworkBusy.value = true
            backupManager.importMasterVaultFromUri(sourceUri, passphraseDraft).fold(
                onSuccess = { summary ->
                    refreshLocalRollingSnapshots()
                    val encLabel = if (summary.wasEncrypted) "Decrypted & restored" else "Restored"
                    feedbackMessage.value =
                        "$encLabel .mctvault Master Archive (${summary.restoredProfilesCount} profile(s), ${summary.activeWatchStatesCount} active logs, ${summary.watchlistsCount} watchlists)!"
                },
                onFailure = { err ->
                    feedbackMessage.value = "Master Vault restore failed: ${err.localizedMessage}"
                }
            )
            isVaultNetworkBusy.value = false
        }
    }

    fun setThemePreferences(palette: MultiverseThemePalette, pureAmoledBlack: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setThemePreferences(palette, pureAmoledBlack)
        }
    }

    fun setHighContrastAccessibility(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setHighContrastAccessibility(enabled)
        }
    }

    fun setOnDeviceGeminiNanoEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setOnDeviceGeminiNanoEnabled(enabled)
            feedbackMessage.value = if (enabled) {
                "⚡ On-Device Gemini Nano (Zero-Key Local AI) enabled."
            } else {
                "On-Device Gemini Nano disabled."
            }
        }
    }

    fun setAgslCosmicShadersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAgslCosmicShadersEnabled(enabled)
        }
    }

    fun setSwipeActionsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setSwipeActionsEnabled(enabled)
        }
    }

    fun setKidSafeFamilyMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setKidSafeFamilyMode(enabled)
        }
    }

    fun setSpoilerShieldLevel(level: com.multiverse.continuity.data.preferences.SpoilerShieldLevel) {
        viewModelScope.launch {
            settingsDataStore.setSpoilerShieldLevel(level)
        }
    }

    fun switchOrCreateProfile(
        profileId: String,
        displayName: String,
        badge: String = "616",
        cloneCurrentWatchState: Boolean = false
    ) {
        viewModelScope.launch {
            val res = backupManager.switchOrCreateViewerProfile(
                targetProfileId = profileId,
                targetDisplayName = displayName,
                avatarBadge = badge,
                cloneCurrentWatchState = cloneCurrentWatchState
            )
            feedbackMessage.value = res.fold(
                onSuccess = { watchedCount ->
                    "Active profile: [$badge] $displayName ($watchedCount watched blocks)."
                },
                onFailure = { err -> "Profile switch failed: ${err.localizedMessage}" }
            )
        }
    }

    fun renameProfile(profileId: String, newDisplayName: String, newBadge: String) {
        viewModelScope.launch {
            val res = backupManager.renameViewerProfile(profileId, newDisplayName, newBadge)
            feedbackMessage.value = res.fold(
                onSuccess = { "Updated profile [$newBadge] $newDisplayName." },
                onFailure = { err -> "Profile update failed: ${err.localizedMessage}" }
            )
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val res = backupManager.deleteViewerProfile(profileId)
            feedbackMessage.value = res.fold(
                onSuccess = { "Removed viewer profile." },
                onFailure = { err -> err.localizedMessage ?: "Cannot delete active profile." }
            )
        }
    }

    fun bindRollingBackupFolder(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            settingsDataStore.setAutoRollingBackupFolderUri(treeUri.toString())
            val snap = backupManager.writeRollingBackupSnapshot()
            refreshLocalRollingSnapshots()
            feedbackMessage.value = snap.getOrDefault("Bound auto-backup folder and saved initial snapshot.")
        }
    }

    fun runRollingBackupNow() {
        viewModelScope.launch {
            val res = backupManager.writeRollingBackupSnapshot()
            refreshLocalRollingSnapshots()
            feedbackMessage.value = res.fold(
                onSuccess = { it },
                onFailure = { err -> "Rolling snapshot failed: ${err.localizedMessage}" }
            )
        }
    }

    fun previewRestoreLocalRollingSnapshot(fileName: String) {
        viewModelScope.launch {
            val res = backupManager.previewImportDiffFromLocalSnapshot(fileName)
            res.fold(
                onSuccess = { preview -> pendingRestoreDiff.value = preview },
                onFailure = { err -> feedbackMessage.value = "Snapshot read failed: ${err.localizedMessage}" }
            )
        }
    }

    fun pullLatestFromBoundFolderNow() {
        viewModelScope.launch {
            val res = backupManager.pullLatestDiffFromBoundFolder()
            res.fold(
                onSuccess = { preview -> pendingRestoreDiff.value = preview },
                onFailure = { err -> feedbackMessage.value = "Folder pull failed: ${err.localizedMessage}" }
            )
        }
    }

    fun syncToTraktNow(traktTokenDraft: String) {
        if (isVaultNetworkBusy.value) return
        viewModelScope.launch {
            isVaultNetworkBusy.value = true
            if (traktTokenDraft.isNotBlank()) {
                val cur = settingsDataStore.getSnapshot()
                settingsDataStore.updateCredentials(
                    tmdbReadAccessToken = cur.tmdbReadAccessToken,
                    geminiApiKey = cur.geminiApiKey,
                    remoteManifestUrl = cur.remoteManifestUrl,
                    githubUpdateRepo = cur.githubUpdateRepo,
                    traktAccessToken = traktTokenDraft
                )
            }
            val res = backupManager.syncWatchedHistoryToTrakt(traktTokenDraft)
            feedbackMessage.value = res.fold(
                onSuccess = { summary ->
                    "Synced ${summary.moviesSynced} Marvel films & ${summary.episodesSynced} TV episodes to Trakt.tv!"
                },
                onFailure = { err -> "Trakt sync error: ${err.localizedMessage}" }
            )
            isVaultNetworkBusy.value = false
        }
    }

    fun generateMyCoWatchCode() {
        viewModelScope.launch {
            myCoWatchPairingCode.value = backupManager.buildMyCoWatchPairingCode()
        }
    }

    fun comparePartnerPairingCode(code: String) {
        viewModelScope.launch {
            val res = backupManager.compareCoWatcherFromCode(code)
            res.fold(
                onSuccess = { report ->
                    coWatchReport.value = report
                    feedbackMessage.value =
                        "Instant Co-Watch Match: ${report.compatibilityPercent}% overlap (${report.bothWatchedCount} watched together)!"
                },
                onFailure = { err ->
                    feedbackMessage.value = "Invalid Co-Watch code: ${err.localizedMessage}"
                }
            )
        }
    }

    fun previewRestoreWatchLogs(sourceUri: Uri) {
        viewModelScope.launch {
            val res = backupManager.previewImportDiffFromUri(sourceUri)
            res.fold(
                onSuccess = { preview -> pendingRestoreDiff.value = preview },
                onFailure = { err -> feedbackMessage.value = "Could not preview backup: ${err.localizedMessage}" }
            )
        }
    }

    fun cancelPendingRestore() {
        pendingRestoreDiff.value = null
    }

    fun confirmRestoreWatchLogs(mode: BackupRestoreMode) {
        val diff = pendingRestoreDiff.value ?: return
        pendingRestoreDiff.value = null
        viewModelScope.launch {
            val outcome = backupManager.applyRestorePreview(diff, mode)
            refreshLocalRollingSnapshots()
            feedbackMessage.value = outcome.fold(
                onSuccess = { count ->
                    "Restored $count records from ${diff.sourceLabel} via ${mode.displayName}."
                },
                onFailure = { err -> "Restore failed: ${err.localizedMessage}" }
            )
        }
    }

    fun checkForAppUpdate(
        githubRepoDraft: String,
        silentIfNoReleaseYet: Boolean = false
    ) {
        if (appUpdateState.value.isCheckingRelease || appUpdateState.value.isDownloadingApk) return
        viewModelScope.launch {
            appUpdateState.value = appUpdateState.value.copy(
                isCheckingRelease = true,
                updateStatusMessage = "Checking GitHub Releases..."
            )
            val currentSettings = settingsDataStore.getSnapshot()
            if (githubRepoDraft.isNotBlank() && githubRepoDraft.trim() != currentSettings.githubUpdateRepo) {
                settingsDataStore.updateCredentials(
                    tmdbReadAccessToken = currentSettings.tmdbReadAccessToken,
                    geminiApiKey = currentSettings.geminiApiKey,
                    remoteManifestUrl = currentSettings.remoteManifestUrl,
                    githubUpdateRepo = githubRepoDraft
                )
            }

            val result = AppUpdater.checkLatestRelease(
                repoSlug = githubRepoDraft.ifBlank { AppUpdater.DEFAULT_GITHUB_REPO },
                currentVersion = BuildConfig.VERSION_NAME
            )
            result.fold(
                onSuccess = { info ->
                    val msg = when {
                        info.isNewer && info.apkDownloadUrl.isNotBlank() ->
                            "New update ${info.tagName} is ready to download and install!"
                        info.isNewer ->
                            "Release ${info.tagName} found on GitHub (no .apk asset attached yet)."
                        else ->
                            "You're on the latest version (v${BuildConfig.VERSION_NAME} • Latest release: ${info.tagName})."
                    }
                    appUpdateState.value = appUpdateState.value.copy(
                        isCheckingRelease = false,
                        latestRelease = info,
                        updateStatusMessage = msg
                    )
                },
                onFailure = { err ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isCheckingRelease = false,
                        updateStatusMessage = if (silentIfNoReleaseYet) {
                            "Installed v${BuildConfig.VERSION_NAME} • Tap Check for Update anytime."
                        } else {
                            err.localizedMessage ?: "Unable to check GitHub Releases."
                        }
                    )
                }
            )
        }
    }

    fun downloadAndInstallLatestApk() {
        val release = appUpdateState.value.latestRelease ?: return
        if (appUpdateState.value.isDownloadingApk) return
        if (release.apkDownloadUrl.isBlank()) {
            feedbackMessage.value = "Release ${release.tagName} has no .apk asset attached."
            return
        }

        viewModelScope.launch {
            appUpdateState.value = appUpdateState.value.copy(
                isDownloadingApk = true,
                downloadProgressPercent = 0,
                updateStatusMessage = "Downloading ${release.tagName} APK..."
            )
            val result = AppUpdater.downloadApkToCache(
                context = appContext,
                downloadUrl = release.apkDownloadUrl,
                onProgress = { pct ->
                    appUpdateState.value = appUpdateState.value.copy(
                        downloadProgressPercent = pct
                    )
                }
            )
            result.fold(
                onSuccess = { apkFile ->
                    val outcome = AppUpdater.promptInstallApk(appContext, apkFile)
                    val postMsg = when (outcome) {
                        InstallPromptOutcome.LAUNCHED_INSTALLER ->
                            "Launching Android package installer for ${release.tagName}..."
                        InstallPromptOutcome.REQUESTED_UNKNOWN_SOURCES_PERMISSION ->
                            "Grant 'Allow from this source', then tap 'Install Downloaded APK' below."
                    }
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloadingApk = false,
                        downloadProgressPercent = 100,
                        cachedReadyApkPath = apkFile.absolutePath,
                        updateStatusMessage = postMsg
                    )
                },
                onFailure = { err ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloadingApk = false,
                        updateStatusMessage = "Download failed: ${err.localizedMessage}"
                    )
                }
            )
        }
    }

    fun installCachedApk() {
        val path = appUpdateState.value.cachedReadyApkPath ?: return
        val file = File(path)
        if (!file.exists()) {
            feedbackMessage.value = "Cached APK expired; tap Download & Install Update again."
            appUpdateState.value = appUpdateState.value.copy(cachedReadyApkPath = null)
            return
        }
        val outcome = AppUpdater.promptInstallApk(appContext, file)
        if (outcome == InstallPromptOutcome.REQUESTED_UNKNOWN_SOURCES_PERMISSION) {
            feedbackMessage.value = "Please enable 'Install unknown apps' for Multiverse Continuity Tracker first."
        }
    }

    fun downloadAndBeamWatchApk() {
        val release = appUpdateState.value.latestRelease
        val watchUrl = release?.watchApkDownloadUrl.orEmpty()
        if (watchUrl.isBlank()) {
            feedbackMessage.value = "Tap Check Update first so the Pixel Watch 4 APK asset is located."
            return
        }
        if (appUpdateState.value.isDownloadingApk) return

        viewModelScope.launch {
            appUpdateState.value = appUpdateState.value.copy(
                isDownloadingApk = true,
                downloadProgressPercent = 0,
                updateStatusMessage = "Downloading Pixel Watch 4 APK (${release?.tagName})..."
            )
            val result = AppUpdater.downloadApkToCache(
                context = appContext,
                downloadUrl = watchUrl,
                targetFilename = AppUpdater.TARGET_WATCH_APK_FILENAME,
                onProgress = { pct ->
                    appUpdateState.value = appUpdateState.value.copy(downloadProgressPercent = pct)
                }
            )
            result.fold(
                onSuccess = { watchApk ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloadingApk = false,
                        downloadProgressPercent = 100,
                        updateStatusMessage = "Sharing Pixel Watch 4 APK to Wear Installer 2 / Files..."
                    )
                    AppUpdater.shareWatchApkToInstaller(appContext, watchApk)
                },
                onFailure = { err ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloadingApk = false,
                        updateStatusMessage = "Watch APK download failed: ${err.localizedMessage}"
                    )
                }
            )
        }
    }

    fun setPremiereAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPremiereAlertsEnabled(enabled)
        }
    }

    fun setTmdbDateShiftAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setTmdbDateShiftAlertsEnabled(enabled)
        }
    }

    fun setWeeklyMarathonReminders(enabled: Boolean, preferredDayName: String? = null) {
        viewModelScope.launch {
            settingsDataStore.setWeeklyMarathonReminders(enabled, preferredDayName)
        }
    }

    fun setWatchTheaterHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setWatchTheaterHapticsEnabled(enabled)
            com.multiverse.continuity.wear.WearSyncBridge.pushSnapshotToWatch(appContext)
        }
    }

    fun setQuietHoursPreferences(
        enabled: Boolean,
        startHour: Int = 22,
        endHour: Int = 8
    ) {
        viewModelScope.launch {
            settingsDataStore.setQuietHoursPreferences(enabled, startHour, endHour)
        }
    }

    fun triggerSyncNow(
        tmdbTokenDraft: String,
        geminiKeyDraft: String,
        manifestUrlDraft: String,
        githubRepoDraft: String
    ) {
        if (isSyncRunning.value) return
        viewModelScope.launch {
            isSyncRunning.value = true
            settingsDataStore.updateCredentials(
                tmdbReadAccessToken = tmdbTokenDraft,
                geminiApiKey = geminiKeyDraft,
                remoteManifestUrl = manifestUrlDraft,
                githubUpdateRepo = githubRepoDraft
            )
            SyncScheduler.enqueueImmediateSync(appContext)
            val result = repository.runFullSync()
            feedbackMessage.value = result.fold(
                onSuccess = { it.summaryMessage },
                onFailure = { "Sync error: ${it.localizedMessage ?: "Unknown network failure"}" }
            )
            isSyncRunning.value = false
        }
    }

    fun exportWatchLogs(destinationUri: Uri) {
        viewModelScope.launch {
            val outcome = backupManager.exportToUri(destinationUri)
            feedbackMessage.value = outcome.fold(
                onSuccess = { count -> "Exported $count personal watch-log entries to JSON." },
                onFailure = { err -> "Export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun importWatchLogs(sourceUri: Uri) {
        previewRestoreWatchLogs(sourceUri)
    }

    fun shareCloudVaultBackup() {
        viewModelScope.launch {
            val outcome = backupManager.shareCloudBackupViaSheet()
            feedbackMessage.value = outcome.fold(
                onSuccess = { count -> "Prepared Cloud Vault JSON ($count entries) for Google Drive / Share." },
                onFailure = { err -> "Cloud Vault share failed: ${err.localizedMessage}" }
            )
        }
    }

    fun comparePartnerWatchLog(sourceUri: Uri) {
        viewModelScope.launch {
            val outcome = backupManager.compareCoWatcherFromUri(sourceUri)
            outcome.fold(
                onSuccess = { report ->
                    coWatchReport.value = report
                    feedbackMessage.value =
                        "Co-Watch match ready: ${report.compatibilityPercent}% overlap (${report.bothWatchedCount} watched together)."
                },
                onFailure = { err ->
                    feedbackMessage.value = "Co-Watch comparison failed: ${err.localizedMessage}"
                }
            )
        }
    }

    fun clearCoWatchReport() {
        coWatchReport.value = null
    }

    fun importExternalWatchCsv(sourceUri: Uri) {
        viewModelScope.launch {
            val outcome = backupManager.importExternalCsvFromUri(sourceUri)
            feedbackMessage.value = outcome.fold(
                onSuccess = { r ->
                    "Imported ${r.matchedMarvelCount} Marvel titles (${r.ratingsAppliedCount} ratings) from ${r.sourceFormatDetected}."
                },
                onFailure = { err ->
                    "CSV import failed: ${err.localizedMessage}"
                }
            )
        }
    }

    fun shareLetterboxdExportCsv() {
        viewModelScope.launch {
            val outcome = backupManager.shareLetterboxdExportCsv()
            feedbackMessage.value = outcome.fold(
                onSuccess = { rows ->
                    "Prepared Letterboxd-ready diary CSV ($rows watched & rewatch rows) for letterboxd.com/import."
                },
                onFailure = { err -> "Letterboxd CSV export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun shareCsvWatchReport() {
        viewModelScope.launch {
            val outcome = backupManager.shareFormattedWatchReport(asMarkdown = false)
            feedbackMessage.value = outcome.fold(
                onSuccess = { watched -> "Prepared CSV spreadsheet ($watched watched blocks) for Sheets / Drive." },
                onFailure = { err -> "CSV export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun shareMarkdownWatchReport() {
        viewModelScope.launch {
            val outcome = backupManager.shareFormattedWatchReport(asMarkdown = true)
            feedbackMessage.value = outcome.fold(
                onSuccess = { watched -> "Prepared Markdown continuity & rankings report ($watched watched blocks)." },
                onFailure = { err -> "Markdown export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    class Factory(
        private val appContext: Context,
        private val settingsDataStore: AppSettingsDataStore,
        private val repository: MultiverseRepository,
        private val backupManager: WatchStateBackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                appContext = appContext,
                settingsDataStore = settingsDataStore,
                repository = repository,
                backupManager = backupManager
            ) as T
        }
    }
}
