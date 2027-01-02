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

enum class MultiverseThemePalette(
    val displayName: String,
    val previewPrimaryHex: Int,
    val previewSecondaryHex: Int
) {
    DISNEY_PLUS_NAVY("Disney+ Midnight Navy", 0xFF22D3EE.toInt(), 0xFFF9F9F9.toInt()),
    DYNAMIC("Dynamic Material You", 0xFF34D399.toInt(), 0xFFA78BFA.toInt()),
    EARTH_616_CRIMSON("Earth-616 Crimson & Gold", 0xFFF87171.toInt(), 0xFFFBBF24.toInt()),
    TVA_AMBER("TVA Sacred Amber", 0xFFFB923C.toInt(), 0xFF5EEAD4.toInt()),
    SPIDER_VERSE_NEON("Spider-Verse Glitch Neon", 0xFFF472B6.toInt(), 0xFF22D3EE.toInt()),
    XMEN_97_RETRO("X-Men '97 Blue & Gold", 0xFFFACC15.toInt(), 0xFF60A5FA.toInt()),
    WAKANDA_VIBRANIUM("Wakanda Vibranium Violet", 0xFFC084FC.toInt(), 0xFFFBBF24.toInt()),
    DOOM_LATVERIA("Doom Latverian Emerald", 0xFF4ADE80.toInt(), 0xFFCBD5E1.toInt())
}

enum class SpoilerShieldLevel(
    val shortLabel: String,
    val description: String
) {
    STRICT_FIRST_WATCH(
        shortLabel = "Strict First-Watch",
        description = "Shields unwatched episode synopses, surprise multiverse cameos, stinger payoffs, and future Codex chapters."
    ),
    SYNOPSIS_SAFE(
        shortLabel = "Synopsis Safe",
        description = "Shows episode & premise synopses openly while still shielding surprise cameos, stinger twists, and late-arc fates."
    ),
    REWATCHER_OPEN(
        shortLabel = "Rewatcher Open",
        description = "Unlocks all synopses, multiverse cameos, stinger payoffs, and full Codex lore immediately for veteran rewatchers."
    );

    fun shouldRevealEpisodeSynopsis(isEpisodeWatched: Boolean): Boolean =
        isEpisodeWatched || this != STRICT_FIRST_WATCH

    fun shouldRevealTwistOrCameo(isEntryWatched: Boolean): Boolean =
        isEntryWatched || this == REWATCHER_OPEN
}

