package com.multiverse.continuity.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.sync.SyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val savedSettings: AppSettingsSnapshot = AppSettingsSnapshot(),
    val isSyncRunning: Boolean = false,
    val feedbackMessage: String? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsDataStore: AppSettingsDataStore,
    private val repository: MultiverseRepository,
    private val backupManager: WatchStateBackupManager
) : ViewModel() {

    private val isSyncRunning = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsDataStore.settingsFlow,
        isSyncRunning,
        feedbackMessage
    ) { settings, syncing, message ->
        SettingsUiState(
            savedSettings = settings,
            isSyncRunning = syncing,
            feedbackMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun saveSettings(
        tmdbToken: String,
        geminiKey: String,
        manifestUrl: String
    ) {
        viewModelScope.launch {
            settingsDataStore.updateCredentials(
                tmdbReadAccessToken = tmdbToken,
                geminiApiKey = geminiKey,
                remoteManifestUrl = manifestUrl
            )
            feedbackMessage.value = "API keys and manifest preferences saved."
        }
    }

    fun triggerSyncNow(
        tmdbTokenDraft: String,
        geminiKeyDraft: String,
        manifestUrlDraft: String
    ) {
        if (isSyncRunning.value) return
        viewModelScope.launch {
            isSyncRunning.value = true
            settingsDataStore.updateCredentials(
                tmdbReadAccessToken = tmdbTokenDraft,
                geminiApiKey = geminiKeyDraft,
                remoteManifestUrl = manifestUrlDraft
            )
            // Schedule background WorkManager job and run foreground sync for instant UI feedback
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
