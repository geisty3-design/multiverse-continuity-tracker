package com.multiverse.continuity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.multiverse.continuity.ui.settings.SettingsScreen
import com.multiverse.continuity.ui.settings.SettingsViewModel
import com.multiverse.continuity.ui.theme.MultiverseContinuityTheme
import com.multiverse.continuity.ui.timeline.TimelineScreen
import com.multiverse.continuity.ui.timeline.TimelineViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as MultiverseApplication).container

        setContent {
            MultiverseContinuityTheme(dynamicColor = true) {
                MultiverseTrackerNavHost(container = appContainer)
            }
        }
    }
}

@Composable
private fun MultiverseTrackerNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "timeline"
    ) {
        composable("timeline") {
            val timelineViewModel: TimelineViewModel = viewModel(
                factory = TimelineViewModel.Factory(
                    repository = container.repository,
                    githubUpdateRepoProvider = { container.settingsDataStore.getSnapshot().githubUpdateRepo }
                )
            )
            TimelineScreen(
                viewModel = timelineViewModel,
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }
        composable("settings") {
            val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    appContext = appContext,
                    settingsDataStore = container.settingsDataStore,
                    repository = container.repository,
                    backupManager = container.backupManager
                )
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
