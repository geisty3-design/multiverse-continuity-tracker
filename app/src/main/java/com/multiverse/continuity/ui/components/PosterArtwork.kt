package com.multiverse.continuity.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.ui.theme.badgeColor

/**
 * Renders either the live TMDB poster via Coil or a stylized Earth-tinted Marvel Multiverse
 * monogram emblem card when offline / before TMDB sync — eliminating blank gray placeholder boxes.
 */
@Composable
fun MultiversePosterThumbnail(
    catalog: MediaCatalogEntity,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val earthAccent = catalog.earthId.badgeColor()
    val monogram = remember(catalog.title) {
        catalog.title
            .replace(Regex("""\(.*?\)"""), "")
            .split(" ", ":", "-")
            .mapNotNull { token ->
                val clean = token.trim().filter { it.isLetterOrDigit() }
                if (clean.isEmpty() || clean.lowercase() in setOf("the", "of", "and", "in", "to", "a")) {
                    null
                } else {
                    clean.first().uppercaseChar()
                }
            }
            .take(3)
            .joinToString("")
            .ifBlank { "MCU" }
    }
    val earthShort = when (catalog.earthId) {
        EarthId.EARTH_616 -> "616"
        EarthId.EARTH_828 -> "828"
        EarthId.EARTH_10005 -> "10005"
        EarthId.EARTH_96283 -> "96283"
        EarthId.EARTH_120703 -> "120703"
        EarthId.EARTH_1610B -> "1610B"
        EarthId.SPIDER_VERSE -> "SV"
        EarthId.EARTH_92131 -> "92131"
        EarthId.EARTH_8096 -> "8096"
        EarthId.EARTH_26496 -> "26496"
        EarthId.TVA_VOID -> "TVA"
        EarthId.ALTERNATE -> "ALT"
    }
    val typeCode = when (catalog.mediaType) {
        MediaType.MOVIE -> "FILM"
        MediaType.TV -> "TV"
        MediaType.SPECIAL -> "SPCL"
        MediaType.SHORT -> "1-SHOT"
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        earthAccent.copy(alpha = 0.36f),
                        Color(0xFF141826),
                        Color(0xFF0B0E17)
                    )
                )
            )
            .border(1.dp, earthAccent.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center
    ) {
        // Stylized offline vector/monogram crest underneath (and visible whenever posterUrl is null/offline)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = earthShort,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                color = earthAccent,
                maxLines = 1
            )
            Text(
                text = monogram,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
            Text(
                text = typeCode,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFCBD5E1),
                maxLines = 1
            )
        }

        if (!catalog.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = catalog.posterUrl,
                contentDescription = "${catalog.title} poster",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
