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
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine
import com.multiverse.continuity.domain.continuity.ChronologyCutPack
import com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine
import com.multiverse.continuity.domain.continuity.CriticAndRankingEngine
import com.multiverse.continuity.domain.continuity.EloMatchOutcome
import com.multiverse.continuity.domain.continuity.EpisodeKeywordMatch
import com.multiverse.continuity.domain.continuity.FourPillarSubRating
import com.multiverse.continuity.domain.continuity.MultiverseAnniversaryItem
import com.multiverse.continuity.domain.continuity.MultiverseBranchLayer
import com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.domain.continuity.SnoozedQueueRule
import com.multiverse.continuity.domain.continuity.TicketStubMemory
import com.multiverse.continuity.domain.continuity.TimelineQuickViewPreset
import com.multiverse.continuity.domain.continuity.WholeSeriesProgressSummary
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
    SNOOZED("Snoozed"),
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
    val selectedEarth: EarthId? = null,
    val searchQuery: String = "",
    val includeExpandedLegacyLayer: Boolean = true,
    val disabledMultiverseBranches: Set<MultiverseBranchLayer> = emptySet(),
    val selectedAlternateCutsJson: String = "",
    val activeChronologyCutPack: ChronologyCutPack? = null,
    val agslCosmicShadersEnabled: Boolean = true,
    val pureAmoledBlack: Boolean = false,
    val kidSafeFamilyMode: Boolean = false,
    val spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    val spottedCreatorCameoIds: Set<String> = emptySet(),
    val ticketStubs: List<TicketStubMemory> = emptyList(),
    val eloRankingsJson: String = "",
    val tierOverridesJson: String = "",
    val fourPillarRatingsJson: String = "",
    val watchAnniversaries: List<MultiverseAnniversaryItem> = emptyList(),
    val hiddenMatureCount: Int = 0,
    val swipeActionsEnabled: Boolean = true,
    val activeProfileId: String = "default",
    val activeProfileName: String = "Primary Canon",
    val savedExpandedOrgsCsv: String = "",
    val isRefreshing: Boolean = false,
    val statusBannerMessage: String? = null,
    val latestUndoMutation: UndoWatchMutation? = null,
    val activeEntries: List<TimelineEntryRelation> = emptyList(),
    val currentlyWatchingEntries: List<TimelineEntryRelation> = emptyList(),
    val onDeckTmdbIds: List<String> = emptyList(),
    val onDeckEntries: List<TimelineEntryRelation> = emptyList(),
    val quickViewPresets: List<TimelineQuickViewPreset> = SmartQueueAndSearchEngine.BUILT_IN_QUICK_VIEWS,
    val activeQuickViewPresetId: String? = null,
    val activeSnoozeRules: List<SnoozedQueueRule> = emptyList(),
    val snoozedTmdbIds: Set<String> = emptySet(),
    val wholeSeriesProgressBySeriesId: Map<Int, WholeSeriesProgressSummary> = emptyMap(),
    val episodeMatchesByBlockId: Map<String, EpisodeKeywordMatch> = emptyMap(),
    val orderedEntries: List<TimelineEntryRelation> = emptyList(),
    val groupedByOrganization: Map<MarvelOrganization, List<TimelineEntryRelation>> = emptyMap(),
    val organizationSummaries: List<OrganizationProgressSummary> = emptyList(),
    val groupedByEarth: Map<EarthId, List<TimelineEntryRelation>> = emptyMap(),
    val upNextEntry: TimelineEntryRelation? = null,
    val upNextOrganization: MarvelOrganization = MarvelOrganization.MARVEL_STUDIOS,
    val totalCatalogCount: Int = 0,
    val watchedCount: Int = 0,
    val unconfirmedAutoPlacedCount: Int = 0,
    val episodeStillUrlsByKey: Map<String, String> = emptyMap()
) {
    val isDragReorderSupported: Boolean
        get() = !sectionedByOrganization &&
            selectedOrganization == null &&
            selectedEra == null &&
            selectedEarth == null &&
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
    private val selectedEarth = MutableStateFlow<EarthId?>(null)
    private val activePresetId = MutableStateFlow<String?>(null)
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
        val earthFilter: EarthId?,
        val presetId: String?,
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
        combine(
            selectedEarth,
            activePresetId,
            searchQuery,
            isRefreshing,
            combine(statusBanner, latestUndoMutation) { b, u -> b to u }
        ) { earth, pid, q, r, bu ->
            listOf(earth, pid, q, r, bu.first, bu.second)
        }
    ) { left, right ->
        FilterControls(
            filter = left[0] as QuickFilterMode,
            ownedSubFilter = left[1] as OwnedFormatSubFilter,
            sectioned = left[2] as Boolean,
            orgFilter = left[3] as MarvelOrganization?,
            eraFilter = left[4] as McuHistoricalEra?,
            earthFilter = right[0] as EarthId?,
            presetId = right[1] as String?,
            query = right[2] as String,
            refreshing = right[3] as Boolean,
            banner = right[4] as String?,
            undo = right[5] as UndoWatchMutation?
        )
    }

    val uiState: StateFlow<TimelineUiState> = combine(
        repository.timelineEntriesFlow,
        settingsDataStore.settingsFlow,
        selectedViewMode,
        controlsFlow,
        repository.episodeStillsMapFlow
    ) { allDbEntries, settings, mode, ctrl, episodeStillsMap ->
        val disabledBranches = AlternateCutAndBranchEngine.parseDisabledBranches(
            settings.disabledMultiverseBranchesCsv
        )
        val activeCutPack = ChronologyCutWorkshopEngine.findPackById(
            packId = settings.activeChronologyCutPackId,
            customPacksJson = settings.customChronologyPacksJson
        )
        val layerEligible = allDbEntries.filter { entry ->
            AlternateCutAndBranchEngine.isEntryEnabledByBranchMatrix(
                catalog = entry.catalog,
                includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
                disabledBranchesCsv = settings.disabledMultiverseBranchesCsv
            )
        }
        val matureHidden = if (settings.kidSafeFamilyMode) {
            layerEligible.count { ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
        } else {
            0
        }
        val safetyFiltered = if (settings.kidSafeFamilyMode) {
            layerEligible.filter { !ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
        } else {
            layerEligible
        }
        val layerFiltered = if (activeCutPack != null && activeCutPack.strictSubsetOnly) {
            val allowed = (activeCutPack.orderedTmdbIds + activeCutPack.sortOverrides.keys).toSet()
            safetyFiltered.filter { it.catalog.tmdbId in allowed }
        } else {
            safetyFiltered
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

        val activeSnoozeRules = SmartQueueAndSearchEngine.parseActiveSnoozeRules(settings.snoozedQueueRulesJson)
        val snoozedIds = if (activeSnoozeRules.isEmpty()) {
            emptySet()
        } else {
            layerFiltered
                .filter { !it.isWatched && SmartQueueAndSearchEngine.isEntrySnoozed(it, activeSnoozeRules) }
                .mapTo(HashSet()) { it.catalog.tmdbId }
        }

        val narrativeSortedAll = if (activeCutPack != null) {
            ChronologyCutWorkshopEngine.applyPackOverlay(layerFiltered, activeCutPack)
        } else {
            sortEntriesForMode(layerFiltered, TimelineViewMode.NARRATIVE_MULTIVERSE)
        }
        val upNextItem = SmartQueueAndSearchEngine.resolveEffectiveUpNext(narrativeSortedAll, activeSnoozeRules)
        val upNextOrg = upNextItem
            ?.let { MarvelOrganization.fromCatalog(it.catalog) }
            ?: MarvelOrganization.MARVEL_STUDIOS

        val onDeckIds = settings.onDeckTmdbIds
        val onDeckEntries = SmartQueueAndSearchEngine.resolveOnDeckEntries(narrativeSortedAll, onDeckIds)
        val wholeSeriesProgress = SmartQueueAndSearchEngine.computeWholeSeriesProgress(layerFiltered)
        val quickViews = SmartQueueAndSearchEngine.mergeQuickViewPresets(settings.customQuickViewPresetsJson)

        val currentlyWatching = narrativeSortedAll.filter {
            it.isTvMultiEpisode && !it.isWatched && it.effectiveWatchedEpisodes > 0
        }

        val trimmedQuery = ctrl.query.trim()
        val episodeMatchMap: Map<String, EpisodeKeywordMatch> = if (trimmedQuery.length >= 2) {
            layerFiltered.mapNotNull { entry ->
                SmartQueueAndSearchEngine.findMatchingEpisodeInBlock(entry, trimmedQuery)?.let {
                    entry.catalog.tmdbId to it
                }
            }.toMap()
        } else {
            emptyMap()
        }

        val filtered = layerFiltered.filter { entry ->
            val entryOrg = MarvelOrganization.fromCatalog(entry.catalog)
            val matchesOrg = ctrl.orgFilter == null || entryOrg == ctrl.orgFilter
            val matchesEra = ctrl.eraFilter == null || ctrl.eraFilter.containsYear(entry.catalog.inUniverseYearStart)
            val matchesEarth = ctrl.earthFilter == null || entry.catalog.earthId == ctrl.earthFilter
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
                QuickFilterMode.SNOOZED -> entry.catalog.tmdbId in snoozedIds
                QuickFilterMode.AUTO_PLACED -> entry.showNewAutoPlacedBadge || entry.catalog.placementSource.isAutoPlaced
                QuickFilterMode.PINNED -> entry.isUserPinned || entry.catalog.isCustomUserEntry
            }
            val matchesSearch = if (trimmedQuery.isEmpty()) {
                true
            } else {
                entry.catalog.title.contains(trimmedQuery, ignoreCase = true) ||
                    entry.catalog.episodeRangeLabel.contains(trimmedQuery, ignoreCase = true) ||
                    entry.catalog.crossoverHandoffNote.contains(trimmedQuery, ignoreCase = true) ||
                    entry.catalog.earthId.canonicalName.contains(trimmedQuery, ignoreCase = true) ||
                    entry.catalog.sagaName.contains(trimmedQuery, ignoreCase = true) ||
                    entry.catalog.productionStudio.contains(trimmedQuery, ignoreCase = true) ||
                    entryOrg.displayName.contains(trimmedQuery, ignoreCase = true) ||
                    entry.watchState?.continuityNotes?.contains(trimmedQuery, ignoreCase = true) == true ||
                    entry.watchState?.ownedFormats?.any { it.contains(trimmedQuery, ignoreCase = true) } == true ||
                    entry.watchState?.watchedWithTags?.any { it.contains(trimmedQuery, ignoreCase = true) } == true ||
                    episodeMatchMap.containsKey(entry.catalog.tmdbId)
            }
            matchesOrg && matchesEra && matchesEarth && matchesFilter && matchesSearch
        }

        val ordered = if (activeCutPack != null && mode == TimelineViewMode.NARRATIVE_MULTIVERSE) {
            ChronologyCutWorkshopEngine.applyPackOverlay(filtered, activeCutPack)
        } else {
            sortEntriesForMode(filtered, mode)
        }
        val groupedByOrg = ordered
            .groupBy { MarvelOrganization.fromCatalog(it.catalog) }
            .toSortedMap(compareBy { it.sortRank })

        val groupedEarth = if (mode == TimelineViewMode.BY_EARTH) {
            ordered.groupBy { it.catalog.earthId }
                .toSortedMap(compareBy { it.sortRank })
        } else {
            emptyMap()
        }

        val profileStubs = ReleaseRadarAndStubEngine.ticketStubsForProfile(
            rawJson = settings.ticketStubMemoriesJson,
            profileId = settings.activeViewerProfileId
        )
        val todayAnniversaries = CriticAndRankingEngine.findWatchAnniversaries(
            activeEntries = layerFiltered,
            ticketStubs = profileStubs
        )

        TimelineUiState(
            viewMode = mode,
            filterMode = ctrl.filter,
            ownedFormatSubFilter = ctrl.ownedSubFilter,
            sectionedByOrganization = ctrl.sectioned,
            selectedOrganization = ctrl.orgFilter,
            selectedEra = ctrl.eraFilter,
            selectedEarth = ctrl.earthFilter,
            searchQuery = ctrl.query,
            includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
            disabledMultiverseBranches = disabledBranches,
            selectedAlternateCutsJson = settings.selectedAlternateCutsJson,
            activeChronologyCutPack = activeCutPack,
            agslCosmicShadersEnabled = settings.agslCosmicShadersEnabled,
            pureAmoledBlack = settings.pureAmoledBlack,
            kidSafeFamilyMode = settings.kidSafeFamilyMode,
            spoilerShieldLevel = settings.spoilerShieldLevel,
            spottedCreatorCameoIds = settings.spottedCreatorCameoIds,
            ticketStubs = profileStubs,
            eloRankingsJson = settings.eloRankingsJson,
            tierOverridesJson = settings.tierOverridesJson,
            fourPillarRatingsJson = settings.fourPillarRatingsJson,
            watchAnniversaries = todayAnniversaries,
            hiddenMatureCount = matureHidden,
            swipeActionsEnabled = settings.swipeActionsEnabled,
            activeProfileId = settings.activeViewerProfileId,
            activeProfileName = settings.activeViewerProfileName,
            savedExpandedOrgsCsv = settings.expandedOrganizationsCsv,
            isRefreshing = ctrl.refreshing,
            statusBannerMessage = ctrl.banner,
            latestUndoMutation = ctrl.undo,
            activeEntries = layerFiltered,
            currentlyWatchingEntries = currentlyWatching,
            onDeckTmdbIds = onDeckIds,
            onDeckEntries = onDeckEntries,
            quickViewPresets = quickViews,
            activeQuickViewPresetId = ctrl.presetId,
            activeSnoozeRules = activeSnoozeRules,
            snoozedTmdbIds = snoozedIds,
            wholeSeriesProgressBySeriesId = wholeSeriesProgress,
            episodeMatchesByBlockId = episodeMatchMap,
            orderedEntries = ordered,
            groupedByOrganization = groupedByOrg,
            organizationSummaries = orgSummaries,
            groupedByEarth = groupedEarth,
            upNextEntry = upNextItem,
            upNextOrganization = upNextOrg,
            totalCatalogCount = layerFiltered.size,
            watchedCount = layerFiltered.count { it.isWatched },
            unconfirmedAutoPlacedCount = layerFiltered.count { it.showNewAutoPlacedBadge },
            episodeStillUrlsByKey = episodeStillsMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimelineUiState()
    )

    fun recordEloFaceOffMatch(
        leftEntry: TimelineEntryRelation,
        rightEntry: TimelineEntryRelation,
        outcome: EloMatchOutcome
    ) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updated = CriticAndRankingEngine.recordEloMatchResult(
                rawJson = snap.eloRankingsJson,
                profileId = snap.activeViewerProfileId,
                leftEntry = leftEntry,
                rightEntry = rightEntry,
                outcome = outcome
            )
            settingsDataStore.setEloRankingsJson(updated)
        }
    }

    fun resetProfileEloRankings() {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val cleared = CriticAndRankingEngine.resetProfileEloRecords(
                rawJson = snap.eloRankingsJson,
                profileId = snap.activeViewerProfileId
            )
            settingsDataStore.setEloRankingsJson(cleared)
        }
    }

    fun setStudioTierOverride(tmdbId: String, tierCode: String?) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updated = CriticAndRankingEngine.upsertTierOverride(
                rawJson = snap.tierOverridesJson,
                profileId = snap.activeViewerProfileId,
                tmdbId = tmdbId,
                tierCode = tierCode
            )
            settingsDataStore.setTierOverridesJson(updated)
        }
    }

    fun clearStudioTierOverrides() {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val cleared = CriticAndRankingEngine.clearProfileTierOverrides(
                rawJson = snap.tierOverridesJson,
                profileId = snap.activeViewerProfileId
            )
            settingsDataStore.setTierOverridesJson(cleared)
        }
    }

    fun saveFourPillarSubRating(subRating: FourPillarSubRating) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updated = CriticAndRankingEngine.upsertFourPillarSubRating(
                rawJson = snap.fourPillarRatingsJson,
                updated = subRating.copy(
                    profileId = snap.activeViewerProfileId,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            settingsDataStore.setFourPillarRatingsJson(updated)
        }
    }

    fun clearFourPillarSubRating(tmdbId: String) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updated = CriticAndRankingEngine.deleteFourPillarSubRating(
                rawJson = snap.fourPillarRatingsJson,
                profileId = snap.activeViewerProfileId,
                tmdbId = tmdbId
            )
            settingsDataStore.setFourPillarRatingsJson(updated)
        }
    }

    fun saveTicketStubMemory(stub: TicketStubMemory) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updatedJson = ReleaseRadarAndStubEngine.upsertTicketStub(
                rawJson = snap.ticketStubMemoriesJson,
                updated = stub.copy(
                    profileId = snap.activeViewerProfileId,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            settingsDataStore.setTicketStubMemoriesJson(updatedJson)
            statusBanner.value = "Saved collectible ticket stub (${stub.resolvedFormat.label}) for \"${stub.titleSnapshot}\"."
        }
    }

    fun deleteTicketStubMemory(tmdbId: String) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val updatedJson = ReleaseRadarAndStubEngine.deleteTicketStub(
                rawJson = snap.ticketStubMemoriesJson,
                profileId = snap.activeViewerProfileId,
                tmdbId = tmdbId
            )
            settingsDataStore.setTicketStubMemoriesJson(updatedJson)
        }
    }

    fun logScannedPhysicalDiscFormat(entry: TimelineEntryRelation, formatLabel: String) {
        val cleanFormat = formatLabel.trim().ifBlank { "4K UHD" }
        viewModelScope.launch {
            repository.batchApplyMultiSelectPatch(
                tmdbIds = listOf(entry.catalog.tmdbId),
                addOwnedFormats = listOf(cleanFormat)
            )
            statusBanner.value = "Logged $cleanFormat physical ownership for \"${entry.catalog.title}\"."
        }
    }

    fun toggleSpottedCreatorCameo(cameoId: String) {
        viewModelScope.launch {
            settingsDataStore.toggleSpottedCreatorCameo(cameoId)
        }
    }

    fun setSpoilerShieldLevel(level: SpoilerShieldLevel) {
        viewModelScope.launch {
            settingsDataStore.setSpoilerShieldLevel(level)
        }
    }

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
        activePresetId.value = null
        selectedViewMode.value = mode
    }

    fun setFilterMode(mode: QuickFilterMode) {
        activePresetId.value = null
        selectedFilterMode.value = mode
    }

    fun setOwnedFormatSubFilter(subFilter: OwnedFormatSubFilter) {
        activePresetId.value = null
        selectedOwnedFormatFilter.value = subFilter
    }

    fun setSectionedByOrganization(enabled: Boolean) {
        sectionedByOrganization.value = enabled
    }

    fun setSelectedOrganization(organization: MarvelOrganization?) {
        activePresetId.value = null
        selectedOrganization.value = if (organization == null || selectedOrganization.value == organization) null else organization
    }

    fun setSelectedEra(era: McuHistoricalEra?) {
        activePresetId.value = null
        selectedEra.value = if (era == null || selectedEra.value == era) null else era
    }

    fun setSelectedEarth(earth: EarthId?) {
        activePresetId.value = null
        selectedEarth.value = if (earth == null || selectedEarth.value == earth) null else earth
    }

    fun applyQuickViewPreset(preset: TimelineQuickViewPreset) {
        if (activePresetId.value == preset.id) {
            // Tapping active preset again resets to clean All Narrative view
            activePresetId.value = null
            selectedViewMode.value = TimelineViewMode.NARRATIVE_MULTIVERSE
            selectedFilterMode.value = QuickFilterMode.ALL
            selectedOwnedFormatFilter.value = OwnedFormatSubFilter.ALL_OWNED
            selectedOrganization.value = null
            selectedEra.value = null
            selectedEarth.value = null
            return
        }
        selectedViewMode.value = preset.resolvedViewMode
        selectedFilterMode.value = runCatching { QuickFilterMode.valueOf(preset.filterModeName) }
            .getOrDefault(QuickFilterMode.ALL)
        selectedOwnedFormatFilter.value = runCatching { OwnedFormatSubFilter.valueOf(preset.ownedSubFilterName) }
            .getOrDefault(OwnedFormatSubFilter.ALL_OWNED)
        selectedOrganization.value = preset.resolvedOrganization
        selectedEra.value = preset.resolvedEra
        selectedEarth.value = preset.resolvedEarthFilter
        activePresetId.value = preset.id

        viewModelScope.launch {
            preset.kidSafeOnly?.let { settingsDataStore.setKidSafeFamilyMode(it) }
            preset.coreMcuOnly?.let { settingsDataStore.setIncludeExpandedLegacyLayer(!it) }
        }
    }

    fun saveCurrentViewAsPreset(rawName: String) {
        val cleanName = rawName.trim().take(36)
        if (cleanName.isBlank()) return
        val current = uiState.value
        val newPreset = TimelineQuickViewPreset(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            viewModeName = current.viewMode.name,
            filterModeName = current.filterMode.name,
            ownedSubFilterName = current.ownedFormatSubFilter.name,
            organizationName = current.selectedOrganization?.name,
            eraName = current.selectedEra?.name,
            earthIdName = current.selectedEarth?.name,
            kidSafeOnly = if (current.kidSafeFamilyMode) true else null,
            coreMcuOnly = if (!current.includeExpandedLegacyLayer) true else null,
            isBuiltIn = false
        )
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val existingCustom = SmartQueueAndSearchEngine.decodeCustomQuickViewPresets(snap.customQuickViewPresetsJson)
            val updated = existingCustom + newPreset
            settingsDataStore.setCustomQuickViewPresetsJson(
                SmartQueueAndSearchEngine.encodeCustomQuickViewPresets(updated)
            )
            activePresetId.value = newPreset.id
            statusBanner.value = "Saved Quick View preset \"$cleanName\"."
        }
    }

    fun deleteCustomQuickViewPreset(presetId: String) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val existingCustom = SmartQueueAndSearchEngine.decodeCustomQuickViewPresets(snap.customQuickViewPresetsJson)
            val updated = existingCustom.filterNot { it.id == presetId }
            settingsDataStore.setCustomQuickViewPresetsJson(
                SmartQueueAndSearchEngine.encodeCustomQuickViewPresets(updated)
            )
            if (activePresetId.value == presetId) {
                activePresetId.value = null
            }
            statusBanner.value = "Removed custom Quick View preset."
        }
    }

    fun addSnoozeRule(rule: SnoozedQueueRule, onAfterSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val active = SmartQueueAndSearchEngine.parseActiveSnoozeRules(snap.snoozedQueueRulesJson)
            val merged = active.filterNot { it.ruleKey == rule.ruleKey } + rule
            settingsDataStore.setSnoozedQueueRulesJson(
                SmartQueueAndSearchEngine.encodeSnoozeRules(merged)
            )
            statusBanner.value = "Snoozed ${rule.displayLabel} — Up Next advanced automatically."
            onAfterSaved()
        }
    }

    fun removeSnoozeRule(ruleKey: String, onAfterSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val active = SmartQueueAndSearchEngine.parseActiveSnoozeRules(snap.snoozedQueueRulesJson)
            val remaining = active.filterNot { it.ruleKey == ruleKey }
            settingsDataStore.setSnoozedQueueRulesJson(
                SmartQueueAndSearchEngine.encodeSnoozeRules(remaining)
            )
            statusBanner.value = "Resumed snoozed continuity queue item."
            onAfterSaved()
        }
    }

    fun clearAllSnoozeRules(onAfterSaved: () -> Unit = {}) {
        viewModelScope.launch {
            settingsDataStore.setSnoozedQueueRulesJson("")
            if (selectedFilterMode.value == QuickFilterMode.SNOOZED) {
                selectedFilterMode.value = QuickFilterMode.ALL
            }
            statusBanner.value = "Cleared all snoozed queue rules."
            onAfterSaved()
        }
    }

    fun toggleOnDeckPin(tmdbId: String) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val current = snap.onDeckTmdbIds.toMutableList()
            val entryTitle = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == tmdbId }?.catalog?.title ?: "Entry"
            if (tmdbId in current) {
                current.remove(tmdbId)
                settingsDataStore.setOnDeckTmdbIds(current)
                statusBanner.value = "Unpinned \"$entryTitle\" from On Deck queue."
            } else {
                if (current.size >= 5) {
                    statusBanner.value = "On Deck holds up to 5 priority blocks — replaced oldest slot with \"$entryTitle\"."
                    current.removeAt(0)
                } else {
                    statusBanner.value = "Pinned \"$entryTitle\" to On Deck priority queue (${current.size + 1}/5)."
                }
                current.add(tmdbId)
                settingsDataStore.setOnDeckTmdbIds(current)
            }
        }
    }

    fun moveOnDeckItem(tmdbId: String, delta: Int) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val current = snap.onDeckTmdbIds.toMutableList()
            val idx = current.indexOf(tmdbId)
            val target = idx + delta
            if (idx >= 0 && target in current.indices) {
                val item = current.removeAt(idx)
                current.add(target, item)
                settingsDataStore.setOnDeckTmdbIds(current)
            }
        }
    }

    fun pinBatchToOnDeck(tmdbIds: List<String>) {
        if (tmdbIds.isEmpty()) return
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val combined = (snap.onDeckTmdbIds + tmdbIds).distinct().takeLast(5)
            settingsDataStore.setOnDeckTmdbIds(combined)
            statusBanner.value = "Pinned ${tmdbIds.size.coerceAtMost(5)} title(s) to On Deck priority queue."
        }
    }

    fun applyMultiSelectBatchAction(
        tmdbIds: List<String>,
        summaryLabel: String,
        markWatched: Boolean? = null,
        watchedDateOverride: String? = null,
        addWatchedWithTags: List<String> = emptyList(),
        addOwnedFormats: List<String> = emptyList(),
        targetWatchlistId: String? = null,
        newWatchlistName: String? = null
    ) {
        if (tmdbIds.isEmpty()) return
        viewModelScope.launch {
            if (markWatched != null || !watchedDateOverride.isNullOrBlank() ||
                addWatchedWithTags.isNotEmpty() || addOwnedFormats.isNotEmpty()
            ) {
                val priorMap = repository.batchApplyMultiSelectPatch(
                    tmdbIds = tmdbIds,
                    markWatched = markWatched,
                    watchedDateOverride = watchedDateOverride,
                    addWatchedWithTags = addWatchedWithTags,
                    addOwnedFormats = addOwnedFormats
                )
                latestUndoMutation.value = UndoWatchMutation(
                    actionId = System.currentTimeMillis(),
                    message = "$summaryLabel (${tmdbIds.size} selected)",
                    priorStates = priorMap
                )
            }
            if (!newWatchlistName.isNullOrBlank()) {
                val wl = CustomWatchlistEntity(
                    listId = "batch_${System.currentTimeMillis()}",
                    name = newWatchlistName.trim(),
                    description = "Created from Timeline multi-select (${tmdbIds.size} blocks)",
                    tmdbIds = tmdbIds.distinct(),
                    createdAtEpochMs = System.currentTimeMillis()
                )
                repository.saveCustomWatchlist(wl)
                statusBanner.value = "Created watchlist \"${wl.name}\" with ${tmdbIds.size} blocks."
            } else if (!targetWatchlistId.isNullOrBlank()) {
                val existing = customWatchlists.value.firstOrNull { it.listId == targetWatchlistId }
                if (existing != null) {
                    val merged = (existing.tmdbIds + tmdbIds).distinct()
                    repository.saveCustomWatchlist(existing.copy(tmdbIds = merged))
                    statusBanner.value = "Added ${tmdbIds.size} blocks to \"${existing.name}\"."
                }
            }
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

    fun setMultiverseBranchEnabled(branch: MultiverseBranchLayer, enabled: Boolean) {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val nextCsv = AlternateCutAndBranchEngine.toggleBranchInCsv(
                existingCsv = snap.disabledMultiverseBranchesCsv,
                branch = branch,
                enabled = enabled
            )
            settingsDataStore.setDisabledMultiverseBranchesCsv(nextCsv)
            if (enabled && branch != MultiverseBranchLayer.CORE_MCU && !snap.includeExpandedLegacyLayer) {
                settingsDataStore.setIncludeExpandedLegacyLayer(true)
            }
        }
    }

    fun resetMultiverseBranches() {
        viewModelScope.launch {
            settingsDataStore.setDisabledMultiverseBranchesCsv("")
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

    fun toggleSpecificEpisode(tmdbId: String, episodeNumber: Int) {
        val currentEntry = uiState.value.activeEntries.firstOrNull { it.catalog.tmdbId == tmdbId } ?: return
        val bounds = currentEntry.episodeBounds
        if (episodeNumber !in bounds) return
        val priorState = currentEntry.watchState
        val priorMap = mapOf(tmdbId to priorState)

        val currentChecked = currentEntry.effectiveCheckedEpisodeSet.toMutableSet()
        val nowChecked = if (episodeNumber in currentChecked) {
            currentChecked.remove(episodeNumber)
            false
        } else {
            currentChecked.add(episodeNumber)
            true
        }
        val sortedChecked = currentChecked.sorted()
        val allBlockEpsDone = bounds.all { it in currentChecked }
        val handoff = if (!currentEntry.isWatched && allBlockEpsDone) resolveHandoffTarget(currentEntry) else null

        val updated = (priorState ?: UserWatchStateEntity(tmdbId = tmdbId)).copy(
            isWatched = allBlockEpsDone,
            watchedDate = if (allBlockEpsDone) {
                priorState?.watchedDate ?: java.time.LocalDate.now().toString()
            } else {
                priorState?.watchedDate
            },
            watchedEpisodesCount = sortedChecked.size,
            checkedEpisodeNumbers = sortedChecked
        )

        viewModelScope.launch {
            repository.saveUserWatchState(updated)
            val actionVerb = if (nowChecked) "Checked" else "Unchecked"
            val handoffMsg = handoff?.let { " • Next: ${it.catalog.title}" }.orEmpty()
            latestUndoMutation.value = UndoWatchMutation(
                actionId = System.currentTimeMillis(),
                message = "$actionVerb E$episodeNumber of \"${currentEntry.catalog.title}\"$handoffMsg",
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