data class AppSettingsSnapshot(
    val tmdbReadAccessToken: String = "",
    val geminiApiKey: String = "",
    val remoteManifestUrl: String = "",
    val githubUpdateRepo: String = DEFAULT_GITHUB_REPO,
    val includeExpandedLegacyLayer: Boolean = true,
    val premiereAlertsEnabled: Boolean = true,
    val tmdbDateShiftAlertsEnabled: Boolean = true,
    val weeklyMarathonRemindersEnabled: Boolean = false,
    val preferredMarathonDayName: String = "FRIDAY",
    val watchTheaterHapticsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 8,
    val ticketStubMemoriesJson: String = "",
    val lastSyncEpochMs: Long? = null,
    val lastSyncSummary: String = "Bundled seed catalog ready",
    val appliedSeedVersion: Int = 0,
    val expandedOrganizationsCsv: String = "",
    val lastTimelineAnchorId: String = "",
    val swipeActionsEnabled: Boolean = true,
    val kidSafeFamilyMode: Boolean = false,
    val spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    val spottedCreatorCameoIdsCsv: String = "",
    val activeViewerProfileId: String = "default",
    val activeViewerProfileName: String = "Primary Canon",
    val activeViewerProfileBadge: String = "616",
    val themePalette: MultiverseThemePalette = MultiverseThemePalette.DISNEY_PLUS_NAVY,
    val pureAmoledBlack: Boolean = false,
    val highContrastAccessibility: Boolean = false,
    val completedQuizIdsCsv: String = "",
    val bestAllTimeQuizStreak: Int = 0,
    val autoRollingBackupFolderUri: String = "",
    val lastAutoBackupEpochMs: Long? = null,
    val lastAutoBackupSummary: String = "Weekly rolling vault active (retains latest 5 snapshots)",
    val githubGistToken: String = "",
    val githubGistId: String = "",
    val traktAccessToken: String = "",
    val traktAutoScrobbleEnabled: Boolean = true,
    val customQuickViewPresetsJson: String = "",
    val snoozedQueueRulesJson: String = "",
    val onDeckTmdbIdsCsv: String = "",
    val eloRankingsJson: String = "",
    val tierOverridesJson: String = "",
    val fourPillarRatingsJson: String = "",
    val vaultEncryptionPassphrase: String = "",
    val encryptedVaultSyncEnabled: Boolean = false,
    val lastDeltaSyncEpochMs: Long = 0L,
    val widgetTonightsPickTmdbId: String = "",
    val widgetTonightsPickMaxMinutes: Int = 135,
    val liveWatcherContinuousVoiceLoop: Boolean = true,
    val disabledMultiverseBranchesCsv: String = "",
    val selectedAlternateCutsJson: String = "",
    val activeWatchPartyRoomJson: String = "",
    val readComicIssuesJson: String = "",
    val reviewJournalEntriesJson: String = "",
    val bookmarkedMomentsJson: String = "",
    val watchedCommentaryIdsCsv: String = "",
    val activeChronologyCutPackId: String = "",
    val customChronologyPacksJson: String = "",
    val onDeviceGeminiNanoEnabled: Boolean = true,
    val agslCosmicShadersEnabled: Boolean = true
) {
    val completedQuizIds: Set<String>
        get() = completedQuizIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val spottedCreatorCameoIds: Set<String>
        get() = spottedCreatorCameoIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val onDeckTmdbIds: List<String>
        get() = onDeckTmdbIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)

    fun isWithinQuietHours(hourOfDay24: Int): Boolean {
        if (!quietHoursEnabled) return false
        val h = ((hourOfDay24 % 24) + 24) % 24
        val start = quietHoursStartHour.coerceIn(0, 23)
        val end = quietHoursEndHour.coerceIn(0, 23)
        return if (start == end) {
            false
        } else if (start < end) {
            h in start until end
        } else {
            // Overnight window (e.g. 22:00 -> 08:00)
            h >= start || h < end
        }
    }

    companion object {
        const val DEFAULT_GITHUB_REPO = "geisty3-design/multiverse-continuity-tracker"
    }
}

class AppSettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<AppSettingsSnapshot> = context.dataStore.data.map { prefs ->
        val rawPalette = prefs[KEY_THEME_PALETTE] ?: MultiverseThemePalette.DISNEY_PLUS_NAVY.name
        val palette = runCatching { MultiverseThemePalette.valueOf(rawPalette) }
            .getOrDefault(MultiverseThemePalette.DISNEY_PLUS_NAVY)
        val rawShield = prefs[KEY_SPOILER_SHIELD_LEVEL] ?: SpoilerShieldLevel.STRICT_FIRST_WATCH.name
        val shieldLevel = runCatching { SpoilerShieldLevel.valueOf(rawShield) }
            .getOrDefault(SpoilerShieldLevel.STRICT_FIRST_WATCH)

