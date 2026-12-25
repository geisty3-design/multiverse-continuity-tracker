package com.multiverse.continuity.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.update.AppUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QuickFilterMode(val label: String) {
    ALL("All"),
    UNWATCHED("Unwatched"),
    AUTO_PLACED("New / Auto"),
    PINNED("Pinned")
}

data class TimelineUiState(
    val viewMode: TimelineViewMode = TimelineViewMode.NARRATIVE_MULTIVERSE,
    val filterMode: QuickFilterMode = QuickFilterMode.ALL,
    val searchQuery: String = "",
    val includeExpandedLegacyLayer: Boolean = true,
    val isRefreshing: Boolean = false,
    val statusBannerMessage: String? = null,
    val availableAppUpdateTag: String? = null,
    val activeEntries: List<TimelineEntryRelation> = emptyList(),
    val orderedEntries: List<TimelineEntryRelation> = emptyList(),
    val groupedByEarth: Map<EarthId, List<TimelineEntryRelation>> = emptyMap(),
    val totalCatalogCount: Int = 0,
    val watchedCount: Int = 0,
    val unconfirmedAutoPlacedCount: Int = 0
) {
    val isDragReorderSupported: Boolean
        get() = viewMode == TimelineViewMode.NARRATIVE_MULTIVERSE &&
            filterMode == QuickFilterMode.ALL &&
            searchQuery.isBlank()
}

