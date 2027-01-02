package com.multiverse.continuity.ui.timeline

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.domain.continuity.ChronologyCutPack
import com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Major Wave 20 (`v9.0.0`) #1:
 * Interactive Custom Chronology & Fan-Order Workshop (`.mctpack` Overlays).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChronologyCutWorkshopSheet(
    currentVisibleOrderedEntries: List<TimelineEntryRelation>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settingsStore = remember(context) {
        (context.applicationContext as? com.multiverse.continuity.MultiverseApplication)
            ?.container?.settingsDataStore
            ?: AppSettingsDataStore(context.applicationContext)
    }
    val liveSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettingsSnapshot()
    )

    val allPacks = remember(liveSettings.customChronologyPacksJson) {
        ChronologyCutWorkshopEngine.allAvailablePacks(liveSettings.customChronologyPacksJson)
    }
    val activePackId = liveSettings.activeChronologyCutPackId

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var importTokenDraft by remember { mutableStateOf("") }
    var expandAuthorForm by remember { mutableStateOf(false) }
    var newPackTitle by remember { mutableStateOf("") }
    var newPackAuthor by remember { mutableStateOf(liveSettings.activeViewerProfileName) }
    var newPackDesc by remember { mutableStateOf("") }
    var newPackStrictSubset by remember { mutableStateOf(true) }
    var pendingExportPack by remember { mutableStateOf<ChronologyCutPack?>(null) }

    val exportPackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pack = pendingExportPack ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val content = ChronologyCutWorkshopEngine.exportMctPackFileJson(pack)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                    withContext(Dispatchers.Main) {
                        statusBanner = "Exported ${pack.title}.mctpack!"
                    }
                }.onFailure {
                    withContext(Dispatchers.Main) {
                        statusBanner = "Failed to export .mctpack: ${it.message}"
                    }
                }
            }
        }
    }

    val importPackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull().orEmpty()
                val decoded = ChronologyCutWorkshopEngine.decodeMctPack(raw)
                withContext(Dispatchers.Main) {
                    if (decoded != null) {
                        val nextJson = ChronologyCutWorkshopEngine.encodeUpsertedCustomPack(
                            liveSettings.customChronologyPacksJson,
                            decoded
                        )
                        settingsStore.setCustomChronologyPacksJson(nextJson)
                        settingsStore.setActiveChronologyCutPackId(decoded.packId)
                        statusBanner = "Imported & activated '${decoded.title}' (.mctpack)!"
                    } else {
                        statusBanner = "Selected file is not a valid .mctpack overlay."
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.MovieFilter,
                        contentDescription = null,
                        tint = SacredAmber
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Chronology Cut Workshop (.mctpack)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Non-destructive viewing order overlays — never overwrites Room logs or pins",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activePackId.isNotBlank()) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                settingsStore.setActiveChronologyCutPackId("")
                                statusBanner = "Restored Default Sacred Multiverse Chronology."
                            }
                        }
                    ) {
                        Text("Default")
                    }
                }
            }

            statusBanner?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Default Sacred Multiverse Option
            Surface(
                color = if (activePackId.isBlank()) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🌌 Default Sacred Multiverse Continuity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Full 199-entry curated Narrative Multiverse, Strict Year, Release & By-Earth chronology.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            scope.launch { settingsStore.setActiveChronologyCutPackId("") }
                        },
                        enabled = activePackId.isNotBlank()
                    ) {
                        Text(if (activePackId.isBlank()) "Active ✓" else "Use")
                    }
                }
            }

            // Built-in & Custom .mctpack List
            allPacks.forEach { pack ->
                val isActive = activePackId == pack.packId
                Surface(
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isActive) {
                                Modifier.border(1.5.dp, SacredAmber, RoundedCornerShape(12.dp))
                            } else Modifier
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pack.badgeEmoji} ${pack.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val modeTag = if (pack.strictSubsetOnly) {
                                    "${pack.orderedTmdbIds.size}-Chapter Focused Cut"
                                } else {
                                    "Full Catalog Re-Anchor (${pack.orderedTmdbIds.size} anchors)"
                                }
                                Text(
                                    text = "By ${pack.author} • $modeTag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) YggdrasilEmerald else SacredAmber
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val nextId = if (isActive) "" else pack.packId
                                        settingsStore.setActiveChronologyCutPackId(nextId)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                if (isActive) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Active")
                                } else {
                                    Text("Apply Cut")
                                }
                            }
                        }

                        Text(
                            text = pack.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    val token = ChronologyCutWorkshopEngine.encodeMctPackShareToken(pack)
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("MCTPACK Overlay", token))
                                    statusBanner = "Copied MCTPACK1: share token for '${pack.title}'!"
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("Copy MCTPACK1", style = MaterialTheme.typography.labelSmall) }
                            )
                            AssistChip(
                                onClick = {
                                    pendingExportPack = pack
                                    val slug = pack.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                                    exportPackLauncher.launch("${slug}.mctpack")
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("Export .mctpack", style = MaterialTheme.typography.labelSmall) }
                            )
                            if (!pack.isBuiltIn) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val nextJson = ChronologyCutWorkshopEngine.encodeDeletedCustomPack(
                                                liveSettings.customChronologyPacksJson,
                                                pack.packId
                                            )
                                            settingsStore.setCustomChronologyPacksJson(nextJson)
                                            if (activePackId == pack.packId) {
                                                settingsStore.setActiveChronologyCutPackId("")
                                            }
                                            statusBanner = "Deleted custom pack '${pack.title}'."
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Custom Pack", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Author New .mctpack From Current Filtered/Ordered View
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { expandAuthorForm = !expandAuthorForm },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Author From View (${currentVisibleOrderedEntries.size})")
                }
                OutlinedButton(
                    onClick = { importPackLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .mctpack")
                }
            }

            if (expandAuthorForm) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Author Custom .mctpack (${currentVisibleOrderedEntries.size} active timeline items)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SacredAmber
                        )
                        OutlinedTextField(
                            value = newPackTitle,
                            onValueChange = { newPackTitle = it },
                            label = { Text("Cut Title") },
                            placeholder = { Text("e.g. My Cosmic & Mutant Marathon Cut") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPackAuthor,
                            onValueChange = { newPackAuthor = it },
                            label = { Text("Author Credit") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPackDesc,
                            onValueChange = { newPackDesc = it },
                            label = { Text("Cut Notes / Philosophy") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Strict Subset Only (${currentVisibleOrderedEntries.size} items)",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(
                                checked = newPackStrictSubset,
                                onCheckedChange = { newPackStrictSubset = it }
                            )
                        }
                        Button(
                            onClick = {
                                val created = ChronologyCutWorkshopEngine.createCustomPack(
                                    title = newPackTitle,
                                    author = newPackAuthor,
                                    description = newPackDesc,
                                    strictSubsetOnly = newPackStrictSubset,
                                    orderedTmdbIds = currentVisibleOrderedEntries.map { it.catalog.tmdbId }
                                )
                                scope.launch {
                                    val nextJson = ChronologyCutWorkshopEngine.encodeUpsertedCustomPack(
                                        liveSettings.customChronologyPacksJson,
                                        created
                                    )
                                    settingsStore.setCustomChronologyPacksJson(nextJson)
                                    settingsStore.setActiveChronologyCutPackId(created.packId)
                                    newPackTitle = ""
                                    newPackDesc = ""
                                    expandAuthorForm = false
                                    statusBanner = "Saved & activated '${created.title}' (.mctpack)!"
                                }
                            },
                            enabled = newPackTitle.isNotBlank() && currentVisibleOrderedEntries.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save & Activate .mctpack")
                        }
                    }
                }
            }

            // Paste MCTPACK1: Token Quick Importer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = importTokenDraft,
                    onValueChange = { importTokenDraft = it },
                    placeholder = { Text("Paste MCTPACK1: share token...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        val decoded = ChronologyCutWorkshopEngine.decodeMctPack(importTokenDraft)
                        if (decoded != null) {
                            scope.launch {
                                val nextJson = ChronologyCutWorkshopEngine.encodeUpsertedCustomPack(
                                    liveSettings.customChronologyPacksJson,
                                    decoded
                                )
                                settingsStore.setCustomChronologyPacksJson(nextJson)
                                settingsStore.setActiveChronologyCutPackId(decoded.packId)
                                importTokenDraft = ""
                                statusBanner = "Imported & activated '${decoded.title}'!"
                            }
                        } else {
                            statusBanner = "Invalid MCTPACK1: token."
                        }
                    },
                    enabled = importTokenDraft.isNotBlank()
                ) {
                    Text("Apply")
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Text("Done")
            }
        }
    }
}