        AppSettingsSnapshot(
            tmdbReadAccessToken = prefs[KEY_TMDB_BEARER_TOKEN].orEmpty(),
            geminiApiKey = prefs[KEY_GEMINI_API_KEY].orEmpty(),
            remoteManifestUrl = prefs[KEY_REMOTE_MANIFEST_URL].orEmpty(),
            githubUpdateRepo = prefs[KEY_GITHUB_UPDATE_REPO]
                ?.takeIf { it.isNotBlank() }
                ?: AppSettingsSnapshot.DEFAULT_GITHUB_REPO,
            includeExpandedLegacyLayer = prefs[KEY_INCLUDE_EXPANDED_LEGACY] ?: true,
            premiereAlertsEnabled = prefs[KEY_PREMIERE_ALERTS_ENABLED] ?: true,
            tmdbDateShiftAlertsEnabled = prefs[KEY_TMDB_DATE_SHIFT_ALERTS_ENABLED] ?: true,
            weeklyMarathonRemindersEnabled = prefs[KEY_WEEKLY_MARATHON_REMINDERS_ENABLED] ?: false,
            preferredMarathonDayName = prefs[KEY_PREFERRED_MARATHON_DAY]?.takeIf { it.isNotBlank() } ?: "FRIDAY",
            watchTheaterHapticsEnabled = prefs[KEY_WATCH_THEATER_HAPTICS_ENABLED] ?: true,
            quietHoursEnabled = prefs[KEY_QUIET_HOURS_ENABLED] ?: true,
            quietHoursStartHour = prefs[KEY_QUIET_HOURS_START_HOUR] ?: 22,
            quietHoursEndHour = prefs[KEY_QUIET_HOURS_END_HOUR] ?: 8,
            ticketStubMemoriesJson = prefs[KEY_TICKET_STUB_MEMORIES_JSON].orEmpty(),
            lastSyncEpochMs = prefs[KEY_LAST_SYNC_EPOCH_MS],
            lastSyncSummary = prefs[KEY_LAST_SYNC_SUMMARY] ?: "Bundled seed catalog ready",
            appliedSeedVersion = prefs[KEY_APPLIED_SEED_VERSION] ?: 0,
            expandedOrganizationsCsv = prefs[KEY_EXPANDED_ORGS_CSV].orEmpty(),
            lastTimelineAnchorId = prefs[KEY_LAST_TIMELINE_ANCHOR_ID].orEmpty(),
            swipeActionsEnabled = prefs[KEY_SWIPE_ACTIONS_ENABLED] ?: true,
            kidSafeFamilyMode = prefs[KEY_KID_SAFE_FAMILY_MODE] ?: false,
            spoilerShieldLevel = shieldLevel,
            spottedCreatorCameoIdsCsv = prefs[KEY_SPOTTED_CREATOR_CAMEO_IDS_CSV].orEmpty(),
            activeViewerProfileId = prefs[KEY_ACTIVE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: "default",
            activeViewerProfileName = prefs[KEY_ACTIVE_PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Primary Canon",
            activeViewerProfileBadge = prefs[KEY_ACTIVE_PROFILE_BADGE]?.takeIf { it.isNotBlank() } ?: "616",
            themePalette = palette,
            pureAmoledBlack = prefs[KEY_PURE_AMOLED_BLACK] ?: false,
            highContrastAccessibility = prefs[KEY_HIGH_CONTRAST_ACCESSIBILITY] ?: false,
            completedQuizIdsCsv = prefs[KEY_COMPLETED_QUIZ_IDS_CSV].orEmpty(),
            bestAllTimeQuizStreak = prefs[KEY_BEST_QUIZ_STREAK] ?: 0,
            autoRollingBackupFolderUri = prefs[KEY_AUTO_BACKUP_FOLDER_URI].orEmpty(),
            lastAutoBackupEpochMs = prefs[KEY_LAST_AUTO_BACKUP_EPOCH_MS],
            lastAutoBackupSummary = prefs[KEY_LAST_AUTO_BACKUP_SUMMARY]
                ?: "Weekly rolling vault active (retains latest 5 snapshots)",
            githubGistToken = prefs[KEY_GITHUB_GIST_TOKEN].orEmpty(),
            githubGistId = prefs[KEY_GITHUB_GIST_ID].orEmpty(),
            traktAccessToken = prefs[KEY_TRAKT_ACCESS_TOKEN].orEmpty(),
            traktAutoScrobbleEnabled = prefs[KEY_TRAKT_AUTO_SCROBBLE] ?: true,
            customQuickViewPresetsJson = prefs[KEY_CUSTOM_QUICK_VIEW_PRESETS_JSON].orEmpty(),
            snoozedQueueRulesJson = prefs[KEY_SNOOZED_QUEUE_RULES_JSON].orEmpty(),
            onDeckTmdbIdsCsv = prefs[KEY_ON_DECK_TMDB_IDS_CSV].orEmpty(),
            eloRankingsJson = prefs[KEY_ELO_RANKINGS_JSON].orEmpty(),
            tierOverridesJson = prefs[KEY_TIER_OVERRIDES_JSON].orEmpty(),
            fourPillarRatingsJson = prefs[KEY_FOUR_PILLAR_RATINGS_JSON].orEmpty(),
            vaultEncryptionPassphrase = prefs[KEY_VAULT_ENCRYPTION_PASSPHRASE].orEmpty(),
            encryptedVaultSyncEnabled = prefs[KEY_ENCRYPTED_VAULT_SYNC_ENABLED] ?: false,
            lastDeltaSyncEpochMs = prefs[KEY_LAST_DELTA_SYNC_EPOCH_MS] ?: 0L,
            widgetTonightsPickTmdbId = prefs[KEY_WIDGET_TONIGHTS_PICK_TMDB_ID].orEmpty(),
            widgetTonightsPickMaxMinutes = prefs[KEY_WIDGET_TONIGHTS_PICK_MAX_MINUTES] ?: 135,
            liveWatcherContinuousVoiceLoop = prefs[KEY_LIVE_WATCHER_CONTINUOUS_LOOP] ?: true,
            disabledMultiverseBranchesCsv = prefs[KEY_DISABLED_MULTIVERSE_BRANCHES_CSV].orEmpty(),
            selectedAlternateCutsJson = prefs[KEY_SELECTED_ALTERNATE_CUTS_JSON].orEmpty(),
            activeWatchPartyRoomJson = prefs[KEY_ACTIVE_WATCH_PARTY_ROOM_JSON].orEmpty(),
            readComicIssuesJson = prefs[KEY_READ_COMIC_ISSUES_JSON].orEmpty(),
            reviewJournalEntriesJson = prefs[KEY_REVIEW_JOURNAL_ENTRIES_JSON].orEmpty(),
            bookmarkedMomentsJson = prefs[KEY_BOOKMARKED_MOMENTS_JSON].orEmpty(),
            watchedCommentaryIdsCsv = prefs[KEY_WATCHED_COMMENTARY_IDS_CSV].orEmpty(),
            activeChronologyCutPackId = prefs[KEY_ACTIVE_CHRONOLOGY_CUT_PACK_ID].orEmpty(),
            customChronologyPacksJson = prefs[KEY_CUSTOM_CHRONOLOGY_PACKS_JSON].orEmpty(),
            onDeviceGeminiNanoEnabled = prefs[KEY_ON_DEVICE_GEMINI_NANO_ENABLED] ?: true,
            agslCosmicShadersEnabled = prefs[KEY_AGSL_COSMIC_SHADERS_ENABLED] ?: true
        )
    }

    suspend fun getSnapshot(): AppSettingsSnapshot = settingsFlow.first()

    suspend fun updateCredentials(
        tmdbReadAccessToken: String,
        geminiApiKey: String,
        remoteManifestUrl: String,
        githubUpdateRepo: String = AppSettingsSnapshot.DEFAULT_GITHUB_REPO,
        traktAccessToken: String? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TMDB_BEARER_TOKEN] = tmdbReadAccessToken.trim()
            prefs[KEY_GEMINI_API_KEY] = geminiApiKey.trim()
            prefs[KEY_REMOTE_MANIFEST_URL] = remoteManifestUrl.trim()
            prefs[KEY_GITHUB_UPDATE_REPO] = githubUpdateRepo.trim()
                .ifBlank { AppSettingsSnapshot.DEFAULT_GITHUB_REPO }
            if (traktAccessToken != null) {
                prefs[KEY_TRAKT_ACCESS_TOKEN] = traktAccessToken.trim()
            }
        }
    }

    suspend fun setTraktAutoScrobbleEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TRAKT_AUTO_SCROBBLE] = enabled
        }
    }

    suspend fun updatePrivateGistConfig(gistToken: String, gistId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GITHUB_GIST_TOKEN] = gistToken.trim()
            prefs[KEY_GITHUB_GIST_ID] = gistId.trim()
        }
    }

    suspend fun recordAutoBackupOutcome(epochMs: Long, summary: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_AUTO_BACKUP_EPOCH_MS] = epochMs
            prefs[KEY_LAST_AUTO_BACKUP_SUMMARY] = summary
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

    suspend fun setTmdbDateShiftAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TMDB_DATE_SHIFT_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setWeeklyMarathonReminders(enabled: Boolean, preferredDayName: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WEEKLY_MARATHON_REMINDERS_ENABLED] = enabled
            if (!preferredDayName.isNullOrBlank()) {
                prefs[KEY_PREFERRED_MARATHON_DAY] = preferredDayName.trim().uppercase()
            }
        }
    }

    suspend fun setWatchTheaterHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WATCH_THEATER_HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setQuietHoursPreferences(
        enabled: Boolean,
        startHour: Int = 22,
        endHour: Int = 8
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_QUIET_HOURS_ENABLED] = enabled
            prefs[KEY_QUIET_HOURS_START_HOUR] = startHour.coerceIn(0, 23)
            prefs[KEY_QUIET_HOURS_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setTicketStubMemoriesJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TICKET_STUB_MEMORIES_JSON] = json
        }
    }

    suspend fun setExpandedOrganizationsCsv(csv: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EXPANDED_ORGS_CSV] = csv
        }
    }

    suspend fun setLastTimelineAnchorId(tmdbId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_TIMELINE_ANCHOR_ID] = tmdbId
        }
    }

    suspend fun setSwipeActionsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SWIPE_ACTIONS_ENABLED] = enabled
        }
    }

    suspend fun setKidSafeFamilyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_KID_SAFE_FAMILY_MODE] = enabled
        }
    }

    suspend fun setActiveViewerProfile(profileId: String, displayName: String, badge: String = "616") {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_PROFILE_ID] = profileId
            prefs[KEY_ACTIVE_PROFILE_NAME] = displayName
            prefs[KEY_ACTIVE_PROFILE_BADGE] = badge.ifBlank { "616" }
        }
    }

    suspend fun setThemePreferences(palette: MultiverseThemePalette, pureAmoledBlack: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_PALETTE] = palette.name
            prefs[KEY_PURE_AMOLED_BLACK] = pureAmoledBlack
        }
    }

    suspend fun setHighContrastAccessibility(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HIGH_CONTRAST_ACCESSIBILITY] = enabled
        }
    }

    suspend fun recordQuizProgress(questionId: String, currentStreak: Int) {
        context.dataStore.edit { prefs ->
            val currentIds = prefs[KEY_COMPLETED_QUIZ_IDS_CSV].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (questionId.isNotBlank() && !questionId.startsWith("ai_")) {
                currentIds += questionId
                prefs[KEY_COMPLETED_QUIZ_IDS_CSV] = currentIds.joinToString(",")
            }
            val prevBest = prefs[KEY_BEST_QUIZ_STREAK] ?: 0
            if (currentStreak > prevBest) {
                prefs[KEY_BEST_QUIZ_STREAK] = currentStreak
            }
        }
    }

    suspend fun resetQuizBankHistory() {
        context.dataStore.edit { prefs ->
            prefs[KEY_COMPLETED_QUIZ_IDS_CSV] = ""
        }
    }

    suspend fun setAutoRollingBackupFolderUri(uriString: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_BACKUP_FOLDER_URI] = uriString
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

    suspend fun setCustomQuickViewPresetsJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_QUICK_VIEW_PRESETS_JSON] = json
        }
    }

    suspend fun setSnoozedQueueRulesJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SNOOZED_QUEUE_RULES_JSON] = json
        }
    }

    suspend fun setOnDeckTmdbIds(tmdbIds: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ON_DECK_TMDB_IDS_CSV] = tmdbIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(5)
                .joinToString(",")
        }
    }

    suspend fun setSpoilerShieldLevel(level: SpoilerShieldLevel) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SPOILER_SHIELD_LEVEL] = level.name
        }
    }

    suspend fun toggleSpottedCreatorCameo(cameoId: String) {
        val clean = cameoId.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_SPOTTED_CREATOR_CAMEO_IDS_CSV].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (clean in current) current.remove(clean) else current.add(clean)
            prefs[KEY_SPOTTED_CREATOR_CAMEO_IDS_CSV] = current.sorted().joinToString(",")
        }
    }

    suspend fun setEloRankingsJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ELO_RANKINGS_JSON] = rawJson
        }
    }

    suspend fun setTierOverridesJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TIER_OVERRIDES_JSON] = rawJson
        }
    }

    suspend fun setFourPillarRatingsJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FOUR_PILLAR_RATINGS_JSON] = rawJson
        }
    }

    suspend fun updateEncryptedVaultSyncConfig(passphrase: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_VAULT_ENCRYPTION_PASSPHRASE] = passphrase.trim()
            prefs[KEY_ENCRYPTED_VAULT_SYNC_ENABLED] = enabled
        }
    }

    suspend fun recordDeltaSyncEpoch(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_DELTA_SYNC_EPOCH_MS] = epochMs
        }
    }

    suspend fun setWidgetTonightsPick(tmdbId: String, maxMinutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WIDGET_TONIGHTS_PICK_TMDB_ID] = tmdbId.trim()
            prefs[KEY_WIDGET_TONIGHTS_PICK_MAX_MINUTES] = maxMinutes.coerceIn(25, 300)
        }
    }

    suspend fun setLiveWatcherContinuousVoiceLoop(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_WATCHER_CONTINUOUS_LOOP] = enabled
        }
    }

    suspend fun setDisabledMultiverseBranchesCsv(csv: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DISABLED_MULTIVERSE_BRANCHES_CSV] = csv.trim()
        }
    }

    suspend fun setSelectedAlternateCutsJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_ALTERNATE_CUTS_JSON] = rawJson
        }
    }

    suspend fun setActiveWatchPartyRoomJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_WATCH_PARTY_ROOM_JSON] = rawJson
        }
    }

    suspend fun setReadComicIssuesJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_READ_COMIC_ISSUES_JSON] = rawJson
        }
    }

    suspend fun setReviewJournalEntriesJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_REVIEW_JOURNAL_ENTRIES_JSON] = rawJson
        }
    }

    suspend fun setBookmarkedMomentsJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BOOKMARKED_MOMENTS_JSON] = rawJson
        }
    }

    suspend fun setWatchedCommentaryIdsCsv(csv: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WATCHED_COMMENTARY_IDS_CSV] = csv.trim()
        }
    }

    suspend fun setActiveChronologyCutPackId(packId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_CHRONOLOGY_CUT_PACK_ID] = packId.trim()
        }
    }

    suspend fun setCustomChronologyPacksJson(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_CHRONOLOGY_PACKS_JSON] = rawJson
        }
    }

    suspend fun setOnDeviceGeminiNanoEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ON_DEVICE_GEMINI_NANO_ENABLED] = enabled
        }
    }

    suspend fun setAgslCosmicShadersEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AGSL_COSMIC_SHADERS_ENABLED] = enabled
        }
    }

    suspend fun restoreMasterVaultMetadata(
        ticketStubMemoriesJson: String,
        eloRankingsJson: String,
        tierOverridesJson: String,
        fourPillarRatingsJson: String,
        selectedAlternateCutsJson: String,
        disabledMultiverseBranchesCsv: String,
        readComicIssuesJson: String,
        reviewJournalEntriesJson: String,
        bookmarkedMomentsJson: String,
        watchedCommentaryIdsCsv: String,
        customChronologyPacksJson: String,
        activeChronologyCutPackId: String,
        spottedCreatorCameoIdsCsv: String,
        completedQuizIdsCsv: String,
        bestAllTimeQuizStreak: Int
    ) {
        context.dataStore.edit { prefs ->
            if (ticketStubMemoriesJson.isNotBlank()) prefs[KEY_TICKET_STUB_MEMORIES_JSON] = ticketStubMemoriesJson
            if (eloRankingsJson.isNotBlank()) prefs[KEY_ELO_RANKINGS_JSON] = eloRankingsJson
            if (tierOverridesJson.isNotBlank()) prefs[KEY_TIER_OVERRIDES_JSON] = tierOverridesJson
            if (fourPillarRatingsJson.isNotBlank()) prefs[KEY_FOUR_PILLAR_RATINGS_JSON] = fourPillarRatingsJson
            if (selectedAlternateCutsJson.isNotBlank()) prefs[KEY_SELECTED_ALTERNATE_CUTS_JSON] = selectedAlternateCutsJson
            prefs[KEY_DISABLED_MULTIVERSE_BRANCHES_CSV] = disabledMultiverseBranchesCsv.trim()
            if (readComicIssuesJson.isNotBlank()) prefs[KEY_READ_COMIC_ISSUES_JSON] = readComicIssuesJson
            if (reviewJournalEntriesJson.isNotBlank()) prefs[KEY_REVIEW_JOURNAL_ENTRIES_JSON] = reviewJournalEntriesJson
            if (bookmarkedMomentsJson.isNotBlank()) prefs[KEY_BOOKMARKED_MOMENTS_JSON] = bookmarkedMomentsJson
            if (watchedCommentaryIdsCsv.isNotBlank()) prefs[KEY_WATCHED_COMMENTARY_IDS_CSV] = watchedCommentaryIdsCsv.trim()
            if (customChronologyPacksJson.isNotBlank()) prefs[KEY_CUSTOM_CHRONOLOGY_PACKS_JSON] = customChronologyPacksJson
            prefs[KEY_ACTIVE_CHRONOLOGY_CUT_PACK_ID] = activeChronologyCutPackId.trim()
            if (spottedCreatorCameoIdsCsv.isNotBlank()) prefs[KEY_SPOTTED_CREATOR_CAMEO_IDS_CSV] = spottedCreatorCameoIdsCsv.trim()
            if (completedQuizIdsCsv.isNotBlank()) prefs[KEY_COMPLETED_QUIZ_IDS_CSV] = completedQuizIdsCsv.trim()
            if (bestAllTimeQuizStreak > (prefs[KEY_BEST_QUIZ_STREAK] ?: 0)) {
                prefs[KEY_BEST_QUIZ_STREAK] = bestAllTimeQuizStreak
            }
        }
    }

    companion object {
        private val KEY_TMDB_BEARER_TOKEN = stringPreferencesKey("tmdb_bearer_token")
        private val KEY_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        private val KEY_REMOTE_MANIFEST_URL = stringPreferencesKey("remote_manifest_url")
        private val KEY_GITHUB_UPDATE_REPO = stringPreferencesKey("github_update_repo")
        private val KEY_INCLUDE_EXPANDED_LEGACY = booleanPreferencesKey("include_expanded_legacy_layer")
        private val KEY_PREMIERE_ALERTS_ENABLED = booleanPreferencesKey("premiere_alerts_enabled")
        private val KEY_TMDB_DATE_SHIFT_ALERTS_ENABLED = booleanPreferencesKey("tmdb_date_shift_alerts_enabled")
        private val KEY_WEEKLY_MARATHON_REMINDERS_ENABLED = booleanPreferencesKey("weekly_marathon_reminders_enabled")
        private val KEY_PREFERRED_MARATHON_DAY = stringPreferencesKey("preferred_marathon_day")
        private val KEY_WATCH_THEATER_HAPTICS_ENABLED = booleanPreferencesKey("watch_theater_haptics_enabled")
        private val KEY_QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        private val KEY_QUIET_HOURS_START_HOUR = intPreferencesKey("quiet_hours_start_hour")
        private val KEY_QUIET_HOURS_END_HOUR = intPreferencesKey("quiet_hours_end_hour")
        private val KEY_TICKET_STUB_MEMORIES_JSON = stringPreferencesKey("ticket_stub_memories_json")
        private val KEY_LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        private val KEY_LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")
        private val KEY_APPLIED_SEED_VERSION = intPreferencesKey("applied_seed_version")
        private val KEY_EXPANDED_ORGS_CSV = stringPreferencesKey("expanded_orgs_csv")
        private val KEY_LAST_TIMELINE_ANCHOR_ID = stringPreferencesKey("last_timeline_anchor_id")
        private val KEY_SWIPE_ACTIONS_ENABLED = booleanPreferencesKey("swipe_actions_enabled")
        private val KEY_KID_SAFE_FAMILY_MODE = booleanPreferencesKey("kid_safe_family_mode")
        private val KEY_SPOILER_SHIELD_LEVEL = stringPreferencesKey("spoiler_shield_level")
        private val KEY_SPOTTED_CREATOR_CAMEO_IDS_CSV = stringPreferencesKey("spotted_creator_cameo_ids_csv")
        private val KEY_ACTIVE_PROFILE_ID = stringPreferencesKey("active_viewer_profile_id")
        private val KEY_ACTIVE_PROFILE_NAME = stringPreferencesKey("active_viewer_profile_name")
        private val KEY_ACTIVE_PROFILE_BADGE = stringPreferencesKey("active_viewer_profile_badge")
        private val KEY_THEME_PALETTE = stringPreferencesKey("multiverse_theme_palette")
        private val KEY_PURE_AMOLED_BLACK = booleanPreferencesKey("pure_amoled_black")
        private val KEY_HIGH_CONTRAST_ACCESSIBILITY = booleanPreferencesKey("high_contrast_accessibility")
        private val KEY_COMPLETED_QUIZ_IDS_CSV = stringPreferencesKey("completed_quiz_ids_csv")
        private val KEY_BEST_QUIZ_STREAK = intPreferencesKey("best_all_time_quiz_streak")
        private val KEY_AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        private val KEY_LAST_AUTO_BACKUP_EPOCH_MS = longPreferencesKey("last_auto_backup_epoch_ms")
        private val KEY_LAST_AUTO_BACKUP_SUMMARY = stringPreferencesKey("last_auto_backup_summary")
        private val KEY_GITHUB_GIST_TOKEN = stringPreferencesKey("github_gist_token")
        private val KEY_GITHUB_GIST_ID = stringPreferencesKey("github_gist_id")
        private val KEY_TRAKT_ACCESS_TOKEN = stringPreferencesKey("trakt_access_token")
        private val KEY_TRAKT_AUTO_SCROBBLE = booleanPreferencesKey("trakt_auto_scrobble_enabled")
        private val KEY_CUSTOM_QUICK_VIEW_PRESETS_JSON = stringPreferencesKey("custom_quick_view_presets_json")
        private val KEY_SNOOZED_QUEUE_RULES_JSON = stringPreferencesKey("snoozed_queue_rules_json")
        private val KEY_ON_DECK_TMDB_IDS_CSV = stringPreferencesKey("on_deck_tmdb_ids_csv")
        private val KEY_ELO_RANKINGS_JSON = stringPreferencesKey("elo_rankings_json")
        private val KEY_TIER_OVERRIDES_JSON = stringPreferencesKey("tier_overrides_json")
        private val KEY_FOUR_PILLAR_RATINGS_JSON = stringPreferencesKey("four_pillar_ratings_json")
        private val KEY_VAULT_ENCRYPTION_PASSPHRASE = stringPreferencesKey("vault_encryption_passphrase")
        private val KEY_ENCRYPTED_VAULT_SYNC_ENABLED = booleanPreferencesKey("encrypted_vault_sync_enabled")
        private val KEY_LAST_DELTA_SYNC_EPOCH_MS = longPreferencesKey("last_delta_sync_epoch_ms")
        private val KEY_WIDGET_TONIGHTS_PICK_TMDB_ID = stringPreferencesKey("widget_tonights_pick_tmdb_id")
        private val KEY_WIDGET_TONIGHTS_PICK_MAX_MINUTES = intPreferencesKey("widget_tonights_pick_max_minutes")
        private val KEY_LIVE_WATCHER_CONTINUOUS_LOOP = booleanPreferencesKey("live_watcher_continuous_loop")
        private val KEY_DISABLED_MULTIVERSE_BRANCHES_CSV = stringPreferencesKey("disabled_multiverse_branches_csv")
        private val KEY_SELECTED_ALTERNATE_CUTS_JSON = stringPreferencesKey("selected_alternate_cuts_json")
        private val KEY_ACTIVE_WATCH_PARTY_ROOM_JSON = stringPreferencesKey("active_watch_party_room_json")
        private val KEY_READ_COMIC_ISSUES_JSON = stringPreferencesKey("read_comic_issues_json")
        private val KEY_REVIEW_JOURNAL_ENTRIES_JSON = stringPreferencesKey("review_journal_entries_json")
        private val KEY_BOOKMARKED_MOMENTS_JSON = stringPreferencesKey("bookmarked_moments_json")
        private val KEY_WATCHED_COMMENTARY_IDS_CSV = stringPreferencesKey("watched_commentary_ids_csv")
        private val KEY_ACTIVE_CHRONOLOGY_CUT_PACK_ID = stringPreferencesKey("active_chronology_cut_pack_id")
        private val KEY_CUSTOM_CHRONOLOGY_PACKS_JSON = stringPreferencesKey("custom_chronology_packs_json")
        private val KEY_ON_DEVICE_GEMINI_NANO_ENABLED = booleanPreferencesKey("on_device_gemini_nano_enabled")
        private val KEY_AGSL_COSMIC_SHADERS_ENABLED = booleanPreferencesKey("agsl_cosmic_shaders_enabled")
    }
}
