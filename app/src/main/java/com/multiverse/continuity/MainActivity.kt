package com.multiverse.continuity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.graph.MultiverseGraphScreen
import com.multiverse.continuity.ui.lore.LoreHubScreen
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

private enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    TIMELINE("Timeline", Icons.Default.ViewTimeline),
    PREP("Prep", Icons.Default.PlaylistAddCheck),
    GRAPH("Graph", Icons.Default.Hub),
    LORE("Watcher", Icons.Default.AutoAwesome),
    STATS("Stats", Icons.Default.Insights)
}

class MainActivity : ComponentActivity() {

    private var requestedShortcutTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedShortcutTab = intent?.getStringExtra("shortcut_tab")

        val appContainer = (application as MultiverseApplication).container

        setContent {
            val liveSettings by appContainer.settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(
                    initialValue = com.multiverse.continuity.data.preferences.AppSettingsSnapshot()
                )
            MultiverseContinuityTheme(
                dynamicColor = true,
                palette = liveSettings.themePalette,
                pureAmoledBlack = liveSettings.pureAmoledBlack
            ) {
                MultiverseAppShell(
                    container = appContainer,
                    shortcutTab = requestedShortcutTab,
                    onConsumeShortcutTab = { requestedShortcutTab = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestedShortcutTab = intent.getStringExtra("shortcut_tab")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiverseAppShell(
    container: AppContainer,
    shortcutTab: String?,
    onConsumeShortcutTab: () -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val isExpandedWindow = LocalConfiguration.current.screenWidthDp >= 720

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
    var showOtaUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickProfileDialog by rememberSaveable { mutableStateOf(false) }
    var prepTargetOverrideId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWatchLogEntry by remember { mutableStateOf<TimelineEntryRelation?>(null) }
    var activeHandoffTarget by remember { mutableStateOf<TimelineEntryRelation?>(null) }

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

    LaunchedEffect(shortcutTab) {
        if (!shortcutTab.isNullOrBlank()) {
            MainTab.entries.firstOrNull { it.name.equals(shortcutTab, ignoreCase = true) }?.let {
                showSettingsScreen = false
                currentTab = it
            }
            onConsumeShortcutTab()
        }
    }

    val latestRelease = settingsState.appUpdate.latestRelease
    val updateAvailable = latestRelease?.isNewer == true && latestRelease.apkDownloadUrl.isNotBlank()

    if (showSettingsScreen) {
        SettingsScreen(
            viewModel = settingsViewModel,
            onNavigateBack = { showSettingsScreen = false }
        )
    } else {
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
                        if (currentTab == MainTab.TIMELINE) {
                            IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(Icons.Default.Search, contentDescription = "Search Timeline")
                            }
                        }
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
                                contentDescription = "App Updates",
                                tint = if (updateAvailable) Color(0xFFFFB951) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { timelineViewModel.pullToRefresh() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Now")
                        }
                        IconButton(onClick = { showSettingsScreen = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings & Updates")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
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
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
                                        activeWatchLogEntry = handoffTarget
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
                                        text = "${session.title} • Ends ~${session.formattedFinishClock()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = session.spoilerFreeSeatGuidance,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    timelineViewModel.toggleWatched(session.tmdbId, true)
                                    WearSyncBridge.clearTheaterSession(appContext, coroutineScope)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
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

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentTab) {
                        MainTab.TIMELINE -> {
                            val timelineComposable: @Composable () -> Unit = {
                                TimelineScreen(
                                    state = state,
                                    showSearchBar = showSearchBar,
                                    onSelectViewMode = timelineViewModel::setViewMode,
                                    onSelectFilterMode = timelineViewModel::setFilterMode,
                                    onToggleSectionedByOrganization = timelineViewModel::setSectionedByOrganization,
                                    onSelectOrganization = timelineViewModel::setSelectedOrganization,
                                    onSelectEra = timelineViewModel::setSelectedEra,
                                    onSearchQueryChange = timelineViewModel::setSearchQuery,
                                    onToggleExpandedLegacyLayer = { enabled ->
                                        timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                        MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
                                    },
                                    onToggleKidSafeFamilyMode = timelineViewModel::setKidSafeFamilyMode,
                                    onPersistExpandedOrganizations = timelineViewModel::persistExpandedOrganizations,
                                    onBatchMarkWatched = timelineViewModel::batchMarkEntriesWatched,
                                    onCreateCustomEntry = timelineViewModel::createCustomCatalogEntry,
                                    onPullToRefresh = timelineViewModel::pullToRefresh,
                                    onDismissBanner = timelineViewModel::dismissBanner,
                                    onOpenWatchLog = { activeWatchLogEntry = it },
                                    onToggleWatched = timelineViewModel::toggleWatched,
                                    onIncrementEpisode = timelineViewModel::incrementEpisode,
                                    onConfirmAutoPlacement = timelineViewModel::confirmAutoPlacement,
                                    onCommitReorder = timelineViewModel::commitReorder
                                )
                            }

                            // Wave 5 #7: Adaptive Two-Pane Layout for Foldables (Pixel Fold) & Tablets
                            if (isExpandedWindow) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.58f)
                                            .fillMaxHeight()
                                    ) {
                                        timelineComposable()
                                    }
                                    VerticalDivider()
                                    TabletContinuityInspectorPane(
                                        inspectedEntry = activeWatchLogEntry ?: state.upNextEntry,
                                        activeEntries = state.activeEntries,
                                        onOpenFullWatchSheet = { activeWatchLogEntry = it },
                                        onToggleWatched = { entry ->
                                            timelineViewModel.toggleWatched(entry.catalog.tmdbId, !entry.isWatched)
                                        },
                                        onJumpToPrep = { targetId ->
                                            prepTargetOverrideId = targetId
                                            currentTab = MainTab.PREP
                                        },
                                        modifier = Modifier
                                            .weight(0.42f)
                                            .fillMaxHeight()
                                    )
                                }
                            } else {
                                timelineComposable()
                            }
                        }

                        MainTab.PREP -> PrepPlannerScreen(
                            activeEntries = state.activeEntries,
                            initialTargetTmdbId = prepTargetOverrideId,
                            onSelectEntryForSheet = { activeWatchLogEntry = it },
                            onToggleWatched = timelineViewModel::toggleWatched,
                            onIncrementEpisode = timelineViewModel::incrementEpisode
                        )

                        MainTab.GRAPH -> MultiverseGraphScreen(
                            activeEntries = state.activeEntries,
                            onOpenWatchLog = { activeWatchLogEntry = it },
                            onOpenInPrepPlanner = { targetId ->
                                prepTargetOverrideId = targetId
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
                            onOpenWatchLog = { activeWatchLogEntry = it },
                            onToggleWatched = timelineViewModel::toggleWatched,
                            onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist,
                            onDeleteCustomWatchlist = timelineViewModel::deleteCustomWatchlist,
                            onSaveWatcherThread = timelineViewModel::saveWatcherThread,
                            onDeleteWatcherThread = timelineViewModel::deleteWatcherThread,
                            onRecordQuizProgress = timelineViewModel::recordQuizProgress,
                            onJumpToPrepPlanner = { targetId ->
                                prepTargetOverrideId = targetId
                                currentTab = MainTab.PREP
                            }
                        )

                        MainTab.STATS -> StatsDashboardScreen(
                            activeEntries = state.activeEntries,
                            includeExpandedLegacyLayer = state.includeExpandedLegacyLayer,
                            syncChangelogs = syncChangelogs,
                            onToggleExpandedLegacyLayer = { enabled ->
                                timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
                            },
                            onQuickRateEntry = { entry, newRating ->
                                val base = entry.watchState ?: com.multiverse.continuity.data.local.entity.UserWatchStateEntity(
                                    tmdbId = entry.catalog.tmdbId,
                                    isWatched = true,
                                    watchedDate = java.time.LocalDate.now().toString(),
                                    watchedEpisodesCount = entry.totalEpisodes.coerceAtLeast(1)
                                )
                                timelineViewModel.saveWatchLog(
                                    base.copy(
                                        isWatched = true,
                                        personalRating = newRating
                                    )
                                )
                            }
                        )
                    }
                }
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

        WatchLogBottomSheet(
            entry = liveEntry,
            activeEntries = state.activeEntries,
            watcherEngine = container.watcherEngine,
            onDismiss = { activeWatchLogEntry = null },
            onSave = timelineViewModel::saveWatchLog,
            onResetPin = timelineViewModel::resetCustomPin,
            onSelectAnotherEntry = { activeWatchLogEntry = it },
            onMarkEverythingPriorWatched = timelineViewModel::markEverythingBeforeWatched,
            onJumpToPrepPlanner = { targetId ->
                prepTargetOverrideId = targetId
                currentTab = MainTab.PREP
            },
            loadStreamingProviders = timelineViewModel::loadStreamingProviders,
            loadBlockEpisodes = timelineViewModel::loadBlockEpisodes
        )
    }
}

@Composable
private fun TabletContinuityInspectorPane(
    inspectedEntry: TimelineEntryRelation?,
    activeEntries: List<TimelineEntryRelation>,
    onOpenFullWatchSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (TimelineEntryRelation) -> Unit,
    onJumpToPrep: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Continuity Inspector",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (inspectedEntry == null) {
            Text(
                text = "All active Marvel Multiverse entries are watched!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val unlocks = remember(inspectedEntry.catalog.tmdbId, activeEntries) {
                activeEntries.filter { inspectedEntry.catalog.tmdbId in it.catalog.prerequisiteTmdbIds }
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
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
                            catalog = inspectedEntry.catalog,
                            modifier = Modifier
                                .width(72.dp)
                                .height(106.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = inspectedEntry.catalog.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${inspectedEntry.catalog.earthId.canonicalName} • Year ${inspectedEntry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${inspectedEntry.catalog.sagaName} • ${inspectedEntry.catalog.runtimeMinutes}m • ${ContentAdvisoryCatalog.ratingFor(inspectedEntry.catalog)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = inspectedEntry.catalog.placementReasoning,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Comics: ${ContentAdvisoryCatalog.comicSourceInspiration(inspectedEntry.catalog)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (unlocks.isNotEmpty()) {
                        Text(
                            text = "Unlocks Next: ${unlocks.joinToString(", ") { it.catalog.title }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onToggleWatched(inspectedEntry) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (inspectedEntry.isWatched) "Unmark" else "Mark Watched")
                        }
                        OutlinedButton(
                            onClick = { onOpenFullWatchSheet(inspectedEntry) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit Watch Log")
                        }
                    }
                    if (inspectedEntry.catalog.prerequisiteTmdbIds.isNotEmpty()) {
                        TextButton(
                            onClick = { onJumpToPrep(inspectedEntry.catalog.tmdbId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Prerequisite Prep Checklist →")
                        }
                    }
                }
            }
        }
    }
}
