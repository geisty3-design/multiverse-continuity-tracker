package com.multiverse.continuity.domain.placement

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.FractionalSortCalculator
import com.multiverse.continuity.core.model.PlacementSource

/**
 * Deterministic offline / no-API-key fallback placement resolver:
 * 1. Detects sequel / franchise lineage via TMDB `belongs_to_collection` or parent TV series
 *    season lineage to inherit [EarthId] and assign fractional sort keys after the predecessor.
 * 2. Scans title & synopsis for explicit historical or future year/decade references
 *    (e.g., "set in 1964", "in the 1990s") and interpolates between surrounding year anchors.
 * 3. Places undated or future MCU projects chronologically after the present-day MCU Multiverse
 *    Saga anchor (2028/2029 around Avengers: Doomsday & Avengers: Secret Wars) ordered by releaseDate.
 */
class HeuristicTimelinePlacementResolver : TimelinePlacementResolver {

    override suspend fun resolvePlacement(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>,
        batchOffsetIndex: Int
    ): ResolvedTimelinePlacement {
        val chronoSorted = anchors.sortedBy { it.chronologicalSortKey }
        val narrativeSorted = anchors.sortedBy { it.narrativeMultiverseSortKey }
        val chronoKeys = chronoSorted.map { it.chronologicalSortKey }
        val narrativeKeys = narrativeSorted.map { it.narrativeMultiverseSortKey }

        val detectedYear = detectInUniverseYearFromText(candidate.title, candidate.overview)

        // 1. Check TV season or movie collection predecessor lineage first
        val predecessor = findLineagePredecessor(candidate, anchors)
        if (predecessor != null) {
            val releaseYear = parseReleaseYear(candidate.releaseDate)
            val estimatedYear = detectedYear
                ?: when {
                    candidate.seasonNumber != null && predecessor.seasonNumber != null ->
                        maxOf(
                            predecessor.inUniverseYearStart + (candidate.seasonNumber - predecessor.seasonNumber).coerceAtLeast(1),
                            releaseYear ?: (predecessor.inUniverseYearStart + 1)
                        )
                    releaseYear != null && releaseYear > predecessor.inUniverseYearStart -> releaseYear
                    else -> predecessor.inUniverseYearStart + 1
                }

            // If a prequel year is explicitly mentioned (e.g., prequel set decades earlier), place by year;
            // otherwise slot fractionally after the direct predecessor or post-anchor if set in 2028+.
            val chronoKey = if (detectedYear != null && detectedYear < predecessor.inUniverseYearStart) {
                interpolateChronologicalKeyForYear(detectedYear, chronoSorted, batchOffsetIndex)
            } else if (estimatedYear >= PRESENT_MCU_ANCHOR_YEAR && predecessor.earthId == EarthId.EARTH_616) {
                val anchor = chronoSorted.lastOrNull { it.inUniverseYearStart <= estimatedYear } ?: predecessor
                FractionalSortCalculator.afterAnchor(anchor.chronologicalSortKey, chronoKeys, batchOffsetIndex)
            } else {
                FractionalSortCalculator.afterAnchor(predecessor.chronologicalSortKey, chronoKeys, batchOffsetIndex)
            }

            val narrativeAnchor = if (
                predecessor.earthId == EarthId.EARTH_616 &&
                candidate.releaseDate != null &&
                (predecessor.releaseDate == null || candidate.releaseDate > predecessor.releaseDate)
            ) {
                findReleaseWindowNarrativeAnchor(candidate.releaseDate, narrativeSorted) ?: predecessor
            } else {
                predecessor
            }
            val narrativeKey = FractionalSortCalculator.afterAnchor(
                narrativeAnchor.narrativeMultiverseSortKey,
                narrativeKeys,
                batchOffsetIndex
            )

            val lineageLabel = if (candidate.seasonNumber != null) {
                "Season ${candidate.seasonNumber} continuation of ${predecessor.title}"
            } else {
                "Collection sequel following ${predecessor.title}"
            }

            return ResolvedTimelinePlacement(
                earthId = predecessor.earthId,
                inUniverseYearStart = estimatedYear,
                chronologicalSortKey = chronoKey,
                narrativeMultiverseSortKey = narrativeKey,
                placementSource = PlacementSource.AUTO_HEURISTIC,
                placementReasoning = "Heuristic lineage match: $lineageLabel on ${predecessor.earthId.canonicalName} (est. $estimatedYear)."
            )
        }

        // 2. Infer Earth designation from studio, title, and synopsis keywords
        val inferredEarth = inferEarthFromMetadata(candidate)

        // 3. Explicit historical/period year or decade mention in synopsis/title
        if (detectedYear != null) {
            val chronoKey = interpolateChronologicalKeyForYear(detectedYear, chronoSorted, batchOffsetIndex)
            val narrativeKey = if (inferredEarth == EarthId.EARTH_616 && candidate.releaseDate != null) {
                val releaseAnchor = findReleaseWindowNarrativeAnchor(candidate.releaseDate, narrativeSorted)
                if (releaseAnchor != null) {
                    FractionalSortCalculator.afterAnchor(
                        releaseAnchor.narrativeMultiverseSortKey,
                        narrativeKeys,
                        batchOffsetIndex
                    )
                } else {
                    chronoKey
                }
            } else {
                val earthAnchor = narrativeSorted.lastOrNull { it.earthId == inferredEarth }
                if (earthAnchor != null) {
                    FractionalSortCalculator.afterAnchor(
                        earthAnchor.narrativeMultiverseSortKey,
                        narrativeKeys,
                        batchOffsetIndex
                    )
                } else {
                    chronoKey
                }
            }

            return ResolvedTimelinePlacement(
                earthId = inferredEarth,
                inUniverseYearStart = detectedYear,
                chronologicalSortKey = chronoKey,
                narrativeMultiverseSortKey = narrativeKey,
                placementSource = PlacementSource.AUTO_HEURISTIC,
                placementReasoning = "Detected period setting ($detectedYear) in synopsis; interpolated between chronological anchors on ${inferredEarth.canonicalName}."
            )
        }

        // 4. Undated / Future MCU project fallback -> place after present-day Doomsday/Secret Wars anchor (2028/2029) ordered by releaseDate
        val releaseYear = parseReleaseYear(candidate.releaseDate)
        val estimatedFutureYear = when {
            releaseYear != null && releaseYear >= PRESENT_MCU_ANCHOR_YEAR -> releaseYear + 1
            else -> DEFAULT_POST_SECRET_WARS_YEAR
        }

        val presentAnchorChrono = chronoSorted.maxByOrNull { it.chronologicalSortKey }
        val presentAnchorNarrative = narrativeSorted.maxByOrNull { it.narrativeMultiverseSortKey }
        val releaseOrderFraction = computeReleaseDateOffset(candidate.releaseDate, batchOffsetIndex)

        val baseChrono = presentAnchorChrono?.chronologicalSortKey ?: 1000.0
        val baseNarrative = presentAnchorNarrative?.narrativeMultiverseSortKey ?: 1000.0

        return ResolvedTimelinePlacement(
            earthId = inferredEarth,
            inUniverseYearStart = estimatedFutureYear,
            chronologicalSortKey = baseChrono + releaseOrderFraction,
            narrativeMultiverseSortKey = baseNarrative + releaseOrderFraction,
            placementSource = PlacementSource.AUTO_HEURISTIC,
            placementReasoning = "Future/undated ${inferredEarth.canonicalName} project placed after the 2028–2029 Doomsday/Secret Wars anchor, ordered by release date (${candidate.releaseDate ?: "TBA"})."
        )
    }

