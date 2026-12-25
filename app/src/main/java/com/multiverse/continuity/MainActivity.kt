package com.multiverse.continuity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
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
            MultiverseContinuityTheme(dynamicColor = true) {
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
    val customWatchlists by timelineViewModel.customWatchlists.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.TIMELINE) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var prepTargetOverrideId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWatchLogEntry by remember { mutableStateOf<TimelineEntryRelation?>(null) }

    LaunchedEffect(shortcutTab) {
        if (!shortcutTab.isNullOrBlank()) {
            MainTab.entries.firstOrNull { it.name.equals(shortcutTab, ignoreCase = true) }?.let {
                showSettingsScreen = false
                currentTab = it
            }
            onConsumeShortcutTab()
        }
    }

    if (showSettingsScreen) {
        SettingsScreen(
            viewModel = settingsViewModel,
            onNavigateBack = { showSettingsScreen = false }
        )
    } else {
        Scaffold(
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
                                text = "${state.watchedCount} / ${state.totalCatalogCount} watched" +
                                    if (state.unconfirmedAutoPlacedCount > 0) {
                                        " • ${state.unconfirmedAutoPlacedCount} new auto-placed"
                                    } else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        if (currentTab == MainTab.TIMELINE) {
                            IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(Icons.Default.Search, contentDescription = "Search Timeline")
                            }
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

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentTab) {
                        MainTab.TIMELINE -> TimelineScreen(
                            state = state,
                            showSearchBar = showSearchBar,
                            onSelectViewMode = timelineViewModel::setViewMode,
                            onSelectFilterMode = timelineViewModel::setFilterMode,
                            onSearchQueryChange = timelineViewModel::setSearchQuery,
                            onToggleExpandedLegacyLayer = { enabled ->
                                timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
                            },
                            onPullToRefresh = timelineViewModel::pullToRefresh,
                            onDismissBanner = timelineViewModel::dismissBanner,
                            onNavigateToSettings = { showSettingsScreen = true },
                            onOpenWatchLog = { activeWatchLogEntry = it },
                            onToggleWatched = timelineViewModel::toggleWatched,
                            onIncrementEpisode = timelineViewModel::incrementEpisode,
                            onConfirmAutoPlacement = timelineViewModel::confirmAutoPlacement,
                            onCommitReorder = timelineViewModel::commitReorder
                        )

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
                            }
                        )

                        MainTab.LORE -> LoreHubScreen(
                            activeEntries = state.activeEntries,
                            customWatchlists = customWatchlists,
                            watcherEngine = container.watcherEngine,
                            onOpenWatchLog = { activeWatchLogEntry = it },
                            onToggleWatched = timelineViewModel::toggleWatched,
                            onSaveCustomWatchlist = timelineViewModel::saveCustomWatchlist,
                            onDeleteCustomWatchlist = timelineViewModel::deleteCustomWatchlist,
                            onJumpToPrepPlanner = { targetId ->
                                prepTargetOverrideId = targetId
                                currentTab = MainTab.PREP
                            }
                        )

                        MainTab.STATS -> StatsDashboardScreen(
                            activeEntries = state.activeEntries,
                            includeExpandedLegacyLayer = state.includeExpandedLegacyLayer,
                            onToggleExpandedLegacyLayer = { enabled ->
                                timelineViewModel.setIncludeExpandedLegacyLayer(enabled)
                                MultiverseUpNextWidgetProvider.refreshAllWidgets(appContext)
                            }
                        )
                    }
                }
            }
        }
    }

    activeWatchLogEntry?.let { selected ->
        val liveEntry = state.activeEntries.firstOrNull {
            it.catalog.tmdbId == selected.catalog.tmdbId
        } ?: selected

        WatchLogBottomSheet(
            entry = liveEntry,
            onDismiss = { activeWatchLogEntry = null },
            onSave = timelineViewModel::saveWatchLog,
            onResetPin = timelineViewModel::resetCustomPin,
            onJumpToPrepPlanner = { targetId ->
                prepTargetOverrideId = targetId
                currentTab = MainTab.PREP
            },
            loadStreamingProviders = timelineViewModel::loadStreamingProviders
        )
    }
}
