package com.multiverse.continuity.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.components.DisneyPlusPosterCard
import com.multiverse.continuity.ui.components.DisneyPlusWidescreenBackdrop
import com.multiverse.continuity.ui.theme.DisneyPlusBgDeep
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.DisneyPlusSubhead
import com.multiverse.continuity.ui.timeline.TimelineUiState
import kotlinx.coroutines.delay
import java.time.LocalDate

private data class HomeHeroSlide(
    val kicker: String,
    val entry: TimelineEntryRelation,
    val isPrimaryUpNext: Boolean
)

/**
 * Disney+-inspired Marvel Continuity Home Hub (Wave 21 Cinematic Photography Pack):
 * 1. Swipeable 4-slide Widescreen 16:9 Hero Spotlight Pager ("Continue in Continuity", "Crossover Spotlight", "Coming Soon", "Multiverse Saga")
 * 2. Sleek 2x4 Photographic Glassmorphic Organization Brand Hub Tiles (tapping opens Widescreen Studio Collection page)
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
                ((it.catalog.releaseDate ?: "") >= "2021-01-01" &&
                    MarvelOrganization.fromCatalog(it.catalog) == MarvelOrganization.MARVEL_STUDIOS)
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

    // Build up to 4 clean, deduplicated widescreen 16:9 Hero Spotlight slides
    val heroSlides = remember(
        upNext?.catalog?.tmdbId,
        upNext?.effectiveWatchedEpisodes,
        continueSeriesCarousel,
        interleavedCrossoversCarousel,
        comingSoonCarousel,
        multiverseSagaCarousel
    ) {
        val seenIds = HashSet<String>()
        val slides = ArrayList<HomeHeroSlide>(4)

        if (upNext != null && seenIds.add(upNext.catalog.tmdbId)) {
            slides += HomeHeroSlide(
                kicker = "CONTINUE IN CONTINUITY",
                entry = upNext,
                isPrimaryUpNext = true
            )
        }
        val inProgOrCrossover = continueSeriesCarousel.firstOrNull { it.catalog.tmdbId !in seenIds }
            ?: interleavedCrossoversCarousel.firstOrNull { !it.isWatched && it.catalog.tmdbId !in seenIds }
        if (inProgOrCrossover != null && seenIds.add(inProgOrCrossover.catalog.tmdbId)) {
            slides += HomeHeroSlide(
                kicker = if (inProgOrCrossover.effectiveWatchedEpisodes > 0) "CONTINUE SERIES" else "CROSSOVER SPOTLIGHT",
                entry = inProgOrCrossover,
                isPrimaryUpNext = false
            )
        }
        val nextPremiere = comingSoonCarousel.firstOrNull { it.catalog.tmdbId !in seenIds }
        if (nextPremiere != null && seenIds.add(nextPremiere.catalog.tmdbId)) {
            slides += HomeHeroSlide(
                kicker = "NEXT MARVEL PREMIERE",
                entry = nextPremiere,
                isPrimaryUpNext = false
            )
        }
        val featuredSaga = multiverseSagaCarousel.firstOrNull {
            !it.isWatched && (!it.catalog.backdropUrl.isNullOrBlank() || !it.catalog.posterUrl.isNullOrBlank()) && it.catalog.tmdbId !in seenIds
        } ?: multiverseSagaCarousel.firstOrNull { !it.isWatched && it.catalog.tmdbId !in seenIds }
        if (featuredSaga != null && seenIds.add(featuredSaga.catalog.tmdbId)) {
            slides += HomeHeroSlide(
                kicker = "MULTIVERSE SAGA SPOTLIGHT",
                entry = featuredSaga,
                isPrimaryUpNext = false
            )
        }
        slides
    }

    val orgGrouped = remember(state.activeEntries) {
        state.activeEntries.groupBy { MarvelOrganization.fromCatalog(it.catalog) }
    }
    val orgCounts = remember(orgGrouped) {
        orgGrouped.mapValues { (_, list) -> list.count { it.isWatched } to list.size }
    }
    val orgKeyArtByOrg = remember(orgGrouped) {
        orgGrouped.mapValues { (_, list) ->
            // Prefer an entry with a hydrated widescreen backdropUrl, else posterUrl
            list.firstOrNull { !it.catalog.backdropUrl.isNullOrBlank() }?.catalog?.backdropUrl
                ?: list.firstOrNull { !it.catalog.posterUrl.isNullOrBlank() }?.catalog?.posterUrl
        }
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
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Swipeable Multi-Slide 16:9 Widescreen Hero Spotlight Pager
            if (heroSlides.isNotEmpty()) {
                item(key = "disney_hero_spotlight_pager") {
                    DisneyPlusHeroSpotlightPager(
                        slides = heroSlides,
                        overallProgressFraction = overallFraction,
                        onAdvanceEntry = onAdvanceEntry,
                        onOpenDetails = onOpenEntryDetail
                    )
                }
            }

            // 2. Disney+-style 2x4 Photographic Glassmorphic Organization Hub Tiles
            item(key = "disney_org_hub_grid") {
                OrganizationHubTileGrid(
                    orgCounts = orgCounts,
                    orgKeyArtByOrg = orgKeyArtByOrg,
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
private fun DisneyPlusHeroSpotlightPager(
    slides: List<HomeHeroSlide>,
    overallProgressFraction: Float,
    onAdvanceEntry: (TimelineEntryRelation) -> Unit,
    onOpenDetails: (TimelineEntryRelation) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })

    // Gentle auto-advance every 9 seconds when idle and multiple slides exist
    LaunchedEffect(slides.size, pagerState.isScrollInProgress) {
        if (slides.size > 1 && !pagerState.isScrollInProgress) {
            delay(9_000L)
            val next = (pagerState.currentPage + 1) % slides.size
            runCatching { pagerState.animateScrollToPage(next) }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIdx ->
            val slide = slides.getOrNull(pageIdx) ?: slides.firstOrNull()
            if (slide != null) {
                ContinueInContinuityHeroCard(
                    slide = slide,
                    overallProgressFraction = overallProgressFraction,
                    onAdvance = { onAdvanceEntry(slide.entry) },
                    onOpenDetails = { onOpenDetails(slide.entry) }
                )
            }
        }

        // Authentic Disney+ capsule indicator dots
        if (slides.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 18.dp else 6.dp,
                        label = "heroDotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) DisneyPlusIceWhite else DisneyPlusSlate.copy(alpha = 0.36f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueInContinuityHeroCard(
    slide: HomeHeroSlide,
    overallProgressFraction: Float,
    onAdvance: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = slide.entry
    val shape = RoundedCornerShape(20.dp)
    val nextEpPair = entry.nextUnwatchedEpisodeMeta
    val isEpisodeStep = entry.isTvMultiEpisode && nextEpPair != null
    val todayIso = remember { LocalDate.now().toString() }
    val isUnreleasedFuture = remember(entry.catalog.releaseDate, todayIso) {
        val rd = entry.catalog.releaseDate
        !rd.isNullOrBlank() && rd > todayIso
    }

    val cleanSeriesOrMovieTitle = remember(entry.catalog.title) {
        entry.catalog.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .replace(Regex("""\s+Season\s+\d+$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    val subHeadline = remember(entry.catalog.tmdbId, nextEpPair?.first, entry.catalog.episodeRangeLabel, isUnreleasedFuture) {
        when {
            isUnreleasedFuture -> "Premieres ${entry.catalog.releaseDate}"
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
                parts += "Crossover (${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes})"
            } else {
                parts += "${entry.totalEpisodes} Episodes"
            }
        } else {
            val h = entry.catalog.runtimeMinutes / 60
            val m = entry.catalog.runtimeMinutes % 60
            parts += if (h > 0) "${h}h ${m}m" else "${m}m"
        }
        parts.joinToString("  •  ")
    }

    val barProgress = when {
        isUnreleasedFuture -> 0f
        entry.isTvMultiEpisode && entry.effectiveWatchedEpisodes > 0 -> entry.episodeProgressFraction
        slide.isPrimaryUpNext -> overallProgressFraction.coerceAtLeast(0.05f)
        else -> 0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(242.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.15f), shape)
            .clickable(onClick = onOpenDetails)
    ) {
        // Full-bleed Widescreen 16:9 Scene Photograph with Midnight Navy vignette fade
        DisneyPlusWidescreenBackdrop(
            catalog = entry.catalog,
            imageAlpha = 0.72f,
            fadeTargetColor = Color(0xFF0F1320),
            modifier = Modifier.fillMaxSize()
        )

        // Bottom-anchored editorial content over the darkened lower vignette
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = slide.kicker,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                color = DisneyPlusCyan
            )

            Text(
                text = cleanSeriesOrMovieTitle,
                fontSize = 21.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DisneyPlusIceWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (subHeadline != null) {
                Text(
                    text = subHeadline,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DisneyPlusSubhead,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = metaLine,
                fontSize = 12.sp,
                color = DisneyPlusSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (barProgress > 0f) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(barProgress.coerceIn(0.04f, 1f))
                            .background(DisneyPlusCyan)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isUnreleasedFuture) {
                    Button(
                        onClick = onAdvance,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DisneyPlusIceWhite,
                            contentColor = Color(0xFF0E111D)
                        ),
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEpisodeStep) "Mark Episode Watched" else "Mark Watched",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DisneyPlusIceWhite,
                            contentColor = Color(0xFF0E111D)
                        ),
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "View Continuity",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x80101522),
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDetails)
                ) {
                    Text(
                        text = "Details",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DisneyPlusIceWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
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
    orgKeyArtByOrg: Map<MarvelOrganization, String?>,
    onSelectOrganization: (MarvelOrganization) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                    val keyArtUrl = orgKeyArtByOrg[spec.org]
                    val tileProgress = if (total <= 0) 0f else (watched.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    val tileShape = RoundedCornerShape(12.dp)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(tileShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF23293D),
                                        Color(0xFF151926)
                                    )
                                )
                            )
                            .border(1.dp, DisneyPlusGlassBorder, tileShape)
                            .clickable { onSelectOrganization(spec.org) }
                    ) {
                        // Subtle darkened studio key-art photograph behind the brand wordmark
                        if (!keyArtUrl.isNullOrBlank()) {
                            val req = remember(keyArtUrl, context) {
                                ImageRequest.Builder(context)
                                    .data(keyArtUrl)
                                    .crossfade(220)
                                    .build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.32f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xE6131724),
                                                Color(0xB3131724),
                                                Color(0x73131724)
                                            )
                                        )
                                    )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = DisneyPlusIceWhite,
                                    modifier = Modifier.size(16.dp)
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
                                        color = DisneyPlusSubhead.copy(alpha = 0.82f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Ultra-thin 2dp bottom cyan progress strip when watching this organization
                        if (tileProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(Color.White.copy(alpha = 0.10f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(tileProgress)
                                        .background(DisneyPlusCyan)
                                )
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
 * Dedicated Disney+ Brand / Organization Collection Page when a user taps one of the 8 studio tiles:
 * Features a full-bleed widescreen 16:9 studio photograph header fading smoothly into the 3-column 2:3 poster grid.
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
    val bannerCatalog: MediaCatalogEntity? = remember(entries) {
        entries.firstOrNull { !it.isWatched && !it.catalog.backdropUrl.isNullOrBlank() }?.catalog
            ?: entries.firstOrNull { !it.catalog.backdropUrl.isNullOrBlank() }?.catalog
            ?: entries.firstOrNull { !it.catalog.posterUrl.isNullOrBlank() }?.catalog
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DisneyPlusBgTop, DisneyPlusBgDeep)
                )
            )
    ) {
        val rowsOfThree = remember(visibleEntries) { visibleEntries.chunked(3) }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Full-bleed Widescreen 16:9 Studio Collection Hero Header
            item(key = "org_hero_header_${organization.name}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                ) {
                    DisneyPlusWidescreenBackdrop(
                        catalog = bannerCatalog,
                        imageAlpha = 0.62f,
                        fadeTargetColor = DisneyPlusBgTop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x880E111D))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = DisneyPlusIceWhite
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (unwatchedOnly) DisneyPlusIceWhite else Color(0x990E111D),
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

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = organization.displayName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DisneyPlusIceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = organization.subtitle,
                            fontSize = 12.5.sp,
                            color = DisneyPlusSubhead,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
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
            }

            items(
                items = rowsOfThree,
                key = { triplet -> "org_row_${triplet.first().catalog.tmdbId}" }
            ) { triplet ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until 3) {
                        val item = triplet.getOrNull(col)
                        if (item != null) {
                            DisneyPlusPosterCard(
                                entry = item,
                                onClick = { onOpenEntryDetail(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(2f / 3f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