    private fun findLineagePredecessor(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>
    ): TimelineAnchorSummary? {
        if (candidate.parentSeriesTmdbId != null) {
            val seriesMatches = anchors.filter { it.parentSeriesTmdbId == candidate.parentSeriesTmdbId }
            if (seriesMatches.isNotEmpty()) {
                val targetSeason = candidate.seasonNumber ?: Int.MAX_VALUE
                return seriesMatches
                    .filter { (it.seasonNumber ?: 0) < targetSeason }
                    .maxByOrNull { it.seasonNumber ?: 0 }
                    ?: seriesMatches.maxByOrNull { it.narrativeMultiverseSortKey }
            }
        }
        if (candidate.collectionId != null) {
            val collectionMatches = anchors.filter { it.collectionId == candidate.collectionId }
            if (collectionMatches.isNotEmpty()) {
                return collectionMatches
                    .filter { anchor ->
                        candidate.releaseDate == null ||
                            anchor.releaseDate == null ||
                            anchor.releaseDate <= candidate.releaseDate
                    }
                    .maxByOrNull { it.narrativeMultiverseSortKey }
                    ?: collectionMatches.maxByOrNull { it.narrativeMultiverseSortKey }
            }
        }
        return null
    }

    internal fun detectInUniverseYearFromText(title: String, overview: String): Int? {
        val combined = "$title. $overview"

        // Explicit contextual year phrases: "in 1995", "set in 1962", "during 1944", "year 2099"
        val contextualYearMatch = CONTEXTUAL_YEAR_REGEX.find(combined)
        if (contextualYearMatch != null) {
            val year = contextualYearMatch.groupValues[1].toIntOrNull()
            if (year != null && year in 1910..2099) return year
        }

        // Decade mentions: "1940s", "1960s", "'90s"
        val fullDecadeMatch = FULL_DECADE_REGEX.find(combined)
        if (fullDecadeMatch != null) {
            val decadeStart = fullDecadeMatch.groupValues[1].toIntOrNull()
            if (decadeStart != null && decadeStart in 1920..2090) {
                return decadeStart + 5
            }
        }

        val shortDecadeMatch = SHORT_DECADE_REGEX.find(combined)
        if (shortDecadeMatch != null) {
            val twoDigit = shortDecadeMatch.groupValues[1].toIntOrNull()
            if (twoDigit != null && twoDigit in 40..90) {
                return 1900 + twoDigit + 5
            }
        }

        return null
    }

