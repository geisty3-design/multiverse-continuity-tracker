package com.multiverse.continuity.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.McuHistoricalEra
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.repository.MultiverseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QuickFilterMode(val label: String) {
    ALL("All"),
    UNWATCHED("Unwatched"),
    EPISODE_SPLITS("Episode Splits"),
    AUTO_PLACED("New / Auto"),
    PINNED("Pinned")
}

data class OrganizationProgressSummary(
    val organization: MarvelOrganization,
    val watchedCount: Int,
    val totalCount: Int
)

data class TimelineUiState(
    val viewMode: TimelineViewMode = TimelineViewMode.NARRATIVE_MULTIVERSE,
    val filterMode: QuickFilterMode = QuickFilterMode.ALL,
    val sectionedByOrganization: Boolean = true,
    val selectedOrganization: MarvelOrganization? = null,
    val selectedEra: McuHistoricalEra? = null,
    val searchQuery: String = "",
    val includeExpandedLegacyLayer: Boolean = true,
    val isRefreshing: Boolean = false,
    val statusBannerMessage: String? = null,
    val activeEntries: List<TimelineEntryRelation> = emptyList(),
    val orderedEntries: List<TimelineEntryRelation> = emptyList(),
    val groupedByOrganization: Map<MarvelOrganization, List<TimelineEntryRelation>> = emptyMap(),
    val organizationSummaries: List<OrganizationProgressSummary> = emptyList(),
    val groupedByEarth: Map<EarthId, List<TimelineEntryRelation>> = emptyMap(),
    val upNextOrganization: MarvelOrganization = MarvelOrganization.MARVEL_STUDIOS,
    val totalCatalogCount: Int = 0,
    val watchedCount: Int = 0,
    val unconfirmedAutoPlacedCount: Int = 0
) {
    val isDragReorderSupported: Boolean
        get() = !sectionedByOrganization &&
            selectedOrganization == null &&
            selectedEra == null &&
            viewMode == TimelineViewMode.NARRATIVE_MULTIVERSE &&
            filterMode == QuickFilterMode.ALL &&
            searchQuery.isBlank()
}