class TimelineViewModel(
    private val repository: MultiverseRepository,
    private val settingsDataStore: AppSettingsDataStore
) : ViewModel() {

    private val selectedViewMode = MutableStateFlow(TimelineViewMode.NARRATIVE_MULTIVERSE)
    private val selectedFilterMode = MutableStateFlow(QuickFilterMode.ALL)
    private val searchQuery = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val availableUpdateTag = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val repoSlug = runCatching { settingsDataStore.getSnapshot().githubUpdateRepo }
                .getOrDefault(AppUpdater.DEFAULT_GITHUB_REPO)
            AppUpdater.checkLatestRelease(
                repoSlug = repoSlug,
                currentVersion = BuildConfig.VERSION_NAME
            ).getOrNull()?.let { release ->
                if (release.isNewer && release.apkDownloadUrl.isNotBlank()) {
                    availableUpdateTag.value = release.tagName
                }
            }
        }
    }

    val uiState: StateFlow<TimelineUiState> = combine(
        repository.timelineEntriesFlow,
        settingsDataStore.settingsFlow,
        selectedViewMode,
        selectedFilterMode,
        combine(searchQuery, isRefreshing, statusBanner, availableUpdateTag) { q, ref, ban, upd ->
            Quad(q, ref, ban, upd)
        }
    ) { allDbEntries, settings, mode, filter, (query, refreshing, banner, updateTag) ->
        val layerFiltered = if (settings.includeExpandedLegacyLayer) {
            allDbEntries
        } else {
            allDbEntries.filter { !it.catalog.isExpandedLegacyLayer }
        }

        val filtered = layerFiltered.filter { entry ->
            val matchesFilter = when (filter) {
                QuickFilterMode.ALL -> true
                QuickFilterMode.UNWATCHED -> !entry.isWatched
                QuickFilterMode.AUTO_PLACED -> entry.showNewAutoPlacedBadge || entry.catalog.placementSource.isAutoPlaced
                QuickFilterMode.PINNED -> entry.isUserPinned
            }
            val matchesSearch = if (query.isBlank()) {
                true
            } else {
                val q = query.trim()
                entry.catalog.title.contains(q, ignoreCase = true) ||
                    entry.catalog.earthId.canonicalName.contains(q, ignoreCase = true) ||
                    entry.catalog.sagaName.contains(q, ignoreCase = true) ||
                    entry.catalog.productionStudio.contains(q, ignoreCase = true) ||
                    entry.watchState?.continuityNotes?.contains(q, ignoreCase = true) == true ||
                    entry.watchState?.watchedWithTags?.any { it.contains(q, ignoreCase = true) } == true
            }
            matchesFilter && matchesSearch
        }

        val ordered = sortEntriesForMode(filtered, mode)
        val grouped = if (mode == TimelineViewMode.BY_EARTH) {
            ordered.groupBy { it.catalog.earthId }
                .toSortedMap(compareBy { it.sortRank })
        } else {
            emptyMap()
        }

        TimelineUiState(
            viewMode = mode,
            filterMode = filter,
            searchQuery = query,
            includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
            isRefreshing = refreshing,
            statusBannerMessage = banner,
            availableAppUpdateTag = updateTag,
            activeEntries = layerFiltered,
            orderedEntries = ordered,
            groupedByEarth = grouped,
            totalCatalogCount = layerFiltered.size,
            watchedCount = layerFiltered.count { it.isWatched },
            unconfirmedAutoPlacedCount = layerFiltered.count { it.showNewAutoPlacedBadge }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimelineUiState()
    )

    fun setViewMode(mode: TimelineViewMode) {
        selectedViewMode.value = mode
    }

    fun setFilterMode(mode: QuickFilterMode) {
        selectedFilterMode.value = mode
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setIncludeExpandedLegacyLayer(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setIncludeExpandedLegacyLayer(enabled)
        }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun pullToRefresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            val result = repository.runFullSync()
            statusBanner.value = result.fold(
                onSuccess = { it.summaryMessage },
                onFailure = { "Sync failed: ${it.localizedMessage ?: "Check network or TMDB token"}" }
            )
            isRefreshing.value = false
        }
    }

    fun toggleWatched(tmdbId: String, watched: Boolean) {
        viewModelScope.launch {
            repository.toggleWatched(tmdbId, watched)
        }
    }

    fun incrementEpisode(tmdbId: String) {
        viewModelScope.launch {
            repository.incrementWatchedEpisode(tmdbId)
        }
    }

    fun saveWatchLog(state: UserWatchStateEntity) {
        viewModelScope.launch {
            repository.saveUserWatchState(state)
        }
    }

    fun confirmAutoPlacement(tmdbId: String) {
        viewModelScope.launch {
            repository.confirmAutoPlacement(tmdbId)
            statusBanner.value = "Timeline placement confirmed."
        }
    }

    val customWatchlists: StateFlow<List<com.multiverse.continuity.data.local.entity.CustomWatchlistEntity>> =
        repository.customWatchlistsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun saveCustomWatchlist(watchlist: com.multiverse.continuity.data.local.entity.CustomWatchlistEntity) {
        viewModelScope.launch {
            repository.saveCustomWatchlist(watchlist)
            statusBanner.value = "Saved watchlist \"${watchlist.name}\"."
        }
    }

    fun deleteCustomWatchlist(listId: String) {
        viewModelScope.launch {
            repository.deleteCustomWatchlist(listId)
        }
    }

    suspend fun loadStreamingProviders(
        catalog: com.multiverse.continuity.data.local.entity.MediaCatalogEntity
    ): List<String> = repository.fetchUsStreamingProviders(catalog)

    fun resetCustomPin(tmdbId: String) {
        viewModelScope.launch {
            repository.clearUserPin(tmdbId)
            statusBanner.value = "Restored curated timeline order."
        }
    }

    fun commitReorder(fromIndex: Int, toIndex: Int) {
        val currentList = uiState.value.orderedEntries
        if (fromIndex == toIndex ||
            fromIndex !in currentList.indices ||
            toIndex !in currentList.indices
        ) return

        val reordered = currentList.toMutableList().apply {
            val moved = removeAt(fromIndex)
            add(toIndex, moved)
        }
        val movedEntry = reordered[toIndex]
        val prevNeighbor = reordered.getOrNull(toIndex - 1)
        val nextNeighbor = reordered.getOrNull(toIndex + 1)

        viewModelScope.launch {
            repository.pinItemBetweenNeighbors(
                tmdbId = movedEntry.catalog.tmdbId,
                neighborBeforeKey = prevNeighbor?.effectiveNarrativeSortKey,
                neighborAfterKey = nextNeighbor?.effectiveNarrativeSortKey,
                neighborBeforeTitle = prevNeighbor?.catalog?.title,
                neighborAfterTitle = nextNeighbor?.catalog?.title
            )
            statusBanner.value = "Pinned \"${movedEntry.catalog.title}\" to custom timeline slot."
        }
    }

    private fun sortEntriesForMode(
        items: List<TimelineEntryRelation>,
        mode: TimelineViewMode
    ): List<TimelineEntryRelation> = when (mode) {
        TimelineViewMode.NARRATIVE_MULTIVERSE ->
            items.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
                    .thenBy { it.catalog.tmdbId }
            )

        TimelineViewMode.STRICT_CHRONOLOGICAL ->
            items.sortedWith(
                compareBy<TimelineEntryRelation> { it.catalog.inUniverseYearStart }
                    .thenBy { it.effectiveChronologicalSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )

        TimelineViewMode.RELEASE_ORDER ->
            items.sortedWith(
                compareBy<TimelineEntryRelation> {
                    it.catalog.releaseDate?.takeIf { d -> d.isNotBlank() } ?: "9999-12-31"
                }.thenBy { it.effectiveNarrativeSortKey }
            )

        TimelineViewMode.BY_EARTH ->
            items.sortedWith(
                compareBy<TimelineEntryRelation> { it.catalog.earthId.sortRank }
                    .thenBy { it.catalog.inUniverseYearStart }
                    .thenBy { it.effectiveChronologicalSortKey }
            )
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(
        private val repository: MultiverseRepository,
        private val settingsDataStore: AppSettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimelineViewModel(repository, settingsDataStore) as T
        }
    }
}
