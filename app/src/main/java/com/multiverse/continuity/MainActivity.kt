package com.multiverse.continuity

import android.content.Intent
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PlusOne
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.OmniSearchCategory
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.domain.lore.WatcherReply
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.components.OmniSearchOverlaySheet
import com.multiverse.continuity.ui.components.VisionScannerSheet
import com.multiverse.continuity.ui.graph.MultiverseGraphScreen
import com.multiverse.continuity.ui.lore.LoreDeepJumpRequest
import com.multiverse.continuity.ui.lore.LoreHubScreen
import com.multiverse.continuity.ui.lore.LoreSectionTab
import com.multiverse.continuity.ui.prep.PlanHubSection
import com.multiverse.continuity.ui.prep.PrepPlannerScreen
import com.multiverse.continuity.ui.settings.SettingsScreen
import com.multiverse.continuity.ui.settings.SettingsViewModel
import com.multiverse.continuity.ui.stats.StatsDashboardScreen
import com.multiverse.continuity.ui.theme.MultiverseContinuityTheme
import com.multiverse.continuity.ui.timeline.TimelineScreen
import com.multiverse.continuity.ui.timeline.TimelineViewModel
import com.multiverse.continuity.ui.timeline.WatchLogBottomSheet
import com.multiverse.continuity.wear.WearSyncBridge
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    TIMELINE("Timeline", Icons.Default.ViewTimeline),
    PREP("Plan", Icons.Default.PlaylistAddCheck),
    GRAPH("Graph", Icons.Default.Hub),
    LORE("Lore & AI", Icons.Default.AutoAwesome),
    STATS("Stats", Icons.Default.Insights)
}

