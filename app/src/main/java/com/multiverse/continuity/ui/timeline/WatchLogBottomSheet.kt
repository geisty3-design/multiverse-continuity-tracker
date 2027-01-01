package com.multiverse.continuity.ui.timeline

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.data.repository.EpisodePacingTag
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine
import com.multiverse.continuity.domain.continuity.BingePaceCalculator
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.FourPillarSubRating
import com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.domain.continuity.SnoozedQueueRule
import com.multiverse.continuity.domain.continuity.TicketFormatCrest
import com.multiverse.continuity.domain.continuity.TicketStubMemory
import com.multiverse.continuity.domain.continuity.TicketVisualTheme
import com.multiverse.continuity.domain.lore.MicroChronologyCatalog
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.domain.lore.WorldBuildingAndCameoCatalog
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.components.StreamerDeepLinker
import com.multiverse.continuity.ui.components.rememberWatcherSpeechNarrator
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class SheetDetailTab(val label: String) {
    WATCH_LOG("Watch Log"),
    CONTINUITY_LORE("Continuity & Lore"),
    THEATER_TIMER("Theater Timer")
}

private enum class EpisodeChecklistFilter(val label: String) {
    ALL("All"),
    ESSENTIAL_CANON("Core & Crossovers"),
    STARRED("★ Starred"),
    WITH_NOTES("📝 Notes")
}

private val PRESET_WATCH_TAGS = listOf(
    "Opening Night",
    "IMAX",
    "Disney+",
    "Solo",
    "With Friends",
    "Family",
    "Rewatch"
)

private val OWNED_FORMAT_OPTIONS = listOf(
    "4K UHD",
    "Steelbook",
    "Blu-ray",
    "DVD",
    "Digital",
    "Disney+"
)

