package com.multiverse.continuity.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate

/**
 * Disney+-style 2:3 Poster Thumbnail:
 * - Smooth Coil crossfade `AsyncImage` filling edge-to-edge when `posterUrl` is available.
 * - Clean, editorial dark midnight-navy key-art card (with subtle atmospheric spotlight,
 *   studio kicker, clean centered movie/series title, and release year) while offline or loading —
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
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.maxDimension * 0.75f
                ),
                radius = size.maxDimension * 0.75f,
                center = Offset(size.width * 0.85f, size.height * 0.15f)
            )
        }

        // Clean editorial poster typography underneath (visible offline or before image loads)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = studioKicker,
                fontSize = 6.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = DisneyPlusSlate.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = cleanDisplayTitle,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusIceWhite,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = releaseYear,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DisneyPlusSlate.copy(alpha = 0.75f),
                maxLines = 1
            )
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
                modifier = Modifier.fillMaxSize()
            )
            // Subtle glass inner rim over real poster art
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            )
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

        // Bottom gradient scrim for progress bar / split episode pill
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

        // Watched checkmark pill in bottom-right corner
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

        // Thin Disney+ cyan bottom progress bar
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