class TimelineViewModel(
    private val repository: MultiverseRepository,
    private val settingsDataStore: AppSettingsDataStore
) : ViewModel() {

    private val selectedViewMode = MutableStateFlow(TimelineViewMode.NARRATIVE_MULTIVERSE)
    private val selectedFilterMode = MutableStateFlow(QuickFilterMode.ALL)
    private val sectionedByOrganization = MutableStateFlow(true)
    private val selectedOrganization = MutableStateFlow<MarvelOrganization?>(null)
    private val selectedEra = MutableStateFlow<McuHistoricalEra?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)

    private data class FilterControls(
        val filter: QuickFilterMode,
        val sectioned: Boolean,
        val orgFilter: MarvelOrganization?,
        val eraFilter: McuHistoricalEra?,
        val query: String,
        val refreshing: Boolean,
        val banner: String?
    )

    private val controlsFlow = combine(
        combine(selectedFilterMode, sectionedByOrganization, selectedOrganization, selectedEra) { f, s, o, e ->
            listOf(f, s, o, e)
        },
        combine(searchQuery, isRefreshing, statusBanner) { q, r, b ->
            Triple(q, r, b)
        }
    ) { left, (q, r, b) ->
        FilterControls(
            filter = left[0] as QuickFilterMode,
            sectioned = left[1] as Boolean,
            orgFilter = left[2] as MarvelOrganization?,
            eraFilter = left[3] as McuHistoricalEra?,
            query = q,
            refreshing = r,
            banner = b
        )
    }

    val uiState: StateFlow<TimelineUiState> = combine(
        repository.timelineEntriesFlow,
        settingsDataStore.settingsFlow,
        selectedViewMode,
        controlsFlow
    ) { allDbEntries, settings, mode, ctrl ->
        val layerFiltered = if (settings.includeExpandedLegacyLayer) {
            allDbEntries
        } else {
            allDbEntries.filter { !it.catalog.isExpandedLegacyLayer }
        }

        val orgSummaries = MarvelOrganization.entries
            .sortedBy { it.sortRank }
            .mapNotNull { org ->
                val orgEntries = layerFiltered.filter {
                    MarvelOrganization.fromCatalog(it.catalog) == org
                }
                if (orgEntries.isEmpty()) null
                else OrganizationProgressSummary(
                    organization = org,
                    watchedCount = orgEntries.count { it.isWatched },
                    totalCount = orgEntries.size
                )
            }

        val narrativeSortedAll = sortEntriesForMode(layerFiltered, TimelineViewMode.NARRATIVE_MULTIVERSE)
        val upNextOrg = narrativeSortedAll
            .firstOrNull { !it.isWatched }
            ?.let { MarvelOrganization.fromCatalog(it.catalog) }
            ?: MarvelOrganization.MARVEL_STUDIOS

        val filtered = layerFiltered.filter { entry ->
            val entryOrg = MarvelOrganization.fromCatalog(entry.catalog)
            val matchesOrg = ctrl.orgFilter == null || entryOrg == ctrl.orgFilter
            val matchesEra = ctrl.eraFilter == null || ctrl.eraFilter.containsYear(entry.catalog.inUniverseYearStart)
            val matchesFilter = when (ctrl.filter) {
                QuickFilterMode.ALL -> true
                QuickFilterMode.UNWATCHED -> !entry.isWatched
                QuickFilterMode.EPISODE_SPLITS ->
                    entry.catalog.episodeRangeLabel.isNotBlank() ||
                        entry.catalog.crossoverHandoffNote.isNotBlank()
                QuickFilterMode.AUTO_PLACED -> entry.showNewAutoPlacedBadge || entry.catalog.placementSource.isAutoPlaced
                QuickFilterMode.PINNED -> entry.isUserPinned
            }
            val matchesSearch = if (ctrl.query.isBlank()) {
                true
            } else {
                val q = ctrl.query.trim()
                entry.catalog.title.contains(q, ignoreCase = true) ||
                    entry.catalog.episodeRangeLabel.contains(q, ignoreCase = true) ||
                    entry.catalog.crossoverHandoffNote.contains(q, ignoreCase = true) ||
                    entry.catalog.earthId.canonicalName.contains(q, ignoreCase = true) ||
                    entry.catalog.sagaName.contains(q, ignoreCase = true) ||
                    entry.catalog.productionStudio.contains(q, ignoreCase = true) ||
                    entryOrg.displayName.contains(q, ignoreCase = true) ||
                    entry.watchState?.continuityNotes?.contains(q, ignoreCase = true) == true ||
                    entry.watchState?.watchedWithTags?.any { it.contains(q, ignoreCase = true) } == true
            }
            matchesOrg && matchesEra && matchesFilter && matchesSearch
        }

        val ordered = sortEntriesForMode(filtered, mode)
        val groupedByOrg = ordered
            .groupBy { MarvelOrganization.fromCatalog(it.catalog) }
            .toSortedMap(compareBy { it.sortRank })

        val groupedEarth = if (mode == TimelineViewMode.BY_EARTH) {
            ordered.groupBy { it.catalog.earthId }
                .toSortedMap(compareBy { it.sortRank })
        } else {
            emptyMap()
        }

        TimelineUiState(
            viewMode = mode,
            filterMode = ctrl.filter,
            sectionedByOrganization = ctrl.sectioned,
            selectedOrganization = ctrl.orgFilter,
            selectedEra = ctrl.eraFilter,
            searchQuery = ctrl.query,
            includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
            isRefreshing = ctrl.refreshing,
            statusBannerMessage = ctrl.banner,
            activeEntries = layerFiltered,
            orderedEntries = ordered,
            groupedByOrganization = groupedByOrg,
            organizationSummaries = orgSummaries,
            groupedByEarth = groupedEarth,
            upNextOrganization = upNextOrg,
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

    fun setSectionedByOrganization(enabled: Boolean) {
        sectionedByOrganization.value = enabled
    }

    fun setSelectedOrganization(organization: MarvelOrganization?) {
        selectedOrganization.value = if (selectedOrganization.value == organization) {
            null
        } else {
            organization
        }
    }

    fun setSelectedEra(era: McuHistoricalEra?) {
        selectedEra.value = if (selectedEra.value == era) {
            null
        } else {
            era
        }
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

    val customWatchlists: StateFlow<List<CustomWatchlistEntity>> =
        repository.customWatchlistsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun saveCustomWatchlist(watchlist: CustomWatchlistEntity) {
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
        catalog: MediaCatalogEntity
    ): List<String> = repository.fetchUsStreamingProviders(catalog)

    suspend fun loadBlockEpisodes(
        catalog: MediaCatalogEntity
    ): List<EpisodeDetailEntity> = repository.loadEpisodesForCatalogBlock(catalog)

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
