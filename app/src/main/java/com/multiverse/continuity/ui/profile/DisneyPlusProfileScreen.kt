package com.multiverse.continuity.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.multiverse.continuity.BuildConfig
import com.multiverse.continuity.ui.theme.DisneyPlusBgDeep
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCardBg
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.DisneyPlusSubhead
import com.multiverse.continuity.ui.timeline.TimelineUiState
import com.multiverse.continuity.update.ReleaseUpdateInfo
import kotlin.math.roundToInt

enum class ProfileExtraDestination(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    PREP(
        title = "Watchlists & Prep",
        subtitle = "Custom playlists & premiere countdowns",
        icon = Icons.Default.PlaylistAddCheck
    ),
    GRAPH(
        title = "Continuity Graph",
        subtitle = "Interactive prerequisite & branch map",
        icon = Icons.Default.Hub
    ),
    LORE(
        title = "Watcher AI & Codex",
        subtitle = "Spoiler-safe primers, characters & Q&A",
        icon = Icons.Default.AutoAwesome
    ),
    STATS(
        title = "Stats & Milestones",
        subtitle = "Viewing history, ratings & Earth breakdown",
        icon = Icons.Default.Insights
    )
}

/**
 * Disney+-inspired Profile & Vault Tab:
 * - Circular glowing profile avatar crest + 1-tap household profile switcher
 * - Clean 3-stat progress summary
 * - Single tucked-away "Extras" menu (Watchlists & Prep, Continuity Graph, Watcher AI & Codex, Stats)
 * - Clean streaming-style rows for Alternate Viewing Cuts (.mctpack), Disc Scanner, Sync, OTA Update & Settings
 */
@Composable
fun DisneyPlusProfileScreen(
    state: TimelineUiState,
    activeProfileBadge: String,
    latestRelease: ReleaseUpdateInfo?,
    isDownloadingUpdate: Boolean,
    downloadProgressPercent: Int,
    onInstallUpdate: () -> Unit,
    onOpenSwitchProfile: () -> Unit,
    onOpenExtraDestination: (ProfileExtraDestination) -> Unit,
    onOpenChronologyCuts: () -> Unit,
    onOpenScanner: () -> Unit,
    onSyncCatalogNow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val watchedHours = remember(state.activeEntries) {
        val totalMin = state.activeEntries.sumOf { it.watchedRuntimeMinutes }
        (totalMin / 60.0).roundToInt()
    }
    val pct = remember(state.watchedCount, state.totalCatalogCount) {
        if (state.totalCatalogCount <= 0) 0 else ((state.watchedCount * 100f) / state.totalCatalogCount).roundToInt()
    }
    val updateReady = latestRelease?.isNewer == true && latestRelease.apkDownloadUrl.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DisneyPlusBgTop, DisneyPlusBgDeep)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Disney+ Circular Glowing Profile Avatar Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1F4E73),
                                Color(0xFF142238)
                            )
                        )
                    )
                    .border(2.dp, DisneyPlusCyan.copy(alpha = 0.7f), CircleShape)
                    .clickable(onClick = onOpenSwitchProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeProfileBadge.ifBlank { "616" },
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = DisneyPlusIceWhite
                )
            }

            Text(
                text = state.activeProfileName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusIceWhite
            )

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .border(1.dp, DisneyPlusGlassBorder, RoundedCornerShape(99.dp))
                    .clickable(onClick = onOpenSwitchProfile)
            ) {
                Text(
                    text = "Switch Profile",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DisneyPlusSubhead,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Optional Non-Intrusive OTA Update Card (only visible here in Profile when an update exists)
        if (updateReady && latestRelease != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF162B3D))
                    .border(1.dp, DisneyPlusCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                            tint = DisneyPlusCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Update ${latestRelease.tagName} Available",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DisneyPlusIceWhite
                            )
                            Text(
                                text = "Watch logs & episode progress stay untouched",
                                fontSize = 11.5.sp,
                                color = DisneyPlusSlate
                            )
                        }
                    }
                    Button(
                        onClick = onInstallUpdate,
                        enabled = !isDownloadingUpdate,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DisneyPlusIceWhite,
                            contentColor = Color(0xFF0E111D)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isDownloadingUpdate) "$downloadProgressPercent%" else "Install",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (isDownloadingUpdate) {
                    LinearProgressIndicator(
                        progress = { (downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                        color = DisneyPlusCyan,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Clean 3-Stat Continuity Summary Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DisneyPlusCardBg)
                .border(1.dp, DisneyPlusGlassBorder, RoundedCornerShape(14.dp))
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileMetricColumn(value = "${state.watchedCount}/${state.totalCatalogCount}", label = "Chapters")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(DisneyPlusGlassBorder)
            )
            ProfileMetricColumn(value = "$pct%", label = "Continuity")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(DisneyPlusGlassBorder)
            )
            ProfileMetricColumn(value = "${watchedHours}h", label = "Watched")
        }

        // 3. Single Tucked-Away "Extras" Menu (2x2 Clean Glass Grid)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Extras",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusIceWhite
            )

            ProfileExtraDestination.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { dest ->
                        val tileShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tileShape)
                                .background(DisneyPlusCardBg)
                                .border(1.dp, DisneyPlusGlassBorder, tileShape)
                                .clickable { onOpenExtraDestination(dest) }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DisneyPlusCyan.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = null,
                                    tint = DisneyPlusCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = dest.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DisneyPlusIceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dest.subtitle,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = DisneyPlusSlate,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Clean Streaming Account & App Preferences List
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DisneyPlusCardBg)
                .border(1.dp, DisneyPlusGlassBorder, RoundedCornerShape(14.dp))
        ) {
            val activeCut = state.activeChronologyCutPack?.title ?: "Default Multiverse Order"
            DisneyPlusMenuRow(
                icon = Icons.Default.MovieFilter,
                title = "Viewing Order Cut",
                subtitle = activeCut,
                onClick = onOpenChronologyCuts
            )
            HorizontalDivider(color = DisneyPlusGlassBorder, modifier = Modifier.padding(start = 50.dp))

            DisneyPlusMenuRow(
                icon = Icons.Default.QrCodeScanner,
                title = "Scan Blu-ray / Poster",
                subtitle = "Look up any Marvel title by barcode or cover",
                onClick = onOpenScanner
            )
            HorizontalDivider(color = DisneyPlusGlassBorder, modifier = Modifier.padding(start = 50.dp))

            DisneyPlusMenuRow(
                icon = Icons.Default.CloudSync,
                title = if (state.isRefreshing) "Syncing Catalog..." else "Refresh Marvel Catalog",
                subtitle = "Check for newly announced movies, seasons & posters",
                trailingLoading = state.isRefreshing,
                onClick = onSyncCatalogNow
            )
            HorizontalDivider(color = DisneyPlusGlassBorder, modifier = Modifier.padding(start = 50.dp))

            DisneyPlusMenuRow(
                icon = Icons.Default.Settings,
                title = "App Settings, Backups & Updates",
                subtitle = "Vault export/restore, API keys, themes • v${BuildConfig.VERSION_NAME}",
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ProfileMetricColumn(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DisneyPlusIceWhite
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = DisneyPlusSlate
        )
    }
}

@Composable
private fun DisneyPlusMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingLoading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DisneyPlusSubhead,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DisneyPlusIceWhite
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = DisneyPlusSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (trailingLoading) {
            CircularProgressIndicator(
                color = DisneyPlusCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = DisneyPlusSlate
            )
        }
    }
}
