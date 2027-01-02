package com.multiverse.continuity.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator
import com.multiverse.continuity.ui.theme.DisneyPlusBgDeep
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate

/**
 * Calm Midnight-Navy subtle shimmer placeholder shown briefly while Coil fetches a poster or still
 * for the first time before it lands in the 250 MB disk cache.
 */
@Composable
fun DisneyPlusMidnightShimmer(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "disneyShimmer")
    val progress by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF151926),
                    Color(0xFF232A3E),
                    Color(0xFF151926)
                ),
                start = Offset(x = progress * 400f, y = 0f),
                end = Offset(x = (progress + 0.5f) * 400f, y = 260f)
            )
        )
    )
}

/**
 * Disney+-style 2:3 Poster Thumbnail:
 * - Smooth Coil crossfade `AsyncImage` filling edge-to-edge when `posterUrl` is available,
 *   with a calm Midnight Navy shimmer while loading.
 * - Clean, editorial dark midnight-navy key-art card (with subtle atmospheric spotlight,
 *   studio kicker, clean centered movie/series title, and release year) while offline —
 *   no clashing rainbow borders or cryptic codes.
 */
@Composable
fun MultiversePosterThumbnail(
    catalog: MediaCatalogEntity,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val org = remember(catalog.tmdbId) { MarvelOrganization.fromCatalog(catalog) }

    val cleanDisplayTitle = remember(catalog.title) {
        catalog.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .trim()
    }
    val releaseYear = remember(catalog.releaseDate, catalog.inUniverseYearStart) {
        catalog.releaseDate?.take(4)?.takeIf { it.length == 4 }
            ?: catalog.inUniverseYearStart.toString()
    }
    val studioKicker = remember(org) {
        when (org) {
            MarvelOrganization.MARVEL_STUDIOS -> "MARVEL STUDIOS"
            MarvelOrganization.MARVEL_ANIMATION -> "ANIMATION"
            MarvelOrganization.ABC_MARVEL_TV -> "MARVEL TV"
            MarvelOrganization.NETFLIX_DEFENDERS -> "DEFENDERS"
            MarvelOrganization.HULU_FREEFORM_TV -> "MARVEL SERIES"
            MarvelOrganization.FOX_MUTANTS_FF -> "MUTANT LEGACY"
            MarvelOrganization.SONY_SPIDER_VERSE -> "SPIDER-VERSE"
            MarvelOrganization.LEGACY_PARTNERS -> "LEGACY"
        }
    }
    val subtleGlow = remember(org) {
        when (org) {
            MarvelOrganization.MARVEL_STUDIOS -> Color(0xFF2B4C7E)
            MarvelOrganization.MARVEL_ANIMATION -> Color(0xFF3B2F6E)
            MarvelOrganization.ABC_MARVEL_TV -> Color(0xFF1F4E68)
            MarvelOrganization.NETFLIX_DEFENDERS -> Color(0xFF4D2234)
            MarvelOrganization.FOX_MUTANTS_FF -> Color(0xFF3C3859)
            MarvelOrganization.SONY_SPIDER_VERSE -> Color(0xFF3A285C)
            else -> Color(0xFF26334D)
        }
    }

    var isImageLoading by remember(catalog.posterUrl) {
        mutableStateOf(!catalog.posterUrl.isNullOrBlank())
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF20263A),
                        Color(0xFF141825),
                        Color(0xFF0C0F18)
                    )
                )
            )
            .border(1.dp, DisneyPlusGlassBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top-right radial theatrical spotlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        subtleGlow.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.18f),
                    radius = size.maxDimension * 0.7f
                ),
                radius = size.maxDimension * 0.7f,
                center = Offset(size.width * 0.78f, size.height * 0.18f)
            )
        }

        // Clean editorial fallback typography (visible when offline or before image draws)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = studioKicker,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = DisneyPlusSlate.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = cleanDisplayTitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 14.sp,
                color = DisneyPlusIceWhite,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = releaseYear,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DisneyPlusSlate.copy(alpha = 0.75f),
                maxLines = 1
            )
        }

        if (isImageLoading) {
            DisneyPlusMidnightShimmer(modifier = Modifier.fillMaxSize())
        }

        if (!catalog.posterUrl.isNullOrBlank()) {
            val imageReq = remember(catalog.posterUrl, context) {
                ImageRequest.Builder(context)
                    .data(catalog.posterUrl)
                    .crossfade(220)
                    .build()
            }
            AsyncImage(
                model = imageReq,
                contentDescription = "${catalog.title} poster",
                contentScale = ContentScale.Crop,
                onSuccess = { isImageLoading = false },
                onError = { isImageLoading = false },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            )
        }
    }
}

/**
 * Disney+ Widescreen 16:9 Cinematic Scene Backdrop:
 * Prefers `catalog.backdropUrl` (true landscape scene photography) and gracefully falls back
 * to `catalog.posterUrl` with deepened atmospheric Midnight Navy top/bottom vignettes.
 */
