package com.multiverse.continuity.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.components.DisneyPlusPosterCard
import com.multiverse.continuity.ui.theme.DisneyPlusBgDeep
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.DisneyPlusSubhead
import com.multiverse.continuity.ui.timeline.TimelineUiState
import java.time.LocalDate

/**
 * Disney+-inspired Marvel Continuity Home Hub:
 * 1. Full-bleed widescreen "Continue in Continuity" Hero Banner
 * 2. Sleek 2x4 Glassmorphic Studio / Organization Brand Hub Tiles (tapping opens dedicated Studio Collection page)
 * 3. Spacious Horizontal 2:3 Poster Carousels with thin cyan progress bars and minimal checkmarks
 */
@Composable
fun DisneyPlusHomeHubScreen(
    state: TimelineUiState,
    onOpenEntryDetail: (TimelineEntryRelation) -> Unit,
    onAdvanceEntry: (TimelineEntryRelation) -> Unit,
    onJumpToTimelineTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeOrganizationCollectionName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedOrg = remember(activeOrganizationCollectionName) {
        activeOrganizationCollectionName?.let { raw ->
            runCatching { MarvelOrganization.valueOf(raw) }.getOrNull()
        }
    }

    if (selectedOrg != null) {
        BackHandler { activeOrganizationCollectionName = null }
        val orgEntries = remember(state.activeEntries, selectedOrg) {
            state.activeEntries
                .filter { MarvelOrganization.fromCatalog(it.catalog) == selectedOrg }
                .sortedWith(
                    compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                        .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
                )
        }
        DisneyPlusOrganizationCollectionScreen(
            organization = selectedOrg,
            entries = orgEntries,
            onBack = { activeOrganizationCollectionName = null },
            onOpenEntryDetail = onOpenEntryDetail,
            modifier = modifier
        )
        return
    }

    val narrativeOrdered = remember(state.activeEntries) {
        state.activeEntries.sortedWith(
            compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
        )
    }

    val upNext = state.upNextEntry ?: narrativeOrdered.firstOrNull { !it.isWatched }
    val upNextCarousel = remember(narrativeOrdered, upNext?.catalog?.tmdbId) {
        narrativeOrdered
            .filter { !it.isWatched }
            .take(18)
    }
    val continueSeriesCarousel = remember(state.currentlyWatchingEntries) {
        state.currentlyWatchingEntries
    }
    val multiverseSagaCarousel = remember(narrativeOrdered) {
        narrativeOrdered.filter {
            it.catalog.sagaName.contains("Multiverse", ignoreCase = true) ||
                it.catalog.sagaName.contains("Phase 4", ignoreCase = true) ||
                it.catalog.sagaName.contains("Phase 5", ignoreCase = true) ||
                it.catalog.sagaName.contains("Phase 6", ignoreCase = true) ||
                (it.catalog.releaseDate ?: "") >= "2021-01-01" &&
                MarvelOrganization.fromCatalog(it.catalog) == MarvelOrganization.MARVEL_STUDIOS
        }.take(24)
    }
    val infinitySagaCarousel = remember(narrativeOrdered) {
        narrativeOrdered.filter {
            MarvelOrganization.fromCatalog(it.catalog) == MarvelOrganization.MARVEL_STUDIOS &&
                (it.catalog.releaseDate ?: "9999") < "2020-01-01"
        }.take(24)
    }
    val interleavedCrossoversCarousel = remember(narrativeOrdered) {
        narrativeOrdered.filter {
            it.catalog.episodeRangeLabel.isNotBlank() || it.catalog.crossoverHandoffNote.isNotBlank()
        }.take(20)
    }
    val comingSoonCarousel = remember(narrativeOrdered) {
        val todayStr = LocalDate.now().toString()
        narrativeOrdered
            .filter { (it.catalog.releaseDate ?: "") > todayStr }
            .sortedBy { it.catalog.releaseDate ?: "9999-12-31" }
            .take(14)
    }

    val orgCounts = remember(state.activeEntries) {
        state.activeEntries.groupBy { MarvelOrganization.fromCatalog(it.catalog) }
            .mapValues { (_, list) -> list.count { it.isWatched } to list.size }
    }

    val overallFraction = remember(state.watchedCount, state.totalCatalogCount) {
        if (state.totalCatalogCount <= 0) 0f else (state.watchedCount.toFloat() / state.totalCatalogCount.toFloat()).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DisneyPlusBgTop, DisneyPlusBgDeep)
                )
            )
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Hero Spotlight Card ("Continue in Continuity")
            if (upNext != null) {
                item(key = "disney_hero_spotlight") {
                    ContinueInContinuityHeroCard(
                        entry = upNext,
                        overallProgressFraction = overallFraction,
                        onAdvance = { onAdvanceEntry(upNext) },
                        onOpenDetails = { onOpenEntryDetail(upNext) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // 2. Disney+-style 2x4 Glassmorphic Organization Hub Tiles
            item(key = "disney_org_hub_grid") {
                OrganizationHubTileGrid(
                    orgCounts = orgCounts,
                    onSelectOrganization = { org -> activeOrganizationCollectionName = org.name },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 3. Continue Watching Series Row (when TV seasons are mid-progress)
            if (continueSeriesCarousel.isNotEmpty()) {
                item(key = "row_continue_series") {
                    DisneyPlusPosterCarouselRow(
                        title = "Continue Series",
                        entries = continueSeriesCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }

            // 4. Up Next in Continuity Row
            if (upNextCarousel.isNotEmpty()) {
                item(key = "row_up_next") {
                    DisneyPlusPosterCarouselRow(
                        title = "Up Next in Continuity",
                        actionLabel = "Timeline ▸",
                        onActionClick = onJumpToTimelineTab,
                        entries = upNextCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }

            // 5. Multiverse Saga Row
            if (multiverseSagaCarousel.isNotEmpty()) {
                item(key = "row_multiverse_saga") {
                    DisneyPlusPosterCarouselRow(
                        title = "Multiverse Saga",
                        entries = multiverseSagaCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }

            // 6. Interleaved TV & Movie Crossovers Row
            if (interleavedCrossoversCarousel.isNotEmpty()) {
                item(key = "row_interleaved_crossovers") {
                    DisneyPlusPosterCarouselRow(
                        title = "Episode-Split Crossovers",
                        entries = interleavedCrossoversCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }

            // 7. Infinity Saga Row
            if (infinitySagaCarousel.isNotEmpty()) {
                item(key = "row_infinity_saga") {
                    DisneyPlusPosterCarouselRow(
                        title = "Infinity Saga",
                        entries = infinitySagaCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }

            // 8. Upcoming Premieres Row
            if (comingSoonCarousel.isNotEmpty()) {
                item(key = "row_coming_soon") {
                    DisneyPlusPosterCarouselRow(
                        title = "Coming Soon",
                        entries = comingSoonCarousel,
                        onEntryClick = onOpenEntryDetail
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueInContinuityHeroCard(
    entry: TimelineEntryRelation,
    overallProgressFraction: Float,
    onAdvance: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    val nextEpPair = entry.nextUnwatchedEpisodeMeta
    val isEpisodeStep = entry.isTvMultiEpisode && nextEpPair != null

    val cleanSeriesOrMovieTitle = remember(entry.catalog.title) {
        entry.catalog.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .replace(Regex("""\s+Season\s+\d+$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    val subHeadline = remember(entry.catalog.tmdbId, nextEpPair?.first, entry.catalog.episodeRangeLabel) {
        when {
            nextEpPair != null -> {
                val sNum = entry.catalog.seasonNumber ?: 1
                "S$sNum • E${nextEpPair.first}: ${nextEpPair.second.title}"
            }
            entry.catalog.episodeRangeLabel.isNotBlank() -> entry.catalog.episodeRangeLabel
            else -> null
        }
    }

    val metaLine = remember(entry.catalog.tmdbId, entry.effectiveWatchedEpisodes) {
        val parts = mutableListOf<String>()
        parts += entry.catalog.earthId.canonicalName
        parts += entry.catalog.inUniverseYearStart.toString()
        if (entry.isTvMultiEpisode) {
            if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                parts += "Crossover Block (${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes})"
            } else {
                parts += "Episode ${entry.effectiveWatchedEpisodes + 1} of ${entry.totalEpisodes}"
            }
        } else {
            val h = entry.catalog.runtimeMinutes / 60
            val m = entry.catalog.runtimeMinutes % 60
            parts += if (h > 0) "${h}h ${m}m" else "${m}m"
        }
        parts.joinToString("  •  ")
    }

    val barProgress = if (entry.isTvMultiEpisode && entry.effectiveWatchedEpisodes > 0) {
        entry.episodeProgressFraction
    } else {
        overallProgressFraction.coerceAtLeast(0.05f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF17263C),
                        Color(0xFF141B2D),
                        Color(0xFF0E121E)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onOpenDetails)
    ) {
        // Atmospheric cosmic spotlight radial glow
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1D4E78).copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.25f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.82f, size.height * 0.25f)
            )
        }

        // Subtle right-aligned poster key-art blend when posterUrl is hydrated
        if (!entry.catalog.posterUrl.isNullOrBlank()) {
            val req = remember(entry.catalog.posterUrl, context) {
                ImageRequest.Builder(context)
                    .data(entry.catalog.posterUrl)
                    .crossfade(250)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.46f)
                    .matchParentSize()
                    .alpha(0.24f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF111827),
                                Color(0xD9111827),
                                Color(0x59111827)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "CONTINUE IN CONTINUITY",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                color = DisneyPlusCyan
            )

            Text(
                text = cleanSeriesOrMovieTitle,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DisneyPlusIceWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (subHeadline != null) {
                Text(
                    text = subHeadline,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DisneyPlusSubhead,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = metaLine,
                fontSize = 12.5.sp,
                color = DisneyPlusSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Thin Disney+ cyan progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.coerceIn(0.04f, 1f))
                        .background(DisneyPlusCyan)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAdvance,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DisneyPlusIceWhite,
                        contentColor = Color(0xFF0E111D)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEpisodeStep) "Mark Episode Watched" else "Mark Watched",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDetails)
                ) {
                    Text(
                        text = "Details",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DisneyPlusIceWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private data class OrgHubTileSpec(
    val org: MarvelOrganization,
    val shortTitle: String,
    val icon: ImageVector
)

private val DISNEY_ORG_TILES = listOf(
    OrgHubTileSpec(MarvelOrganization.MARVEL_STUDIOS, "Marvel Studios", Icons.Default.AutoAwesome),
    OrgHubTileSpec(MarvelOrganization.MARVEL_ANIMATION, "Animation", Icons.Default.Tv),
    OrgHubTileSpec(MarvelOrganization.ABC_MARVEL_TV, "Television & Spy", Icons.Default.Radar),
    OrgHubTileSpec(MarvelOrganization.NETFLIX_DEFENDERS, "Street Defenders", Icons.Default.Shield),
    OrgHubTileSpec(MarvelOrganization.FOX_MUTANTS_FF, "Mutant Legacy", Icons.Default.Hub),
    OrgHubTileSpec(MarvelOrganization.SONY_SPIDER_VERSE, "Spider-Verse", Icons.Default.LocalMovies),
    OrgHubTileSpec(MarvelOrganization.HULU_FREEFORM_TV, "Young Adult TV", Icons.Default.Tv),
    OrgHubTileSpec(MarvelOrganization.LEGACY_PARTNERS, "Legacy Cinema", Icons.Default.LocalMovies)
)

@Composable
private fun OrganizationHubTileGrid(
    orgCounts: Map<MarvelOrganization, Pair<Int, Int>>,
    onSelectOrganization: (MarvelOrganization) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DISNEY_ORG_TILES.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { spec ->
                    val (watched, total) = orgCounts[spec.org] ?: (0 to 0)
                    val tileShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(tileShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF23283B),
                                        Color(0xFF171B28)
                                    )
                                )
                            )
                            .border(1.dp, DisneyPlusGlassBorder, tileShape)
                            .clickable { onSelectOrganization(spec.org) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = DisneyPlusSubhead,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.shortTitle,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DisneyPlusIceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (total > 0) {
                                    Text(
                                        text = "$watched / $total",
                                        fontSize = 10.5.sp,
                                        color = DisneyPlusSlate,
                                        maxLines = 1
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

@Composable
private fun DisneyPlusPosterCarouselRow(
    title: String,
    entries: List<TimelineEntryRelation>,
    onEntryClick: (TimelineEntryRelation) -> Unit,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusIceWhite
            )
            if (actionLabel != null && onActionClick != null) {
                Text(
                    text = actionLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DisneyPlusCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onActionClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { "${title}_${it.catalog.tmdbId}" }) { entry ->
                DisneyPlusPosterCard(
                    entry = entry,
                    onClick = { onEntryClick(entry) },
                    modifier = Modifier
                        .width(116.dp)
                        .height(174.dp)
                )
            }
        }
    }
}

/**
 * Dedicated Disney+ Brand / Organization Collection Page when a user taps one of the 8 studio tiles.
 * Separates that organization cleanly into its own distraction-free poster collection.
 */
@Composable
private fun DisneyPlusOrganizationCollectionScreen(
    organization: MarvelOrganization,
    entries: List<TimelineEntryRelation>,
    onBack: () -> Unit,
    onOpenEntryDetail: (TimelineEntryRelation) -> Unit,
    modifier: Modifier = Modifier
) {
    var unwatchedOnly by rememberSaveable { mutableStateOf(false) }
    val visibleEntries = remember(entries, unwatchedOnly) {
        if (unwatchedOnly) entries.filter { !it.isWatched } else entries
    }
    val watchedCount = remember(entries) { entries.count { it.isWatched } }
    val progress = if (entries.isEmpty()) 0f else watchedCount.toFloat() / entries.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DisneyPlusBgTop, DisneyPlusBgDeep)
                )
            )
    ) {
        // Clean Disney+ Collection Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = DisneyPlusIceWhite
                    )
                }
                Text(
                    text = organization.displayName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DisneyPlusIceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (unwatchedOnly) DisneyPlusIceWhite else Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .border(1.dp, DisneyPlusGlassBorder, RoundedCornerShape(99.dp))
                    .clickable { unwatchedOnly = !unwatchedOnly }
            ) {
                Text(
                    text = if (unwatchedOnly) "Unwatched" else "All (${entries.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unwatchedOnly) Color(0xFF0E111D) else DisneyPlusIceWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = organization.subtitle,
                        fontSize = 13.sp,
                        color = DisneyPlusSlate
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                                    .background(DisneyPlusCyan)
                            )
                        }
                        Text(
                            text = "$watchedCount / ${entries.size} Watched",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DisneyPlusSubhead
                        )
                    }
                }
            }

            items(visibleEntries, key = { "org_${it.catalog.tmdbId}" }) { entry ->
                DisneyPlusPosterCard(
                    entry = entry,
                    onClick = { onOpenEntryDetail(entry) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                )
            }
        }
    }
}
