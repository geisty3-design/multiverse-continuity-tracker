package com.multiverse.continuity.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.repository.CoWatchComparisonReport
import com.multiverse.continuity.data.repository.MultiverseRepository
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
    val isSyncRunning: Boolean = false,
    val feedbackMessage: String? = null,
    val appUpdate: AppUpdateUiState = AppUpdateUiState(),
    val coWatchReport: CoWatchComparisonReport? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsDataStore: AppSettingsDataStore,
    private val repository: MultiverseRepository,
    private val backupManager: WatchStateBackupManager
) : ViewModel() {

    private val isSyncRunning = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val appUpdateState = MutableStateFlow(AppUpdateUiState())
    private val coWatchReport = MutableStateFlow<CoWatchComparisonReport?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsDataStore.settingsFlow,
        isSyncRunning,
        feedbackMessage,
        appUpdateState,
        coWatchReport
    ) { settings, syncing, message, updateState, report ->
        SettingsUiState(
            savedSettings = settings,
            isSyncRunning = syncing,
            feedbackMessage = message,
            appUpdate = updateState,
            coWatchReport = report
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch {
            val repoSlug = settingsDataStore.getSnapshot().githubUpdateRepo
            checkForAppUpdate(repoSlug, silentIfNoReleaseYet = true)
        }
    }

    fun saveSettings(
        tmdbToken: String,
        geminiKey: String,
        manifestUrl: String,
        githubRepo: String
    ) {
        viewModelScope.launch {
            settingsDataStore.updateCredentials(
                tmdbReadAccessToken = tmdbToken,
                geminiApiKey = geminiKey,
                remoteManifestUrl = manifestUrl,
                githubUpdateRepo = githubRepo
            )
            feedbackMessage.value = "Settings saved."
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
        viewModelScope.launch {
            val outcome = backupManager.importFromUri(sourceUri)
            feedbackMessage.value = outcome.fold(
                onSuccess = { count -> "Imported $count personal watch-log entries from JSON." },
                onFailure = { err -> "Import failed: ${err.localizedMessage}" }
            )
        }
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
