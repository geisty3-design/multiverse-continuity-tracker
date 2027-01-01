package com.multiverse.continuity.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.multiverse.continuity.MainActivity
import com.multiverse.continuity.MultiverseApplication
import com.multiverse.continuity.R
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Major Wave 15 (`v8.0.0`) #6:
 * Interactive `4×3` Home-Screen Episode Checklist & "Tonight's Pick" Widget 2.0:
 * 1. Check off specific individual TV episodes (`S1E17`, `S1E18`, `S1E19`) or queued movies right on the home screen.
 * 2. 1-Tap Household Viewer Profile Switcher pill (`[616] Primary Canon ⟳`) cycling active profiles live.
 * 3. Time-Budgeted "Tonight's Pick" roller (`≤50m` / `≤135m` / `≤240m`) selecting prerequisite-ready unwatched entries.
 */
class MultiverseInteractiveDeckWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderDeckWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val act = intent.action ?: return
        if (act !in SUPPORTED_ACTIONS) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as MultiverseApplication
                app.container.repository.ensureSeedCatalogLoaded()

                when (act) {
                    ACTION_CHECK_EPISODE -> {
                        val tmdbId = intent.getStringExtra(EXTRA_TMDB_ID).orEmpty()
                        val epNum = intent.getIntExtra(EXTRA_EPISODE_NUM, -1)
                        if (tmdbId.isNotBlank() && epNum > 0) {
                            app.container.repository.checkSpecificEpisodeFromWidget(tmdbId, epNum)
                        }
                    }

                    ACTION_MARK_ENTRY_WATCHED -> {
                        val tmdbId = intent.getStringExtra(EXTRA_TMDB_ID).orEmpty()
                        if (tmdbId.isNotBlank()) {
                            app.container.repository.toggleWatched(tmdbId, watched = true)
                        }
                    }

                    ACTION_CYCLE_PROFILE -> {
                        val settings = app.container.settingsDataStore.getSnapshot()
                        val allProfiles = app.container.database.vaultAndLoreDao()
                            .getAllViewerProfilesSnapshot()
                            .sortedBy { it.profileId }
                        if (allProfiles.size >= 2) {
                            val curIdx = allProfiles.indexOfFirst { it.profileId == settings.activeViewerProfileId }
                            val nextProfile = allProfiles[(curIdx + 1) % allProfiles.size]
                            app.container.backupManager.switchOrCreateViewerProfile(
                                targetProfileId = nextProfile.profileId,
                                targetDisplayName = nextProfile.displayName,
                                avatarBadge = nextProfile.avatarBadge,
                                cloneCurrentWatchState = false
                            )
                        }
                    }

                    ACTION_CYCLE_BUDGET -> {
                        val settings = app.container.settingsDataStore.getSnapshot()
                        val nextBudget = when {
                            settings.widgetTonightsPickMaxMinutes <= 55 -> 135
                            settings.widgetTonightsPickMaxMinutes <= 145 -> 240
                            else -> 50
                        }
                        val rolledId = rollTonightsPickId(app, nextBudget, settings.widgetTonightsPickTmdbId)
                        app.container.settingsDataStore.setWidgetTonightsPick(rolledId, nextBudget)
                    }

                    ACTION_ROLL_TONIGHTS_PICK -> {
                        val settings = app.container.settingsDataStore.getSnapshot()
                        val rolledId = rollTonightsPickId(
                            app = app,
                            maxMinutes = settings.widgetTonightsPickMaxMinutes,
                            excludeTmdbId = settings.widgetTonightsPickTmdbId
                        )
                        app.container.settingsDataStore.setWidgetTonightsPick(
                            tmdbId = rolledId,
                            maxMinutes = settings.widgetTonightsPickMaxMinutes
                        )
                    }
                }

                WearSyncBridge.pushSnapshotToWatch(context.applicationContext)
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(
                    ComponentName(context, MultiverseInteractiveDeckWidgetProvider::class.java)
                )
                renderDeckWidgets(context, mgr, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK_EPISODE = "com.multiverse.continuity.ACTION_DECK_CHECK_EPISODE"
        const val ACTION_MARK_ENTRY_WATCHED = "com.multiverse.continuity.ACTION_DECK_MARK_ENTRY"
        const val ACTION_CYCLE_PROFILE = "com.multiverse.continuity.ACTION_DECK_CYCLE_PROFILE"
        const val ACTION_CYCLE_BUDGET = "com.multiverse.continuity.ACTION_DECK_CYCLE_BUDGET"
        const val ACTION_ROLL_TONIGHTS_PICK = "com.multiverse.continuity.ACTION_DECK_ROLL_PICK"
        const val ACTION_REFRESH = MultiverseUpNextWidgetProvider.ACTION_REFRESH_WIDGETS

        private const val EXTRA_TMDB_ID = "extra_deck_tmdb_id"
        private const val EXTRA_EPISODE_NUM = "extra_deck_episode_num"

        private val SUPPORTED_ACTIONS = setOf(
            ACTION_CHECK_EPISODE,
            ACTION_MARK_ENTRY_WATCHED,
            ACTION_CYCLE_PROFILE,
            ACTION_CYCLE_BUDGET,
            ACTION_ROLL_TONIGHTS_PICK,
            ACTION_REFRESH
        )

        private fun sessionMinutesFor(entry: TimelineEntryRelation): Int {
            return if (entry.catalog.mediaType == MediaType.TV && entry.totalEpisodes > 1) {
                (entry.catalog.runtimeMinutes / entry.totalEpisodes.coerceAtLeast(1)).coerceIn(22, 65)
            } else {
                entry.catalog.runtimeMinutes.coerceAtLeast(25)
            }
        }

        private suspend fun loadFilteredEntries(app: MultiverseApplication): List<TimelineEntryRelation> {
            val settings = app.container.settingsDataStore.getSnapshot()
            val all = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            return all
                .filter {
                    com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine.isEntryEnabledByBranchMatrix(
                        catalog = it.catalog,
                        includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
                        disabledBranchesCsv = settings.disabledMultiverseBranchesCsv
                    )
                }
                .filter { !settings.kidSafeFamilyMode || !ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
                .sortedWith(
                    compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
                )
        }

        private suspend fun rollTonightsPickId(
            app: MultiverseApplication,
            maxMinutes: Int,
            excludeTmdbId: String
        ): String {
            val settings = app.container.settingsDataStore.getSnapshot()
            val activeEntries = loadFilteredEntries(app)
            val snoozed = SmartQueueAndSearchEngine.parseActiveSnoozeRules(settings.snoozedQueueRulesJson)
            val watchedSet = activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()

            val eligible = activeEntries.filter { entry ->
                !entry.isWatched &&
                    !SmartQueueAndSearchEngine.isEntrySnoozed(entry, snoozed) &&
                    sessionMinutesFor(entry) <= maxMinutes &&
                    ContinuityGraphAnalyzer.unmetPrerequisiteCount(entry, watchedSet) == 0
            }
            val pool = eligible.filter { it.catalog.tmdbId != excludeTmdbId }
                .take(8)
                .ifEmpty {
                    activeEntries.filter { !it.isWatched && sessionMinutesFor(it) <= maxMinutes }.take(6)
                }
            if (pool.isEmpty()) return ""
            return pool[Random.nextInt(pool.size)].catalog.tmdbId
        }

        private suspend fun renderDeckWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val activeEntries = loadFilteredEntries(app)
            val profilesCount = app.container.database.vaultAndLoreDao().getAllViewerProfilesSnapshot().size

            val snoozeRules = SmartQueueAndSearchEngine.parseActiveSnoozeRules(settings.snoozedQueueRulesJson)
            val total = activeEntries.size
            val watched = activeEntries.count { it.isWatched }
            val pct = if (total == 0) 0 else ((watched * 100f) / total).roundToInt().coerceIn(0, 100)
            val upNext = SmartQueueAndSearchEngine.resolveEffectiveUpNext(activeEntries, snoozeRules)

            val openAppPending = PendingIntent.getActivity(
                context,
                6100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rowViewsIds = intArrayOf(R.id.deck_row_1, R.id.deck_row_2, R.id.deck_row_3)

            // Resolve Tonight's Pick entry
            val pickedEntry = activeEntries.firstOrNull {
                !it.isWatched && it.catalog.tmdbId == settings.widgetTonightsPickTmdbId
            } ?: upNext

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_multiverse_interactive_deck)
                views.setOnClickPendingIntent(R.id.deck_widget_root, openAppPending)
                views.setTextViewText(R.id.deck_widget_header, "MULTIVERSE DECK • $watched/$total ($pct%)")

                val profileSuffix = if (profilesCount >= 2) " ⟳" else ""
                views.setTextViewText(
                    R.id.deck_widget_profile_pill,
                    "[${settings.activeViewerProfileBadge}] ${settings.activeViewerProfileName}$profileSuffix"
                )
                val cycleProfilePending = if (profilesCount >= 2) {
                    PendingIntent.getBroadcast(
                        context,
                        widgetId + 6200,
                        Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                            action = ACTION_CYCLE_PROFILE
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    openAppPending
                }
                views.setOnClickPendingIntent(R.id.deck_widget_profile_pill, cycleProfilePending)

                if (upNext == null) {
                    views.setTextViewText(R.id.deck_widget_active_title, "All Continuity Caught Up ✓")
                    views.setTextViewText(R.id.deck_row_1, "✓ 100% of active Marvel timeline completed!")
                    views.setViewVisibility(R.id.deck_row_2, View.GONE)
                    views.setViewVisibility(R.id.deck_row_3, View.GONE)
                } else if (upNext.isTvMultiEpisode) {
                    val seriesId = SmartQueueAndSearchEngine.extractSeriesTmdbId(upNext.catalog) ?: 0
                    val seasonNum = SmartQueueAndSearchEngine.extractSeasonNumber(upNext.catalog)
                    val bounds = MultiverseRepository.parseEpisodeBounds(upNext.catalog)
                    val implicitChecked = bounds.take(upNext.effectiveWatchedEpisodes).toSet()
                    val checkedSet = upNext.watchState?.checkedEpisodeNumbers.orEmpty().toSet() + implicitChecked
                    val uncheckedEps = bounds.filter { it !in checkedSet }.take(3)

                    views.setTextViewText(
                        R.id.deck_widget_active_title,
                        "${upNext.catalog.title} (${upNext.effectiveWatchedEpisodes}/${upNext.totalEpisodes} eps)"
                    )

                    for (slotIdx in 0..2) {
                        val rowViewId = rowViewsIds[slotIdx]
                        val epNum = uncheckedEps.getOrNull(slotIdx)
                        if (epNum == null) {
                            views.setViewVisibility(rowViewId, View.GONE)
                        } else {
                            views.setViewVisibility(rowViewId, View.VISIBLE)
                            val meta = OfflineEpisodeCatalog.resolveEpisode(
                                seriesId = seriesId,
                                seasonNum = seasonNum,
                                epNum = epNum,
                                landmarkFallback = null
                            )
                            val rt = meta.runtimeMinutes ?: 44
                            views.setTextViewText(
                                rowViewId,
                                "☐ S${seasonNum}E$epNum • ${meta.title} (${rt}m)"
                            )
                            val epPending = PendingIntent.getBroadcast(
                                context,
                                widgetId * 10 + 6300 + slotIdx,
                                Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                                    action = ACTION_CHECK_EPISODE
                                    putExtra(EXTRA_TMDB_ID, upNext.catalog.tmdbId)
                                    putExtra(EXTRA_EPISODE_NUM, epNum)
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(rowViewId, epPending)
                        }
                    }
                } else {
                    val topThree = activeEntries
                        .filter { !it.isWatched && !SmartQueueAndSearchEngine.isEntrySnoozed(it, snoozeRules) }
                        .take(3)
                    views.setTextViewText(
                        R.id.deck_widget_active_title,
                        "Up Next Continuity Queue (Tap to ✓ Mark Watched)"
                    )
                    for (slotIdx in 0..2) {
                        val rowViewId = rowViewsIds[slotIdx]
                        val item = topThree.getOrNull(slotIdx)
                        if (item == null) {
                            views.setViewVisibility(rowViewId, View.GONE)
                        } else {
                            views.setViewVisibility(rowViewId, View.VISIBLE)
                            val stingerTag = if (item.catalog.postCreditsCount > 0) {
                                " • ${item.catalog.postCreditsCount} stinger${if (item.catalog.postCreditsCount == 1) "" else "s"}"
                            } else ""
                            views.setTextViewText(
                                rowViewId,
                                "☐ ${item.catalog.title} (${item.catalog.runtimeMinutes}m$stingerTag)"
                            )
                            val markPending = PendingIntent.getBroadcast(
                                context,
                                widgetId * 10 + 6400 + slotIdx,
                                Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                                    action = ACTION_MARK_ENTRY_WATCHED
                                    putExtra(EXTRA_TMDB_ID, item.catalog.tmdbId)
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(rowViewId, markPending)
                        }
                    }
                }

                // Bottom Tonight's Pick strip
                val budgetMin = settings.widgetTonightsPickMaxMinutes
                views.setTextViewText(R.id.deck_budget_button, "≤${budgetMin}m")
                val pickLabel = if (pickedEntry != null) {
                    "🎲 Tonight: ${pickedEntry.catalog.title} (${sessionMinutesFor(pickedEntry)}m)"
                } else {
                    "🎲 Tonight's Pick: Tap Roll"
                }
                views.setTextViewText(R.id.deck_tonights_pick_text, pickLabel)

                val budgetPending = PendingIntent.getBroadcast(
                    context,
                    widgetId + 6500,
                    Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                        action = ACTION_CYCLE_BUDGET
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.deck_budget_button, budgetPending)

                val rollPending = PendingIntent.getBroadcast(
                    context,
                    widgetId + 6600,
                    Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                        action = ACTION_ROLL_TONIGHTS_PICK
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.deck_roll_button, rollPending)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