    private fun inferEarthFromMetadata(candidate: DiscoveredTmdbCandidate): EarthId {
        val text = "${candidate.title} ${candidate.overview} ${candidate.productionStudio} ${candidate.collectionName.orEmpty()}".lowercase()
        return when {
            text.contains("spider-verse") || text.contains("spider-society") ||
                text.contains("miles morales") || text.contains("spider-punk") -> EarthId.SPIDER_VERSE
            text.contains("time variance authority") || text.contains("tva") ||
                text.contains("the void") -> EarthId.TVA_VOID
            text.contains("earth-10005") -> EarthId.EARTH_10005
            text.contains("earth-96283") -> EarthId.EARTH_96283
            text.contains("earth-120703") -> EarthId.EARTH_120703
            text.contains("x-men '97") || text.contains("friendly neighborhood spider-man") ||
                text.contains("what if") || text.contains("marvel zombies") ||
                text.contains("earth-828") -> EarthId.ALTERNATE
            candidate.companyIds.contains(420) || text.contains("marvel studios") -> EarthId.EARTH_616
            candidate.companyIds.contains(13252) || text.contains("marvel animation") -> EarthId.ALTERNATE
            else -> EarthId.EARTH_616
        }
    }

    private fun interpolateChronologicalKeyForYear(
        year: Int,
        chronoSorted: List<TimelineAnchorSummary>,
        batchOffsetIndex: Int
    ): Double {
        if (chronoSorted.isEmpty()) return 10.0 + batchOffsetIndex
        val before = chronoSorted.lastOrNull { it.inUniverseYearStart <= year }
        val after = chronoSorted.firstOrNull { it.inUniverseYearStart > year }
        return when {
            before == null -> FractionalSortCalculator.between(null, after?.chronologicalSortKey)
            after == null -> FractionalSortCalculator.afterAnchor(
                before.chronologicalSortKey,
                chronoSorted.map { it.chronologicalSortKey },
                batchOffsetIndex
            )
            else -> FractionalSortCalculator.afterAnchor(
                before.chronologicalSortKey,
                chronoSorted.map { it.chronologicalSortKey },
                batchOffsetIndex
            )
        }
    }

    private fun findReleaseWindowNarrativeAnchor(
        releaseDate: String,
        narrativeSorted: List<TimelineAnchorSummary>
    ): TimelineAnchorSummary? {
        return narrativeSorted
            .filter { it.earthId == EarthId.EARTH_616 && it.releaseDate != null && it.releaseDate <= releaseDate }
            .maxByOrNull { it.releaseDate.orEmpty() }
    }

    private fun parseReleaseYear(releaseDate: String?): Int? =
        releaseDate?.take(4)?.toIntOrNull()

    /**
     * Produces a deterministic, monotonically increasing positive offset from `releaseDate`
     * so multiple undated/future MCU titles stay ordered by release date after Secret Wars.
     */
    private fun computeReleaseDateOffset(releaseDate: String?, batchOffsetIndex: Int): Double {
        if (releaseDate.isNullOrBlank() || releaseDate.length < 10) {
            // Undated TBA items sit after dated future items
            return 50.0 + ((batchOffsetIndex + 1) * 0.5)
        }
        val year = releaseDate.substring(0, 4).toIntOrNull() ?: 2029
        val month = releaseDate.substring(5, 7).toIntOrNull() ?: 12
        val day = releaseDate.substring(8, 10).toIntOrNull() ?: 31
        val monthsSince2027 = ((year - 2027).coerceAtLeast(0) * 12) + month
        return (monthsSince2027 * 0.5) + (day * 0.01) + (batchOffsetIndex * 0.001)
    }

    companion object {
        const val PRESENT_MCU_ANCHOR_YEAR = 2028
        const val DEFAULT_POST_SECRET_WARS_YEAR = 2029

        private val CONTEXTUAL_YEAR_REGEX = Regex(
            pattern = """\b(?:in|set in|during|circa|year|summer of|winter of|spring of|fall of)\s+(19[2-9]\d|20[0-9]\d)\b""",
            option = RegexOption.IGNORE_CASE
        )
        private val FULL_DECADE_REGEX = Regex(
            pattern = """\b(19[2-9]0|20[0-3]0)s\b""",
            option = RegexOption.IGNORE_CASE
        )
        private val SHORT_DECADE_REGEX = Regex(
            pattern = """\b(?:the\s+)?'([4-9]0)s\b""",
            option = RegexOption.IGNORE_CASE
        )
    }
}
