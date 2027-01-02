package com.multiverse.continuity.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import com.multiverse.continuity.data.preferences.MultiverseThemePalette
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.data.repository.BackupRestoreMode
import com.multiverse.continuity.data.repository.ProfileAvatarCrest
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class SettingsCategoryTab(val label: String) {
    PROFILES_LOOK("Profiles & Look"),
    BACKUPS_SYNC("Backups & Sync"),
    APIS_TRAKT("APIs & Trakt"),
    UPDATES("Updates")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeCategory by rememberSaveable { mutableStateOf(SettingsCategoryTab.PROFILES_LOOK) }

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
    var gistToken by rememberSaveable(state.savedSettings.githubGistToken) {
        mutableStateOf(state.savedSettings.githubGistToken)
    }
    var gistId by rememberSaveable(state.savedSettings.githubGistId) {
        mutableStateOf(state.savedSettings.githubGistId)
    }
    var vaultPassphrase by rememberSaveable(state.savedSettings.vaultEncryptionPassphrase) {
        mutableStateOf(state.savedSettings.vaultEncryptionPassphrase)
    }

    var showTmdbToken by remember { mutableStateOf(false) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGistToken by remember { mutableStateOf(false) }
    var showVaultPassphrase by remember { mutableStateOf(false) }
    var incomingEncryptedDeltaDraft by remember { mutableStateOf("") }
    var newProfileNameDraft by remember { mutableStateOf("") }
    var newProfileCrest by remember { mutableStateOf(ProfileAvatarCrest.EARTH_616) }
    var cloneCurrentForNewProfile by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ViewerProfileEntity?>(null) }
    var expandRollingVaultList by remember { mutableStateOf(false) }
    var selectedRestoreMode by remember { mutableStateOf(BackupRestoreMode.ADDITIVE_MERGE) }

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

    val csvImportSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importExternalWatchCsv(uri)
    }

    val masterVaultExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.exportMasterVaultArchive(uri, vaultPassphrase)
    }

    val masterVaultImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importMasterVaultArchive(uri, vaultPassphrase)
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
                title = { Text("Settings & Vault", fontWeight = FontWeight.Bold) },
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
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                val tabs = SettingsCategoryTab.entries
                tabs.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        selected = activeCategory == tab,
                        onClick = { activeCategory = tab },
                        icon = {},
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (activeCategory) {
                    SettingsCategoryTab.PROFILES_LOOK -> {
                        // 1. Household Viewer Profiles Card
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
                                            text = "Household Viewer Profiles",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Active: [${state.savedSettings.activeViewerProfileBadge}] ${state.savedSettings.activeViewerProfileName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                val allProfiles = remember(
                                    state.viewerProfiles,
                                    state.savedSettings.activeViewerProfileId,
                                    state.savedSettings.activeViewerProfileName,
                                    state.savedSettings.activeViewerProfileBadge
                                ) {
                                    val hasDefault = state.viewerProfiles.any { it.profileId == "default" }
                                    val list = state.viewerProfiles.toMutableList()
                                    if (!hasDefault) {
                                        list.add(
                                            0,
                                            ViewerProfileEntity(
                                                profileId = "default",
                                                displayName = if (state.savedSettings.activeViewerProfileId == "default") {
                                                    state.savedSettings.activeViewerProfileName
                                                } else {
                                                    "Primary Canon"
                                                },
                                                avatarBadge = if (state.savedSettings.activeViewerProfileId == "default") {
                                                    state.savedSettings.activeViewerProfileBadge
                                                } else {
                                                    "616"
                                                }
                                            )
                                        )
                                    }
                                    list
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    allProfiles.forEach { profile ->
                                        val isActive = profile.profileId == state.savedSettings.activeViewerProfileId
                                        val watchedCount = remember(profile.watchStatesJson) {
                                            WatchStateBackupManager.countWatchedInProfileJson(profile.watchStatesJson)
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
                                                        viewModel.switchOrCreateProfile(
                                                            profileId = profile.profileId,
                                                            displayName = profile.displayName,
                                                            badge = profile.avatarBadge
                                                        )
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "[${profile.avatarBadge}] ${profile.displayName}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (isActive) {
                                                            "Active Household Profile"
                                                        } else {
                                                            "$watchedCount watched blocks • Tap to switch"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isActive) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { editingProfile = profile },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Edit,
                                                            contentDescription = "Rename ${profile.displayName}",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    if (!isActive && profile.profileId != "default") {
                                                        IconButton(
                                                            onClick = { viewModel.deleteProfile(profile.profileId) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Delete,
                                                                contentDescription = "Delete ${profile.displayName}",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Text(
                                    text = "Add Profile (Choose Marvel Crest):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ProfileAvatarCrest.entries.forEach { crest ->
                                        FilterChip(
                                            selected = newProfileCrest == crest,
                                            onClick = { newProfileCrest = crest },
                                            label = {
                                                Text(
                                                    text = "[${crest.code}] ${crest.label}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { cloneCurrentForNewProfile = !cloneCurrentForNewProfile }
                                ) {
                                    Checkbox(
                                        checked = cloneCurrentForNewProfile,
                                        onCheckedChange = { cloneCurrentForNewProfile = it }
                                    )
                                    Text(
                                        text = "Clone current profile's watched history (Fork for Rewatch)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newProfileNameDraft,
                                        onValueChange = { newProfileNameDraft = it },
                                        label = { Text("Profile name (e.g. Partner, Kids)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val clean = newProfileNameDraft.trim()
                                            if (clean.isNotEmpty()) {
                                                val slug = "profile_${System.currentTimeMillis()}"
                                                viewModel.switchOrCreateProfile(
                                                    profileId = slug,
                                                    displayName = clean,
                                                    badge = newProfileCrest.code,
                                                    cloneCurrentWatchState = cloneCurrentForNewProfile
                                                )
                                                newProfileNameDraft = ""
                                                cloneCurrentForNewProfile = false
                                            }
                                        },
                                        enabled = newProfileNameDraft.isNotBlank()
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Create")
                                    }
                                }
                            }
                        }

                        // 2. Multiverse Themes, AMOLED & Interaction Preferences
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
                                        text = "Themes, AMOLED & Preferences",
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
                                            leadingIcon = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = androidx.compose.ui.graphics.Color(palette.previewPrimaryHex),
                                                        modifier = Modifier.size(10.dp)
                                                    ) {}
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = androidx.compose.ui.graphics.Color(palette.previewSecondaryHex),
                                                        modifier = Modifier.size(8.dp)
                                                    ) {}
                                                }
                                            },
                                            label = { Text(palette.displayName, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("True #000000 AMOLED Black", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Pure-black OLED surfaces for dark-theater comfort and battery savings.",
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
                                        Text("120Hz AGSL Cosmic / TVA Loom Shaders", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Subtle GPU RuntimeShader aurora on hero cards (auto-pauses on Battery Saver, Reduced Motion & #000000 AMOLED).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.savedSettings.agslCosmicShadersEnabled,
                                        onCheckedChange = {
                                            viewModel.setAgslCosmicShadersEnabled(it)
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("High-Contrast Accessibility (WCAG AAA)", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Maximizes text contrast (#FFFFFF) and card borders for low-vision & 200% font scale.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.savedSettings.highContrastAccessibility,
                                        onCheckedChange = {
                                            viewModel.setHighContrastAccessibility(it)
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Timeline Swipe Gestures", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Swipe right for +1 Ep / ✓ Watched • Swipe left for Watch Log sheet.",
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
                                        Text("Kid-Safe Family Mode (≤PG-13)", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Hides R and TV-MA projects (Deadpool, Logan, Punisher, Blade) across the Timeline.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.savedSettings.kidSafeFamilyMode,
                                        onCheckedChange = { viewModel.setKidSafeFamilyMode(it) }
                                    )
                                }

                                HorizontalDivider()

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.savedSettings.spoilerShieldLevel == SpoilerShieldLevel.REWATCHER_OPEN) {
                                                Icons.Default.Visibility
                                            } else {
                                                Icons.Default.VisibilityOff
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Global Spoiler Shield Policy",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        val shieldOptions = SpoilerShieldLevel.entries
                                        shieldOptions.forEachIndexed { idx, level ->
                                            SegmentedButton(
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = shieldOptions.size
                                                ),
                                                selected = state.savedSettings.spoilerShieldLevel == level,
                                                onClick = { viewModel.setSpoilerShieldLevel(level) },
                                                icon = {},
                                                label = {
                                                    Text(
                                                        text = level.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Text(
                                        text = state.savedSettings.spoilerShieldLevel.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 3. Series II Wave 3 #6: Granular Notification Channels & Quiet-Hours Digest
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
                                    text = "Notifications, Alerts & Quiet Hours",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Premiere & Weekly Drop Alerts", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Notifies 14d, 7d, 3d & Premiere Day with readiness %, plus weekly Disney+ episode drops.",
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

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("TMDB Date-Shift & Discovery Bulletins", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Alerts when background TMDB sync detects a Marvel premiere date shift or newly announced project.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = state.savedSettings.tmdbDateShiftAlertsEnabled,
                                        onCheckedChange = { viewModel.setTmdbDateShiftAlertsEnabled(it) }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Weekly Marathon Night Reminders", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Posts your active Up Next Marvel screening reminder on your preferred movie night.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = state.savedSettings.weeklyMarathonRemindersEnabled,
                                        onCheckedChange = {
                                            viewModel.setWeeklyMarathonReminders(
                                                enabled = it,
                                                preferredDayName = state.savedSettings.preferredMarathonDayName
                                            )
                                        }
                                    )
                                }

                                if (state.savedSettings.weeklyMarathonRemindersEnabled) {
                                    val dayChoices = listOf(
                                        "MONDAY" to "Mon",
                                        "TUESDAY" to "Tue",
                                        "WEDNESDAY" to "Wed",
                                        "THURSDAY" to "Thu",
                                        "FRIDAY" to "Fri",
                                        "SATURDAY" to "Sat",
                                        "SUNDAY" to "Sun"
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        dayChoices.forEach { (fullDay, shortLabel) ->
                                            FilterChip(
                                                selected = state.savedSettings.preferredMarathonDayName.equals(fullDay, ignoreCase = true),
                                                onClick = {
                                                    viewModel.setWeeklyMarathonReminders(
                                                        enabled = true,
                                                        preferredDayName = fullDay
                                                    )
                                                },
                                                label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Pixel Watch 4 Theater Stinger Haptics", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Silent wrist pulse count 2 minutes before credits roll during an active Theater Timer.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = state.savedSettings.watchTheaterHapticsEnabled,
                                        onCheckedChange = { viewModel.setWatchTheaterHapticsEnabled(it) }
                                    )
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Overnight Quiet Hours (${"%02d:00".format(state.savedSettings.quietHoursStartHour)} – ${"%02d:00".format(state.savedSettings.quietHoursEndHour)})",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Delivers overnight sync bulletins and alerts silently without buzzing or waking your phone.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = state.savedSettings.quietHoursEnabled,
                                        onCheckedChange = {
                                            viewModel.setQuietHoursPreferences(
                                                enabled = it,
                                                startHour = state.savedSettings.quietHoursStartHour,
                                                endHour = state.savedSettings.quietHoursEndHour
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategoryTab.BACKUPS_SYNC -> {
                        // 1. Cloud Vault, Rolling Snapshots & Private Gist Sync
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
                                    text = "Watch Vault, Rolling Backups & Two-Device Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Last Vault Activity: ${formatEpochTimestamp(state.savedSettings.lastAutoBackupEpochMs)} • ${state.savedSettings.lastAutoBackupSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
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
                                        Text("Restore JSON")
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Unified .mctvault Master Archive (v9.0)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = if (vaultPassphrase.trim().length >= 4) {
                                                "AES-256-GCM Encrypted • Bundles ALL household profiles, watchlists, Watcher threads, .mctpack cuts, journals, Elo, tiers & comic logs."
                                            } else {
                                                "Bundles ALL household profiles, watchlists, Watcher threads, .mctpack cuts, journals, Elo, tiers & comic logs (set passphrase below for AES-256-GCM)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    masterVaultExportLauncher.launch(
                                                        "multiverse_master_vault_${LocalDate.now()}.mctvault"
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Export .mctvault", style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    masterVaultImportLauncher.launch(arrayOf("*/*"))
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Restore .mctvault", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { rollingFolderLauncher.launch(null) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (state.savedSettings.autoRollingBackupFolderUri.isNotBlank()) "Change Folder"
                                            else "Bind Drive Folder"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.runRollingBackupNow() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Snapshot Now")
                                    }
                                }

                                if (state.savedSettings.autoRollingBackupFolderUri.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { viewModel.pullLatestFromBoundFolderNow() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pull Latest from Bound Folder (Preview Diff)")
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandRollingVaultList = !expandRollingVaultList
                                                    if (expandRollingVaultList) viewModel.refreshLocalRollingSnapshots()
                                                },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.History,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Local Rolling Snapshots (${state.rollingSnapshots.size}/5)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = if (expandRollingVaultList) "Hide" else "Browse",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        if (expandRollingVaultList) {
                                            if (state.rollingSnapshots.isEmpty()) {
                                                Text(
                                                    text = "Tap 'Snapshot Now' above to create your first rolling checkpoint.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                state.rollingSnapshots.forEach { snap ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = snap.fileName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "${snap.watchedCount} watched • ${formatEpochTimestamp(snap.modifiedEpochMs)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        TextButton(
                                                            onClick = {
                                                                viewModel.previewRestoreLocalRollingSnapshot(snap.fileName)
                                                            }
                                                        ) {
                                                            Text("Diff & Restore")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Text(
                                    text = "Private GitHub Gist Two-Device Sync (Phone ↔ Tablet)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Leave Gist ID blank on first Push to auto-create a private Secret Gist on your GitHub account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = gistToken,
                                    onValueChange = { gistToken = it },
                                    label = { Text("GitHub Personal Access Token (`gist` scope)") },
                                    placeholder = { Text("ghp_... or github_pat_...") },
                                    singleLine = true,
                                    visualTransformation = if (showGistToken) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showGistToken = !showGistToken }) {
                                            Icon(
                                                imageVector = if (showGistToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle GitHub Gist Token Visibility"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = gistId,
                                    onValueChange = { gistId = it },
                                    label = { Text("Secret Gist ID") },
                                    placeholder = { Text("Auto-filled on first Push...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { viewModel.pushToPrivateGistNow(gistToken, gistId) },
                                        enabled = gistToken.isNotBlank() && !state.isVaultNetworkBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (gistId.isBlank()) "Create & Push Gist" else "Push to Gist")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.pullFromPrivateGistNow(gistToken, gistId) },
                                        enabled = gistId.isNotBlank() && !state.isVaultNetworkBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Pull & Diff Gist")
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "AES-256-GCM Encrypted Delta Sync",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "End-to-end client-encrypts Gist & multi-device delta packets across Phone, Tablet, Android TV & Pixel Watch 4.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.savedSettings.encryptedVaultSyncEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.updateEncryptedVaultSyncConfig(vaultPassphrase, enabled)
                                        }
                                    )
                                }

                                OutlinedTextField(
                                    value = vaultPassphrase,
                                    onValueChange = { vaultPassphrase = it },
                                    label = { Text("Vault Encryption Passphrase (PBKDF2-SHA256)") },
                                    placeholder = { Text("4+ character passphrase (never leaves your devices)") },
                                    singleLine = true,
                                    visualTransformation = if (showVaultPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showVaultPassphrase = !showVaultPassphrase }) {
                                            Icon(
                                                imageVector = if (showVaultPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle Encryption Passphrase Visibility"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.updateEncryptedVaultSyncConfig(
                                                passphrase = vaultPassphrase,
                                                enabled = state.savedSettings.encryptedVaultSyncEnabled || vaultPassphrase.trim().length >= 4
                                            )
                                        },
                                        enabled = vaultPassphrase.trim().length >= 4,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save Passphrase")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.copyEncryptedDeltaTokenToClipboard(vaultPassphrase) { token ->
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Multiverse Encrypted Delta", token))
                                            }
                                        },
                                        enabled = vaultPassphrase.trim().length >= 4,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Copy MCTENC1 Packet")
                                    }
                                }

                                OutlinedTextField(
                                    value = incomingEncryptedDeltaDraft,
                                    onValueChange = { incomingEncryptedDeltaDraft = it },
                                    label = { Text("Paste MCTENC1: Encrypted Delta Packet (from Phone / Tablet / TV)") },
                                    placeholder = { Text("MCTENC1:...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (incomingEncryptedDeltaDraft.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            viewModel.importEncryptedDeltaTokenNow(incomingEncryptedDeltaDraft, vaultPassphrase)
                                            incomingEncryptedDeltaDraft = ""
                                        },
                                        enabled = vaultPassphrase.isNotBlank() && !state.isVaultNetworkBusy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Decrypt & Conflict-Free Merge Delta")
                                    }
                                }
                            }
                        }

                        // 2. Letterboxd / Trakt / IMDb CSV Import & Markdown/CSV Report Export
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
                                    text = "Letterboxd Bridge, CSV Import & Spreadsheet Reports",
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

                                OutlinedButton(
                                    onClick = { viewModel.shareLetterboxdExportCsv() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Export Letterboxd-Ready Diary (.csv)")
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
                                        Text("Full CSV")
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
                    }

                    SettingsCategoryTab.APIS_TRAKT -> {
                        // 1. Self-Updating Catalog Sync Pipeline Card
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
                                        Text("Sync Catalog Now")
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
                                            text = "Notifies 7 days out and on Marvel Premiere Day.",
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

                        // 2. API Keys & Trakt.tv Scrobbling Card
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
                                    text = "TMDB, Gemini AI & Trakt.tv Keys",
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
                                    label = { Text("Gemini API Key (Optional • Cloud Auto-Placement & Watcher AI)") },
                                    placeholder = { Text("AIzaSy... (On-Device Gemini Nano runs if blank)") },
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

                                val nanoCapability = remember(context) {
                                    com.multiverse.continuity.domain.lore.OnDeviceGeminiNanoBridge.probeCapability(context)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "On-Device Gemini Nano (Zero-Key Local AI)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = nanoCapability.statusHeadline,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                            Switch(
                                                checked = state.savedSettings.onDeviceGeminiNanoEnabled,
                                                onCheckedChange = { viewModel.setOnDeviceGeminiNanoEnabled(it) }
                                            )
                                        }
                                        Text(
                                            text = nanoCapability.statusDetail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = manifestUrl,
                                    onValueChange = { manifestUrl = it },
                                    label = { Text("Remote Manifest Override URL (Optional)") },
                                    placeholder = { Text("https://raw.githubusercontent.com/.../manifest.json") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HorizontalDivider()

                                OutlinedTextField(
                                    value = traktToken,
                                    onValueChange = { traktToken = it },
                                    label = { Text("Trakt.tv OAuth Bearer Token") },
                                    placeholder = { Text("Syncs watched Marvel Movies + TV Episodes...") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Auto-Scrobble Movies & Episodes to Trakt", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Automatically pushes newly checked films and TV episodes in the background.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.savedSettings.traktAutoScrobbleEnabled,
                                        onCheckedChange = { viewModel.setTraktAutoScrobbleEnabled(it) }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (traktToken.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { viewModel.syncToTraktNow(traktToken) },
                                            enabled = !state.isVaultNetworkBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Push All to Trakt")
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
                    }

                    SettingsCategoryTab.UPDATES -> {
                        // In-App GitHub Releases Auto-Updater & Pixel Watch 4 Beamer Card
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
                                            text = "Phone & Pixel Watch 4 OTA Updater",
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
                                    text = "Checks GitHub Releases for signed APK updates and installs them in-place using your persistent OTA key without touching your Room watch logs.",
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
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Granular Itemized Pre-Restore Diff Preview & Merge vs. Exact Mirror Dialog
    state.pendingRestoreDiff?.let { diff ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingRestore() },
            title = {
                Text("Pre-Restore Diff Preview", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Source: ${diff.sourceLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildString {
                            appendLine("• Incoming watch records: ${diff.incomingTotal}")
                            appendLine("• +${diff.newlyWatchedAdditions} newly watched titles to add")
                            if (diff.episodeProgressAdvancesCount > 0) {
                                appendLine("• +${diff.episodeProgressAdvancesCount} in-progress TV blocks advancing")
                            }
                            appendLine("• ${diff.ratingChangesCount} personal rating updates")
                            if (diff.incomingWatchlistsCount > 0) {
                                appendLine("• ${diff.incomingWatchlistsCount} custom watchlists included")
                            }
                            append("• ${diff.preservedLocalNotesCount} local-only notes preserved (${diff.mergedNotesCount} incoming notes)")
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (diff.newlyWatchedTitlesSample.isNotEmpty()) {
                        Text(
                            text = "Sample additions: " + diff.newlyWatchedTitlesSample.joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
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
                    if (selectedRestoreMode == BackupRestoreMode.EXACT_MIRROR) {
                        Text(
                            text = if (diff.wouldRemoveInMirrorCount > 0) {
                                "Safety Net: A local pre-restore snapshot is saved automatically first. Exact Mirror will unmark ${diff.wouldRemoveInMirrorCount} locally watched entries absent from this backup."
                            } else {
                                "Safety Net: A local pre-restore snapshot is saved automatically before replacing your active profile state."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (diff.wouldRemoveInMirrorCount > 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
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

    // Profile Rename & Marvel Crest Edit Dialog
    editingProfile?.let { prof ->
        var editName by remember(prof.profileId) { mutableStateOf(prof.displayName) }
        var editBadge by remember(prof.profileId) { mutableStateOf(prof.avatarBadge.ifBlank { "616" }) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            title = { Text("Edit Household Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Profile Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Marvel Crest Badge:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProfileAvatarCrest.entries.forEach { crest ->
                            FilterChip(
                                selected = editBadge == crest.code,
                                onClick = { editBadge = crest.code },
                                label = {
                                    Text("[${crest.code}] ${crest.label}", style = MaterialTheme.typography.labelSmall)
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameProfile(prof.profileId, editName, editBadge)
                        editingProfile = null
                    },
                    enabled = editName.isNotBlank()
                ) {
                    Text("Save Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatEpochTimestamp(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Never (using bundled seed catalog)"
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a")
        .withZone(ZoneId.systemDefault())
    return formatter.format(Instant.ofEpochMilli(epochMs))
}
