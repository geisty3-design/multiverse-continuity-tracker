package com.multiverse.continuity.ui.stats

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.theme.badgeColor
import kotlin.math.roundToInt

private data class BreakdownRow(
    val title: String,
    val watched: Int,
    val total: Int,
    val hoursWatched: Int,
    val totalHours: Int,
    val accent: Color
)

@Composable
fun StatsDashboardScreen(
    activeEntries: List<TimelineEntryRelation>,
    includeExpandedLegacyLayer: Boolean,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit
) {
    val totalCount = activeEntries.size
    val watchedCount = remember(activeEntries) { activeEntries.count { it.isWatched } }
    val completionFraction = if (totalCount == 0) 0f else watchedCount.toFloat() / totalCount.toFloat()

    val watchedMinutes = remember(activeEntries) { activeEntries.sumOf { it.watchedRuntimeMinutes } }
    val totalMinutes = remember(activeEntries) {
        activeEntries.sumOf { it.catalog.runtimeMinutes.coerceAtLeast(0) }
    }

    val totalTvEpisodesWatched = remember(activeEntries) {
        activeEntries.filter { it.catalog.mediaType == MediaType.TV }
            .sumOf { it.effectiveWatchedEpisodes }
    }
    val totalTvEpisodesAll = remember(activeEntries) {
        activeEntries.filter { it.catalog.mediaType == MediaType.TV }
            .sumOf { it.totalEpisodes }
    }

    val stingersChecked = remember(activeEntries) {
        activeEntries.count {
            it.watchState?.midCreditsWatched == true || it.watchState?.postCreditsWatched == true
        }
    }
    val titlesWithStingers = remember(activeEntries) {
        activeEntries.count { it.catalog.postCreditsCount > 0 }
    }

    val avgRating = remember(activeEntries) {
        val ratings = activeEntries.mapNotNull { it.watchState?.personalRating }
        if (ratings.isEmpty()) null else ratings.average().toFloat()
    }

    val sagaOrder = listOf(
        "Infinity Saga",
        "Multiverse Saga",
        "Defenders Saga",
        "Marvel Television (ABC/Hulu)",
        "Fox Mutant Saga",
        "Spider-Man & Sony Multiverse",
        "Legacy & Animated Classics"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val sagaRows = remember(activeEntries, primaryColor, secondaryColor, tertiaryColor) {
        val grouped = activeEntries.groupBy { it.catalog.sagaName }
        sagaOrder.mapNotNull { saga ->
            val items = grouped[saga] ?: return@mapNotNull null
            BreakdownRow(
                title = saga,
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = when (saga) {
                    "Infinity Saga" -> Color(0xFF38BDF8)
                    "Multiverse Saga" -> primaryColor
                    "Defenders Saga" -> Color(0xFFF87171)
                    "Marvel Television (ABC/Hulu)" -> secondaryColor
                    "Fox Mutant Saga" -> Color(0xFFFACC15)
                    "Spider-Man & Sony Multiverse" -> Color(0xFFF472B6)
                    else -> tertiaryColor
                }
            )
        }
    }

    val earthRows = remember(activeEntries) {
        EarthId.entries.mapNotNull { earth ->
            val items = activeEntries.filter { it.catalog.earthId == earth }
            if (items.isEmpty()) return@mapNotNull null
            BreakdownRow(
                title = "${earth.canonicalName} • ${earth.subtitle}",
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = earth.badgeColor()
            )
        }
    }

    val formatRows = remember(activeEntries, primaryColor) {
        MediaType.entries.mapNotNull { type ->
            val items = activeEntries.filter { it.catalog.mediaType == type }
            if (items.isEmpty()) return@mapNotNull null
            BreakdownRow(
                title = type.displayLabel,
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = primaryColor
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Radial Completion Ring & Totals
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Multiverse Continuity Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(106.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringBg = MaterialTheme.colorScheme.surfaceContainerHigh
                            val ringFg = MaterialTheme.colorScheme.primary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = ringBg,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringFg,
                                    startAngle = -90f,
                                    sweepAngle = 360f * completionFraction.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(completionFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$watchedCount/$totalCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Hours Watched: ${watchedMinutes / 60}h / ${totalMinutes / 60}h",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "TV Episodes: $totalTvEpisodesWatched / $totalTvEpisodesAll eps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Credits Stingers Checked: $stingersChecked / $titlesWithStingers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = if (avgRating != null) {
                                    "Average Personal Rating: ${"%.2f".format(avgRating)} ★"
                                } else {
                                    "Average Personal Rating: None logged yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider()

                    // Toggleable Complete Legacy & Sony Universe Layer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Complete Legacy & Sony Universe Layer",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Includes Venom trilogy, Morbius/Kraven, Ghost Rider, 2003 Hulk, Spectacular Spider-Man & EMH (+19 titles)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includeExpandedLegacyLayer,
                            onCheckedChange = onToggleExpandedLegacyLayer
                        )
                    }
                }
            }
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Saga",
                rows = sagaRows
            )
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Multiverse Earth",
                rows = earthRows
            )
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Media Format",
                rows = formatRows
            )
        }
    }
}

@Composable
private fun BreakdownCardSection(
    sectionTitle: String,
    rows: List<BreakdownRow>
) {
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
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            rows.forEach { row ->
                val frac = if (row.total == 0) 0f else (row.watched.toFloat() / row.total.toFloat())
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${row.watched}/${row.total} (${row.hoursWatched}h/${row.totalHours}h)",
                            style = MaterialTheme.typography.labelSmall,
                            color = row.accent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { frac.coerceIn(0f, 1f) },
                        color = row.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }
            }
        }
    }
}