@Composable
fun DisneyPlusWidescreenBackdrop(
    catalog: MediaCatalogEntity?,
    modifier: Modifier = Modifier,
    imageAlpha: Float = 0.68f,
    fadeTargetColor: Color = DisneyPlusBgTop
) {
    val context = LocalContext.current
    val bestUrl = remember(catalog?.backdropUrl, catalog?.posterUrl) {
        catalog?.backdropUrl?.takeIf { it.isNotBlank() }
            ?: catalog?.posterUrl?.takeIf { it.isNotBlank() }
    }
    val usingBackdrop = remember(catalog?.backdropUrl) {
        !catalog?.backdropUrl.isNullOrBlank()
    }
    var isLoading by remember(bestUrl) { mutableStateOf(!bestUrl.isNullOrBlank()) }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1E3250),
                    Color(0xFF162137),
                    fadeTargetColor
                )
            )
        )
    ) {
        // Atmospheric radial cyan/indigo spotlight when offline
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DisneyPlusCyan.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.72f, size.height * 0.24f),
                    radius = size.maxDimension * 0.72f
                ),
                radius = size.maxDimension * 0.72f,
                center = Offset(size.width * 0.72f, size.height * 0.24f)
            )
        }

        if (isLoading) {
            DisneyPlusMidnightShimmer(modifier = Modifier.fillMaxSize())
        }

        if (!bestUrl.isNullOrBlank()) {
            val req = remember(bestUrl, context) {
                ImageRequest.Builder(context)
                    .data(bestUrl)
                    .crossfade(260)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = catalog?.title,
                contentScale = ContentScale.Crop,
                alignment = if (usingBackdrop) Alignment.Center else Alignment.TopCenter,
                onSuccess = { isLoading = false },
                onError = { isLoading = false },
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (usingBackdrop) imageAlpha else (imageAlpha * 0.78f))
            )
        }

        // Authentic Disney+ top-and-bottom Midnight Navy theatrical vignette fade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to fadeTargetColor.copy(alpha = 0.35f),
                            0.35f to Color.Transparent,
                            0.68f to fadeTargetColor.copy(alpha = 0.72f),
                            1.0f to fadeTargetColor
                        )
                    )
                )
        )
    }
}

/**
 * Disney+ 16:9 Rounded Episode Still Thumbnail (default 104x58dp) for inline Timeline & Detail episode rows:
 * - Shows official 16:9 episode still (from TMDB `stillUrl`, zero-key Wikipedia landscape stills pool, or series backdrop)
 * - Subtle `E17` corner badge + thin 2.5dp bottom `#22D3EE` cyan progress bar when watched or active Next Up
 * - Zero text clutter
 */
@Composable
fun DisneyPlusEpisodeStillThumbnail(
    catalog: MediaCatalogEntity,
    episodeNumber: Int,
    isWatched: Boolean,
    isCurrentNextEp: Boolean,
    persistedStillUrl: String? = null,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val stillUrl = remember(catalog.tmdbId, catalog.backdropUrl, catalog.posterUrl, episodeNumber, persistedStillUrl) {
        ZeroKeyPosterHydrator.resolveBestEpisodeStillUrl(
            catalog = catalog,
            episodeNumber = episodeNumber,
            persistedEpisodeStillUrl = persistedStillUrl
        )
    }
    var isLoading by remember(stillUrl) { mutableStateOf(!stillUrl.isNullOrBlank()) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D2538), DisneyPlusBgDeep)
                )
            )
            .border(
                width = 1.dp,
                color = if (isCurrentNextEp) DisneyPlusCyan.copy(alpha = 0.60f) else DisneyPlusGlassBorder,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            DisneyPlusMidnightShimmer(modifier = Modifier.fillMaxSize())
        }

        if (!stillUrl.isNullOrBlank()) {
            val req = remember(stillUrl, context) {
                ImageRequest.Builder(context)
                    .data(stillUrl)
                    .crossfade(200)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = "Episode $episodeNumber still",
                contentScale = ContentScale.Crop,
                onSuccess = { isLoading = false },
                onError = { isLoading = false },
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isWatched) 0.58f else 0.94f)
            )
        } else {
            Text(
                text = "E$episodeNumber",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusSlate
            )
        }

        // Bottom subtle vignette for legibility
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(22.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )

        // Subtle center play icon on the active Next Up episode, or quiet corner E# pill
        if (isCurrentNextEp && !isWatched) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xBF0E111D))
                    .border(1.dp, DisneyPlusCyan.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = DisneyPlusIceWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Text(
            text = "E$episodeNumber",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = DisneyPlusIceWhite.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = if (isWatched || isCurrentNextEp) 5.dp else 3.dp)
        )

        // Thin Disney+ cyan bottom progress bar on watched or active episode
        if (isWatched || isCurrentNextEp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.20f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (isWatched) 1f else 0.18f)
                        .background(DisneyPlusCyan)
                )
            }
        }
    }
}

/**
 * Disney+ Carousel Poster Tile (2:3 ratio) with subtle bottom cyan progress bar
 * and minimal watched corner checkmark.
 */
@Composable
fun DisneyPlusPosterCard(
    entry: TimelineEntryRelation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val progress = when {
        entry.isWatched -> 1f
        entry.isTvMultiEpisode -> entry.episodeProgressFraction
        else -> 0f
    }

    Box(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        MultiversePosterThumbnail(
            catalog = entry.catalog,
            cornerRadius = cornerRadius,
            modifier = Modifier.fillMaxSize()
        )

        if (progress > 0f || entry.catalog.episodeRangeLabel.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
        }

        if (entry.catalog.episodeRangeLabel.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC0E111D))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = entry.catalog.episodeRangeLabel,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DisneyPlusIceWhite,
                    maxLines = 1
                )
            }
        }

        if (entry.isWatched) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 7.dp, bottom = 9.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(DisneyPlusCyan),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Watched",
                    tint = Color(0xFF06202A),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                        .background(DisneyPlusCyan)
                )
            }
        }
    }
}
