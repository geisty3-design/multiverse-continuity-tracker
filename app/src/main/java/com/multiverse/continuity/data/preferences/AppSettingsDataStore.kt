package com.multiverse.continuity.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "multiverse_tracker_settings"
)

data class AppSettingsSnapshot(
    val tmdbReadAccessToken: String = "",
    val geminiApiKey: String = "",
    val remoteManifestUrl: String = "",
    val githubUpdateRepo: String = DEFAULT_GITHUB_REPO,
    val includeExpandedLegacyLayer: Boolean = true,
    val premiereAlertsEnabled: Boolean = true,
    val lastSyncEpochMs: Long? = null,
    val lastSyncSummary: String = "Bundled seed catalog ready",
    val appliedSeedVersion: Int = 0
) {
    companion object {
        const val DEFAULT_GITHUB_REPO = "geisty3-design/multiverse-continuity-tracker"
    }
}

class AppSettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<AppSettingsSnapshot> = context.dataStore.data.map { prefs ->
        AppSettingsSnapshot(
            tmdbReadAccessToken = prefs[KEY_TMDB_BEARER_TOKEN].orEmpty(),
            geminiApiKey = prefs[KEY_GEMINI_API_KEY].orEmpty(),
            remoteManifestUrl = prefs[KEY_REMOTE_MANIFEST_URL].orEmpty(),
            githubUpdateRepo = prefs[KEY_GITHUB_UPDATE_REPO]
                ?.takeIf { it.isNotBlank() }
                ?: AppSettingsSnapshot.DEFAULT_GITHUB_REPO,
            includeExpandedLegacyLayer = prefs[KEY_INCLUDE_EXPANDED_LEGACY] ?: true,
            premiereAlertsEnabled = prefs[KEY_PREMIERE_ALERTS_ENABLED] ?: true,
            lastSyncEpochMs = prefs[KEY_LAST_SYNC_EPOCH_MS],
            lastSyncSummary = prefs[KEY_LAST_SYNC_SUMMARY] ?: "Bundled seed catalog ready",
            appliedSeedVersion = prefs[KEY_APPLIED_SEED_VERSION] ?: 0
        )
    }

    suspend fun getSnapshot(): AppSettingsSnapshot = settingsFlow.first()

    suspend fun updateCredentials(
        tmdbReadAccessToken: String,
        geminiApiKey: String,
        remoteManifestUrl: String,
        githubUpdateRepo: String = AppSettingsSnapshot.DEFAULT_GITHUB_REPO
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TMDB_BEARER_TOKEN] = tmdbReadAccessToken.trim()
            prefs[KEY_GEMINI_API_KEY] = geminiApiKey.trim()
            prefs[KEY_REMOTE_MANIFEST_URL] = remoteManifestUrl.trim()
            prefs[KEY_GITHUB_UPDATE_REPO] = githubUpdateRepo.trim()
                .ifBlank { AppSettingsSnapshot.DEFAULT_GITHUB_REPO }
        }
    }

    suspend fun setIncludeExpandedLegacyLayer(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_INCLUDE_EXPANDED_LEGACY] = enabled
        }
    }

    suspend fun setPremiereAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PREMIERE_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun recordSyncOutcome(epochMs: Long, summary: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC_EPOCH_MS] = epochMs
            prefs[KEY_LAST_SYNC_SUMMARY] = summary
        }
    }

    suspend fun recordAppliedSeedVersion(version: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APPLIED_SEED_VERSION] = version
        }
    }

    companion object {
        private val KEY_TMDB_BEARER_TOKEN = stringPreferencesKey("tmdb_bearer_token")
        private val KEY_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        private val KEY_REMOTE_MANIFEST_URL = stringPreferencesKey("remote_manifest_url")
        private val KEY_GITHUB_UPDATE_REPO = stringPreferencesKey("github_update_repo")
        private val KEY_INCLUDE_EXPANDED_LEGACY = booleanPreferencesKey("include_expanded_legacy_layer")
        private val KEY_PREMIERE_ALERTS_ENABLED = booleanPreferencesKey("premiere_alerts_enabled")
        private val KEY_LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        private val KEY_LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")
        private val KEY_APPLIED_SEED_VERSION = intPreferencesKey("applied_seed_version")
    }
}