private enum class InspectorSubTab(val label: String) {
    QUICK_LOG("Quick Log"),
    CHAIN("Chain & Unlocks"),
    PRIMER("Watcher Primer")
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
                .collectAsStateWithLifecycle(
                    initialValue = com.multiverse.continuity.data.preferences.AppSettingsSnapshot()
                )
            MultiverseContinuityTheme(
                dynamicColor = true,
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
    // 600dp Material 3 Medium/Expanded breakpoint covers unfolded Pixel Fold, Pixel 9 Pro Fold, and tablets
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

    var currentTab by rememberSaveable { mutableStateOf(MainTab.TIMELINE) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showOmniSearchOverlay by rememberSaveable { mutableStateOf(false) }
    var showVisionScannerSheet by rememberSaveable { mutableStateOf(false) }
    var splitPaneEnabled by rememberSaveable { mutableStateOf(true) }
    var showOtaUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickProfileDialog by rememberSaveable { mutableStateOf(false) }
    var prepTargetOverrideId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedPlanSection by rememberSaveable { mutableStateOf<PlanHubSection?>(null) }
    var focusedInspectorTmdbId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWatchLogEntry by remember { mutableStateOf<TimelineEntryRelation?>(null) }
    var activeWatchLogFocusEpisode by remember { mutableStateOf<Int?>(null) }
    var loreDeepJumpRequest by remember { mutableStateOf<LoreDeepJumpRequest?>(null) }
    var activeHandoffTarget by remember { mutableStateOf<TimelineEntryRelation?>(null) }

    // Wave 5 #6: Finger-tracking Android 15/16 Predictive Back gesture state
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
        enabled = !showSettingsScreen && (showSearchBar || currentTab != MainTab.TIMELINE)
    ) { progress ->
        try {
            progress.collect { backEvent ->
                rawTabBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            rawTabBackProgress = 0f
            if (showSearchBar) {
                showSearchBar = false
            } else {
                currentTab = MainTab.TIMELINE
            }
        } catch (e: CancellationException) {
            rawTabBackProgress = 0f
            throw e
        }
    }

    // Wave 1 #3 & Wave 2 #5: 5-Second Undo Snackbar + Interactive Crossover Handoff Detector
    LaunchedEffect(state.latestUndoMutation?.actionId) {
        val undo = state.latestUndoMutation ?: return@LaunchedEffect
        activeHandoffTarget = undo.handoffTargetTmdbId?.let { targetId ->
            state.activeEntries.firstOrNull { it.catalog.tmdbId == targetId }
        }
        val result = snackbarHostState.showSnackbar(
            message = undo.message,
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            activeHandoffTarget = null
            timelineViewModel.undoLastWatchMutation()
        } else {
            timelineViewModel.clearUndoNotification()
        }
    }

    // Automatically check GitHub Releases whenever app returns to foreground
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

    LaunchedEffect(shortcutTab, shortcutPrepTargetId) {
        var consumed = false
        if (!shortcutPrepTargetId.isNullOrBlank()) {
            prepTargetOverrideId = shortcutPrepTargetId
            focusedInspectorTmdbId = shortcutPrepTargetId
            consumed = true
        }
        if (!shortcutTab.isNullOrBlank()) {
            MainTab.entries.firstOrNull { it.name.equals(shortcutTab, ignoreCase = true) }?.let {
                showSettingsScreen = false
                currentTab = it
            }
            consumed = true
        }
        if (consumed) {
            onConsumeShortcut()
        }
    }

    // Wave 8: Living-Room Camera & Google Lens QR Deep-Link Router (multiverse://cowatch & multiverse://watchlist)
    LaunchedEffect(incomingDeepLinkUri) {
        val rawUri = incomingDeepLinkUri ?: return@LaunchedEffect
        onConsumeDeepLink()
        showSettingsScreen = false
        val normalized = rawUri.trim()
        when {
            normalized.startsWith("multiverse://cowatch", ignoreCase = true) -> {
                prepTargetOverrideId = null
                requestedPlanSection = PlanHubSection.WATCH_PARTY
                currentTab = MainTab.PREP
                settingsViewModel.comparePartnerPairingCode(normalized)
                snackbarHostState.showSnackbar("Matched Co-Watch QR code in Watch Party!")
            }
            normalized.startsWith("multiverse://watchlist", ignoreCase = true) -> {
                runCatching {
                    WatchStateBackupManager.decodeCustomWatchlistShareCode(normalized)
                }.fold(
                    onSuccess = { imported ->
                        timelineViewModel.saveCustomWatchlist(imported)
                        prepTargetOverrideId = null
                        requestedPlanSection = PlanHubSection.PLAYLISTS
                        currentTab = MainTab.PREP
                        snackbarHostState.showSnackbar(
                            "Imported shared watchlist: ${imported.name} (${imported.tmdbIds.size} blocks)!"
                        )
                    },
                    onFailure = { err ->
                        snackbarHostState.showSnackbar(
                            "Invalid Watchlist QR link: ${err.localizedMessage ?: "unable to decode"}"
                        )
                    }
                )
            }
        }
    }

    // Major Wave 20 (#4): System-Wide Android Share-Sheet Receiver & Universal Link Resolver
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

        val resolved = com.multiverse.continuity.domain.continuity.UniversalMarvelLinkResolver.resolveIncomingPayload(
            rawText = sharedText,
            subjectText = sharedSubject,
            entries = state.activeEntries
        )
        when (resolved) {
            is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget -> {
                currentTab = MainTab.TIMELINE
                focusedInspectorTmdbId = resolved.entry.catalog.tmdbId
                activeWatchLogFocusEpisode = null
                activeWatchLogEntry = resolved.entry
                snackbarHostState.showSnackbar(
                    "Resolved ${resolved.matchedViaLabel}: ${resolved.entry.catalog.title} (${resolved.entry.catalog.earthId.canonicalName})"
                )
            }
            is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.ChronologyPack -> {
                val snap = container.settingsDataStore.getSnapshot()
                val updatedJson = com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine
                    .encodeUpsertedCustomPack(snap.customChronologyPacksJson, resolved.pack)
                container.settingsDataStore.setCustomChronologyPacksJson(updatedJson)
                container.settingsDataStore.setActiveChronologyCutPackId(resolved.pack.packId)
                WearSyncBridge.pushSnapshotToWatch(appContext)
                currentTab = MainTab.TIMELINE
                snackbarHostState.showSnackbar(
                    "Imported & activated .mctpack cut: ${resolved.pack.title} (${resolved.pack.orderedTmdbIds.size} chapters)!"
                )
            }
            is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CoWatchCode -> {
                prepTargetOverrideId = null
                requestedPlanSection = PlanHubSection.WATCH_PARTY
                currentTab = MainTab.PREP
                settingsViewModel.comparePartnerPairingCode(resolved.rawPayload)
                snackbarHostState.showSnackbar("Matched shared Co-Watch pairing code!")
            }
            is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CustomWatchlistCode -> {
                runCatching {
                    WatchStateBackupManager.decodeCustomWatchlistShareCode(resolved.rawPayload)
                }.onSuccess { imported ->
                    timelineViewModel.saveCustomWatchlist(imported)
                    prepTargetOverrideId = null
                    requestedPlanSection = PlanHubSection.PLAYLISTS
                    currentTab = MainTab.PREP
                    snackbarHostState.showSnackbar("Imported shared watchlist: ${imported.name}!")
                }
            }
            null -> {
                snackbarHostState.showSnackbar("Could not match shared link to a Marvel continuity entry.")
            }
        }
    }

    val latestRelease = settingsState.appUpdate.latestRelease
    val updateAvailable = latestRelease?.isNewer == true && latestRelease.apkDownloadUrl.isNotBlank()
    val useTwoPaneSplit = isExpandedWindow && splitPaneEnabled &&
        (currentTab == MainTab.TIMELINE || currentTab == MainTab.PREP || currentTab == MainTab.LORE)

    val refreshExternalSurfaces: () -> Unit = {
        MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
        coroutineScope.launch {
            WearSyncBridge.pushSnapshotToWatch(appContext)
        }
    }

    val handleEntryTapWithEpisode: (TimelineEntryRelation, Int?) -> Unit = { tapped, focusEp ->
        if (focusEp != null) {
            activeWatchLogFocusEpisode = focusEp
            activeWatchLogEntry = tapped
        } else if (useTwoPaneSplit) {
            focusedInspectorTmdbId = tapped.catalog.tmdbId
        } else {
            activeWatchLogFocusEpisode = null
            activeWatchLogEntry = tapped
        }
    }

    val handleEntryTap: (TimelineEntryRelation) -> Unit = { tapped ->
        handleEntryTapWithEpisode(tapped, null)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Keep main shell composed when Settings is open or mid-predictive-back swipe for true peek-behind preview
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Multiverse Continuity",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.watchedCount} / ${state.totalCatalogCount} watched • [${settingsState.savedSettings.activeViewerProfileBadge}] ${state.activeProfileName} ▾" +
                                    if (state.unconfirmedAutoPlacedCount > 0) {
                                        " • ${state.unconfirmedAutoPlacedCount} new"
                                    } else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { showQuickProfileDialog = true }
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showOmniSearchOverlay = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Universal Omni-Search")
                        }
                        IconButton(onClick = { showVisionScannerSheet = true }) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = "Camera Vision & UPC Barcode Scanner"
                            )
                        }
                        if (isExpandedWindow) {
                            IconButton(onClick = { splitPaneEnabled = !splitPaneEnabled }) {
                                Icon(
                                    imageVector = if (splitPaneEnabled) {
                                        Icons.Default.VerticalSplit
                                    } else {
                                        Icons.Default.ViewStream
                                    },
                                    contentDescription = "Toggle Foldable Split Pane",
                                    tint = if (splitPaneEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        if (updateAvailable) {
                            IconButton(
                                onClick = {
                                    showOtaUpdateDialog = true
                                    settingsViewModel.checkForAppUpdate(
                                        githubRepoDraft = settingsState.savedSettings.githubUpdateRepo,
                                        silentIfNoReleaseYet = false
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "App Update Available",
                                    tint = Color(0xFFFFB951)
                                )
                            }
                        }
                        IconButton(onClick = { showSettingsScreen = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings & Vault")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!isExpandedWindow) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Wave 5 #7: Side NavigationRail on Foldables (Pixel Fold) & Tablets
                if (isExpandedWindow) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        MainTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = showSettingsScreen,
                            onClick = { showSettingsScreen = true },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text("Vault", maxLines = 1) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    VerticalDivider()
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (state.totalCatalogCount > 0) {
                        LinearProgressIndicator(
                            progress = {
                                (state.watchedCount.toFloat() / state.totalCatalogCount.toFloat())
                                    .coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Floating Cosmic-Gold OTA Auto-Update Capsule whenever a newer GitHub Release is available
                    if (updateAvailable && latestRelease != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFB951),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(CircleShape)
                                .clickable { showOtaUpdateDialog = true }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = null,
                                            tint = Color(0xFF281800),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (settingsState.appUpdate.isDownloadingApk) {
                                                "Downloading ${latestRelease.tagName}... ${settingsState.appUpdate.downloadProgressPercent}%"
                                            } else {
                                                "Update ${latestRelease.tagName} Ready • Tap for 1-Tap Install"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF281800),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { settingsViewModel.downloadAndInstallLatestApk() },
                                        enabled = !settingsState.appUpdate.isDownloadingApk,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF281800),
                                            contentColor = Color(0xFFFFDEA8)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(
                                            text = if (settingsState.appUpdate.isDownloadingApk) "..." else "Update",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (settingsState.appUpdate.isDownloadingApk) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = {
                                            (settingsState.appUpdate.downloadProgressPercent / 100f).coerceIn(0f, 1f)
                                        },
                                        color = Color(0xFF281800),
                                        trackColor = Color(0x55281800),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Wave 2 #5: Interactive Crossover Handoff Banner on Split Episode Completion
                    activeHandoffTarget?.let { handoffTarget ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CompareArrows,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Crossover Handoff Unlocked!",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Switch next to ${handoffTarget.catalog.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Row {
                                    TextButton(
                                        onClick = {
                                            handleEntryTap(handoffTarget)
                                            activeHandoffTarget = null
                                        }
                                    ) {
                                        Text("Open Next →", fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = { activeHandoffTarget = null }) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                    }

                    // Wave 5 #5: Live In-App Mirror of Silent Ongoing Lock-Screen Chronometer Pill
                    theaterSession?.let { session ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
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
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${session.title} • ~${session.formattedFinishClock()} (${session.remainingMinutes()}m left)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.spoilerFreeSeatGuidance} • Lock-Screen & Watch Haptic ON",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                TextButton(
                                    onClick = {
                                        WearSyncBridge.extendTheaterSessionByMinutes(appContext, 5, coroutineScope)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "+5m",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        WearSyncBridge.completeTheaterSessionAndMarkWatched(appContext, coroutineScope)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Done ✓",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // Main Tab Content + Adaptive Two-Pane Foldable / Tablet Split
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - (0.04f * animatedTabBackProgress)
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(if (useTwoPaneSplit) 0.57f else 1f)
                                .fillMaxHeight()
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val enterSlide = slideInHorizontally(tween(230)) { fullW ->
                                        if (forward) fullW / 6 else -fullW / 6
                                    } + fadeIn(tween(200))
                                    val exitSlide = slideOutHorizontally(tween(180)) { fullW ->
                                        if (forward) -fullW / 8 else fullW / 8
                                    } + fadeOut(tween(150))
                                    enterSlide togetherWith exitSlide
                                },
                                label = "mainTabAnimatedSwitch"
                            ) { tab ->
                                when (tab) {
                                    MainTab.TIMELINE -> TimelineScreen(
                                        state = state,
                                        showSearchBar = showSearchBar,
                                        customWatchlists = customWatchlists,
                                        onSelectViewMode = timelineViewModel::setViewMode,
                                        onSelectFilterMode = timelineViewModel::setFilterMode,
                                        onSelectOwnedFormatSubFilter = timelineViewModel::setOwnedFormatSubFilter,
                                        onToggleSectionedByOrganization = timelineViewModel::setSectionedByOrganization,
                                        onSelectOrganization = timelineViewModel::setSelectedOrganization,
                                        onSelectEra = timelineViewModel::setSelectedEra,
                                        onSelectEarth = timelineViewModel::setSelectedEarth,
                                        onApplyQuickViewPreset = timelineViewModel::applyQuickViewPreset,
                                        onSaveQuickViewPreset = timelineViewModel::saveCurrentViewAsPreset,
                                        onDeleteQuickViewPreset = timelineViewModel::deleteCustomQuickViewPreset,
                                        onAddSnoozeRule = { rule ->
                                            timelineViewModel.addSnoozeRule(rule, refreshExternalSurfaces)
                                        },
                                        onRemoveSnoozeRule = { ruleKey ->
                                            timelineViewModel.removeSnoozeRule(ruleKey, refreshExternalSurfaces)
                                        },
                                        onClearAllSnoozeRules = {
                                            timelineViewModel.clearAllSnoozeRules(refreshExternalSurfaces)
                                        },
                                        onToggleOnDeckPin = timelineViewModel::toggleOnDeckPin,
                                        onMoveOnDeckItem = timelineViewModel::moveOnDeckItem,
                                        onPinBatchToOnDeck = timelineViewModel::pinBatchToOnDeck,
                                        onApplyMultiSelectBatch = timelineViewModel::applyMultiSelectBatchAction,
                                        onSearchQueryChange = timelineViewModel::setSearchQuery,
                                        onToggleExpandedLegacyLayer = { enabled ->
                                            timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                            refreshExternalSurfaces()
                                        },
                                        onToggleMultiverseBranch = { branch, enabled ->
                                            timelineViewModel.setMultiverseBranchEnabled(branch, enabled)
                                            refreshExternalSurfaces()
                                        },
                                        onResetMultiverseBranches = {
                                            timelineViewModel.resetMultiverseBranches()
                                            refreshExternalSurfaces()
                                        },
                                        onToggleKidSafeFamilyMode = { enabled ->
                                            timelineViewModel.setKidSafeFamilyMode(enabled)
                                            refreshExternalSurfaces()
                                        },
                                        onPersistExpandedOrganizations = timelineViewModel::persistExpandedOrganizations,
                                        onBatchMarkWatched = timelineViewModel::batchMarkEntriesWatched,
                                        onCreateCustomEntry = timelineViewModel::createCustomCatalogEntry,
                                        onPullToRefresh = timelineViewModel::pullToRefresh,
                                        onDismissBanner = timelineViewModel::dismissBanner,
                                        onOpenWatchLog = handleEntryTap,
                                        onOpenWatchLogWithEpisode = handleEntryTapWithEpisode,
                                        onOpenOmniSearch = { showOmniSearchOverlay = true },
                                        onToggleWatched = timelineViewModel::toggleWatched,
                                        onIncrementEpisode = timelineViewModel::incrementEpisode,
                                        onConfirmAutoPlacement = timelineViewModel::confirmAutoPlacement,
                                        onCommitReorder = timelineViewModel::commitReorder
                                    )

                                    MainTab.PREP -> PrepPlannerScreen(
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
                                        onSelectEntryForSheet = handleEntryTap,
                                        onToggleWatched = timelineViewModel::toggleWatched,
                                        onIncrementEpisode = timelineViewModel::incrementEpisode
                                    )

                                    MainTab.GRAPH -> MultiverseGraphScreen(
                                        activeEntries = state.activeEntries,
                                        onOpenWatchLog = {
                                            activeWatchLogFocusEpisode = null
                                            activeWatchLogEntry = it
                                        },
                                        onOpenInPrepPlanner = { targetId ->
                                            prepTargetOverrideId = targetId
                                            requestedPlanSection = PlanHubSection.EVENT_PREP
                                            focusedInspectorTmdbId = targetId
                                            currentTab = MainTab.PREP
                                        },
                                        onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist
                                    )

                                    MainTab.LORE -> LoreHubScreen(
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
                                        onOpenWatchLog = handleEntryTap,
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
                                            focusedInspectorTmdbId = targetId
                                            currentTab = MainTab.PREP
                                        },
                                        onNavigateToPlaylists = {
                                            prepTargetOverrideId = null
                                            requestedPlanSection = PlanHubSection.PLAYLISTS
                                            currentTab = MainTab.PREP
                                        }
                                    )

                                    MainTab.STATS -> StatsDashboardScreen(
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
                                        onOpenWatchLog = handleEntryTap,
                                        onOpenWatchLogWithEpisode = handleEntryTapWithEpisode,
                                        onVerifyStinger = timelineViewModel::verifyPostCreditsStinger,
                                        onQuickRateEntry = { entry, newRating ->
                                            val base = entry.watchState ?: UserWatchStateEntity(
                                                tmdbId = entry.catalog.tmdbId,
                                                isWatched = true,
                                                watchedDate = LocalDate.now().toString(),
                                                watchedEpisodesCount = entry.totalEpisodes.coerceAtLeast(1)
                                            )
                                            timelineViewModel.saveWatchLog(
                                                base.copy(
                                                    isWatched = true,
                                                    personalRating = newRating
                                                )
                                            )
                                        },
                                        onRecordEloMatch = timelineViewModel::recordEloFaceOffMatch,
                                        onResetEloRankings = timelineViewModel::resetProfileEloRankings,
                                        onSetStudioTierOverride = timelineViewModel::setStudioTierOverride,
                                        onClearStudioTierOverrides = timelineViewModel::clearStudioTierOverrides,
                                        onExportLetterboxdCsv = settingsViewModel::shareLetterboxdExportCsv
                                    )
                                }
                            }
                        }

                        if (useTwoPaneSplit) {
                            val liveFocusedEntry = remember(
                                focusedInspectorTmdbId,
                                activeWatchLogEntry?.catalog?.tmdbId,
                                state.activeEntries,
                                state.upNextEntry
                            ) {
                                val targetId = activeWatchLogEntry?.catalog?.tmdbId ?: focusedInspectorTmdbId
                                targetId?.let { id ->
                                    state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                                } ?: state.upNextEntry ?: state.activeEntries.firstOrNull()
                            }

                            VerticalDivider()
                            TabletContinuityInspectorPane(
                                inspectedEntry = liveFocusedEntry,
                                activeEntries = state.activeEntries,
                                watcherEngine = container.watcherEngine,
                                onSelectEntry = { focusedInspectorTmdbId = it.catalog.tmdbId },
                                onOpenFullWatchSheet = { activeWatchLogEntry = it },
                                onToggleWatched = { entry ->
                                    timelineViewModel.toggleWatched(entry.catalog.tmdbId, !entry.isWatched)
                                },
                                onIncrementEpisode = { entry ->
                                    timelineViewModel.incrementEpisode(entry.catalog.tmdbId)
                                },
                                onQuickRate = { entry, stars ->
                                    val base = entry.watchState ?: UserWatchStateEntity(
                                        tmdbId = entry.catalog.tmdbId,
                                        isWatched = true,
                                        watchedDate = LocalDate.now().toString(),
                                        watchedEpisodesCount = entry.totalEpisodes.coerceAtLeast(1)
                                    )
                                    timelineViewModel.saveWatchLog(
                                        base.copy(
                                            isWatched = true,
                                            watchedDate = base.watchedDate?.ifBlank { LocalDate.now().toString() }
                                                ?: LocalDate.now().toString(),
                                            personalRating = stars
                                        )
                                    )
                                },
                                onJumpToPrep = { targetId ->
                                    prepTargetOverrideId = targetId
                                    focusedInspectorTmdbId = targetId
                                    currentTab = MainTab.PREP
                                },
                                onOpenGraph = {
                                    currentTab = MainTab.GRAPH
                                },
                                modifier = Modifier
                                    .weight(0.43f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }

        // Wave 5 #6: Finger-Tracking Predictive-Back Overlay Layer for Settings Screen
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

    if (showOtaUpdateDialog) {
        val updateUi = settingsState.appUpdate
        val rel = updateUi.latestRelease
        AlertDialog(
            onDismissRequest = { showOtaUpdateDialog = false },
            title = {
                Text(
                    text = "In-App OTA Auto-Updater (v${BuildConfig.VERSION_NAME})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = updateUi.updateStatusMessage
                            ?: "Checks GitHub Releases and installs updates in-place with your persistent OTA signing key without touching Room watch logs.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (rel != null && rel.releaseNotes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Release ${rel.tagName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rel.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (updateUi.isDownloadingApk) {
                        LinearProgressIndicator(
                            progress = { (updateUi.downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Downloading APK... ${updateUi.downloadProgressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (rel?.watchApkDownloadUrl?.isNotBlank() == true) {
                        OutlinedButton(
                            onClick = { settingsViewModel.downloadAndBeamWatchApk() },
                            enabled = !updateUi.isDownloadingApk,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Beam Pixel Watch 4 APK (${rel.tagName})")
                        }
                    }
                }
            },
            confirmButton = {
                if (rel != null && rel.apkDownloadUrl.isNotBlank()) {
                    Button(
                        onClick = { settingsViewModel.downloadAndInstallLatestApk() },
                        enabled = !updateUi.isDownloadingApk
                    ) {
                        Icon(Icons.Default.InstallMobile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (rel.isNewer) "Install ${rel.tagName}" else "Reinstall ${rel.tagName}")
                    }
                } else {
                    Button(
                        onClick = {
                            settingsViewModel.checkForAppUpdate(
                                githubRepoDraft = settingsState.savedSettings.githubUpdateRepo,
                                silentIfNoReleaseYet = false
                            )
                        },
                        enabled = !updateUi.isCheckingRelease
                    ) {
                        Text("Check Now")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showOtaUpdateDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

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
                    com.multiverse.continuity.data.local.entity.ViewerProfileEntity(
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
            title = { Text("Switch Viewer Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Each household profile keeps an isolated Room watch log, ratings, and episode checklist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    quickProfiles.forEach { prof ->
                        val isActive = prof.profileId == settingsState.savedSettings.activeViewerProfileId
                        val watchedCount = if (isActive) {
                            state.watchedCount
                        } else {
                            com.multiverse.continuity.data.repository.WatchStateBackupManager
                                .countWatchedInProfileJson(prof.watchStatesJson)
                        }
                        Surface(
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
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
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "[${prof.avatarBadge}] ${prof.displayName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = if (isActive) "Active • $watchedCount watched" else "$watchedCount watched",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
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
                    Text("Manage Profiles")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickProfileDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    activeWatchLogEntry?.let { selected ->
        val liveEntry = state.activeEntries.firstOrNull {
            it.catalog.tmdbId == selected.catalog.tmdbId
        } ?: selected
        val isEntrySnoozed = liveEntry.catalog.tmdbId in state.snoozedTmdbIds
        val matchingSnoozeRule = state.activeSnoozeRules.firstOrNull { rule ->
            SmartQueueAndSearchEngine.isEntrySnoozed(liveEntry, listOf(rule))
        }

        val existingStubForEntry = state.ticketStubs.firstOrNull {
            it.tmdbId == liveEntry.catalog.tmdbId
        }
        val existingFourPillarForEntry = com.multiverse.continuity.domain.continuity.CriticAndRankingEngine
            .findFourPillarSubRating(
                rawJson = state.fourPillarRatingsJson,
                profileId = state.activeProfileId,
                tmdbId = liveEntry.catalog.tmdbId
            )

        WatchLogBottomSheet(
            entry = liveEntry,
            activeEntries = state.activeEntries,
            watcherEngine = container.watcherEngine,
            initialFocusEpisodeNumber = activeWatchLogFocusEpisode,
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
                activeWatchLogFocusEpisode = null
                activeWatchLogEntry = null
            },
            onSave = timelineViewModel::saveWatchLog,
            onResetPin = timelineViewModel::resetCustomPin,
            onSelectAnotherEntry = {
                activeWatchLogFocusEpisode = null
                activeWatchLogEntry = it
            },
            onMarkEverythingPriorWatched = timelineViewModel::markEverythingBeforeWatched,
            onJumpToPrepPlanner = { targetId ->
                prepTargetOverrideId = targetId
                focusedInspectorTmdbId = targetId
                currentTab = MainTab.PREP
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

    if (showVisionScannerSheet) {
        VisionScannerSheet(
            activeEntries = state.activeEntries,
            activeProfileId = state.activeProfileId,
            geminiApiKey = settingsState.savedSettings.geminiApiKey,
            geminiApiService = container.geminiApiService,
            onDismiss = { showVisionScannerSheet = false },
            onOpenContinuityCard = { target ->
                showVisionScannerSheet = false
                handleEntryTapWithEpisode(target, null)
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
            showInlineTimelineFilterAction = currentTab == MainTab.TIMELINE,
            onApplyInlineTimelineFilter = { inlineQuery ->
                showSearchBar = true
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
                    currentTab = MainTab.LORE
                } else {
                    when (hit.category) {
                        OmniSearchCategory.PROJECTS -> {
                            val target = hit.targetTmdbId?.let { id ->
                                state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                            }
                            if (target != null) {
                                handleEntryTapWithEpisode(target, null)
                            }
                        }

                        OmniSearchCategory.EPISODES -> {
                            val target = hit.targetTmdbId?.let { id ->
                                state.activeEntries.firstOrNull { it.catalog.tmdbId == id }
                            }
                            if (target != null) {
                                activeWatchLogFocusEpisode = hit.targetEpisodeNumber
                                activeWatchLogEntry = target
                            }
                        }

                        OmniSearchCategory.CODEX -> {
                            loreDeepJumpRequest = LoreDeepJumpRequest(
                                targetSubTab = LoreSectionTab.CODEX,
                                focusCodexId = hit.targetCodexId,
                                searchQuerySeed = hit.title
                            )
                            currentTab = MainTab.LORE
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
                            currentTab = MainTab.LORE
                        }

                        OmniSearchCategory.PEOPLE -> {
                            if (hit.targetActorId != null) {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.INTERCUTS,
                                    archiveSubViewName = "ACTOR_VARIANTS",
                                    searchQuerySeed = hit.title
                                )
                                currentTab = MainTab.LORE
                            } else {
                                currentTab = MainTab.STATS
                            }
                        }

                        OmniSearchCategory.WATCHER_RETCONS -> {
                            if (hit.targetRetconId != null) {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.INTERCUTS,
                                    archiveSubViewName = "CHRONOLOGY_RETCONS",
                                    focusRetconId = hit.targetRetconId
                                )
                                currentTab = MainTab.LORE
                            } else {
                                loreDeepJumpRequest = LoreDeepJumpRequest(
                                    targetSubTab = LoreSectionTab.WATCHER_AI
                                )
                                currentTab = MainTab.LORE
                            }
                        }

                        OmniSearchCategory.ALL -> Unit
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabletContinuityInspectorPane(
    inspectedEntry: TimelineEntryRelation?,
    activeEntries: List<TimelineEntryRelation>,
    watcherEngine: WatcherContinuityEngine,
    onSelectEntry: (TimelineEntryRelation) -> Unit,
    onOpenFullWatchSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (TimelineEntryRelation) -> Unit,
    onIncrementEpisode: (TimelineEntryRelation) -> Unit,
    onQuickRate: (TimelineEntryRelation, Float) -> Unit,
    onJumpToPrep: (String) -> Unit,
    onOpenGraph: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subTab by rememberSaveable { mutableStateOf(InspectorSubTab.QUICK_LOG) }
    var primerReply by remember(inspectedEntry?.catalog?.tmdbId) { mutableStateOf<WatcherReply?>(null) }
    var isLoadingPrimer by remember(inspectedEntry?.catalog?.tmdbId) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Continuity Command Pane",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (inspectedEntry != null) {
                IconButton(
                    onClick = { onOpenFullWatchSheet(inspectedEntry) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Open Full Watch Log Sheet",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InspectorSubTab.entries.forEach { mode ->
                FilterChip(
                    selected = subTab == mode,
                    onClick = { subTab = mode },
                    label = {
                        Text(mode.label, style = MaterialTheme.typography.labelSmall)
                    }
                )
            }
        }

        if (inspectedEntry == null) {
            Text(
                text = "All active Marvel Multiverse entries are watched!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // Wave 5 #6: Smooth card morph transition as you select different entries in split view
            AnimatedContent(
                targetState = inspectedEntry,
                contentKey = { it.catalog.tmdbId },
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.96f))
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "inspectorEntryCardMorph"
            ) { entry ->
                val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
                val directPrereqs = remember(entry.catalog.tmdbId, byId) {
                    entry.catalog.prerequisiteTmdbIds.mapNotNull { byId[it] }
                }
                val unlockImpact = remember(entry.catalog.tmdbId, activeEntries) {
                    ContinuityGraphAnalyzer.computeDownstreamUnlockImpact(entry.catalog.tmdbId, activeEntries)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            MultiversePosterThumbnail(
                                catalog = entry.catalog,
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(110.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = entry.catalog.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.catalog.earthId.canonicalName} • Year ${entry.catalog.inUniverseYearStart}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${entry.catalog.sagaName} • ${entry.remainingRuntimeMinutes}m left • ${ContentAdvisoryCatalog.ratingFor(entry.catalog)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (entry.isTvMultiEpisode) {
                                    val epRange = entry.catalog.episodeRangeLabel.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
                                    Text(
                                        text = "${epRange}Ep ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                } else if (entry.catalog.postCreditsCount > 0) {
                                    Text(
                                        text = "${entry.catalog.postCreditsCount} Post-Credits Stinger${if (entry.catalog.postCreditsCount == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        when (subTab) {
                            InspectorSubTab.QUICK_LOG -> {
                                Text(
                                    text = entry.catalog.placementReasoning,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Comics: ${ContentAdvisoryCatalog.comicSourceInspiration(entry.catalog)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val canStepEp = entry.isTvMultiEpisode && !entry.isWatched &&
                                        (entry.effectiveWatchedEpisodes + 1) < entry.totalEpisodes
                                    if (canStepEp) {
                                        Button(
                                            onClick = { onIncrementEpisode(entry) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PlusOne, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+1 Ep")
                                        }
                                    }
                                    Button(
                                        onClick = { onToggleWatched(entry) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (entry.isWatched) "Unmark" else "Watched")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenFullWatchSheet(entry) }
                                    ) {
                                        Text("Full Sheet")
                                    }
                                }

                                // Inline 1-tap half-star rating bar
                                val currentRating = entry.watchState?.personalRating
                                Text(
                                    text = if (currentRating != null) {
                                        "Personal Rating: ${"%.1f".format(currentRating)}★"
                                    } else {
                                        "Quick 1-Tap Rating:"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(3.0f, 3.5f, 4.0f, 4.5f, 5.0f).forEach { stars ->
                                        FilterChip(
                                            selected = currentRating == stars,
                                            onClick = { onQuickRate(entry, stars) },
                                            label = {
                                                Text("${"%.1f".format(stars)}★", style = MaterialTheme.typography.labelSmall)
                                            }
                                        )
                                    }
                                }

                                if (!entry.isTvMultiEpisode) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Theater Lock-Screen & Pixel Watch 4 Stinger Timer",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = {
                                                WearSyncBridge.startTheaterSession(
                                                    context = context,
                                                    tmdbId = entry.catalog.tmdbId,
                                                    title = entry.catalog.title,
                                                    runtimeMinutes = entry.catalog.runtimeMinutes,
                                                    postCreditsCount = entry.catalog.postCreditsCount,
                                                    trailerOffsetMinutes = 0,
                                                    scope = scope
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Start Direct", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                WearSyncBridge.startTheaterSession(
                                                    context = context,
                                                    tmdbId = entry.catalog.tmdbId,
                                                    title = entry.catalog.title,
                                                    runtimeMinutes = entry.catalog.runtimeMinutes,
                                                    postCreditsCount = entry.catalog.postCreditsCount,
                                                    trailerOffsetMinutes = 18,
                                                    scope = scope
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+18m Trailers", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            InspectorSubTab.CHAIN -> {
                                Text(
                                    text = "Direct Prerequisites (${directPrereqs.count { it.isWatched }}/${directPrereqs.size} Ready)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (directPrereqs.isEmpty()) {
                                    Text(
                                        text = "Standalone Entry Point — 0 mandatory prerequisites required.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                } else {
                                    directPrereqs.forEach { prereq ->
                                        val (edgeType, whyItConnects) = ContinuityGraphAnalyzer.classifyEdgeReason(
                                            prereq,
                                            entry
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectEntry(prereq) }
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "${if (prereq.isWatched) "✓" else "○"} ${prereq.catalog.title}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (prereq.isWatched) {
                                                        MaterialTheme.colorScheme.tertiary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                Text(
                                                    text = "${edgeType.badgeLabel}: $whyItConnects",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                if (unlockImpact.newlyUnlockedOrImmediate.isNotEmpty() ||
                                    unlockImpact.partiallyAdvanced.isNotEmpty()
                                ) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Downstream Unlocks",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    val downstreamItems = unlockImpact.newlyUnlockedOrImmediate.map { it to "Ready Next" } +
                                        unlockImpact.partiallyAdvanced
                                    downstreamItems
                                        .take(5)
                                        .forEach { (dep, statusTag) ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSelectEntry(dep) }
                                            ) {
                                                Text(
                                                    text = "→ ${dep.catalog.title} (${dep.catalog.earthId.canonicalName} • $statusTag)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (directPrereqs.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = { onJumpToPrep(entry.catalog.tmdbId) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Open Prep Plan", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onOpenGraph,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Explore in Graph", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            InspectorSubTab.PRIMER -> {
                                Text(
                                    text = "Spoiler-Shielded 60-Second Continuity Primer",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Summarizes only your watched threads leading into ${entry.catalog.title} with zero future spoilers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (isLoadingPrimer) return@FilledTonalButton
                                        isLoadingPrimer = true
                                        scope.launch {
                                            primerReply = watcherEngine.generateBeforeYouPressPlayPrimer(
                                                targetEntry = entry,
                                                activeEntries = activeEntries
                                            )
                                            isLoadingPrimer = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isLoadingPrimer) {
                                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (primerReply == null) "Generate 60s Primer" else "Refresh 60s Primer")
                                }

                                primerReply?.let { reply ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = reply.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = reply.answerMarkdown,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
