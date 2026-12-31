package com.multiverse.continuity.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.McuHistoricalEra
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.SyncChangelogEntity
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
    IN_PROGRESS("In Progress"),
    WATCHED("Watched"),
    EPISODE_SPLITS("Episode Splits"),
    OWNED_MEDIA("Owned Disc/4K"),
    AUTO_PLACED("New / Auto"),
    PINNED("Pinned")
}

enum class OwnedFormatSubFilter(val label: String, val formatTag: String?) {
    ALL_OWNED("All Owned", null),
    FOUR_K_UHD("4K UHD", "4K UHD"),
    STEELBOOK("Steelbook", "Steelbook"),
    BLU_RAY("Blu-ray", "Blu-ray"),
    DVD("DVD", "DVD"),
    DIGITAL("Digital", "Digital"),
    DISC_WISHLIST("Watched • Missing Disc", "WISHLIST")
}

data class OrganizationProgressSummary(
    val organization: MarvelOrganization,
    val watchedCount: Int,
    val totalCount: Int
)

data class UndoWatchMutation(
    val actionId: Long,
    val message: String,
    val priorStates: Map<String, UserWatchStateEntity?>,
    val handoffTargetTmdbId: String? = null,
    val handoffTargetTitle: String? = null
)

data class TimelineUiState(
    val viewMode: TimelineViewMode = TimelineViewMode.NARRATIVE_MULTIVERSE,
    val filterMode: QuickFilterMode = QuickFilterMode.ALL,
    val ownedFormatSubFilter: OwnedFormatSubFilter = OwnedFormatSubFilter.ALL_OWNED,
    val sectionedByOrganization: Boolean = true,
    val selectedOrganization: MarvelOrganization? = null,
    val selectedEra: McuHistoricalEra? = null,
    val searchQuery: String = "",
    val includeExpandedLegacyLayer: Boolean = true,
    val kidSafeFamilyMode: Boolean = false,
    val hiddenMatureCount: Int = 0,
    val swipeActionsEnabled: Boolean = true,
    val activeProfileName: String = "Primary Canon",
    val savedExpandedOrgsCsv: String = "",
    val isRefreshing: Boolean = false,
    val statusBannerMessage: String? = null,
    val latestUndoMutation: UndoWatchMutation? = null,
    val activeEntries: List<TimelineEntryRelation> = emptyList(),
    val currentlyWatchingEntries: List<TimelineEntryRelation> = emptyList(),
    val orderedEntries: List<TimelineEntryRelation> = emptyList(),
    val groupedByOrganization: Map<MarvelOrganization, List<TimelineEntryRelation>> = emptyMap(),
    val organizationSummaries: List<OrganizationProgressSummary> = emptyList(),
    val groupedByEarth: Map<EarthId, List<TimelineEntryRelation>> = emptyMap(),
    val upNextEntry: TimelineEntryRelation? = null,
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
    private val selectedOwnedFormatFilter = MutableStateFlow(OwnedFormatSubFilter.ALL_OWNED)
    private val sectionedByOrganization = MutableStateFlow(true)
    private val selectedOrganization = MutableStateFlow<MarvelOrganization?>(null)
    private val selectedEra = MutableStateFlow<McuHistoricalEra?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val latestUndoMutation = MutableStateFlow<UndoWatchMutation?>(null)

    private data class FilterControls(
        val filter: QuickFilterMode,
        val ownedSubFilter: OwnedFormatSubFilter,
        val sectioned: Boolean,
        val orgFilter: MarvelOrganization?,
        val eraFilter: McuHistoricalEra?,
        val query: String,
        val refreshing: Boolean,
        val banner: String?,
        val undo: UndoWatchMutation?
    )

    private val controlsFlow = combine(
        combine(
            selectedFilterMode,
            selectedOwnedFormatFilter,
            sectionedByOrganization,
            selectedOrganization,
            selectedEra
        ) { f, of, s, o, e ->
            listOf(f, of, s, o, e)
        },
        combine(searchQuery, isRefreshing, statusBanner, latestUndoMutation) { q, r, b, u ->
            listOf(q, r, b, u)
        }
    ) { left, right ->
        FilterControls(
            filter = left[0] as QuickFilterMode,
            ownedSubFilter = left[1] as OwnedFormatSubFilter,
            sectioned = left[2] as Boolean,
            orgFilter = left[3] as MarvelOrganization?,
            eraFilter = left[4] as McuHistoricalEra?,
            query = right[0] as String,
            refreshing = right[1] as Boolean,
            banner = right[2] as String?,
            undo = right[3] as UndoWatchMutation?
        )
    }

    val uiState: StateFlow<TimelineUiState> = combine(
        repository.timelineEntriesFlow,
        settingsDataStore.settingsFlow,
        selectedViewMode,
        controlsFlow
    ) { allDbEntries, settings, mode, ctrl ->
        val layerEligible = allDbEntries.filter { entry ->
            settings.includeExpandedLegacyLayer || !entry.catalog.isExpandedLegacyLayer
        }
        val matureHidden = if (settings.kidSafeFamilyMode) {
            layerEligible.count { ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
        } else {
            0
        }
        val layerFiltered = if (settings.kidSafeFamilyMode) {
            layerEligible.filter { !ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
        } else {
            layerEligible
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
        val upNextItem = narrativeSortedAll.firstOrNull { !it.isWatched }
        val upNextOrg = upNextItem
            ?.let { MarvelOrganization.fromCatalog(it.catalog) }
            ?: MarvelOrganization.MARVEL_STUDIOS

        val currentlyWatching = narrativeSortedAll.filter {
            it.isTvMultiEpisode && !it.isWatched && it.effectiveWatchedEpisodes > 0
        }

        val filtered = layerFiltered.filter { entry ->
            val entryOrg = MarvelOrganization.fromCatalog(entry.catalog)
            val matchesOrg = ctrl.orgFilter == null || entryOrg == ctrl.orgFilter
            val matchesEra = ctrl.eraFilter == null || ctrl.eraFilter.containsYear(entry.catalog.inUniverseYearStart)
            val matchesFilter = when (ctrl.filter) {
                QuickFilterMode.ALL -> true
                QuickFilterMode.UNWATCHED -> !entry.isWatched
                QuickFilterMode.IN_PROGRESS -> !entry.isWatched && entry.effectiveWatchedEpisodes > 0
                QuickFilterMode.WATCHED -> entry.isWatched
                QuickFilterMode.EPISODE_SPLITS ->
                    entry.catalog.episodeRangeLabel.isNotBlank() ||
                        entry.catalog.crossoverHandoffNote.isNotBlank()
                QuickFilterMode.OWNED_MEDIA -> {
                    val owned = entry.watchState?.ownedFormats.orEmpty()
                    when (ctrl.ownedSubFilter) {
                        OwnedFormatSubFilter.ALL_OWNED -> owned.isNotEmpty()
                        OwnedFormatSubFilter.DISC_WISHLIST ->
                            entry.catalog.mediaType == com.multiverse.continuity.core.model.MediaType.MOVIE &&
                                entry.isWatched &&
                                !com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator.isPhysicalDiscOwned(entry)
                        else -> {
                            val tag = ctrl.ownedSubFilter.formatTag.orEmpty()
                            owned.any { it.equals(tag, ignoreCase = true) }
                        }
                    }
                }
                QuickFilterMode.AUTO_PLACED -> entry.showNewAutoPlacedBadge || entry.catalog.placementSource.isAutoPlaced
                QuickFilterMode.PINNED -> entry.isUserPinned || entry.catalog.isCustomUserEntry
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
                    entry.watchState?.ownedFormats?.any { it.contains(q, ignoreCase = true) } == true ||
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
            ownedFormatSubFilter = ctrl.ownedSubFilter,
            sectionedByOrganization = ctrl.sectioned,
            selectedOrganization = ctrl.orgFilter,
            selectedEra = ctrl.eraFilter,
            searchQuery = ctrl.query,
            includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
            kidSafeFamilyMode = settings.kidSafeFamilyMode,
            hiddenMatureCount = matureHidden,
            swipeActionsEnabled = settings.swipeActionsEnabled,
            activeProfileName = settings.activeViewerProfileName,
            savedExpandedOrgsCsv = settings.expandedOrganizationsCsv,
            isRefreshing = ctrl.refreshing,
            statusBannerMessage = ctrl.banner,
            latestUndoMutation = ctrl.undo,
            activeEntries = layerFiltered,
            currentlyWatchingEntries = currentlyWatching,
            orderedEntries = ordered,
            groupedByOrganization = groupedByOrg,
            organizationSummaries = orgSummaries,
            groupedByEarth = groupedEarth,
            upNextEntry = upNextItem,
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

    val customWatchlists: StateFlow<List<CustomWatchlistEntity>> =
        repository.customWatchlistsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedWatcherThreads: StateFlow<List<SavedWatcherThreadEntity>> =
        repository.savedWatcherThreadsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val syncChangelogs: StateFlow<List<SyncChangelogEntity>> =
        repository.syncChangelogFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setViewMode(mode: TimelineViewMode) {
        selectedViewMode.value = mode
    }

    fun setFilterMode(mode: QuickFilterMode) {
        selectedFilterMode.value = mode
    }

    fun setOwnedFormatSubFilter(subFilter: OwnedFormatSubFilter) {
        selectedOwnedFormatFilter.value = subFilter
    }

    fun setSectionedByOrganization(enabled: Boolean) {
        sectionedByOrganization.value = enabled
    }

    fun setSelectedOrganization(organization: MarvelOrganization?) {
        selectedOrganization.value = if (selectedOrganization.value == organization) null else organization
    }

    fun setSelectedEra(era: McuHistoricalEra?) {
        selectedEra.value = if (selectedEra.value == era) null else era
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setIncludeExpandedLegacyLayer(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setIncludeExpandedLegacyLayer(enabled)
        }
    }

    fun setKidSafeFamilyMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setKidSafeFamilyMode(enabled)
        }
    }

    fun persistExpandedOrganizations(orgs: Set<MarvelOrganization>) {
        viewModelScope.launch {
            settingsDataStore.setExpandedOrganizationsCsv(orgs.joinToString(",") { it.name })
        }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun clearUndoNotification() {
        latestUndoMutation.value = null
    }

    fun undoLastWatchMutation() {
        val undo = latestUndoMutation.value ?: return
        latestUndoMutation.value = null
        viewModelScope.launch {
            repository.restoreWatchStateSnapshots(undo.priorStates)
            statusBanner.value = "Undid: ${undo.message}"
        }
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

    private fun resolveHandoffTarget(completedEntry: TimelineEntryRelation?): TimelineEntryRelation? {
        if (completedEntry == null || completedEntry.catalog.crossoverHandoffNote.isBlank()) return null
        val sorted = sortEntriesForMode(uiState.value.activeEntries, TimelineViewMode.NARRATIVE_MULTIVERSE)
        val idx = sorted.indexOfFirst { it.catalog.tmdbId == completedEntry.catalog.tmdbId }
        return if (idx >= 0) sorted.getOrNull(idx + 1)?.takeIf { !it.isWatched } else null
    }

    fun toggleWatched(tmdbId: String, watched: Boolean) {
        val currentEntry = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == tmdbId }
        val priorMap = mapOf(tmdbId to currentEntry?.watchState)
        val title = currentEntry?.catalog?.title ?: tmdbId
        val handoff = if (watched) resolveHandoffTarget(currentEntry) else null

        viewModelScope.launch {
            repository.toggleWatched(tmdbId, watched)
            val handoffMsg = handoff?.let { " • Switch next to ${it.catalog.title}!" }.orEmpty()
            latestUndoMutation.value = UndoWatchMutation(
                actionId = System.currentTimeMillis(),
                message = (if (watched) "Marked \"$title\" watched" else "Marked \"$title\" unwatched") + handoffMsg,
                priorStates = priorMap,
                handoffTargetTmdbId = handoff?.catalog?.tmdbId,
                handoffTargetTitle = handoff?.catalog?.title
            )
        }
    }

    fun incrementEpisode(tmdbId: String) {
        val currentEntry = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == tmdbId }
        val priorMap = mapOf(tmdbId to currentEntry?.watchState)
        val title = currentEntry?.catalog?.title ?: tmdbId
        val nextEp = (currentEntry?.effectiveWatchedEpisodes ?: 0) + 1
        val totalEps = currentEntry?.totalEpisodes ?: 1
        val willCompleteBlock = nextEp >= totalEps
        val handoff = if (willCompleteBlock) resolveHandoffTarget(currentEntry) else null

        viewModelScope.launch {
            repository.incrementWatchedEpisode(tmdbId)
            val handoffMsg = handoff?.let { " • Handoff -> ${it.catalog.title}!" }.orEmpty()
            latestUndoMutation.value = UndoWatchMutation(
                actionId = System.currentTimeMillis(),
                message = "Logged Ep ${nextEp.coerceAtMost(totalEps)}/$totalEps of \"$title\"$handoffMsg",
                priorStates = priorMap,
                handoffTargetTmdbId = handoff?.catalog?.tmdbId,
                handoffTargetTitle = handoff?.catalog?.title
            )
        }
    }

    fun batchMarkEntriesWatched(tmdbIds: List<String>, label: String) {
        if (tmdbIds.isEmpty()) return
        viewModelScope.launch {
            val priorMap = repository.batchMarkWatched(tmdbIds, watched = true)
            latestUndoMutation.value = UndoWatchMutation(
                actionId = System.currentTimeMillis(),
                message = "Batch-marked ${tmdbIds.size} blocks watched in $label",
                priorStates = priorMap
            )
        }
    }

    fun markEverythingBeforeWatched(anchorTmdbId: String) {
        val ordered = sortEntriesForMode(uiState.value.activeEntries, TimelineViewMode.NARRATIVE_MULTIVERSE)
        val anchorIdx = ordered.indexOfFirst { it.catalog.tmdbId == anchorTmdbId }
        if (anchorIdx <= 0) return
        val priorUnwatchedIds = ordered.subList(0, anchorIdx)
            .filter { !it.isWatched }
            .map { it.catalog.tmdbId }
        if (priorUnwatchedIds.isEmpty()) {
            statusBanner.value = "Every earlier continuity block is already marked watched!"
            return
        }
        val anchorTitle = ordered[anchorIdx].catalog.title
        batchMarkEntriesWatched(priorUnwatchedIds, "Prior to $anchorTitle")
    }

    fun saveWatchLog(state: UserWatchStateEntity) {
        val currentEntry = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == state.tmdbId }
        val wasWatched = currentEntry?.isWatched == true
        val priorMap = mapOf(state.tmdbId to currentEntry?.watchState)
        val handoff = if (!wasWatched && state.isWatched) resolveHandoffTarget(currentEntry) else null

        viewModelScope.launch {
            repository.saveUserWatchState(state)
            if (handoff != null && currentEntry != null) {
                latestUndoMutation.value = UndoWatchMutation(
                    actionId = System.currentTimeMillis(),
                    message = "Completed \"${currentEntry.catalog.title}\" • Handoff -> ${handoff.catalog.title}!",
                    priorStates = priorMap,
                    handoffTargetTmdbId = handoff.catalog.tmdbId,
                    handoffTargetTitle = handoff.catalog.title
                )
            }
        }
    }

    fun verifyPostCreditsStinger(tmdbId: String, verified: Boolean) {
        val currentEntry = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == tmdbId } ?: return
        val priorState = currentEntry.watchState
        val priorMap = mapOf(tmdbId to priorState)
        val updated = (priorState ?: UserWatchStateEntity(tmdbId = tmdbId, isWatched = verified)).copy(
            isWatched = if (verified) true else (priorState?.isWatched ?: false),
            midCreditsWatched = verified,
            postCreditsWatched = verified
        )
        viewModelScope.launch {
            repository.saveUserWatchState(updated)
            latestUndoMutation.value = UndoWatchMutation(
                actionId = System.currentTimeMillis(),
                message = if (verified) {
                    "Verified post-credits stinger(s) for \"${currentEntry.catalog.title}\""
                } else {
                    "Unchecked post-credits stinger(s) for \"${currentEntry.catalog.title}\""
                },
                priorStates = priorMap
            )
        }
    }

    fun createCustomCatalogEntry(entry: MediaCatalogEntity) {
        viewModelScope.launch {
            repository.insertCustomUserEntry(entry)
            statusBanner.value = "Added custom continuity entry \"${entry.title}\"."
        }
    }

    fun deleteCustomCatalogEntry(tmdbId: String, title: String) {
        viewModelScope.launch {
            repository.deleteCustomUserEntry(tmdbId)
            statusBanner.value = "Removed custom continuity entry \"$title\"."
        }
    }

    fun saveWatcherThread(thread: SavedWatcherThreadEntity) {
        viewModelScope.launch {
            repository.saveWatcherThread(thread)
        }
    }

    fun deleteWatcherThread(threadId: String) {
        viewModelScope.launch {
            repository.deleteWatcherThread(threadId)
        }
    }

    fun recordQuizProgress(questionId: String, streak: Int) {
        viewModelScope.launch {
            settingsDataStore.recordQuizProgress(questionId, streak)
        }
    }

    fun confirmAutoPlacement(tmdbId: String) {
        viewModelScope.launch {
            repository.confirmAutoPlacement(tmdbId)
            statusBanner.value = "Timeline placement confirmed."
        }
    }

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

    suspend fun loadOfficialVideoLinks(
        catalog: MediaCatalogEntity
    ): MultiverseRepository.OfficialVideoLinks = repository.fetchOfficialVideoLinks(catalog)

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
