package com.multiverse.continuity.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.multiverse.continuity.MultiverseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Pixel Pull-Down Shade Quick Settings Tile:
 * Displays your current "Up Next" Marvel project in Narrative Multiverse order and lets you
 * log "+1 Ep" or "Mark Watched" with a single tap directly from the notification shade.
 */
class MultiverseUpNextTileService : TileService() {

    private var tileScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        tileScope?.cancel()
        tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope ->
            scope.launch { refreshTileState() }
        }
    }

    override fun onStopListening() {
        tileScope?.cancel()
        tileScope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val scope = tileScope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val app = applicationContext as MultiverseApplication
            app.container.repository.ensureSeedCatalogLoaded()
            val settings = app.container.settingsDataStore.getSnapshot()
            val entries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            val active = entries
                .filter { settings.includeExpandedLegacyLayer || !it.catalog.isExpandedLegacyLayer }
                .filter { !settings.kidSafeFamilyMode || !com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
                .sortedBy { it.effectiveNarrativeSortKey }
            val snoozeRules = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .parseActiveSnoozeRules(settings.snoozedQueueRulesJson)

            val upNext = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .resolveEffectiveUpNext(active, snoozeRules)
            if (upNext != null) {
                if (upNext.isTvMultiEpisode) {
                    app.container.repository.incrementWatchedEpisode(upNext.catalog.tmdbId)
                } else {
                    app.container.repository.toggleWatched(upNext.catalog.tmdbId, watched = true)
                }
            }
            refreshTileState()
        }
    }

    private suspend fun refreshTileState() {
        val tile = qsTile ?: return
        val app = applicationContext as MultiverseApplication
        val settings = app.container.settingsDataStore.getSnapshot()
        val entries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
        val active = entries
            .filter { settings.includeExpandedLegacyLayer || !it.catalog.isExpandedLegacyLayer }
            .filter { !settings.kidSafeFamilyMode || !com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
            .sortedBy { it.effectiveNarrativeSortKey }
        val snoozeRules = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
            .parseActiveSnoozeRules(settings.snoozedQueueRulesJson)

        val watched = active.count { it.isWatched }
        val total = active.size
        val upNext = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
            .resolveEffectiveUpNext(active, snoozeRules)

        if (upNext != null) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = if (upNext.isTvMultiEpisode) {
                "+1 Ep: ${upNext.catalog.title.take(18)}"
            } else {
                "Next: ${upNext.catalog.title.take(20)}"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (upNext.isTvMultiEpisode) {
                    "Ep ${upNext.effectiveWatchedEpisodes}/${upNext.totalEpisodes} • $watched/$total"
                } else {
                    "${upNext.catalog.earthId.canonicalName} • $watched/$total"
                }
            }
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "Multiverse Complete"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "$watched/$total Watched"
            }
        }
        tile.updateTile()
    }
}