private val episodeNotesJsonCodec = Json { ignoreUnknownKeys = true }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun WatchLogBottomSheet(
    entry: TimelineEntryRelation,
    activeEntries: List<TimelineEntryRelation> = emptyList(),
    watcherEngine: WatcherContinuityEngine? = null,
    initialFocusEpisodeNumber: Int? = null,
    isOnDeckPinned: Boolean = false,
    isSnoozed: Boolean = false,
    spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    spottedCreatorCameoIds: Set<String> = emptySet(),
    onToggleSpottedCreatorCameo: ((String) -> Unit)? = null,
    activeProfileId: String = "default",
    existingTicketStub: TicketStubMemory? = null,
    onSaveTicketStub: ((TicketStubMemory) -> Unit)? = null,
    onDeleteTicketStub: ((String) -> Unit)? = null,
    existingFourPillarRating: FourPillarSubRating? = null,
    onSaveFourPillarRating: ((FourPillarSubRating) -> Unit)? = null,
    onClearFourPillarRating: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (UserWatchStateEntity) -> Unit,
    onResetPin: (String) -> Unit,
    onSelectAnotherEntry: ((TimelineEntryRelation) -> Unit)? = null,
    onMarkEverythingPriorWatched: ((String) -> Unit)? = null,
    onJumpToPrepPlanner: ((String) -> Unit)? = null,
    onSaveWatcherThread: ((SavedWatcherThreadEntity) -> Unit)? = null,
    onDeleteCustomEntry: ((String, String) -> Unit)? = null,
    onToggleOnDeckPin: ((String) -> Unit)? = null,
    onAddSnoozeRule: ((SnoozedQueueRule) -> Unit)? = null,
    onClearEntrySnooze: (() -> Unit)? = null,
    loadStreamingProviders: (suspend (MediaCatalogEntity) -> List<String>)? = null,
    loadOfficialVideoLinks: (suspend (MediaCatalogEntity) -> MultiverseRepository.OfficialVideoLinks)? = null,
    loadBlockEpisodes: (suspend (MediaCatalogEntity) -> List<EpisodeDetailEntity>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localSettingsStore = remember(context) { AppSettingsDataStore(context.applicationContext) }
    val liveSettings by localSettingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettingsSnapshot()
    )
    val alternateCutCatalog = remember(entry.catalog.tmdbId) {
        AlternateCutAndBranchEngine.alternateCutsFor(entry.catalog.tmdbId)
    }
    val selectedAlternateCut = remember(
        entry.catalog.tmdbId,
        liveSettings.selectedAlternateCutsJson,
        activeProfileId
    ) {
        AlternateCutAndBranchEngine.selectedCutFor(
            rawJson = liveSettings.selectedAlternateCutsJson,
            profileId = activeProfileId,
            tmdbId = entry.catalog.tmdbId
        )
    }
    val effectiveRuntimeMinutes = selectedAlternateCut?.runtimeMinutes ?: entry.catalog.runtimeMinutes
    val speechNarrator = rememberWatcherSpeechNarrator()
    val maxSheetBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = entry.watchState
    val totalEps = entry.totalEpisodes
    val episodeBounds = remember(entry.catalog.tmdbId, totalEps) {
        MultiverseRepository.parseEpisodeBounds(entry.catalog).toList()
    }

    val contentRating = remember(entry.catalog.tmdbId, entry.catalog.contentRating) {
        ContentAdvisoryCatalog.ratingFor(entry.catalog)
    }
    val isMatureRating = remember(entry.catalog.tmdbId, entry.catalog.contentRating) {
        ContentAdvisoryCatalog.isMatureRestricted(entry.catalog)
    }
    val comicPointer = remember(entry.catalog.tmdbId) {
        ContentAdvisoryCatalog.comicSourcePointerFor(entry.catalog)
    }
    val unlockImpact = remember(entry.catalog.tmdbId, activeEntries) {
        ContinuityGraphAnalyzer.computeDownstreamUnlockImpact(entry.catalog.tmdbId, activeEntries)
    }
    val sceneBreakdown = remember(entry.catalog.tmdbId) {
        MicroChronologyCatalog.sceneBreakdownFor(entry.catalog.tmdbId)
    }
    val multiverseCameos = remember(entry.catalog.tmdbId) {
        WorldBuildingAndCameoCatalog.cameosForProject(entry.catalog.tmdbId)
    }
    val creatorCameos = remember(entry.catalog.tmdbId) {
        WorldBuildingAndCameoCatalog.creatorCameosForProject(entry.catalog.tmdbId)
    }
    val relicTimelines = remember(entry.catalog.tmdbId) {
        WorldBuildingAndCameoCatalog.relicsInvolvingProject(entry.catalog.tmdbId)
    }
    val musicalLeitmotif = remember(entry.catalog.tmdbId) {
        WorldBuildingAndCameoCatalog.musicalLeitmotifFor(entry.catalog.tmdbId)
    }
    val worldBuildingThreads = remember(entry.catalog.tmdbId) {
        WorldBuildingAndCameoCatalog.worldBuildingThreadsForProject(entry.catalog.tmdbId)
    }
    var revealedCameoIds by remember(entry.catalog.tmdbId) { mutableStateOf<Set<String>>(emptySet()) }
    var revealedSceneSpoilerIndices by remember(entry.catalog.tmdbId) { mutableStateOf<Set<Int>>(emptySet()) }

    val activeTheaterSession by WearSyncBridge.theaterSessionFlow.collectAsStateWithLifecycle()
    val isThisInTheater = activeTheaterSession?.tmdbId == entry.catalog.tmdbId

    val availableTabs = remember(entry.isTvMultiEpisode) {
        if (entry.isTvMultiEpisode) {
            listOf(SheetDetailTab.WATCH_LOG, SheetDetailTab.CONTINUITY_LORE)
        } else {
            listOf(SheetDetailTab.WATCH_LOG, SheetDetailTab.CONTINUITY_LORE, SheetDetailTab.THEATER_TIMER)
        }
    }
    var selectedTab by remember(entry.catalog.tmdbId, initialFocusEpisodeNumber) {
        mutableStateOf(
            if (initialFocusEpisodeNumber != null) SheetDetailTab.WATCH_LOG
            else if (isThisInTheater && !entry.isTvMultiEpisode) SheetDetailTab.THEATER_TIMER
            else SheetDetailTab.WATCH_LOG
        )
    }

    var streamingProviders by remember(entry.catalog.tmdbId) { mutableStateOf<List<String>>(emptyList()) }
    var officialVideos by remember(entry.catalog.tmdbId) {
        mutableStateOf(
            MultiverseRepository.OfficialVideoLinks(
                trailerUrl = ContentAdvisoryCatalog.officialTrailerUrl(entry.catalog),
                trailerLabel = "Trailer",
                featuretteUrl = ContentAdvisoryCatalog.officialFeaturetteUrl(entry.catalog),
                featuretteLabel = "Featurette",
                isDirectTmdbYoutubeVideo = false
            )
        )
    }
    var blockEpisodes by remember(entry.catalog.tmdbId) { mutableStateOf<List<EpisodeDetailEntity>>(emptyList()) }
    var expandEpisodeChecklist by remember(entry.catalog.tmdbId, initialFocusEpisodeNumber) {
        mutableStateOf(
            initialFocusEpisodeNumber != null ||
                entry.catalog.episodeRangeLabel.isNotBlank() ||
                totalEps <= 12
        )
    }
    val focusedEpisodeRequester = remember(entry.catalog.tmdbId, initialFocusEpisodeNumber) {
        BringIntoViewRequester()
    }
    var showConfirmPriorCatchUp by remember(entry.catalog.tmdbId) { mutableStateOf(false) }
    var showConfirmDeleteCustom by remember(entry.catalog.tmdbId) { mutableStateOf(false) }
    var showSnoozeDialog by remember(entry.catalog.tmdbId) { mutableStateOf(false) }

    var primerLoading by remember(entry.catalog.tmdbId) { mutableStateOf(false) }
    var primerMarkdown by remember(entry.catalog.tmdbId) { mutableStateOf<String?>(null) }
    var primerPoweredByGemini by remember(entry.catalog.tmdbId) { mutableStateOf(false) }
    var primerSavedToBriefings by remember(entry.catalog.tmdbId) { mutableStateOf(false) }

    var isWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.isWatched ?: false)
    }
    var watchedEpisodes by remember(entry.catalog.tmdbId) {
        mutableIntStateOf(entry.effectiveWatchedEpisodes)
    }
    var checkedEpisodes by remember(entry.catalog.tmdbId) {
        val initialSet = when {
            existing?.checkedEpisodeNumbers?.isNotEmpty() == true ->
                existing.checkedEpisodeNumbers.filter { it in episodeBounds }.toSet()
            entry.effectiveWatchedEpisodes > 0 ->
                episodeBounds.take(entry.effectiveWatchedEpisodes).toSet()
            else -> emptySet()
        }
        mutableStateOf(initialSet)
    }
    var starredEpisodes by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.starredEpisodeNumbers?.toSet() ?: emptySet())
    }
    var episodeNotesMap by remember(entry.catalog.tmdbId) {
        val parsed = runCatching {
            val raw = existing?.episodeNotesJson.orEmpty()
            if (raw.isBlank() || raw == "{}") emptyMap<String, String>()
            else episodeNotesJsonCodec.decodeFromString<Map<String, String>>(raw)
        }.getOrDefault(emptyMap())
        mutableStateOf(parsed)
    }
    var editingNoteEpisodeNum by remember(entry.catalog.tmdbId) { mutableStateOf<Int?>(null) }
    var revealedEpisodeSynopses by remember(entry.catalog.tmdbId) { mutableStateOf<Set<Int>>(emptySet()) }
    var episodeFilter by remember(entry.catalog.tmdbId) { mutableStateOf(EpisodeChecklistFilter.ALL) }

    val crossoverHandoffTarget = remember(entry.catalog.tmdbId, entry.catalog.crossoverHandoffNote, activeEntries) {
        if (entry.catalog.crossoverHandoffNote.isBlank() || activeEntries.isEmpty()) {
            null
        } else {
            val sorted = activeEntries.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )
            val idx = sorted.indexOfFirst { it.catalog.tmdbId == entry.catalog.tmdbId }
            if (idx >= 0) sorted.getOrNull(idx + 1) else null
        }
    }

    var ownedFormats by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.ownedFormats?.toSet() ?: emptySet())
    }
    var rewatchCount by remember(entry.catalog.tmdbId) {
        mutableIntStateOf(existing?.rewatchCount ?: 0)
    }
    var rewatchDates by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.rewatchHistoryDates ?: emptyList())
    }
    var midCreditsWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.midCreditsWatched ?: false)
    }
    var postCreditsWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.postCreditsWatched ?: false)
    }
    var revealPostCreditsHint by remember(entry.catalog.tmdbId, spoilerShieldLevel) {
        mutableStateOf(spoilerShieldLevel.shouldRevealTwistOrCameo(existing?.isWatched == true))
    }
    var watchedDate by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.watchedDate.orEmpty())
    }
    var selectedTags by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.watchedWithTags?.toSet() ?: emptySet())
    }
    var customTagDraft by remember(entry.catalog.tmdbId) { mutableStateOf("") }
    var hasRating by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.personalRating != null)
    }
    var ratingValue by remember(entry.catalog.tmdbId) {
        mutableFloatStateOf(existing?.personalRating ?: 4.0f)
    }
    var continuityNotes by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.continuityNotes.orEmpty())
    }

    val hasExtraDiaryData = continuityNotes.isNotBlank() ||
        selectedTags.isNotEmpty() ||
        ownedFormats.isNotEmpty() ||
        rewatchCount > 0
    var expandExtraLogDetails by remember(entry.catalog.tmdbId) {
        mutableStateOf(hasExtraDiaryData)
    }

    val weeklyDropSchedule = remember(entry.catalog.tmdbId, entry.isWatched, entry.effectiveWatchedEpisodes, entry.watchState?.checkedEpisodeNumbers) {
        ReleaseRadarAndStubEngine.computeWeeklyEpisodeDrops(entry)
    }
    val startTodayPace = remember(entry.catalog.tmdbId, entry.isWatched, entry.catalog.releaseDate, activeEntries) {
        if (entry.isWatched || entry.catalog.prerequisiteTmdbIds.isEmpty() || activeEntries.isEmpty()) {
            null
        } else {
            val prep = ContinuityGraphAnalyzer.computePrepPlan(
                targetTmdbId = entry.catalog.tmdbId,
                allActiveEntries = activeEntries,
                includeTransitiveChain = true,
                unwatchedOnly = false,
                dailyHoursBudget = 2.0f
            )
            val unwatchedPrereqs = prep?.orderedPrerequisites?.filter { !it.isWatched }.orEmpty()
            BingePaceCalculator.computeStartTodayPace(
                unwatchedPrerequisites = unwatchedPrereqs,
                targetReleaseDateIso = entry.catalog.releaseDate
            )
        }
    }

    var expandTicketStubEditor by remember(entry.catalog.tmdbId, existingTicketStub != null) {
        mutableStateOf(existingTicketStub != null)
    }
    var stubFormat by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.resolvedFormat ?: TicketFormatCrest.IMAX_LASER)
    }
    var stubTheme by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.resolvedTheme ?: TicketVisualTheme.COSMIC_GOLD)
    }
    var stubVenue by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.venueOrTheater.orEmpty())
    }
    var stubSeat by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.auditoriumOrSeat.orEmpty())
    }
    var stubDateIso by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(
            existingTicketStub?.screeningDateIso?.ifBlank { existing?.watchedDate.orEmpty() }
                ?: existing?.watchedDate.orEmpty()
        )
    }
    var stubCompanions by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.companionsLabel.orEmpty())
    }
    var stubMemoryNote by remember(entry.catalog.tmdbId, existingTicketStub) {
        mutableStateOf(existingTicketStub?.memoryQuoteOrNote.orEmpty())
    }
    var ticketStubStatusNote by remember(entry.catalog.tmdbId) {
        mutableStateOf<String?>(null)
    }

    fun buildCurrentTicketStubDraft(): TicketStubMemory = TicketStubMemory(
        profileId = activeProfileId,
        tmdbId = entry.catalog.tmdbId,
        titleSnapshot = entry.catalog.title,
        earthCanonicalName = entry.catalog.earthId.canonicalName,
        formatName = stubFormat.name,
        themeName = stubTheme.name,
        venueOrTheater = stubVenue.trim(),
        auditoriumOrSeat = stubSeat.trim(),
        screeningDateIso = stubDateIso.trim().ifBlank {
            watchedDate.trim().ifBlank { LocalDate.now().toString() }
        },
        companionsLabel = stubCompanions.trim(),
        memoryQuoteOrNote = stubMemoryNote.trim(),
        starRatingSnapshot = if (hasRating) ratingValue else null,
        updatedAtEpochMs = System.currentTimeMillis()
    )

    val seedPillarScore = existing?.personalRating ?: 4.0f
    var expandFourPillarSliders by remember(entry.catalog.tmdbId, existingFourPillarRating != null) {
        mutableStateOf(existingFourPillarRating != null)
    }
    var fourPillarsEditedOrEnabled by remember(entry.catalog.tmdbId, existingFourPillarRating != null) {
        mutableStateOf(existingFourPillarRating != null)
    }
    var pillarStory by remember(entry.catalog.tmdbId, existingFourPillarRating) {
        mutableFloatStateOf(existingFourPillarRating?.storyScore ?: seedPillarScore)
    }
    var pillarActionCraft by remember(entry.catalog.tmdbId, existingFourPillarRating) {
        mutableFloatStateOf(existingFourPillarRating?.actionCraftScore ?: seedPillarScore)
    }
    var pillarCastVillain by remember(entry.catalog.tmdbId, existingFourPillarRating) {
        mutableFloatStateOf(existingFourPillarRating?.castVillainScore ?: seedPillarScore)
    }
    var pillarMultiverseImpact by remember(entry.catalog.tmdbId, existingFourPillarRating) {
        mutableFloatStateOf(existingFourPillarRating?.multiverseImpactScore ?: seedPillarScore)
    }

    fun buildCurrentFourPillarDraft(): FourPillarSubRating = FourPillarSubRating(
        profileId = activeProfileId,
        tmdbId = entry.catalog.tmdbId,
        storyScore = pillarStory,
        actionCraftScore = pillarActionCraft,
        castVillainScore = pillarCastVillain,
        multiverseImpactScore = pillarMultiverseImpact,
        updatedAtEpochMs = System.currentTimeMillis()
    )

    fun buildCurrentWatchStateEntity(forceComplete: Boolean = false): UserWatchStateEntity {
        val finalWatched = forceComplete || isWatched || watchedEpisodes >= totalEps
        val finalEps = if (finalWatched) totalEps else watchedEpisodes.coerceIn(0, totalEps)
        val finalCheckedList = if (finalWatched) {
            episodeBounds
        } else {
            checkedEpisodes.sorted()
        }
        val cleanNotesJson = if (episodeNotesMap.isEmpty()) {
            "{}"
        } else {
            episodeNotesJsonCodec.encodeToString(episodeNotesMap)
        }
        val resolvedDate = watchedDate.trim().takeIf { it.isNotEmpty() }
            ?: if (finalWatched) LocalDate.now().toString() else null
        return UserWatchStateEntity(
            tmdbId = entry.catalog.tmdbId,
            isWatched = finalWatched,
            watchedDate = resolvedDate,
            watchedWithTags = selectedTags.toList(),
            personalRating = if (hasRating) ratingValue else null,
            continuityNotes = continuityNotes.trim(),
            customSortOverrideKey = existing?.customSortOverrideKey,
            watchedEpisodesCount = finalEps,
            midCreditsWatched = midCreditsWatched,
            postCreditsWatched = postCreditsWatched,
            checkedEpisodeNumbers = finalCheckedList,
            rewatchCount = rewatchCount.coerceAtLeast(0),
            rewatchHistoryDates = rewatchDates,
            starredEpisodeNumbers = starredEpisodes.sorted(),
            episodeNotesJson = cleanNotesJson,
            ownedFormats = ownedFormats.toList()
        )
    }

    LaunchedEffect(entry.catalog.tmdbId, loadStreamingProviders, loadOfficialVideoLinks, loadBlockEpisodes) {
        if (loadStreamingProviders != null) {
            streamingProviders = loadStreamingProviders(entry.catalog)
        }
        if (loadOfficialVideoLinks != null) {
            officialVideos = loadOfficialVideoLinks(entry.catalog)
        }
        if (entry.isTvMultiEpisode && loadBlockEpisodes != null) {
            blockEpisodes = loadBlockEpisodes(entry.catalog)
        }
    }

    val primaryStreamerTarget = remember(entry.catalog.tmdbId, streamingProviders) {
        StreamerDeepLinker.resolvePrimaryTarget(entry.catalog, streamingProviders)
    }

    ModalBottomSheet(
        onDismissRequest = {
            speechNarrator.stop()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Sticky Header: Poster + Title + Content Rating Pill + Streamer / Trailer / Featurette Quick Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                MultiversePosterThumbnail(
                    catalog = entry.catalog,
                    modifier = Modifier
                        .width(64.dp)
                        .height(94.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.catalog.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val runtimeSummary = if (selectedAlternateCut != null && !selectedAlternateCut.isTheatricalDefault) {
                            "${effectiveRuntimeMinutes}m (${selectedAlternateCut.label} • ${AlternateCutAndBranchEngine.formatDeltaBadge(selectedAlternateCut.deltaMinutes)})"
                        } else {
                            "${effectiveRuntimeMinutes}m"
                        }
                        Text(
                            text = "${entry.catalog.earthId.canonicalName} • Year ${entry.catalog.inUniverseYearStart} • $runtimeSummary",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isMatureRating) Color(0xFF7F1D1D) else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = contentRating,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isMatureRating) Color(0xFFFECACA) else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                StreamerDeepLinker.launchForCatalog(context, entry.catalog, streamingProviders)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = primaryStreamerTarget.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        AssistChip(
                            onClick = {
                                StreamerDeepLinker.launchYouTubeOrWeb(context, officialVideos.trailerUrl)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(officialVideos.trailerLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        )
                        AssistChip(
                            onClick = {
                                StreamerDeepLinker.launchYouTubeOrWeb(context, officialVideos.featuretteUrl)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.MovieFilter,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(officialVideos.featuretteLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        )
                        if (onToggleOnDeckPin != null) {
                            FilterChip(
                                selected = isOnDeckPinned,
                                onClick = { onToggleOnDeckPin(entry.catalog.tmdbId) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (isOnDeckPinned) "On Deck ✓" else "On Deck",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                        if (!isWatched && (onAddSnoozeRule != null || (isSnoozed && onClearEntrySnooze != null))) {
                            FilterChip(
                                selected = isSnoozed,
                                onClick = {
                                    if (isSnoozed && onClearEntrySnooze != null) {
                                        onClearEntrySnooze()
                                    } else {
                                        showSnoozeDialog = true
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.PauseCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (isSnoozed) "Snoozed • Resume" else "Snooze",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 2. Clean 3-Tab Switcher (Action-first: Watch Log is always Tab 1!)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                availableTabs.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = availableTabs.size),
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {},
                        label = {
                            val labelText = if (tab == SheetDetailTab.THEATER_TIMER && isThisInTheater) {
                                "🎬 Live Timer"
                            } else {
                                tab.label
                            }
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            // 3. Scrollable Focused Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetBodyHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    SheetDetailTab.WATCH_LOG -> {
                        // Primary Watched Toggle Card
                        Surface(
                            color = if (isWatched) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isWatched) "Watched ✓" else "Mark as Watched",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (watchedDate.isNotBlank()) "Logged on $watchedDate" else "Protected in personal watch vault",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isWatched,
                                    onCheckedChange = { checked ->
                                        isWatched = checked
                                        watchedEpisodes = if (checked) totalEps else 0
                                        checkedEpisodes = if (checked) episodeBounds.toSet() else emptySet()
                                        if (checked && watchedDate.isBlank()) {
                                            watchedDate = LocalDate.now().toString()
                                        }
                                    }
                                )
                            }
                        }

                        // Wave 16 #5: Theatrical vs. Extended / Director's Cut Selector
                        if (alternateCutCatalog != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Theaters,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Edition / Director's Cut",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        val activeCut = selectedAlternateCut ?: alternateCutCatalog.options.first()
                                        Text(
                                            text = "${activeCut.runtimeMinutes}m (${AlternateCutAndBranchEngine.formatDeltaBadge(activeCut.deltaMinutes)}) • ${activeCut.ratingBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        alternateCutCatalog.options.forEach { cutOption ->
                                            val isSelected = (selectedAlternateCut?.cutId ?: "theatrical") == cutOption.cutId
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    scope.launch {
                                                        val updatedJson = AlternateCutAndBranchEngine.encodeUpdatedSelectedCut(
                                                            existingJson = liveSettings.selectedAlternateCutsJson,
                                                            profileId = activeProfileId,
                                                            tmdbId = entry.catalog.tmdbId,
                                                            cutId = cutOption.cutId
                                                        )
                                                        localSettingsStore.setSelectedAlternateCutsJson(updatedJson)
                                                    }
                                                },
                                                label = {
                                                    val suffix = if (cutOption.deltaMinutes == 0) {
                                                        "${cutOption.runtimeMinutes}m"
                                                    } else {
                                                        "${cutOption.runtimeMinutes}m (${AlternateCutAndBranchEngine.formatDeltaBadge(cutOption.deltaMinutes)})"
                                                    }
                                                    Text(
                                                        text = "${cutOption.label} • $suffix",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    selectedAlternateCut?.let { activeCut ->
                                        Text(
                                            text = activeCut.highlights,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Interleaved Crossover Banner (when applicable)
                        if (entry.catalog.episodeRangeLabel.isNotBlank() || entry.catalog.crossoverHandoffNote.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            append("Interleaved Crossover Block")
                                            if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                                                append(" • ${entry.catalog.episodeRangeLabel}")
                                            }
                                            append(" (${entry.totalEpisodes} ep${if (entry.totalEpisodes == 1) "" else "s"})")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    if (entry.catalog.crossoverHandoffNote.isNotBlank()) {
                                        Text(
                                            text = entry.catalog.crossoverHandoffNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    if (crossoverHandoffTarget != null && onSelectAnotherEntry != null) {
                                        FilledTonalButton(
                                            onClick = {
                                                onSave(buildCurrentWatchStateEntity(forceComplete = true))
                                                onSelectAnotherEntry(crossoverHandoffTarget)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Default.CompareArrows,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Complete & Switch → ${crossoverHandoffTarget.catalog.title}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // TV Episode Progress & Per-Episode Checklist (Immediately visible on TV shows!)
                        if (entry.isTvMultiEpisode) {
                            val seriesId = entry.catalog.parentSeriesTmdbId
                                ?: entry.catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                                ?: 0
                            val seasonNum = entry.catalog.seasonNumber
                                ?: entry.catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                                ?: 1

                            val displayEpisodes = remember(blockEpisodes, episodeBounds, seriesId, seasonNum) {
                                if (blockEpisodes.isNotEmpty()) {
                                    blockEpisodes
                                } else {
                                    episodeBounds.map { epNum ->
                                        val offline = OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, null)
                                        EpisodeDetailEntity(
                                            episodeKey = "${entry.catalog.tmdbId}:ep$epNum",
                                            seriesTmdbId = seriesId,
                                            seasonNumber = seasonNum,
                                            episodeNumber = epNum,
                                            title = offline.title,
                                            airDate = entry.catalog.releaseDate,
                                            runtimeMinutes = offline.runtimeMinutes
                                                ?: (entry.catalog.runtimeMinutes / totalEps).coerceAtLeast(20),
                                            overview = offline.synopsis
                                        )
                                    }
                                }
                            }

                            val offlineMetaByEp = remember(displayEpisodes, seriesId, seasonNum) {
                                displayEpisodes.associate { ep ->
                                    ep.episodeNumber to OfflineEpisodeCatalog.resolveEpisode(
                                        seriesId = seriesId,
                                        seasonNum = seasonNum,
                                        epNum = ep.episodeNumber,
                                        landmarkFallback = null
                                    )
                                }
                            }

                            val remainingEpisodeMinutes = displayEpisodes
                                .filter { it.episodeNumber !in checkedEpisodes }
                                .sumOf { it.runtimeMinutes }

                            val standaloneEpisodes = displayEpisodes.filter {
                                offlineMetaByEp[it.episodeNumber]?.pacingTag == EpisodePacingTag.STANDALONE_CASE
                            }
                            val essentialEpisodes = displayEpisodes.filter {
                                offlineMetaByEp[it.episodeNumber]?.pacingTag != EpisodePacingTag.STANDALONE_CASE
                            }
                            val standaloneSavedMinutes = standaloneEpisodes.sumOf { it.runtimeMinutes }

                            val visibleEpisodes = displayEpisodes.filter { ep ->
                                when (episodeFilter) {
                                    EpisodeChecklistFilter.ALL -> true
                                    EpisodeChecklistFilter.ESSENTIAL_CANON ->
                                        offlineMetaByEp[ep.episodeNumber]?.pacingTag != EpisodePacingTag.STANDALONE_CASE
                                    EpisodeChecklistFilter.STARRED -> ep.episodeNumber in starredEpisodes
                                    EpisodeChecklistFilter.WITH_NOTES ->
                                        !episodeNotesMap[ep.episodeNumber.toString()].isNullOrBlank()
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Episode Progress: $watchedEpisodes / $totalEps",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (remainingEpisodeMinutes > 0) {
                                                    "Remaining: ${remainingEpisodeMinutes / 60}h ${remainingEpisodeMinutes % 60}m"
                                                } else {
                                                    "Block complete!"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    val next = (watchedEpisodes - 1).coerceAtLeast(0)
                                                    watchedEpisodes = next
                                                    checkedEpisodes = episodeBounds.take(next).toSet()
                                                    isWatched = next >= totalEps
                                                },
                                                enabled = watchedEpisodes > 0
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "-1 Episode")
                                            }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    val next = (watchedEpisodes + 1).coerceAtMost(totalEps)
                                                    watchedEpisodes = next
                                                    checkedEpisodes = episodeBounds.take(next).toSet()
                                                    if (next >= totalEps) {
                                                        isWatched = true
                                                        if (watchedDate.isBlank()) {
                                                            watchedDate = LocalDate.now().toString()
                                                        }
                                                    }
                                                },
                                                enabled = watchedEpisodes < totalEps
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "+1 Episode")
                                            }
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = {
                                            (watchedEpisodes.toFloat() / totalEps.toFloat()).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    weeklyDropSchedule?.let { dropSched ->
                                        Surface(
                                            color = if (dropSched.isCurrentlyAiringWindow || dropSched.airedEpisodesCount < dropSched.totalEpisodes) {
                                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "📺 ${dropSched.statusBadgeLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (dropSched.isCurrentlyAiringWindow || dropSched.airedEpisodesCount < dropSched.totalEpisodes) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    val wholeSeriesSummary = remember(seriesId, activeEntries, watchedEpisodes) {
                                        if (seriesId <= 0 || activeEntries.isEmpty()) null
                                        else SmartQueueAndSearchEngine.computeWholeSeriesProgress(activeEntries)[seriesId]
                                    }

                                    if (wholeSeriesSummary != null && wholeSeriesSummary.isMultiBlockSplit) {
                                        val priorBlockDelta = watchedEpisodes - entry.effectiveWatchedEpisodes
                                        val liveSeriesWatched = (wholeSeriesSummary.watchedEpisodesTotal + priorBlockDelta)
                                            .coerceIn(0, wholeSeriesSummary.totalEpisodesAcrossBlocks)
                                        val blockIdx = wholeSeriesSummary.orderedBlockTmdbIds.indexOf(entry.catalog.tmdbId)
                                        val prevBlockEntry = if (blockIdx > 0) {
                                            val prevId = wholeSeriesSummary.orderedBlockTmdbIds[blockIdx - 1]
                                            activeEntries.firstOrNull { it.catalog.tmdbId == prevId }
                                        } else null
                                        val nextBlockEntry = if (blockIdx in 0 until wholeSeriesSummary.orderedBlockTmdbIds.lastIndex) {
                                            val nextId = wholeSeriesSummary.orderedBlockTmdbIds[blockIdx + 1]
                                            activeEntries.firstOrNull { it.catalog.tmdbId == nextId }
                                        } else null

                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${wholeSeriesSummary.seriesName} Total: $liveSeriesWatched / ${wholeSeriesSummary.totalEpisodesAcrossBlocks} eps",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (blockIdx >= 0) {
                                                        Text(
                                                            text = "Block ${blockIdx + 1}/${wholeSeriesSummary.totalBlocks}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                    }
                                                }
                                                LinearProgressIndicator(
                                                    progress = {
                                                        (liveSeriesWatched.toFloat() / wholeSeriesSummary.totalEpisodesAcrossBlocks.coerceAtLeast(1).toFloat())
                                                            .coerceIn(0f, 1f)
                                                    },
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                )
                                                if (onSelectAnotherEntry != null && (prevBlockEntry != null || nextBlockEntry != null)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        if (prevBlockEntry != null) {
                                                            TextButton(
                                                                onClick = {
                                                                    onSave(buildCurrentWatchStateEntity())
                                                                    onSelectAnotherEntry(prevBlockEntry)
                                                                },
                                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                                            ) {
                                                                Text("← Prev Series Block", style = MaterialTheme.typography.labelSmall)
                                                            }
                                                        } else {
                                                            Spacer(modifier = Modifier.width(1.dp))
                                                        }
                                                        if (nextBlockEntry != null) {
                                                            TextButton(
                                                                onClick = {
                                                                    onSave(buildCurrentWatchStateEntity())
                                                                    onSelectAnotherEntry(nextBlockEntry)
                                                                },
                                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                                            ) {
                                                                Text("Next Series Block →", style = MaterialTheme.typography.labelSmall)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandEpisodeChecklist = !expandEpisodeChecklist }
                                            .padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Per-Episode Checklist (${checkedEpisodes.size}/${episodeBounds.size})" +
                                                (if (starredEpisodes.isNotEmpty()) " • ★ ${starredEpisodes.size}" else "") +
                                                (if (episodeNotesMap.isNotEmpty()) " • 📝 ${episodeNotesMap.size}" else ""),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = if (expandEpisodeChecklist) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Toggle Episode List",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (expandEpisodeChecklist) {
                                        LaunchedEffect(initialFocusEpisodeNumber, visibleEpisodes.size) {
                                            if (initialFocusEpisodeNumber != null &&
                                                visibleEpisodes.any { it.episodeNumber == initialFocusEpisodeNumber }
                                            ) {
                                                delay(140)
                                                runCatching { focusedEpisodeRequester.bringIntoView() }
                                            }
                                        }

                                        HorizontalDivider()
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            EpisodeChecklistFilter.entries.forEach { mode ->
                                                val countBadge = when (mode) {
                                                    EpisodeChecklistFilter.ALL -> "${displayEpisodes.size}"
                                                    EpisodeChecklistFilter.ESSENTIAL_CANON -> "${essentialEpisodes.size}"
                                                    EpisodeChecklistFilter.STARRED -> "${starredEpisodes.size}"
                                                    EpisodeChecklistFilter.WITH_NOTES -> "${episodeNotesMap.size}"
                                                }
                                                FilterChip(
                                                    selected = episodeFilter == mode,
                                                    onClick = { episodeFilter = mode },
                                                    label = {
                                                        Text("${mode.label} ($countBadge)", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                )
                                            }
                                            val allSynopsesOpen = displayEpisodes.all {
                                                it.episodeNumber in checkedEpisodes || it.episodeNumber in revealedEpisodeSynopses
                                            }
                                            AssistChip(
                                                onClick = {
                                                    revealedEpisodeSynopses = if (allSynopsesOpen) {
                                                        emptySet()
                                                    } else {
                                                        displayEpisodes.map { it.episodeNumber }.toSet()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (allSynopsesOpen) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = if (allSynopsesOpen) "Shield" else "Peek Synopses",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }

                                        if (standaloneEpisodes.isNotEmpty() && standaloneSavedMinutes > 0) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Canon Fast-Track: ${essentialEpisodes.size} core eps (saves ${standaloneSavedMinutes / 60}h ${standaloneSavedMinutes % 60}m)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            val essentialNums = essentialEpisodes.map { it.episodeNumber }.toSet()
                                                            checkedEpisodes = checkedEpisodes + essentialNums
                                                            watchedEpisodes = checkedEpisodes.size.coerceIn(0, totalEps)
                                                            isWatched = watchedEpisodes >= totalEps
                                                            if (isWatched && watchedDate.isBlank()) {
                                                                watchedDate = LocalDate.now().toString()
                                                            }
                                                        }
                                                    ) {
                                                        Text("Check Core", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }

                                        val shortDropFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }
                                        visibleEpisodes.forEach { ep ->
                                            val epChecked = ep.episodeNumber in checkedEpisodes
                                            val isStarred = ep.episodeNumber in starredEpisodes
                                            val isFocusedMatch = initialFocusEpisodeNumber == ep.episodeNumber
                                            val epNote = episodeNotesMap[ep.episodeNumber.toString()].orEmpty()
                                            val offlineMeta = offlineMetaByEp[ep.episodeNumber]
                                                ?: OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, ep.episodeNumber, null)
                                            val synopsisVisible = spoilerShieldLevel.shouldRevealEpisodeSynopsis(epChecked) ||
                                                ep.episodeNumber in revealedEpisodeSynopses
                                            val dropSlot = weeklyDropSchedule?.slots?.firstOrNull {
                                                it.episodeNumber == ep.episodeNumber
                                            }

                                            val rowModifier = if (isFocusedMatch) {
                                                Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(focusedEpisodeRequester)
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            } else {
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp)
                                            }

                                            Column(
                                                modifier = rowModifier,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = epChecked,
                                                        onCheckedChange = { wantChecked ->
                                                            val updated = if (wantChecked) checkedEpisodes + ep.episodeNumber else checkedEpisodes - ep.episodeNumber
                                                            checkedEpisodes = updated
                                                            watchedEpisodes = updated.size.coerceIn(0, totalEps)
                                                            isWatched = watchedEpisodes >= totalEps
                                                            if (isWatched && watchedDate.isBlank()) {
                                                                watchedDate = LocalDate.now().toString()
                                                            }
                                                        }
                                                    )
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable {
                                                                val updated = if (epChecked) checkedEpisodes - ep.episodeNumber else checkedEpisodes + ep.episodeNumber
                                                                checkedEpisodes = updated
                                                                watchedEpisodes = updated.size.coerceIn(0, totalEps)
                                                                isWatched = watchedEpisodes >= totalEps
                                                                if (isWatched && watchedDate.isBlank()) {
                                                                    watchedDate = LocalDate.now().toString()
                                                                }
                                                            }
                                                    ) {
                                                        Text(
                                                            text = (if (isFocusedMatch) "🎯 " else "") + "Ep ${ep.episodeNumber} • ${ep.title}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = if (epChecked || isFocusedMatch) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (epChecked || isFocusedMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "${ep.runtimeMinutes}m",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            if (dropSlot != null && (!dropSlot.isAired || weeklyDropSchedule.isCurrentlyAiringWindow)) {
                                                                Surface(
                                                                    color = if (dropSlot.isAired) {
                                                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                                    } else {
                                                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                                                    },
                                                                    shape = RoundedCornerShape(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = if (dropSlot.isAired) {
                                                                            "Aired ${dropSlot.airDate.format(shortDropFormatter)}"
                                                                        } else {
                                                                            "Drops ${dropSlot.airDate.format(shortDropFormatter)}"
                                                                        },
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (offlineMeta.pacingTag != EpisodePacingTag.CORE_CANON || totalEps >= 13) {
                                                                Surface(
                                                                    color = when (offlineMeta.pacingTag) {
                                                                        EpisodePacingTag.CROSSOVER_TIE_IN -> MaterialTheme.colorScheme.tertiaryContainer
                                                                        EpisodePacingTag.STANDALONE_CASE -> MaterialTheme.colorScheme.surface
                                                                        EpisodePacingTag.CORE_CANON -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                                    },
                                                                    shape = RoundedCornerShape(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = offlineMeta.pacingTag.badgeLabel,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            starredEpisodes = if (isStarred) starredEpisodes - ep.episodeNumber else starredEpisodes + ep.episodeNumber
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                                            contentDescription = "Favorite Episode",
                                                            tint = if (isStarred) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            editingNoteEpisodeNum = if (editingNoteEpisodeNum == ep.episodeNumber) null else ep.episodeNumber
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.EditNote,
                                                            contentDescription = "Episode Note",
                                                            tint = if (epNote.isNotBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }

                                                if (ep.overview.isNotBlank()) {
                                                    Text(
                                                        text = if (synopsisVisible) ep.overview else "Spoiler Shield • Tap to peek synopsis",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (synopsisVisible) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier
                                                            .padding(start = 42.dp)
                                                            .clickable {
                                                                revealedEpisodeSynopses = if (ep.episodeNumber in revealedEpisodeSynopses) {
                                                                    revealedEpisodeSynopses - ep.episodeNumber
                                                                } else {
                                                                    revealedEpisodeSynopses + ep.episodeNumber
                                                                }
                                                            }
                                                    )
                                                }

                                                if (editingNoteEpisodeNum == ep.episodeNumber) {
                                                    OutlinedTextField(
                                                        value = epNote,
                                                        onValueChange = { updatedText ->
                                                            val next = episodeNotesMap.toMutableMap()
                                                            if (updatedText.isBlank()) next.remove(ep.episodeNumber.toString())
                                                            else next[ep.episodeNumber.toString()] = updatedText
                                                            episodeNotesMap = next
                                                        },
                                                        label = { Text("Ep ${ep.episodeNumber} Continuity Note") },
                                                        singleLine = true,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 36.dp)
                                                    )
                                                } else if (epNote.isNotBlank()) {
                                                    Text(
                                                        text = "📝 $epNote",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier
                                                            .padding(start = 42.dp)
                                                            .clickable { editingNoteEpisodeNum = ep.episodeNumber }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Credits Stinger Checklists (Immediately visible on Movies/Specials!)
                        if (!entry.isTvMultiEpisode && (entry.catalog.postCreditsCount > 0 || entry.catalog.postCreditsHint.isNotBlank())) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MovieFilter,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Credits Stingers (${entry.catalog.postCreditsCount})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.clickable { midCreditsWatched = !midCreditsWatched }
                                        ) {
                                            Checkbox(checked = midCreditsWatched, onCheckedChange = { midCreditsWatched = it })
                                            Text(
                                                text = if (entry.catalog.postCreditsCount == 1) "Credits Stinger" else "Mid-Credits",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (entry.catalog.postCreditsCount >= 2) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable { postCreditsWatched = !postCreditsWatched }
                                            ) {
                                                Checkbox(checked = postCreditsWatched, onCheckedChange = { postCreditsWatched = it })
                                                Text(
                                                    text = if (entry.catalog.postCreditsCount > 2) "Post-Credits (+${entry.catalog.postCreditsCount - 1})" else "End Post-Credits",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                    if (entry.catalog.postCreditsHint.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { revealPostCreditsHint = !revealPostCreditsHint }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (revealPostCreditsHint) entry.catalog.postCreditsHint else "Spoiler Shield — Tap to reveal stinger hook",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (revealPostCreditsHint) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = if (revealPostCreditsHint) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "Toggle Stinger Hint",
                                                    tint = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Personal Star Rating + First Watched Date
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (hasRating) "Rating: ${"%.1f".format(ratingValue)} / 5.0★" else "Rating: Unrated",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (onSaveFourPillarRating != null) {
                                            TextButton(
                                                onClick = {
                                                    expandFourPillarSliders = !expandFourPillarSliders
                                                    if (expandFourPillarSliders && !hasRating) {
                                                        hasRating = true
                                                    }
                                                }
                                            ) {
                                                Text(if (expandFourPillarSliders) "Hide 4 Pillars" else "4 Pillars")
                                            }
                                        }
                                        TextButton(onClick = { hasRating = !hasRating }) {
                                            Text(if (hasRating) "Clear" else "Rate")
                                        }
                                    }
                                }
                                if (hasRating) {
                                    Slider(
                                        value = ratingValue,
                                        onValueChange = { raw -> ratingValue = (raw * 2f).roundToInt() / 2f },
                                        valueRange = 0.5f..5.0f,
                                        steps = 8
                                    )
                                }

                                // Series II Wave 4 #5: Optional 4-Pillar Sub-Ratings averaging into headline ★ score
                                if (expandFourPillarSliders && onSaveFourPillarRating != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            fun syncHeadlineFromPillars(
                                                s: Float = pillarStory,
                                                a: Float = pillarActionCraft,
                                                c: Float = pillarCastVillain,
                                                m: Float = pillarMultiverseImpact
                                            ) {
                                                fourPillarsEditedOrEnabled = true
                                                hasRating = true
                                                val avg = (s + a + c + m) / 4.0f
                                                ratingValue = ((avg * 2.0f).roundToInt().toFloat() / 2.0f).coerceIn(0.5f, 5.0f)
                                            }

                                            Text(
                                                text = "4-Pillar Critic Breakdown → ${"%.2f".format((pillarStory + pillarActionCraft + pillarCastVillain + pillarMultiverseImpact) / 4f)} avg (${"%.1f".format(ratingValue)}★)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )

                                            Text("Story & Writing: ${"%.1f".format(pillarStory)}★", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = pillarStory,
                                                onValueChange = { raw ->
                                                    pillarStory = (raw * 2f).roundToInt() / 2f
                                                    syncHeadlineFromPillars(s = pillarStory)
                                                },
                                                valueRange = 0.5f..5.0f,
                                                steps = 8
                                            )

                                            Text("Action & Craft: ${"%.1f".format(pillarActionCraft)}★", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = pillarActionCraft,
                                                onValueChange = { raw ->
                                                    pillarActionCraft = (raw * 2f).roundToInt() / 2f
                                                    syncHeadlineFromPillars(a = pillarActionCraft)
                                                },
                                                valueRange = 0.5f..5.0f,
                                                steps = 8
                                            )

                                            Text("Cast & Villain: ${"%.1f".format(pillarCastVillain)}★", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = pillarCastVillain,
                                                onValueChange = { raw ->
                                                    pillarCastVillain = (raw * 2f).roundToInt() / 2f
                                                    syncHeadlineFromPillars(c = pillarCastVillain)
                                                },
                                                valueRange = 0.5f..5.0f,
                                                steps = 8
                                            )

                                            Text("Multiverse Impact: ${"%.1f".format(pillarMultiverseImpact)}★", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = pillarMultiverseImpact,
                                                onValueChange = { raw ->
                                                    pillarMultiverseImpact = (raw * 2f).roundToInt() / 2f
                                                    syncHeadlineFromPillars(m = pillarMultiverseImpact)
                                                },
                                                valueRange = 0.5f..5.0f,
                                                steps = 8
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = watchedDate,
                                        onValueChange = { watchedDate = it },
                                        label = { Text("Watched Date (YYYY-MM-DD)") },
                                        placeholder = { Text("2026-12-26") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AssistChip(
                                        onClick = {
                                            watchedDate = LocalDate.now().toString()
                                            isWatched = true
                                            watchedEpisodes = totalEps
                                            checkedEpisodes = episodeBounds.toSet()
                                        },
                                        label = { Text("Today") }
                                    )
                                }
                            }
                        }

                        // Neat Collapsible Accordion for Notes, Rewatches, Co-Watcher Tags & Physical Media
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandExtraLogDetails = !expandExtraLogDetails },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Notes, Rewatches, Discs & Tags",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = buildString {
                                                append("Rewatches: ${rewatchCount}×")
                                                if (ownedFormats.isNotEmpty()) append(" • ${ownedFormats.joinToString()}")
                                                if (selectedTags.isNotEmpty()) append(" • ${selectedTags.size} tags")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (expandExtraLogDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand Extra Diary Details"
                                    )
                                }

                                if (expandExtraLogDetails) {
                                    HorizontalDivider()
                                    // Rewatch Counter
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text("Rewatch Counter: ${rewatchCount}×", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                if (rewatchDates.isNotEmpty()) {
                                                    Text("Last: ${rewatchDates.last()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (rewatchCount > 0) {
                                                TextButton(
                                                    onClick = {
                                                        rewatchCount = (rewatchCount - 1).coerceAtLeast(0)
                                                        if (rewatchDates.isNotEmpty()) rewatchDates = rewatchDates.dropLast(1)
                                                    }
                                                ) { Text("Undo") }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    val today = LocalDate.now().toString()
                                                    if (!isWatched) {
                                                        isWatched = true
                                                        watchedEpisodes = totalEps
                                                        checkedEpisodes = episodeBounds.toSet()
                                                        if (watchedDate.isBlank()) watchedDate = today
                                                    } else {
                                                        rewatchCount += 1
                                                        rewatchDates = rewatchDates + today
                                                        selectedTags = selectedTags + "Rewatch"
                                                    }
                                                }
                                            ) {
                                                Text(if (isWatched) "+1 Rewatch" else "Watched")
                                            }
                                        }
                                    }

                                    // Owned Formats
                                    Text("Owned Physical / Digital Formats", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OWNED_FORMAT_OPTIONS.forEach { fmt ->
                                            val sel = fmt in ownedFormats
                                            FilterChip(
                                                selected = sel,
                                                onClick = { ownedFormats = if (sel) ownedFormats - fmt else ownedFormats + fmt },
                                                label = { Text(fmt, style = MaterialTheme.typography.labelSmall) },
                                                leadingIcon = if (sel) { { Icon(Icons.Default.Album, contentDescription = null, modifier = Modifier.size(14.dp)) } } else null
                                            )
                                        }
                                    }

                                    // Watched-With Tags
                                    Text("Watched With / Viewing Context", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    val allTags = (PRESET_WATCH_TAGS + selectedTags).distinct()
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        allTags.forEach { tag ->
                                            val sel = tag in selectedTags
                                            FilterChip(
                                                selected = sel,
                                                onClick = { selectedTags = if (sel) selectedTags - tag else selectedTags + tag },
                                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customTagDraft,
                                            onValueChange = { customTagDraft = it },
                                            label = { Text("Add custom tag (e.g. Alex, IMAX)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val clean = customTagDraft.trim()
                                                if (clean.isNotEmpty()) {
                                                    selectedTags = selectedTags + clean
                                                    customTagDraft = ""
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add Tag")
                                        }
                                    }

                                    // Personal Continuity Notes
                                    OutlinedTextField(
                                        value = continuityNotes,
                                        onValueChange = { continuityNotes = it },
                                        label = { Text("Personal Continuity Notes") },
                                        placeholder = { Text("Variant sightings, post-credits hooks, or thoughts...") },
                                        minLines = 2,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Wave 19 (v8.4.0): Audio Commentary Toggle, Scene Moment Bookmarker & Markdown Review Journal
                        Wave19JournalMomentsCommentarySection(
                            catalog = entry.catalog,
                            activeProfileId = activeProfileId,
                            currentRatingSnapshot = if (hasRating) ratingValue else null,
                            liveSettings = liveSettings,
                            settingsStore = localSettingsStore
                        )

                        // Series II Wave 3 #4: Collectible Theatrical Ticket Stub & Venue Memory Creator
                        if (onSaveTicketStub != null) {
                            val liveDraftStub = buildCurrentTicketStubDraft()
                            val stubAccentColor = Color(stubTheme.accentHex)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandTicketStubEditor = !expandTicketStubEditor },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ConfirmationNumber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Collectible Ticket Stub & Venue Memory",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (existingTicketStub != null) {
                                                        "Saved: ${existingTicketStub.resolvedFormat.label} • " +
                                                            existingTicketStub.venueOrTheater.ifBlank { existingTicketStub.stubSerialCode }
                                                    } else {
                                                        "Log IMAX 70mm / Dolby / venue seat & export 1080p stub"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (existingTicketStub != null) {
                                                        MaterialTheme.colorScheme.tertiary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (expandTicketStubEditor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Expand Ticket Stub Creator"
                                        )
                                    }

                                    if (expandTicketStubEditor) {
                                        HorizontalDivider()

                                        // Live Perforated Ticket Stub Preview Card
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(
                                                            Color(stubTheme.bgStartHex),
                                                            Color(stubTheme.bgEndHex)
                                                        )
                                                    ),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .border(
                                                    width = 1.5.dp,
                                                    color = stubAccentColor.copy(alpha = 0.78f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .padding(12.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "ADMIT ONE • ${stubFormat.shortStamp}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = stubAccentColor
                                                    )
                                                    Text(
                                                        text = liveDraftStub.stubSerialCode,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White.copy(alpha = 0.75f)
                                                    )
                                                }
                                                Text(
                                                    text = entry.catalog.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val venueLine = listOfNotNull(
                                                    liveDraftStub.venueOrTheater.takeIf { it.isNotBlank() },
                                                    liveDraftStub.auditoriumOrSeat.takeIf { it.isNotBlank() },
                                                    liveDraftStub.screeningDateIso.takeIf { it.isNotBlank() }
                                                ).joinToString(" • ").ifBlank {
                                                    "${entry.catalog.earthId.canonicalName} • Add venue, seat & date below"
                                                }
                                                Text(
                                                    text = venueLine,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.88f)
                                                )
                                                if (liveDraftStub.companionsLabel.isNotBlank()) {
                                                    Text(
                                                        text = "Crew: ${liveDraftStub.companionsLabel}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = stubAccentColor.copy(alpha = 0.9f)
                                                    )
                                                }
                                                if (liveDraftStub.memoryQuoteOrNote.isNotBlank()) {
                                                    Text(
                                                        text = "\"${liveDraftStub.memoryQuoteOrNote}\"",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.82f),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Screening Format Crest",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            TicketFormatCrest.entries.forEach { crest ->
                                                FilterChip(
                                                    selected = stubFormat == crest,
                                                    onClick = { stubFormat = crest },
                                                    label = {
                                                        Text(crest.label, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                )
                                            }
                                        }

                                        Text(
                                            text = "Ticket Foil & Theme",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            TicketVisualTheme.entries.forEach { theme ->
                                                FilterChip(
                                                    selected = stubTheme == theme,
                                                    onClick = { stubTheme = theme },
                                                    label = {
                                                        Text(theme.displayName, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = stubVenue,
                                                onValueChange = { stubVenue = it },
                                                label = { Text("Theater / Venue") },
                                                placeholder = { Text("AMC Lincoln Square 13") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1.25f)
                                            )
                                            OutlinedTextField(
                                                value = stubSeat,
                                                onValueChange = { stubSeat = it },
                                                label = { Text("Auditorium / Seat") },
                                                placeholder = { Text("IMAX Row J Seat 14") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = stubDateIso,
                                                onValueChange = { stubDateIso = it },
                                                label = { Text("Screening Date") },
                                                placeholder = { Text("2026-12-18") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = stubCompanions,
                                                onValueChange = { stubCompanions = it },
                                                label = { Text("Crew / Companions") },
                                                placeholder = { Text("Alex & Sam") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1.25f)
                                            )
                                        }

                                        OutlinedTextField(
                                            value = stubMemoryNote,
                                            onValueChange = { stubMemoryNote = it },
                                            label = { Text("Opening-Night Memory / Crowd Reaction") },
                                            placeholder = { Text("Theater erupted at the portal / stinger reveal...") },
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        ticketStubStatusNote?.let { msg ->
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val saved = buildCurrentTicketStubDraft()
                                                    onSaveTicketStub(saved)
                                                    if (watchedDate.isBlank()) {
                                                        watchedDate = saved.screeningDateIso
                                                    }
                                                    ticketStubStatusNote = "Saved Ticket Stub ${saved.stubSerialCode} to Vault ✓"
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Save Stub")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val saved = buildCurrentTicketStubDraft()
                                                    onSaveTicketStub(saved)
                                                    ticketStubStatusNote = "Exported 1080p Stub ${saved.stubSerialCode} ✓"
                                                    scope.launch {
                                                        ReleaseRadarAndStubEngine.renderAndShareTicketStubPng(
                                                            context = context,
                                                            stub = saved
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.weight(1.1f)
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Share 1080p PNG")
                                            }
                                            if (existingTicketStub != null && onDeleteTicketStub != null) {
                                                IconButton(
                                                    onClick = {
                                                        onDeleteTicketStub(entry.catalog.tmdbId)
                                                        ticketStubStatusNote = "Removed ticket stub from vault."
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete Ticket Stub",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (onMarkEverythingPriorWatched != null && !isWatched) {
                            OutlinedButton(
                                onClick = { showConfirmPriorCatchUp = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Catch Up: Mark Everything Prior Watched")
                            }
                        }
                    }

                    SheetDetailTab.CONTINUITY_LORE -> {
                        // Placement Reasoning & Pin Reset
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Timeline Placement (${entry.catalog.placementSource.badgeLabel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = entry.catalog.placementReasoning,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (entry.isUserPinned) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Custom Pin (${String.format("%.2f", entry.effectiveNarrativeSortKey)})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onResetPin(entry.catalog.tmdbId)
                                                onDismiss()
                                            }
                                        ) {
                                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reset Pin")
                                        }
                                    }
                                }
                            }
                        }

                        // "Before You Press Play" 60-Second Spoiler-Free Primer + TTS Read-Aloud & Save to Briefings
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Before You Press Play (Spoiler-Free Recap)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (primerLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        TextButton(
                                            onClick = {
                                                if (primerMarkdown != null) {
                                                    speechNarrator.stop()
                                                    primerMarkdown = null
                                                } else {
                                                    scope.launch {
                                                        primerLoading = true
                                                        val watchedPrereqs = activeEntries.filter {
                                                            it.catalog.tmdbId in entry.catalog.prerequisiteTmdbIds && it.isWatched
                                                        }
                                                        val unwatchedPrereqs = activeEntries.filter {
                                                            it.catalog.tmdbId in entry.catalog.prerequisiteTmdbIds && !it.isWatched
                                                        }
                                                        if (watcherEngine != null) {
                                                            val reply = watcherEngine.generateBeforeYouPressPlayPrimer(
                                                                targetEntry = entry,
                                                                activeEntries = activeEntries
                                                            )
                                                            primerMarkdown = reply.answerMarkdown
                                                            primerPoweredByGemini = reply.isPoweredByGemini
                                                        } else {
                                                            primerPoweredByGemini = false
                                                            primerMarkdown = buildString {
                                                                appendLine("• Continuity Slot: ${entry.catalog.placementReasoning}")
                                                                if (watchedPrereqs.isNotEmpty()) {
                                                                    appendLine("• Completed Threads Carrying In: ${watchedPrereqs.joinToString(", ") { it.catalog.title }}.")
                                                                }
                                                                if (unwatchedPrereqs.isNotEmpty()) {
                                                                    appendLine("• Heads-Up: ${unwatchedPrereqs.size} direct prerequisite(s) still unwatched (${unwatchedPrereqs.joinToString(", ") { it.catalog.title }}).")
                                                                }
                                                            }.trim()
                                                        }
                                                        primerSavedToBriefings = false
                                                        primerLoading = false
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(if (primerMarkdown != null) "Hide" else "60s Recap")
                                        }
                                    }
                                }
                                primerMarkdown?.let { primer ->
                                    val primerKey = "primer_${entry.catalog.tmdbId}"
                                    val isSpeakingThis = speechNarrator.isSpeaking(primerKey)
                                    Text(text = primer, style = MaterialTheme.typography.bodySmall)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AssistChip(
                                            onClick = {
                                                speechNarrator.toggleSpeak(
                                                    key = primerKey,
                                                    title = "Before You Press Play: ${entry.catalog.title}",
                                                    markdownBody = primer
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.VolumeUp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (isSpeakingThis) "Stop Audio" else "Read Aloud",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                        if (onSaveWatcherThread != null) {
                                            AssistChip(
                                                onClick = {
                                                    if (!primerSavedToBriefings) {
                                                        onSaveWatcherThread(
                                                            SavedWatcherThreadEntity(
                                                                threadId = "primer_${entry.catalog.tmdbId}_${System.currentTimeMillis()}",
                                                                question = "Before You Press Play: ${entry.catalog.title}",
                                                                headline = "60s Primer: ${entry.catalog.title}",
                                                                answerMarkdown = primer,
                                                                isPoweredByGemini = primerPoweredByGemini,
                                                                createdAtEpochMs = System.currentTimeMillis(),
                                                                isPinned = false
                                                            )
                                                        )
                                                        primerSavedToBriefings = true
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (primerSavedToBriefings) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = if (primerSavedToBriefings) "Saved to Briefings ✓" else "Save to Briefings",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Prerequisites, Live Start Today Pace & Downstream Payoffs
                        startTodayPace?.let { pace ->
                            Surface(
                                color = if (pace.isPremiereReady) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🚀 ${pace.badgeHeadline}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pace.isPremiereReady) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        if (entry.catalog.prerequisiteTmdbIds.isNotEmpty() && onJumpToPrepPlanner != null) {
                            OutlinedButton(
                                onClick = {
                                    val targetId = entry.catalog.tmdbId
                                    onDismiss()
                                    onJumpToPrepPlanner(targetId)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlaylistAddCheck, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Prerequisite Plan (${entry.catalog.prerequisiteTmdbIds.size} Direct)")
                            }
                        }

                        if (unlockImpact.totalDirectDependents > 0 || unlockImpact.transitiveMilestonePayoffs.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (entry.isWatched) {
                                                "What Finishing This Unlocked (${unlockImpact.totalDirectDependents} Direct)"
                                            } else {
                                                "Finishing This Unlocks (${unlockImpact.totalDirectDependents} Direct)"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (unlockImpact.newlyUnlockedOrImmediate.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            unlockImpact.newlyUnlockedOrImmediate.forEach { downstream ->
                                                AssistChip(
                                                    onClick = { onSelectAnotherEntry?.invoke(downstream) },
                                                    label = { Text((if (downstream.isWatched) "✓ " else "★ ") + downstream.catalog.title, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                    }
                                    if (unlockImpact.partiallyAdvanced.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            unlockImpact.partiallyAdvanced.forEach { (downstream, progressLabel) ->
                                                AssistChip(
                                                    onClick = { onSelectAnotherEntry?.invoke(downstream) },
                                                    label = { Text("→ ${downstream.catalog.title} ($progressLabel)", style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                    }
                                    if (unlockImpact.transitiveMilestonePayoffs.isNotEmpty()) {
                                        Text(
                                            text = "Major Milestones Downstream: ${unlockImpact.transitiveMilestonePayoffs.take(4).joinToString(" • ") { it.catalog.title }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }

                        // Series II Wave 2 #1: Timestamped Scene-by-Scene Flashback & Time-Heist Map
                        sceneBreakdown?.let { breakdown ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "⏱ Scene-by-Scene Chronology (${breakdown.primaryYearLabel})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = breakdown.overviewNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    breakdown.segments.forEachIndexed { segIdx, seg ->
                                        val segRevealed = !seg.isTwistSpoiler ||
                                            spoilerShieldLevel.shouldRevealTwistOrCameo(isWatched) ||
                                            segIdx in revealedSceneSpoilerIndices
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = seg.isTwistSpoiler && !spoilerShieldLevel.shouldRevealTwistOrCameo(isWatched)) {
                                                    revealedSceneSpoilerIndices = if (segIdx in revealedSceneSpoilerIndices) {
                                                        revealedSceneSpoilerIndices - segIdx
                                                    } else {
                                                        revealedSceneSpoilerIndices + segIdx
                                                    }
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${seg.inUniverseEraOrYear} • ${seg.locationLabel}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = seg.timestampRange,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Text(
                                                    text = if (segRevealed) seg.sceneDescription else "Spoiler Shield • Tap to peek twist timestamp detail",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (segRevealed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Series II Wave 2 #2: Spoiler-Shielded Multiverse Cameo & Variant Radar
                        if (multiverseCameos.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "🌀 Multiverse Cameo & Variant Radar (${multiverseCameos.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    multiverseCameos.forEach { cameo ->
                                        val isCameoRevealed = spoilerShieldLevel.shouldRevealTwistOrCameo(isWatched) ||
                                            cameo.id in revealedCameoIds
                                        val priorEntry = cameo.priorAppearanceTmdbId?.let { pid ->
                                            activeEntries.firstOrNull { it.catalog.tmdbId == pid }
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (!spoilerShieldLevel.shouldRevealTwistOrCameo(isWatched)) {
                                                        revealedCameoIds = if (cameo.id in revealedCameoIds) {
                                                            revealedCameoIds - cameo.id
                                                        } else {
                                                            revealedCameoIds + cameo.id
                                                        }
                                                    }
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isCameoRevealed) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${cameo.characterOrVariantName} (${cameo.portrayedBy})",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = cameo.timestampHint,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    Text(
                                                        text = "Origin: ${cameo.originUniverseTag}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = cameo.cameoContextNote,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    if (priorEntry != null && onSelectAnotherEntry != null) {
                                                        AssistChip(
                                                            onClick = { onSelectAnotherEntry(priorEntry) },
                                                            label = {
                                                                Text(
                                                                    text = (if (priorEntry.isWatched) "✓ Prior: " else "→ Prior: ") + priorEntry.catalog.title,
                                                                    style = MaterialTheme.typography.labelSmall
                                                                )
                                                            }
                                                        )
                                                    }
                                                } else {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "Spoiler Shield • ${cameo.safeTeaserLabel}",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.tertiary
                                                            )
                                                            Text(
                                                                text = "Origin Earth: ${cameo.originEarthId.canonicalName} • Tap to reveal variant",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Icon(
                                                            imageVector = Icons.Default.Visibility,
                                                            contentDescription = "Reveal Cameo",
                                                            tint = MaterialTheme.colorScheme.tertiary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Series II Wave 2 #4: Stan Lee & Comic-Creator Cameo Collectible Checklist
                        if (creatorCameos.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "🕶 Stan Lee & Comic-Creator Cameos (${creatorCameos.count { it.id in spottedCreatorCameoIds }}/${creatorCameos.size} Spotted)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    creatorCameos.forEach { cc ->
                                        val isSpotted = cc.id in spottedCreatorCameoIds
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${cc.creatorName} (${cc.creatorType.badgeLabel})",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "Timestamp: ${cc.timestampHint}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    if (onToggleSpottedCreatorCameo != null) {
                                                        FilterChip(
                                                            selected = isSpotted,
                                                            onClick = { onToggleSpottedCreatorCameo(cc.id) },
                                                            leadingIcon = if (isSpotted) {
                                                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                                            } else null,
                                                            label = {
                                                                Text(
                                                                    text = if (isSpotted) "Spotted ✓" else "Spot",
                                                                    style = MaterialTheme.typography.labelSmall
                                                                )
                                                            }
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = cc.roleOrQuoteDescription,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Series II Wave 2 #3: Relic & MacGuffin Chain-of-Custody Transitions
                        if (relicTimelines.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "💎 Relic & MacGuffin Custody (${relicTimelines.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    relicTimelines.forEach { relic ->
                                        val matchingSteps = relic.steps.filter { it.tmdbId == entry.catalog.tmdbId }
                                        matchingSteps.forEach { step ->
                                            val stepRevealed = !step.isTwistSpoiler ||
                                                spoilerShieldLevel.shouldRevealTwistOrCameo(isWatched)
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "${relic.relicName} • Step ${step.stepNumber}/${relic.steps.size} (${step.yearOrEraLabel})",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = if (stepRevealed) {
                                                            "Custody: ${step.holderOrGuardian} — ${step.custodyTransitionNote}"
                                                        } else {
                                                            "Spoiler Shield • Custody transition unlocked after watching (or inspect in Lore → Relic Custody)"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (stepRevealed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Series II Wave 2 #6: Musical Leitmotif & Theme Callback Notes
                        musicalLeitmotif?.let { motif ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "🎵 Musical Leitmotif & Score Callbacks",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${motif.primaryMotifTitle} • ${motif.composer}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = motif.callbackInsight,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Series II Wave 2 #5: In-Universe Mega-Corp & World-Building Easter Eggs
                        if (worldBuildingThreads.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "🏢 World-Building & Mega-Corp Threads (${worldBuildingThreads.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    worldBuildingThreads.forEach { thread ->
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${thread.organizationOrMotifName} (${thread.categoryLabel})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = thread.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Wave 10 #2: Curated Marvel Comics Source-Run Reading Pointer & Marvel Unlimited Lookup
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Inspired By Marvel Comics",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = comicPointer.storylineTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Key Issues: ${comicPointer.keyIssues}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Creators: ${comicPointer.creators}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                AssistChip(
                                    onClick = {
                                        StreamerDeepLinker.launchYouTubeOrWeb(context, comicPointer.marvelUnlimitedUrl)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    label = {
                                        Text("Explore Run on Marvel Comics / Unlimited", style = MaterialTheme.typography.labelSmall)
                                    }
                                )
                                Wave19ComicChecklistAndAdaptationSection(
                                    catalog = entry.catalog,
                                    isEntryWatched = isWatched,
                                    comicPointer = comicPointer,
                                    spoilerShieldLevel = spoilerShieldLevel,
                                    activeProfileId = activeProfileId,
                                    liveSettings = liveSettings,
                                    settingsStore = localSettingsStore
                                )
                            }
                        }

                        // Wave 10 #6: Remove Custom User Continuity Entry (strictly only for custom user-added entries)
                        if (entry.catalog.isCustomUserEntry && onDeleteCustomEntry != null) {
                            OutlinedButton(
                                onClick = { showConfirmDeleteCustom = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Delete Custom Continuity Entry",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    SheetDetailTab.THEATER_TIMER -> {
                        var selectedTrailerOffsetMin by remember(entry.catalog.tmdbId) { mutableIntStateOf(0) }
                        val stingerCount = entry.catalog.postCreditsCount
                        val launchTheaterTimer = {
                            WearSyncBridge.startTheaterSession(
                                context = context,
                                tmdbId = entry.catalog.tmdbId,
                                title = entry.catalog.title,
                                runtimeMinutes = entry.catalog.runtimeMinutes,
                                postCreditsCount = stingerCount,
                                trailerOffsetMinutes = selectedTrailerOffsetMin,
                                scope = scope
                            )
                        }
                        val notifPermissionLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.RequestPermission()
                        ) {
                            launchTheaterTimer()
                        }
                        val projectedFinish = remember(entry.catalog.runtimeMinutes, selectedTrailerOffsetMin) {
                            val totalMin = entry.catalog.runtimeMinutes.coerceAtLeast(15) + selectedTrailerOffsetMin
                            val endMs = System.currentTimeMillis() + totalMin * 60_000L
                            DateTimeFormatter.ofPattern("h:mm a")
                                .withZone(ZoneId.systemDefault())
                                .format(Instant.ofEpochMilli(endMs))
                        }
                        val spoilerFreeAlert = when {
                            stingerCount <= 0 -> "0 Post-Credits Scenes — Safe to leave when credits roll"
                            stingerCount == 1 -> "Stay Seated: 1 Credits Stinger Scene (No Spoilers)"
                            stingerCount == 2 -> "Stay Seated: 1 Mid-Credits + 1 End Post-Credits Scene"
                            else -> "Stay Seated: $stingerCount Credits Stinger Scenes"
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Theaters, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "In-Theater Lock-Screen & Pixel Watch 4 Companion",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isThisInTheater && activeTheaterSession != null) {
                                        val trl = activeTheaterSession!!.trailerOffsetMinutes
                                        val trlSuffix = if (trl > 0) " • +${trl}m trailers" else ""
                                        "Live Chronometer Active • Ends ~${activeTheaterSession!!.formattedFinishClock()} (${activeTheaterSession!!.remainingMinutes()}m left$trlSuffix)"
                                    } else {
                                        val trlNote = if (selectedTrailerOffsetMin > 0) " + ${selectedTrailerOffsetMin}m trailers" else ""
                                        "Runtime ${entry.catalog.runtimeMinutes}m$trlNote • Credits finish ~$projectedFinish"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$spoilerFreeAlert • Vibrates Pixel Watch 4 silently 2 minutes before credits (1 pulse per stinger).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )

                                if (!isThisInTheater) {
                                    Text(
                                        text = "Theatrical Trailer Buffer:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            0 to "Direct (+0m)",
                                            18 to "Trailers (+18m)",
                                            24 to "IMAX (+24m)"
                                        ).forEach { (offsetMin, label) ->
                                            FilterChip(
                                                selected = selectedTrailerOffsetMin == offsetMin,
                                                onClick = { selectedTrailerOffsetMin = offsetMin },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isThisInTheater) {
                                        Button(
                                            onClick = {
                                                WearSyncBridge.completeTheaterSessionAndMarkWatched(context, scope)
                                                isWatched = true
                                                watchedEpisodes = totalEps
                                                if (stingerCount >= 1) midCreditsWatched = true
                                                if (stingerCount >= 2) postCreditsWatched = true
                                                if (watchedDate.isBlank()) watchedDate = LocalDate.now().toString()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Done & Watched")
                                        }
                                        OutlinedButton(
                                            onClick = { WearSyncBridge.extendTheaterSessionByMinutes(context, 5, scope) }
                                        ) {
                                            Text("+5m")
                                        }
                                        OutlinedButton(
                                            onClick = { WearSyncBridge.clearTheaterSession(context, scope) }
                                        ) {
                                            Text("Stop")
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) != PackageManager.PERMISSION_GRANTED
                                                ) {
                                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    launchTheaterTimer()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Theaters, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Start Lock-Screen & Watch Timer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Always-Visible Sticky Bottom Save Bar
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (hasRating && fourPillarsEditedOrEnabled && onSaveFourPillarRating != null) {
                            onSaveFourPillarRating(buildCurrentFourPillarDraft())
                        } else if (!hasRating && existingFourPillarRating != null && onClearFourPillarRating != null) {
                            onClearFourPillarRating(entry.catalog.tmdbId)
                        }
                        onSave(buildCurrentWatchStateEntity())
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Watch Log")
                }
            }
        }
    }

    if (showConfirmPriorCatchUp && onMarkEverythingPriorWatched != null) {
        AlertDialog(
            onDismissRequest = { showConfirmPriorCatchUp = false },
            title = { Text("Mark Everything Prior Watched?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Marks every unwatched Marvel entry placed before \"${entry.catalog.title}\" in Narrative Multiverse order as watched. Existing ratings and notes are untouched, and you can undo right away."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmPriorCatchUp = false
                        onMarkEverythingPriorWatched(entry.catalog.tmdbId)
                        onDismiss()
                    }
                ) {
                    Text("Mark Prior Watched")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPriorCatchUp = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showConfirmDeleteCustom && entry.catalog.isCustomUserEntry && onDeleteCustomEntry != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteCustom = false },
            title = { Text("Delete Custom Entry?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove custom user entry \"${entry.catalog.title}\" from your continuity catalog? Bundled Marvel catalog items and other watch logs are unaffected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteCustom = false
                        onDeleteCustomEntry(entry.catalog.tmdbId, entry.catalog.title)
                        onDismiss()
                    }
                ) {
                    Text("Delete Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteCustom = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSnoozeDialog && onAddSnoozeRule != null) {
        val entryOrg = MarvelOrganization.fromCatalog(entry.catalog)
        val seriesRule30 = SmartQueueAndSearchEngine.buildSeriesSnoozeRule(entry.catalog, 30)
        AlertDialog(
            onDismissRequest = { showSnoozeDialog = false },
            title = { Text("Snooze Queue Control", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Defer this title, series, or studio branch without falsely marking anything watched. Up Next, Home Widgets, and Pixel Watch 4 will advance automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            onAddSnoozeRule(SmartQueueAndSearchEngine.buildEntrySnoozeRule(entry.catalog, 30))
                            showSnoozeDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Snooze This Block (30 Days)")
                    }
                    if (seriesRule30 != null) {
                        FilledTonalButton(
                            onClick = {
                                onAddSnoozeRule(seriesRule30)
                                showSnoozeDialog = false
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Snooze ${seriesRule30.displayLabel}")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onAddSnoozeRule(SmartQueueAndSearchEngine.buildOrganizationSnoozeRule(entryOrg, 30))
                            showSnoozeDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Defer ${entryOrg.shortBadge} Branch (30 Days)")
                    }
                    OutlinedButton(
                        onClick = {
                            onAddSnoozeRule(SmartQueueAndSearchEngine.buildEntrySnoozeRule(entry.catalog, null))
                            showSnoozeDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pause Block Until Manually Resumed")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSnoozeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
