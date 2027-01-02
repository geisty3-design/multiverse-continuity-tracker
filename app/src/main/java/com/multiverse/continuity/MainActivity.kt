package com.multiverse.continuity

import android.content.Intent
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.preferences.MultiverseThemePalette
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine
import com.multiverse.continuity.domain.continuity.CriticAndRankingEngine
import com.multiverse.continuity.domain.continuity.OmniSearchCategory
import com.multiverse.continuity.domain.continuity.ResolvedIncomingShare
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.domain.continuity.UniversalMarvelLinkResolver
import com.multiverse.continuity.ui.components.OmniSearchOverlaySheet
import com.multiverse.continuity.ui.components.VisionScannerSheet
import com.multiverse.continuity.ui.graph.MultiverseGraphScreen
import com.multiverse.continuity.ui.home.DisneyPlusHomeHubScreen
import com.multiverse.continuity.ui.lore.LoreDeepJumpRequest
import com.multiverse.continuity.ui.lore.LoreHubScreen
import com.multiverse.continuity.ui.lore.LoreSectionTab
import com.multiverse.continuity.ui.prep.PlanHubSection
import com.multiverse.continuity.ui.prep.PrepPlannerScreen
import com.multiverse.continuity.ui.profile.DisneyPlusProfileScreen
import com.multiverse.continuity.ui.profile.ProfileExtraDestination
import com.multiverse.continuity.ui.settings.SettingsScreen
import com.multiverse.continuity.ui.settings.SettingsViewModel
import com.multiverse.continuity.ui.stats.StatsDashboardScreen
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusNavBar
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.MultiverseContinuityTheme
import com.multiverse.continuity.ui.timeline.ChronologyCutWorkshopSheet
import com.multiverse.continuity.ui.timeline.DisneyPlusTimelineSpineScreen
import com.multiverse.continuity.ui.timeline.DisneyPlusTitleDetailSheet
import com.multiverse.continuity.ui.timeline.TimelineViewModel
import com.multiverse.continuity.ui.timeline.WatchLogBottomSheet
import com.multiverse.continuity.wear.WearSyncBridge
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class PrimaryDisneyTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    TIMELINE("Timeline", Icons.Filled.ViewTimeline, Icons.Outlined.ViewTimeline),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {

    private var requestedShortcutTab by mutableStateOf<String?>(null)
    private var requestedPrepTargetId by mutableStateOf<String?>(null)
    private var incomingDeepLinkUri by mutableStateOf<String?>(null)
    private var incomingSharedPayload by mutableStateOf<Pair<String, String>?>(null)

    private fun captureIncomingIntent(intent: Intent?) {
        if (intent == null) return
        requestedShortcutTab = intent.getStringExtra("shortcut_tab")
        requestedPrepTargetId = intent.getStringExtra("shortcut_prep_target_id")
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
                val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
                if (sharedText.isNotEmpty() || sharedSubject.isNotEmpty()) {
                    incomingSharedPayload = sharedText to sharedSubject
                }
            }
            Intent.ACTION_VIEW -> {
                val dataStr = intent.dataString?.trim().orEmpty()
                if (dataStr.startsWith("multiverse://", ignoreCase = true) &&
                    !dataStr.startsWith("multiverse://mctpack", ignoreCase = true)
                ) {
                    incomingDeepLinkUri = dataStr
                } else if (dataStr.isNotEmpty()) {
                    incomingSharedPayload = dataStr to ""
                }
            }
            else -> {
                intent.dataString?.takeIf { it.startsWith("multiverse://", ignoreCase = true) }?.let {
                    incomingDeepLinkUri = it
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIncomingIntent(intent)

        val appContainer = (application as MultiverseApplication).container
        WearSyncBridge.ensureSessionLoaded(applicationContext)

        setContent {
            val liveSettings by appContainer.settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettingsSnapshot())

            MultiverseContinuityTheme(
                dynamicColor = liveSettings.themePalette == MultiverseThemePalette.DYNAMIC,
                palette = liveSettings.themePalette,
                pureAmoledBlack = liveSettings.pureAmoledBlack,
                highContrastAccessibility = liveSettings.highContrastAccessibility
            ) {
                MultiverseAppShell(
                    container = appContainer,
                    shortcutTab = requestedShortcutTab,
                    shortcutPrepTargetId = requestedPrepTargetId,
                    incomingDeepLinkUri = incomingDeepLinkUri,
                    incomingSharedPayload = incomingSharedPayload,
                    onConsumeShortcut = {
                        requestedShortcutTab = null
                        requestedPrepTargetId = null
                    },
                    onConsumeDeepLink = {
                        incomingDeepLinkUri = null
                    },
                    onConsumeSharedPayload = {
                        incomingSharedPayload = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncomingIntent(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiverseAppShell(
    container: AppContainer,
    shortcutTab: String?,
    shortcutPrepTargetId: String?,
    incomingDeepLinkUri: String? = null,
    incomingSharedPayload: Pair<String, String>? = null,
    onConsumeShortcut: () -> Unit,
    onConsumeDeepLink: () -> Unit = {},
    onConsumeSharedPayload: () -> Unit = {}
) {
    val appContext = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val isExpandedWindow = LocalConfiguration.current.screenWidthDp >= 600

    val timelineViewModel: TimelineViewModel = viewModel(
        factory = TimelineViewModel.Factory(
            repository = container.repository,
            settingsDataStore = container.settingsDataStore
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            appContext = appContext,
            settingsDataStore = container.settingsDataStore,
            repository = container.repository,
            backupManager = container.backupManager
        )
    )

    val state by timelineViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val customWatchlists by timelineViewModel.customWatchlists.collectAsStateWithLifecycle()
    val savedWatcherThreads by timelineViewModel.savedWatcherThreads.collectAsStateWithLifecycle()
    val syncChangelogs by timelineViewModel.syncChangelogs.collectAsStateWithLifecycle()
    val theaterSession by WearSyncBridge.theaterSessionFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // 3 Clean Primary Streaming Tabs (Home, Timeline, Profile) + optional Extras sub-screen from Profile
    var currentTab by rememberSaveable { mutableStateOf(PrimaryDisneyTab.HOME) }
    var activeExtraScreen by rememberSaveable { mutableStateOf<ProfileExtraDestination?>(null) }

    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var showOmniSearchOverlay by rememberSaveable { mutableStateOf(false) }
    var showVisionScannerSheet by rememberSaveable { mutableStateOf(false) }
    var showChronologyWorkshopSheet by rememberSaveable { mutableStateOf(false) }
    var showQuickProfileDialog by rememberSaveable { mutableStateOf(false) }

    var prepTargetOverrideId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedPlanSection by rememberSaveable { mutableStateOf<PlanHubSection?>(null) }

    // Clean Disney+ Detail Sheet (default) vs. full Collector/Advanced WatchLogBottomSheet (on demand)
    var activeDetailEntry by remember { mutableStateOf<TimelineEntryRelation?>(null) }
    var activeDetailFocusEpisode by remember { mutableStateOf<Int?>(null) }
    var showAdvancedCollectorSheet by remember { mutableStateOf(false) }

    var loreDeepJumpRequest by remember { mutableStateOf<LoreDeepJumpRequest?>(null) }

    // Predictive Back gesture state
    var rawSettingsBackProgress by remember { mutableFloatStateOf(0f) }
    var settingsBackSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val animatedSettingsBackProgress by animateFloatAsState(
        targetValue = rawSettingsBackProgress,
        animationSpec = tween(durationMillis = if (rawSettingsBackProgress > 0f) 32 else 220),
        label = "settingsPredictiveBack"
    )

    var rawTabBackProgress by remember { mutableFloatStateOf(0f) }
    val animatedTabBackProgress by animateFloatAsState(
        targetValue = rawTabBackProgress,
        animationSpec = tween(durationMillis = if (rawTabBackProgress > 0f) 32 else 200),
        label = "tabPredictiveBack"
    )

    PredictiveBackHandler(enabled = showSettingsScreen) { progress ->
        try {
            progress.collect { backEvent ->
                settingsBackSwipeEdge = backEvent.swipeEdge
                rawSettingsBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            rawSettingsBackProgress = 0f
            showSettingsScreen = false
        } catch (e: CancellationException) {
            rawSettingsBackProgress = 0f
            throw e
        }
    }

    PredictiveBackHandler(
        enabled = !showSettingsScreen && (activeExtraScreen != null || currentTab != PrimaryDisneyTab.HOME)
    ) { progress ->
        try {
            progress.collect { backEvent ->
                rawTabBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            rawTabBackProgress = 0f
            if (activeExtraScreen != null) {
                activeExtraScreen = null
            } else {
                currentTab = PrimaryDisneyTab.HOME
            }
        } catch (e: CancellationException) {
            rawTabBackProgress = 0f
            throw e
        }
    }

    // 5-Second Undo Snackbar on watch mutations
    LaunchedEffect(state.latestUndoMutation?.actionId) {
        val undo = state.latestUndoMutation ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = undo.message,
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            timelineViewModel.undoLastWatchMutation()
        } else {
            timelineViewModel.clearUndoNotification()
        }
    }

    // Silent background GitHub Release check on resume
    DisposableEffect(lifecycleOwner, settingsState.savedSettings.githubUpdateRepo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                settingsViewModel.checkForAppUpdate(
                    githubRepoDraft = settingsState.savedSettings.githubUpdateRepo,
                    silentIfNoReleaseYet = true
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Route launcher shortcuts & Pixel Watch 4 intents cleanly
    LaunchedEffect(shortcutTab, shortcutPrepTargetId) {
        var consumed = false
        if (!shortcutPrepTargetId.isNullOrBlank()) {
            prepTargetOverrideId = shortcutPrepTargetId
            consumed = true
        }
        if (!shortcutTab.isNullOrBlank()) {
            showSettingsScreen = false
            when (shortcutTab.uppercase()) {
                "HOME" -> {
                    activeExtraScreen = null
                    currentTab = PrimaryDisneyTab.HOME
                }
                "TIMELINE" -> {
                    activeExtraScreen = null
                    currentTab = PrimaryDisneyTab.TIMELINE
                }
                "PREP" -> {
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.PREP
                }
                "GRAPH" -> {
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.GRAPH
                }
                "LORE" -> {
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.LORE
                }
                "STATS" -> {
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.STATS
                }
            }
            consumed = true
        }
        if (consumed) {
            onConsumeShortcut()
        }
    }

    // QR Deep-Link Router (multiverse://cowatch & multiverse://watchlist)
    LaunchedEffect(incomingDeepLinkUri) {
        val rawUri = incomingDeepLinkUri ?: return@LaunchedEffect
        onConsumeDeepLink()
        showSettingsScreen = false
        val normalized = rawUri.trim()
        when {
            normalized.startsWith("multiverse://cowatch", ignoreCase = true) -> {
                prepTargetOverrideId = null
                requestedPlanSection = PlanHubSection.WATCH_PARTY
                currentTab = PrimaryDisneyTab.PROFILE
                activeExtraScreen = ProfileExtraDestination.PREP
                settingsViewModel.comparePartnerPairingCode(normalized)
                snackbarHostState.showSnackbar("Matched Co-Watch QR code!")
            }
            normalized.startsWith("multiverse://watchlist", ignoreCase = true) -> {
                runCatching {
                    WatchStateBackupManager.decodeCustomWatchlistShareCode(normalized)
                }.fold(
                    onSuccess = { imported ->
                        timelineViewModel.saveCustomWatchlist(imported)
                        prepTargetOverrideId = null
                        requestedPlanSection = PlanHubSection.PLAYLISTS
                        currentTab = PrimaryDisneyTab.PROFILE
                        activeExtraScreen = ProfileExtraDestination.PREP
                        snackbarHostState.showSnackbar(
                            "Imported shared watchlist: ${imported.name} (${imported.tmdbIds.size} chapters)"
                        )
                    },
                    onFailure = { err ->
                        snackbarHostState.showSnackbar(
                            "Invalid Watchlist link: ${err.localizedMessage ?: "unable to decode"}"
                        )
                    }
                )
            }
        }
    }

    // Universal Share-Sheet & Link Resolver (TMDB, IMDb, YouTube Trailer, Disney+, .mctpack)
    LaunchedEffect(incomingSharedPayload, state.activeEntries.isNotEmpty()) {
        val (sharedText, sharedSubject) = incomingSharedPayload ?: return@LaunchedEffect
        val combinedText = "$sharedSubject $sharedText".trim()
        val requiresCatalog = !combinedText.contains("MCTPACK1:", ignoreCase = true) &&
            !combinedText.startsWith("multiverse://", ignoreCase = true) &&
            !combinedText.startsWith("MCT2:", ignoreCase = true) &&
            !combinedText.startsWith("MWL1:", ignoreCase = true)
        if (requiresCatalog && state.activeEntries.isEmpty()) return@LaunchedEffect

        onConsumeSharedPayload()
        showSettingsScreen = false

        when (val resolved = UniversalMarvelLinkResolver.resolveIncomingPayload(
            rawText = sharedText,
            subjectText = sharedSubject,
            entries = state.activeEntries
        )) {
            is ResolvedIncomingShare.CatalogTarget -> {
                activeExtraScreen = null
                currentTab = PrimaryDisneyTab.TIMELINE
                activeDetailFocusEpisode = null
                showAdvancedCollectorSheet = false
                activeDetailEntry = resolved.entry
                snackbarHostState.showSnackbar(
                    "${resolved.entry.catalog.title} (${resolved.entry.catalog.earthId.canonicalName})"
                )
            }
            is ResolvedIncomingShare.ChronologyPack -> {
                val snap = container.settingsDataStore.getSnapshot()
                val updatedJson = ChronologyCutWorkshopEngine
                    .encodeUpsertedCustomPack(snap.customChronologyPacksJson, resolved.pack)
                container.settingsDataStore.setCustomChronologyPacksJson(updatedJson)
                container.settingsDataStore.setActiveChronologyCutPackId(resolved.pack.packId)
                WearSyncBridge.pushSnapshotToWatch(appContext)
                activeExtraScreen = null
                currentTab = PrimaryDisneyTab.TIMELINE
                snackbarHostState.showSnackbar(
                    "Activated viewing cut: ${resolved.pack.title}"
                )
            }
            is ResolvedIncomingShare.CoWatchCode -> {
                prepTargetOverrideId = null
                requestedPlanSection = PlanHubSection.WATCH_PARTY
                currentTab = PrimaryDisneyTab.PROFILE
                activeExtraScreen = ProfileExtraDestination.PREP
                settingsViewModel.comparePartnerPairingCode(resolved.rawPayload)
                snackbarHostState.showSnackbar("Matched Co-Watch pairing code!")
            }
            is ResolvedIncomingShare.CustomWatchlistCode -> {
                runCatching {
                    WatchStateBackupManager.decodeCustomWatchlistShareCode(resolved.rawPayload)
                }.onSuccess { imported ->
                    timelineViewModel.saveCustomWatchlist(imported)
                    prepTargetOverrideId = null
                    requestedPlanSection = PlanHubSection.PLAYLISTS
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.PREP
                    snackbarHostState.showSnackbar("Imported watchlist: ${imported.name}")
                }
            }
            null -> {
                snackbarHostState.showSnackbar("Could not match shared link to a Marvel title.")
            }
        }
    }

    val latestRelease = settingsState.appUpdate.latestRelease
    val updateAvailable = latestRelease?.isNewer == true && latestRelease.apkDownloadUrl.isNotBlank()

    val refreshExternalSurfaces: () -> Unit = {
        MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
        coroutineScope.launch {
            WearSyncBridge.pushSnapshotToWatch(appContext)
        }
    }

    val openCleanTitleDetailWithEpisode: (TimelineEntryRelation, Int?) -> Unit = { tapped, focusEp ->
        activeDetailFocusEpisode = focusEp
        showAdvancedCollectorSheet = false
        activeDetailEntry = tapped
    }

    val openCleanTitleDetail: (TimelineEntryRelation) -> Unit = { tapped ->
        openCleanTitleDetailWithEpisode(tapped, null)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DisneyPlusBgTop,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                DisneyPlusMinimalTopBar(
                    activeExtraScreen = activeExtraScreen,
                    onBackFromExtra = { activeExtraScreen = null },
                    onOpenSearch = { showOmniSearchOverlay = true }
                )
            },
            bottomBar = {
                if (!isExpandedWindow) {
                    DisneyPlusMinimalBottomBar(
                        currentTab = currentTab,
                        hasExtraOpen = activeExtraScreen != null,
                        showUpdateDotOnProfile = updateAvailable,
                        onSelectTab = { tab ->
                            activeExtraScreen = null
                            currentTab = tab
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedWindow) {
                    NavigationRail(
                        containerColor = DisneyPlusNavBar
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PrimaryDisneyTab.entries.forEach { tab ->
                            val selected = currentTab == tab && activeExtraScreen == null
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    activeExtraScreen = null
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = showSettingsScreen,
                            onClick = { showSettingsScreen = true },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text("Settings", maxLines = 1) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    VerticalDivider(color = DisneyPlusGlassBorder)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Subtle Ongoing Theater Session Pill (only shown when user explicitly started an In-Theater Timer)
                    theaterSession?.let { session ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1A293B),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .border(1.dp, DisneyPlusCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Theaters,
                                        contentDescription = null,
                                        tint = DisneyPlusCyan,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${session.title} • ${session.remainingMinutes()}m left",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DisneyPlusIceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        WearSyncBridge.completeTheaterSessionAndMarkWatched(appContext, coroutineScope)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Done ✓", fontWeight = FontWeight.Bold, color = DisneyPlusCyan)
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - (0.04f * animatedTabBackProgress)
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        val extra = activeExtraScreen
                        if (extra != null) {
                            when (extra) {
                                ProfileExtraDestination.PREP -> PrepPlannerScreen(
                                    activeEntries = state.activeEntries,
                                    initialTargetTmdbId = prepTargetOverrideId,
                                    requestedSection = requestedPlanSection,
                                    onConsumeRequestedSection = { requestedPlanSection = null },
                                    kidSafeFamilyMode = state.kidSafeFamilyMode,
                                    activeProfileName = state.activeProfileName,
                                    customWatchlists = customWatchlists,
                                    onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist,
                                    onDeleteCustomWatchlist = timelineViewModel::deleteCustomWatchlist,
                                    myCoWatchPairingCode = settingsState.myCoWatchPairingCode,
                                    coWatchReport = settingsState.coWatchReport,
                                    onGenerateCoWatchCode = settingsViewModel::generateMyCoWatchCode,
                                    onComparePartnerCode = settingsViewModel::comparePartnerPairingCode,
                                    onComparePartnerJsonUri = settingsViewModel::comparePartnerWatchLog,
                                    onClearCoWatchReport = settingsViewModel::clearCoWatchReport,
                                    ticketStubs = state.ticketStubs,
                                    onDeleteTicketStub = timelineViewModel::deleteTicketStubMemory,
                                    onSelectEntryForSheet = openCleanTitleDetail,
                                    onToggleWatched = timelineViewModel::toggleWatched,
                                    onIncrementEpisode = timelineViewModel::incrementEpisode
                                )

                                ProfileExtraDestination.GRAPH -> MultiverseGraphScreen(
                                    activeEntries = state.activeEntries,
                                    onOpenWatchLog = openCleanTitleDetail,
                                    onOpenInPrepPlanner = { targetId ->
                                        prepTargetOverrideId = targetId
                                        requestedPlanSection = PlanHubSection.EVENT_PREP
                                        activeExtraScreen = ProfileExtraDestination.PREP
                                    },
                                    onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist
                                )

                                ProfileExtraDestination.LORE -> LoreHubScreen(
                                    activeEntries = state.activeEntries,
                                    customWatchlists = customWatchlists,
                                    watcherEngine = container.watcherEngine,
                                    savedWatcherThreads = savedWatcherThreads,
                                    completedQuizIds = settingsState.savedSettings.completedQuizIds,
                                    bestAllTimeQuizStreak = settingsState.savedSettings.bestAllTimeQuizStreak,
                                    spoilerShieldLevel = state.spoilerShieldLevel,
                                    spottedCreatorCameoIds = state.spottedCreatorCameoIds,
                                    onToggleSpottedCreatorCameo = timelineViewModel::toggleSpottedCreatorCameo,
                                    deepJumpRequest = loreDeepJumpRequest,
                                    onConsumeDeepJump = { loreDeepJumpRequest = null },
                                    onOpenWatchLog = openCleanTitleDetail,
                                    onToggleWatched = timelineViewModel::toggleWatched,
                                    onVerifyStingers = timelineViewModel::verifyPostCreditsStinger,
                                    onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist,
                                    onDeleteCustomWatchlist = timelineViewModel::deleteCustomWatchlist,
                                    onSaveWatcherThread = timelineViewModel::saveWatcherThread,
                                    onDeleteWatcherThread = timelineViewModel::deleteWatcherThread,
                                    onRecordQuizProgress = timelineViewModel::recordQuizProgress,
                                    onJumpToPrepPlanner = { targetId ->
                                        prepTargetOverrideId = targetId
                                        requestedPlanSection = PlanHubSection.EVENT_PREP
                                        activeExtraScreen = ProfileExtraDestination.PREP
                                    },
                                    onNavigateToPlaylists = {
                                        prepTargetOverrideId = null
                                        requestedPlanSection = PlanHubSection.PLAYLISTS
                                        activeExtraScreen = ProfileExtraDestination.PREP
                                    }
                                )

                                ProfileExtraDestination.STATS -> StatsDashboardScreen(
                                    activeEntries = state.activeEntries,
                                    includeExpandedLegacyLayer = state.includeExpandedLegacyLayer,
                                    syncChangelogs = syncChangelogs,
                                    activeProfileId = state.activeProfileId,
                                    activeProfileName = state.activeProfileName,
                                    activeProfileBadge = settingsState.savedSettings.activeViewerProfileBadge,
                                    eloRankingsJson = state.eloRankingsJson,
                                    tierOverridesJson = state.tierOverridesJson,
                                    fourPillarRatingsJson = state.fourPillarRatingsJson,
                                    watchAnniversaries = state.watchAnniversaries,
                                    onToggleExpandedLegacyLayer = { enabled ->
                                        timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                        MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
                                    },
                                    onOpenWatchLog = openCleanTitleDetail,
                                    onOpenWatchLogWithEpisode = openCleanTitleDetailWithEpisode,
                                    onVerifyStinger = timelineViewModel::verifyPostCreditsStinger,
                                    onQuickRateEntry = { entry, newRating ->
                                        val base = entry.watchState ?: UserWatchStateEntity(
                                            tmdbId = entry.catalog.tmdbId,
                                            isWatched = true,
                                            watchedDate = LocalDate.now().toString(),
                                            watchedEpisodesCount = entry.totalEpisodes.coerceAtLeast(1)
                                        )
                                        timelineViewModel.saveWatchLog(
                                            base.copy(isWatched = true, personalRating = newRating)
                                        )
                                    },
                                    onRecordEloMatch = timelineViewModel::recordEloFaceOffMatch,
                                    onResetEloRankings = timelineViewModel::resetProfileEloRankings,
                                    onSetStudioTierOverride = timelineViewModel::setStudioTierOverride,
                                    onClearStudioTierOverrides = timelineViewModel::clearStudioTierOverrides,
                                    onExportLetterboxdCsv = settingsViewModel::shareLetterboxdExportCsv
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val enterSlide = slideInHorizontally(tween(220)) { fullW ->
                                        if (forward) fullW / 7 else -fullW / 7
                                    } + fadeIn(tween(180))
                                    val exitSlide = slideOutHorizontally(tween(170)) { fullW ->
                                        if (forward) -fullW / 9 else fullW / 9
                                    } + fadeOut(tween(140))
                                    enterSlide togetherWith exitSlide
                                },
                                label = "disneyPrimaryTabSwitch"
                            ) { tab ->
                                when (tab) {
                                    PrimaryDisneyTab.HOME -> DisneyPlusHomeHubScreen(
                                        state = state,
                                        onOpenEntryDetail = openCleanTitleDetail,
                                        onAdvanceEntry = { target ->
                                            if (target.isTvMultiEpisode &&
                                                (target.effectiveWatchedEpisodes + 1) < target.totalEpisodes
                                            ) {
                                                timelineViewModel.incrementEpisode(target.catalog.tmdbId)
                                            } else {
                                                timelineViewModel.toggleWatched(target.catalog.tmdbId, true)
                                            }
                                        },
                                        onJumpToTimelineTab = { currentTab = PrimaryDisneyTab.TIMELINE }
                                    )

                                    PrimaryDisneyTab.TIMELINE -> DisneyPlusTimelineSpineScreen(
                                        state = state,
                                        onSelectViewMode = timelineViewModel::setViewMode,
                                        onSelectFilterMode = timelineViewModel::setFilterMode,
                                        onSelectOrganization = timelineViewModel::setSelectedOrganization,
                                        onToggleKidSafeMode = { enabled ->
                                            timelineViewModel.setKidSafeFamilyMode(enabled)
                                            refreshExternalSurfaces()
                                        },
                                        onToggleIncludeLegacyLayer = { enabled ->
                                            timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                            refreshExternalSurfaces()
                                        },
                                        onPullToRefresh = timelineViewModel::pullToRefresh,
                                        onOpenEntryDetail = openCleanTitleDetailWithEpisode,
                                        onToggleWatched = timelineViewModel::toggleWatched,
                                        onIncrementEpisode = timelineViewModel::incrementEpisode,
                                        onToggleSpecificEpisode = timelineViewModel::toggleSpecificEpisode,
                                        onConfirmAutoPlacement = timelineViewModel::confirmAutoPlacement
                                    )

                                    PrimaryDisneyTab.PROFILE -> DisneyPlusProfileScreen(
                                        state = state,
                                        activeProfileBadge = settingsState.savedSettings.activeViewerProfileBadge,
                                        latestRelease = latestRelease,
                                        isDownloadingUpdate = settingsState.appUpdate.isDownloadingApk,
                                        downloadProgressPercent = settingsState.appUpdate.downloadProgressPercent,
                                        onInstallUpdate = { settingsViewModel.downloadAndInstallLatestApk() },
                                        onOpenSwitchProfile = { showQuickProfileDialog = true },
                                        onOpenExtraDestination = { dest -> activeExtraScreen = dest },
                                        onOpenChronologyCuts = { showChronologyWorkshopSheet = true },
                                        onOpenScanner = { showVisionScannerSheet = true },
                                        onSyncCatalogNow = timelineViewModel::pullToRefresh,
                                        onOpenSettings = { showSettingsScreen = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Predictive-Back Overlay Layer for Settings Screen
        if (showSettingsScreen) {
            val cornerRadius = (28f * animatedSettingsBackProgress).dp
            val edgeDirection = if (settingsBackSwipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
            Surface(
                shape = RoundedCornerShape(cornerRadius),
                tonalElevation = if (animatedSettingsBackProgress > 0f) 8.dp else 0.dp,
                shadowElevation = if (animatedSettingsBackProgress > 0f) 16.dp else 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - (0.10f * animatedSettingsBackProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = edgeDirection * (42.dp.toPx() * animatedSettingsBackProgress)
                        alpha = 1f - (0.12f * animatedSettingsBackProgress)
                    }
            ) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateBack = {
                        rawSettingsBackProgress = 0f
                        showSettingsScreen = false
                    }
                )
            }
        }
    }

    // Household Viewer Profile Quick Switcher Dialog
    if (showQuickProfileDialog) {
        val quickProfiles = remember(
            settingsState.viewerProfiles,
            settingsState.savedSettings.activeViewerProfileId,
            settingsState.savedSettings.activeViewerProfileName,
            settingsState.savedSettings.activeViewerProfileBadge
        ) {
            val list = settingsState.viewerProfiles.toMutableList()
            if (list.none { it.profileId == "default" }) {
                list.add(
                    0,
                    ViewerProfileEntity(
                        profileId = "default",
                        displayName = if (settingsState.savedSettings.activeViewerProfileId == "default") {
                            settingsState.savedSettings.activeViewerProfileName
                        } else {
                            "Primary Canon"
                        },
                        avatarBadge = if (settingsState.savedSettings.activeViewerProfileId == "default") {
                            settingsState.savedSettings.activeViewerProfileBadge
                        } else {
                            "616"
                        }
                    )
                )
            }
            list
        }
        AlertDialog(
            onDismissRequest = { showQuickProfileDialog = false },
            containerColor = DisneyPlusBgTop,
            title = { Text("Who's Watching?", fontWeight = FontWeight.Bold, color = DisneyPlusIceWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickProfiles.forEach { prof ->
                        val isActive = prof.profileId == settingsState.savedSettings.activeViewerProfileId
                        val watchedCount = if (isActive) {
                            state.watchedCount
                        } else {
                            WatchStateBackupManager.countWatchedInProfileJson(prof.watchStatesJson)
                        }
                        Surface(
                            color = if (isActive) {
                                DisneyPlusCyan.copy(alpha = 0.16f)
                            } else {
                                Color.White.copy(alpha = 0.05f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) DisneyPlusCyan else DisneyPlusGlassBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (!isActive) {
                                        settingsViewModel.switchOrCreateProfile(
                                            prof.profileId,
                                            prof.displayName,
                                            prof.avatarBadge
                                        )
                                    }
                                    showQuickProfileDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${prof.displayName} (${prof.avatarBadge})",
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = DisneyPlusIceWhite
                                )
                                Text(
                                    text = "$watchedCount watched",
                                    fontSize = 12.sp,
                                    color = if (isActive) DisneyPlusCyan else DisneyPlusSlate
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showQuickProfileDialog = false
                        showSettingsScreen = true
                    }
                ) {
                    Text("Manage Profiles", color = DisneyPlusCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickProfileDialog = false }) {
                    Text("Close", color = DisneyPlusSlate)
                }
            }
        )
    }

    // Clean Disney+ Title & Episode Detail Sheet (Default) -> optional transition to Collector WatchLogBottomSheet
    activeDetailEntry?.let { selected ->
        val liveEntry = state.activeEntries.firstOrNull {
            it.catalog.tmdbId == selected.catalog.tmdbId
        } ?: selected

        if (!showAdvancedCollectorSheet) {
            DisneyPlusTitleDetailSheet(
                entry = liveEntry,
                allActiveEntries = state.activeEntries,
                episodeStillUrlsByKey = state.episodeStillUrlsByKey,
                onDismiss = {
                    activeDetailFocusEpisode = null
                    activeDetailEntry = null
                },
                onToggleWatched = timelineViewModel::toggleWatched,
                onToggleSpecificEpisode = timelineViewModel::toggleSpecificEpisode,
                onSaveQuickRatingAndNote = timelineViewModel::saveWatchLog,
                onJumpToAnotherEntry = { target ->
                    activeDetailFocusEpisode = null
                    activeDetailEntry = target
                },
                onOpenAdvancedToolsSheet = {
                    showAdvancedCollectorSheet = true
                }
            )
        } else {
            val isEntrySnoozed = liveEntry.catalog.tmdbId in state.snoozedTmdbIds
            val matchingSnoozeRule = state.activeSnoozeRules.firstOrNull { rule ->
                SmartQueueAndSearchEngine.isEntrySnoozed(liveEntry, listOf(rule))
            }
            val existingStubForEntry = state.ticketStubs.firstOrNull {
                it.tmdbId == liveEntry.catalog.tmdbId
            }
            val existingFourPillarForEntry = CriticAndRankingEngine.findFourPillarSubRating(
                rawJson = state.fourPillarRatingsJson,
                profileId = state.activeProfileId,
                tmdbId = liveEntry.catalog.tmdbId
            )

            WatchLogBottomSheet(
                entry = liveEntry,
                activeEntries = state.activeEntries,
                watcherEngine = container.watcherEngine,
                initialFocusEpisodeNumber = activeDetailFocusEpisode,
                isOnDeckPinned = liveEntry.catalog.tmdbId in state.onDeckTmdbIds,
                isSnoozed = isEntrySnoozed,
                spoilerShieldLevel = state.spoilerShieldLevel,
                spottedCreatorCameoIds = state.spottedCreatorCameoIds,
                onToggleSpottedCreatorCameo = timelineViewModel::toggleSpottedCreatorCameo,
                activeProfileId = state.activeProfileId,
                existingTicketStub = existingStubForEntry,
                onSaveTicketStub = timelineViewModel::saveTicketStubMemory,
                onDeleteTicketStub = timelineViewModel::deleteTicketStubMemory,
                existingFourPillarRating = existingFourPillarForEntry,
                onSaveFourPillarRating = timelineViewModel::saveFourPillarSubRating,
                onClearFourPillarRating = timelineViewModel::clearFourPillarSubRating,
                onDismiss = {
                    showAdvancedCollectorSheet = false
                    activeDetailFocusEpisode = null
                    activeDetailEntry = null
                },
                onSave = timelineViewModel::saveWatchLog,
                onResetPin = timelineViewModel::resetCustomPin,
                onSelectAnotherEntry = {
                    activeDetailFocusEpisode = null
                    activeDetailEntry = it
                },
                onMarkEverythingPriorWatched = timelineViewModel::markEverythingBeforeWatched,
                onJumpToPrepPlanner = { targetId ->
                    showAdvancedCollectorSheet = false
                    activeDetailEntry = null
                    prepTargetOverrideId = targetId
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.PREP
                },
                onSaveWatcherThread = timelineViewModel::saveWatcherThread,
                onDeleteCustomEntry = timelineViewModel::deleteCustomCatalogEntry,
                onToggleOnDeckPin = timelineViewModel::toggleOnDeckPin,
                onAddSnoozeRule = { rule ->
                    timelineViewModel.addSnoozeRule(rule, refreshExternalSurfaces)
                },
                onClearEntrySnooze = matchingSnoozeRule?.let { rule ->
                    {
                        timelineViewModel.removeSnoozeRule(rule.ruleKey, refreshExternalSurfaces)
                    }
                },
                loadStreamingProviders = timelineViewModel::loadStreamingProviders,
                loadOfficialVideoLinks = timelineViewModel::loadOfficialVideoLinks,
                loadBlockEpisodes = timelineViewModel::loadBlockEpisodes
            )
        }
    }

    if (showChronologyWorkshopSheet) {
        ChronologyCutWorkshopSheet(
            currentVisibleOrderedEntries = state.orderedEntries,
            onDismiss = { showChronologyWorkshopSheet = false }
        )
    }

    if (showVisionScannerSheet) {
        VisionScannerSheet(
            activeEntries = state.activeEntries,
            activeProfileId = state.activeProfileId,
            geminiApiKey = settingsState.savedSettings.geminiApiKey,
            geminiApiService = container.geminiApiService,
            onDismiss = { showVisionScannerSheet = false },
            onOpenContinuityCard = { target ->
                showVisionScannerSheet = false
                openCleanTitleDetail(target)
            },
            onLogPhysicalDiscFormat = { entry, formatLabel ->
                timelineViewModel.logScannedPhysicalDiscFormat(entry, formatLabel)
            },
            onSaveScannedTicketStub = { stub ->
                timelineViewModel.saveTicketStubMemory(stub)
            },
            onPlaySixtySecondPrimer = { entry, onReadyToSpeak ->
                coroutineScope.launch {
                    val reply = container.watcherEngine.generateBeforeYouPressPlayPrimer(
                        targetEntry = entry,
                        activeEntries = state.activeEntries
                    )
                    onReadyToSpeak(reply.title, reply.answerMarkdown)
                }
            }
        )
    }

    if (showOmniSearchOverlay) {
        OmniSearchOverlaySheet(
            initialQuery = state.searchQuery,
            activeEntries = state.activeEntries,
            savedWatcherThreads = savedWatcherThreads,
            spoilerShieldLevel = state.spoilerShieldLevel,
            showInlineTimelineFilterAction = currentTab == PrimaryDisneyTab.TIMELINE && activeExtraScreen == null,
            onApplyInlineTimelineFilter = { inlineQuery ->
                activeExtraScreen = null
                currentTab = PrimaryDisneyTab.TIMELINE
                timelineViewModel.setSearchQuery(inlineQuery)
            },
            onDismiss = { showOmniSearchOverlay = false },
            onSelectResult = { hit ->
                showSettingsScreen = false
                if (hit.targetArchiveSubView != null) {
                    val cleanSeed = hit.title
                        .substringBefore(" —")
                        .substringBefore(" (")
                        .trim()
                    loreDeepJumpRequest = LoreDeepJumpRequest(
                        targetSubTab = LoreSectionTab.INTERCUTS,
                        archiveSubViewName = hit.targetArchiveSubView,
                        searchQuerySeed = cleanSeed
                    )
                    currentTab = PrimaryDisneyTab.PROFILE
                    activeExtraScreen = ProfileExtraDestination.LORE
                } else {
                    when (hit.category) {
                        OmniSearchCategory.PROJECTS -> {
                            val target = hit.targetTmdbId?.let { id ->
                                state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                            }
                            if (target != null) {
                                openCleanTitleDetail(target)
                            }
                        }

                        OmniSearchCategory.EPISODES -> {
                            val target = hit.targetTmdbId?.let { id ->
                                state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                            }
                            if (target != null) {
                                openCleanTitleDetailWithEpisode(target, hit.targetEpisodeNumber)
                            }
                        }

                        OmniSearchCategory.CODEX -> {
                            loreDeepJumpRequest = LoreDeepJumpRequest(
                                targetSubTab = LoreSectionTab.CODEX,
                                focusCodexId = hit.targetCodexId,
                                searchQuerySeed = hit.title
                            )
                            currentTab = PrimaryDisneyTab.PROFILE
                            activeExtraScreen = ProfileExtraDestination.LORE
                        }

                        OmniSearchCategory.STINGERS -> {
                            val target = hit.targetTmdbId?.let { id ->
                                state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                            }
                            loreDeepJumpRequest = LoreDeepJumpRequest(
                                targetSubTab = LoreSectionTab.INTERCUTS,
                                archiveSubViewName = "STINGER_VAULT",
                                searchQuerySeed = target?.catalog?.title ?: hit.title.substringBefore(" —")
                            )
                            currentTab = PrimaryDisneyTab.PROFILE
                            activeExtraScreen = ProfileExtraDestination.LORE
                        }

                        OmniSearchCategory.PEOPLE -> {
                            if (hit.targetActorId != null) {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.INTERCUTS,
                                    archiveSubViewName = "ACTOR_VARIANTS",
                                    searchQuerySeed = hit.title
                                )
                                currentTab = PrimaryDisneyTab.PROFILE
                                activeExtraScreen = ProfileExtraDestination.LORE
                            } else {
                                currentTab = PrimaryDisneyTab.PROFILE
                                activeExtraScreen = ProfileExtraDestination.STATS
                            }
                        }

                        OmniSearchCategory.WATCHER_RETCONS -> {
                            if (hit.targetRetconId != null) {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.INTERCUTS,
                                    archiveSubViewName = "CHRONOLOGY_RETCONS",
                                    focusRetconId = hit.targetRetconId
                                )
                            } else {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.WATCHER_AI
                                )
                            }
                            currentTab = PrimaryDisneyTab.PROFILE
                            activeExtraScreen = ProfileExtraDestination.LORE
                        }

                        OmniSearchCategory.ALL -> Unit
                    }
                }
            }
        )
    }
}

@Composable
private fun DisneyPlusMinimalTopBar(
    activeExtraScreen: ProfileExtraDestination?,
    onBackFromExtra: () -> Unit,
    onOpenSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DisneyPlusBgTop)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (activeExtraScreen != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBackFromExtra) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = DisneyPlusIceWhite
                        )
                    }
                    Text(
                        text = activeExtraScreen.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = DisneyPlusIceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = DisneyPlusCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONTINUITY",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.0.sp,
                        color = DisneyPlusIceWhite
                    )
                }
            }

            IconButton(onClick = onOpenSearch) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search Marvel titles & episodes",
                    tint = DisneyPlusIceWhite
                )
            }
        }
    }
}

@Composable
private fun DisneyPlusMinimalBottomBar(
    currentTab: PrimaryDisneyTab,
    hasExtraOpen: Boolean,
    showUpdateDotOnProfile: Boolean,
    onSelectTab: (PrimaryDisneyTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DisneyPlusNavBar)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color.White.copy(alpha = 0.08f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryDisneyTab.entries.forEach { tab ->
                val isSelected = currentTab == tab && (!hasExtraOpen || tab == PrimaryDisneyTab.PROFILE)
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (isSelected) DisneyPlusIceWhite else Color(0xFF7B849B),
                            modifier = Modifier.size(23.dp)
                        )
                        if (tab == PrimaryDisneyTab.PROFILE && showUpdateDotOnProfile) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DisneyPlusCyan)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) DisneyPlusIceWhite else Color(0xFF7B849B)
                    )
                }
            }
        }
    }
}
