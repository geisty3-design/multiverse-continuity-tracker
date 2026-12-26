package com.multiverse.continuity.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.data.preferences.MultiverseThemePalette
import com.multiverse.continuity.data.repository.BackupRestoreMode
import com.multiverse.continuity.data.repository.WatchPartyTimeBudget
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var tmdbToken by rememberSaveable(state.savedSettings.tmdbReadAccessToken) {
        mutableStateOf(state.savedSettings.tmdbReadAccessToken)
    }
    var geminiKey by rememberSaveable(state.savedSettings.geminiApiKey) {
        mutableStateOf(state.savedSettings.geminiApiKey)
    }
    var manifestUrl by rememberSaveable(state.savedSettings.remoteManifestUrl) {
        mutableStateOf(state.savedSettings.remoteManifestUrl)
    }
    var githubRepo by rememberSaveable(state.savedSettings.githubUpdateRepo) {
        mutableStateOf(state.savedSettings.githubUpdateRepo)
    }
    var traktToken by rememberSaveable(state.savedSettings.traktAccessToken) {
        mutableStateOf(state.savedSettings.traktAccessToken)
    }

    var showTmdbToken by remember { mutableStateOf(false) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var newProfileNameDraft by remember { mutableStateOf("") }
    var partnerCodeInput by remember { mutableStateOf("") }
    var selectedRestoreMode by remember { mutableStateOf(BackupRestoreMode.ADDITIVE_MERGE) }
    var partyBudget by remember { mutableStateOf(WatchPartyTimeBudget.ANY) }
    var partySpinSeed by remember { mutableIntStateOf(0) }

    val exportSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportWatchLogs(uri)
    }

    val importSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importWatchLogs(uri)
    }

    val rollingFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) viewModel.bindRollingBackupFolder(treeUri)
    }

    val coWatchSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.comparePartnerWatchLog(uri)
    }

    val csvImportSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importExternalWatchCsv(uri)
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Themes, Profiles, Sync & Vault", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. In-App GitHub Releases Auto-Updater Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "In-App Auto-Updater",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Checks GitHub Releases for new MultiverseContinuityTracker.apk builds and installs updates directly in-place without touching your Room watch logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = githubRepo,
                        onValueChange = { githubRepo = it },
                        label = { Text("GitHub Releases Repository (owner/repo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    state.appUpdate.updateStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.appUpdate.latestRelease?.isNewer == true) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (state.appUpdate.isDownloadingApk) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = {
                                    (state.appUpdate.downloadProgressPercent / 100f).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Downloading APK... ${state.appUpdate.downloadProgressPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.checkForAppUpdate(githubRepo) },
                            enabled = !state.appUpdate.isCheckingRelease && !state.appUpdate.isDownloadingApk,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (state.appUpdate.isCheckingRelease) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Checking...")
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check Update")
                            }
                        }

                        val latest = state.appUpdate.latestRelease
                        if (latest != null && latest.apkDownloadUrl.isNotBlank()) {
                            Button(
                                onClick = { viewModel.downloadAndInstallLatestApk() },
                                enabled = !state.appUpdate.isDownloadingApk,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.InstallMobile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (latest.isNewer) "Update (${latest.tagName})"
                                    else "Reinstall ${latest.tagName}"
                                )
                            }
                        }
                    }

                    if (state.appUpdate.cachedReadyApkPath != null && !state.appUpdate.isDownloadingApk) {
                        Button(
                            onClick = { viewModel.installCachedApk() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Install Downloaded APK")
                        }
                    }

                    if (state.appUpdate.latestRelease?.watchApkDownloadUrl?.isNotBlank() == true) {
                        OutlinedButton(
                            onClick = { viewModel.downloadAndBeamWatchApk() },
                            enabled = !state.appUpdate.isDownloadingApk,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Beam Pixel Watch 4 Companion APK")
                        }
                    }
                }
            }

            // 2. Wave 10 #3 + Wave 1 #6 + Wave 8 #3: Multiverse Earth Themes, AMOLED Mode & Gestures
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Multiverse Themes, AMOLED & Gestures",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MultiverseThemePalette.entries.forEach { palette ->
                            val selected = state.savedSettings.themePalette == palette
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.setThemePreferences(
                                        palette = palette,
                                        pureAmoledBlack = state.savedSettings.pureAmoledBlack
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                label = { Text(palette.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("True #000000 AMOLED Black Mode", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Deep OLED pure-black surfaces for maximum theater dark-room comfort & battery savings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.savedSettings.pureAmoledBlack,
                            onCheckedChange = {
                                viewModel.setThemePreferences(state.savedSettings.themePalette, it)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Timeline Card Swipe Gestures", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Swipe right for +1 Ep / ✓ Watched • Swipe left to open Watch Log sheet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.savedSettings.swipeActionsEnabled,
                            onCheckedChange = { viewModel.setSwipeActionsEnabled(it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kid-Safe Family Mode (≤PG-13 / TV-14)", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Hides R and TV-MA projects (Deadpool, Logan, Punisher, Blade, Defenders) across the Timeline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.savedSettings.kidSafeFamilyMode,
                            onCheckedChange = { viewModel.setKidSafeFamilyMode(it) }
                        )
                    }
                }
            }

            // 3. Wave 4 #1: Multiple Local Viewer Profiles Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Local Household Viewer Profiles",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Active: ${state.savedSettings.activeViewerProfileName} • Each profile stores an isolated Room watch log.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val allProfiles = remember(state.viewerProfiles, state.savedSettings.activeViewerProfileId, state.savedSettings.activeViewerProfileName) {
                        val hasDefault = state.viewerProfiles.any { it.profileId == "default" }
                        val list = state.viewerProfiles.toMutableList()
                        if (!hasDefault) {
                            list.add(
                                0,
                                com.multiverse.continuity.data.local.entity.ViewerProfileEntity(
                                    profileId = "default",
                                    displayName = if (state.savedSettings.activeViewerProfileId == "default") {
                                        state.savedSettings.activeViewerProfileName
                                    } else {
                                        "Primary Canon"
                                    }
                                )
                            )
                        }
                        list
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allProfiles.forEach { profile ->
                            val isActive = profile.profileId == state.savedSettings.activeViewerProfileId
                            FilterChip(
                                selected = isActive,
                                onClick = {
                                    if (!isActive) {
                                        viewModel.switchOrCreateProfile(profile.profileId, profile.displayName, profile.avatarBadge)
                                    }
                                },
                                leadingIcon = if (isActive) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                trailingIcon = if (!isActive && profile.profileId != "default") {
                                    {
                                        IconButton(
                                            onClick = { viewModel.deleteProfile(profile.profileId) },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete ${profile.displayName}", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                } else null,
                                label = { Text(profile.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newProfileNameDraft,
                            onValueChange = { newProfileNameDraft = it },
                            label = { Text("Create new profile (e.g. Partner Rewatch, Kids)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newProfileNameDraft.trim()
                                if (clean.isNotEmpty()) {
                                    val slug = "profile_${System.currentTimeMillis()}"
                                    viewModel.switchOrCreateProfile(slug, clean)
                                    newProfileNameDraft = ""
                                }
                            },
                            enabled = newProfileNameDraft.isNotBlank()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Switch")
                        }
                    }
                }
            }

            // 4. API & Trakt Configuration Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Auto-Discovery, Gemini AI & Trakt Keys",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = tmdbToken,
                        onValueChange = { tmdbToken = it },
                        label = { Text("TMDB v3 Read Access Token (Bearer)") },
                        placeholder = { Text("eyJhbGciOiJIUzI1NiJ9...") },
                        singleLine = true,
                        visualTransformation = if (showTmdbToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showTmdbToken = !showTmdbToken }) {
                                Icon(
                                    imageVector = if (showTmdbToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle TMDB Token Visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Gemini API Key (Optional • Auto-Placement & Watcher AI)") },
                        placeholder = { Text("AIzaSy... (falls back to offline heuristic if blank)") },
                        singleLine = true,
                        visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                Icon(
                                    imageVector = if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle Gemini Key Visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = manifestUrl,
                        onValueChange = { manifestUrl = it },
                        label = { Text("Remote Manifest Override URL (Optional GitHub Raw JSON)") },
                        placeholder = { Text("https://raw.githubusercontent.com/.../manifest.json") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = traktToken,
                        onValueChange = { traktToken = it },
                        label = { Text("Trakt.tv OAuth Bearer Token (Optional Scrobble Sync)") },
                        placeholder = { Text("Paste Trakt access token to push watched Marvel films...") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (traktToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.syncToTraktNow(traktToken) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Push to Trakt.tv")
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.saveSettings(
                                    tmdbToken = tmdbToken,
                                    geminiKey = geminiKey,
                                    manifestUrl = manifestUrl,
                                    githubRepo = githubRepo,
                                    traktToken = traktToken
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Keys")
                        }
                    }
                }
            }

            // 5. WorkManager & Manual Sync Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Self-Updating Catalog Sync Pipeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Last Sync: ${formatEpochTimestamp(state.savedSettings.lastSyncEpochMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Status: ${state.savedSettings.lastSyncSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            viewModel.triggerSyncNow(
                                tmdbTokenDraft = tmdbToken,
                                geminiKeyDraft = geminiKey,
                                manifestUrlDraft = manifestUrl,
                                githubRepoDraft = githubRepo
                            )
                        },
                        enabled = !state.isSyncRunning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isSyncRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Syncing TMDB & Resolving Placements...")
                        } else {
                            Icon(Icons.Default.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Now")
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Premiere Countdown Alerts",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Daily WorkManager check notifying 7 days out and on Premiere Day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.savedSettings.premiereAlertsEnabled,
                            onCheckedChange = { viewModel.setPremiereAlertsEnabled(it) }
                        )
                    }
                }
            }

            // 6. Wave 4 #2, #3, #4, #5: Cloud Vault, Rolling Auto-Backup & Pre-Restore Diff Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Cloud Vault, Rolling Auto-Backups & Safe Restore",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Weekly rolling backups automatically retain your last 5 snapshots and can sync directly into an authorized Google Drive / SAF folder. Restoring always shows a Pre-Restore Diff Preview first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FilledTonalButton(
                        onClick = { viewModel.shareCloudVaultBackup() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("1-Tap Cloud Vault (Save to Google Drive / Share)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rollingFolderLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (state.savedSettings.autoRollingBackupFolderUri.isNotBlank()) "Change Auto-Folder"
                                else "Set Auto-Sync Folder"
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.runRollingBackupNow() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Snapshot Now")
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                exportSafLauncher.launch("multiverse_watch_state_${LocalDate.now()}.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }

                        OutlinedButton(
                            onClick = {
                                importSafLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore (Preview Diff)")
                        }
                    }
                }
            }

            // 7. Letterboxd / Trakt / IMDb CSV Importer & Spreadsheet / Markdown Exporter
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Letterboxd / Trakt CSV & Report Export",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    FilledTonalButton(
                        onClick = {
                            csvImportSafLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Letterboxd / Trakt / IMDb CSV")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.shareCsvWatchReport() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            onClick = { viewModel.shareMarkdownWatchReport() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Markdown")
                        }
                    }
                }
            }

            // 8. Wave 8 #1 & #2: Living-Room Compact / Visual Pairing Matrix Co-Watch Matcher & Watch-Party Picker
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Living-Room Co-Watch Pairing & Party Picker",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Pair instantaneously with a friend or family member using a compact MCT1 pairing code (zero file transfers!) or compare a Cloud Vault JSON file, then spin Tonight's Watch-Party Picker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.generateMyCoWatchCode() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("My Pairing Code")
                        }
                        OutlinedButton(
                            onClick = {
                                coWatchSafLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compare JSON")
                        }
                    }

                    state.myCoWatchPairingCode?.let { myCode ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PairingMatrixBadgeCanvas(code = myCode)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Your Co-Watch Pairing Code",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = myCode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Multiverse Co-Watch Code", myCode))
                                            },
                                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Copy") }
                                        )
                                        AssistChip(
                                            onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, myCode)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Share Co-Watch Code"))
                                            },
                                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Send") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = partnerCodeInput,
                            onValueChange = { partnerCodeInput = it },
                            label = { Text("Paste Partner MCT1:... Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.comparePartnerPairingCode(partnerCodeInput) },
                            enabled = partnerCodeInput.isNotBlank()
                        ) {
                            Text("Match")
                        }
                    }

                    state.coWatchReport?.let { report ->
                        val pickedTonight = remember(report.upNextTogetherQueue, partyBudget, partySpinSeed) {
                            WatchStateBackupManager.pickWatchPartyCandidate(
                                togetherQueue = report.upNextTogetherQueue,
                                budget = partyBudget,
                                seedOffset = partySpinSeed
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${report.compatibilityPercent}% Continuity Overlap",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Both: ${report.bothWatchedCount} • Only You: ${report.onlyYouWatchedCount} • Only Partner: ${report.onlyPartnerWatchedCount} • Unwatched Together: ${report.neitherWatchedCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { viewModel.clearCoWatchReport() }) {
                                        Text("Clear")
                                    }
                                }

                                // Wave 8 #2: Tonight's Watch-Party Picker Filter & Spin
                                if (report.upNextTogetherQueue.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Tonight's Watch-Party Picker",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        WatchPartyTimeBudget.entries.forEach { b ->
                                            FilterChip(
                                                selected = partyBudget == b,
                                                onClick = {
                                                    partyBudget = b
                                                    partySpinSeed = 0
                                                },
                                                label = { Text(b.label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        AssistChip(
                                            onClick = { partySpinSeed += 1 },
                                            leadingIcon = { Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                            label = { Text("Spin Next", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }

                                    pickedTonight?.let { winner ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "🍿 Tonight's Winner: ${winner.catalog.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "${winner.catalog.earthId.canonicalName} • ${winner.catalog.runtimeMinutes}m • ${winner.catalog.sagaName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }

                                    report.upNextTogetherQueue.take(5).forEachIndexed { idx, item ->
                                        val epSuffix = item.catalog.episodeRangeLabel
                                            .takeIf { it.isNotBlank() }
                                            ?.let { " ($it)" }
                                            .orEmpty()
                                        Text(
                                            text = "${idx + 1}. ${item.catalog.title}$epSuffix • ${item.catalog.earthId.canonicalName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (report.partnerCatchUpForDoomsday.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Avengers: Doomsday Joint Catch-Up (${report.partnerCatchUpForDoomsday.size} left)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    report.partnerCatchUpForDoomsday.take(5).forEach { item ->
                                        val whoNeeds = if (!item.isWatched) "Wait for Watch-Party" else "Partner Needs Catch-Up"
                                        Text(
                                            text = "• ${item.catalog.title} ($whoNeeds)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Wave 4 #3 & #4: Pre-Restore Diff Preview & Merge vs. Exact Mirror Dialog
    state.pendingRestoreDiff?.let { diff ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingRestore() },
            title = {
                Text("Pre-Restore Backup Diff Preview", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• Incoming watch records: ${diff.incomingTotal}\n" +
                            "• +${diff.newlyWatchedAdditions} newly watched titles to add\n" +
                            "• ${diff.ratingChangesCount} personal rating updates\n" +
                            "• ${diff.preservedLocalNotesCount} local-only continuity notes",
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider()
                    Text(
                        text = "Choose Restore Mode:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    BackupRestoreMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedRestoreMode == mode,
                            onClick = { selectedRestoreMode = mode },
                            label = { Text(mode.displayName, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (selectedRestoreMode == BackupRestoreMode.EXACT_MIRROR && diff.wouldRemoveInMirrorCount > 0) {
                        Text(
                            text = "Note: Exact Mirror will unmark ${diff.wouldRemoveInMirrorCount} locally watched entries not marked watched in this backup file.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmRestoreWatchLogs(selectedRestoreMode) }) {
                    Text("Confirm Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelPendingRestore() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PairingMatrixBadgeCanvas(code: String) {
    Canvas(
        modifier = Modifier
            .size(74.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(6.dp)
    ) {
        val grid = 13
        val cell = size.width / grid
        fun drawFinder(startCol: Int, startRow: Int) {
            for (r in 0..3) {
                for (c in 0..3) {
                    val border = r == 0 || r == 3 || c == 0 || c == 3 || (r in 1..2 && c in 1..2)
                    if (border) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset((startCol + c) * cell, (startRow + r) * cell),
                            size = Size(cell * 0.92f, cell * 0.92f)
                        )
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(grid - 4, 0)
        drawFinder(0, grid - 4)

        val bytes = code.encodeToByteArray()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inCorner = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                if (!inCorner) {
                    val bitIdx = (r * grid + c) % (bytes.size * 8).coerceAtLeast(1)
                    val b = bytes.getOrElse(bitIdx / 8) { 0 }.toInt()
                    val on = ((b shr (bitIdx % 8)) and 1) == 1
                    if (on) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.88f, cell * 0.88f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatEpochTimestamp(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Never (using bundled seed catalog)"
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a")
        .withZone(ZoneId.systemDefault())
    return formatter.format(Instant.ofEpochMilli(epochMs))
}
