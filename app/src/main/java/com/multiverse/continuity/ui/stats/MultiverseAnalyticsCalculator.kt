package com.multiverse.continuity.ui.stats

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

enum class MedalTier(val label: String, val badgeHexRgb: Int) {
    NONE("Locked", 0xFF64748B.toInt()),
    BRONZE("Bronze", 0xFFD97706.toInt()),
    SILVER("Silver", 0xFFCBD5E1.toInt()),
    GOLD("Gold", 0xFFFBBF24.toInt())
}

data class TieredAchievementStatus(
    val id: String,
    val title: String,
    val description: String,
    val currentValue: Int,
    val bronzeTarget: Int,
    val silverTarget: Int,
    val goldTarget: Int,
    val tier: MedalTier
) {
    val nextTarget: Int
        get() = when (tier) {
            MedalTier.NONE -> bronzeTarget
            MedalTier.BRONZE -> silverTarget
            MedalTier.SILVER -> goldTarget
            MedalTier.GOLD -> goldTarget
        }.coerceAtLeast(1)

    val progressFraction: Float
        get() = (currentValue.toFloat() / goldTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class VelocityForecastReport(
    val blocksLast30Days: Int,
    val minutesLast30Days: Int,
    val remainingMinutes: Int,
    val weeklyHoursPace: Float,
    val estimatedDaysRemaining: Int?,
    val projectedCompletionDate: LocalDate?
)

data class CreatorAffinityRow(
    val creatorName: String,
    val roleSubtitle: String,
    val watchedCount: Int,
    val totalCount: Int,
    val averageRating: Float?
)

data class WatchTagLeaderboardRow(
    val tag: String,
    val sessionCount: Int,
    val hoursShared: Int,
    val averageRating: Float?
)

data class SagaSparklinePoint(
    val shortLabel: String,
    val fullName: String,
    val averageRating: Float,
    val ratedCount: Int
)

object MultiverseAnalyticsCalculator {

    private val CREATOR_CATALOG_CREDITS: List<Triple<String, String, List<String>>> = listOf(
        Triple(
            "Anthony & Joe Russo",
            "Winter Soldier, Civil War, Infinity War, Endgame, Doomsday & Secret Wars",
            listOf("movie:100402", "movie:271110", "movie:299536", "movie:299534", "movie:1003596", "movie:1003598")
        ),
        Triple(
            "James Gunn",
            "Guardians of the Galaxy Vol. 1–3 & Holiday Special",
            listOf("movie:118340", "movie:283995", "special:774752", "movie:447365")
        ),
        Triple(
            "Ryan Coogler",
            "Black Panther, Wakanda Forever & Eyes of Wakanda",
            listOf("movie:284054", "movie:505642", "tv:241259:s1")
        ),
        Triple(
            "Sam Raimi",
            "Spider-Man Trilogy (Earth-96283) & Multiverse of Madness",
            listOf("movie:557", "movie:558", "movie:559", "movie:453395")
        ),
        Triple(
            "Jon Watts & Destin Daniel Cretton",
            "Homecoming Trilogy, Shang-Chi & Spider-Man: Brand New Day",
            listOf("movie:315635", "movie:429617", "movie:634649", "movie:566525", "movie:969681")
        ),
        Triple(
            "Matt Shakman & Jac Schaeffer",
            "WandaVision, Agatha All Along & The Fantastic Four: First Steps",
            listOf("tv:85271:s1", "tv:138501:s1", "movie:617126")
        ),
        Triple(
            "Michael Waldron, Kate Herron & Benson/Moorhead",
            "Loki S1–S2 & Moon Knight",
            listOf("tv:84958:s1", "tv:84958:s2", "tv:92749:s1")
        ),
        Triple(
            "Shawn Levy, Rhett Reese & Paul Wernick",
            "Deadpool Trilogy & Deadpool & Wolverine",
            listOf("movie:293660", "movie:383498", "movie:533535")
        ),
        Triple(
            "James Mangold & Matthew Vaughn",
            "X-Men: First Class, The Wolverine & Logan",
            listOf("movie:49538", "movie:76170", "movie:263115")
        ),
        Triple(
            "Drew Goddard, Erik Oleson & Dario Scardapane",
            "Daredevil S1–S3, The Punisher & Daredevil: Born Again",
            listOf("tv:61889:s1", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:61889:s3", "tv:67178:s1", "tv:202555:s1", "tv:202555:s2")
        ),
        Triple(
            "Jed Whedon & Maurissa Tancharoen",
            "Agents of S.H.I.E.L.D. S1–S7",
            listOf("tv:1403:s1", "tv:1403:s1:e8-16", "tv:1403:s1:e17-22", "tv:1403:s2", "tv:1403:s3", "tv:1403:s4", "tv:1403:s5", "tv:1403:s7:e13")
        ),
        Triple(
            "Phil Lord, Chris Miller & Joaquim Dos Santos",
            "Into the Spider-Verse & Across the Spider-Verse",
            listOf("movie:324857", "movie:569094")
        ),
        Triple(
            "Jake Schreier",
            "Thunderbolts* (The New Avengers)",
            listOf("movie:986056")
        ),
        Triple(
            "Taika Waititi & Kenneth Branagh",
            "Thor, Thor: Ragnarok & Love and Thunder",
            listOf("movie:10195", "movie:284053", "movie:616037")
        )
    )

    /**
     * Wave 9 #1: Computes 30-day viewing velocity and projected 100% completion calendar date.
     */
    fun computeVelocityForecast(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): VelocityForecastReport {
        val windowStart = today.minusDays(29)
        var recentBlocks = 0
        var recentMinutes = 0

        for (entry in activeEntries) {
            val ws = entry.watchState ?: continue
            val firstDate = ws.watchedDate?.takeIf { it.length >= 10 }
                ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
            if (ws.isWatched && firstDate != null && !firstDate.isBefore(windowStart) && !firstDate.isAfter(today)) {
                recentBlocks++
                recentMinutes += entry.catalog.runtimeMinutes.coerceAtLeast(15)
            }
            for (rwRaw in ws.rewatchHistoryDates) {
                val rwDate = rwRaw.takeIf { it.length >= 10 }
                    ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
                if (rwDate != null && !rwDate.isBefore(windowStart) && !rwDate.isAfter(today)) {
                    recentBlocks++
                    recentMinutes += entry.catalog.runtimeMinutes.coerceAtLeast(15)
                }
            }
        }

        val remainingMinutes = activeEntries.sumOf { it.remainingRuntimeMinutes }
        val dailyMinutesAvg = recentMinutes / 30.0
        val weeklyHours = ((dailyMinutesAvg * 7.0) / 60.0).toFloat()

        val estDays = when {
            remainingMinutes <= 0 -> 0
            dailyMinutesAvg >= 5.0 -> ceil(remainingMinutes / dailyMinutesAvg).toInt().coerceIn(1, 3650)
            else -> null
        }

        return VelocityForecastReport(
            blocksLast30Days = recentBlocks,
            minutesLast30Days = recentMinutes,
            remainingMinutes = remainingMinutes,
            weeklyHoursPace = weeklyHours,
            estimatedDaysRemaining = estDays,
            projectedCompletionDate = estDays?.let { today.plusDays(it.toLong()) }
        )
    }

    /**
     * Wave 9 #2: Ranks favorite Marvel directors and showrunners by personal average star rating & watched count.
     */
    fun computeCreatorAffinity(activeEntries: List<TimelineEntryRelation>): List<CreatorAffinityRow> {
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        return CREATOR_CATALOG_CREDITS.mapNotNull { (creator, subtitle, ids) ->
            val matched = ids.mapNotNull { byId[it] }
            if (matched.isEmpty()) return@mapNotNull null
            val watched = matched.filter { it.isWatched }
            val ratings = matched.mapNotNull { it.watchState?.personalRating }
            val avg = if (ratings.isNotEmpty()) ratings.average().toFloat() else null
            CreatorAffinityRow(
                creatorName = creator,
                roleSubtitle = subtitle,
                watchedCount = watched.size,
                totalCount = matched.size,
                averageRating = avg
            )
        }.sortedWith(
            compareByDescending<CreatorAffinityRow> { it.averageRating ?: -1f }
                .thenByDescending { it.watchedCount }
        )
    }

    /**
     * Wave 8 #5: Co-Watcher & Context Tag Leaderboards (`watchedWithTags`).
     */
    fun computeWatchTagLeaderboards(activeEntries: List<TimelineEntryRelation>): List<WatchTagLeaderboardRow> {
        val tagBuckets = mutableMapOf<String, MutableList<TimelineEntryRelation>>()
        for (entry in activeEntries) {
            val tags = entry.watchState?.watchedWithTags.orEmpty()
            for (raw in tags) {
                val clean = raw.trim()
                if (clean.isNotEmpty()) {
                    tagBuckets.getOrPut(clean) { mutableListOf() }.add(entry)
                }
            }
        }
        return tagBuckets.entries.map { (tag, items) ->
            val ratings = items.mapNotNull { it.watchState?.personalRating }
            WatchTagLeaderboardRow(
                tag = tag,
                sessionCount = items.size,
                hoursShared = items.sumOf { it.watchedRuntimeMinutes } / 60,
                averageRating = if (ratings.isNotEmpty()) ratings.average().toFloat() else null
            )
        }.sortedWith(
            compareByDescending<WatchTagLeaderboardRow> { it.sessionCount }
                .thenByDescending { it.hoursShared }
        )
    }

    /**
     * Wave 9 #3: Saga & Era Average Rating Sparkline points.
     */
    fun computeSagaRatingSparkline(activeEntries: List<TimelineEntryRelation>): List<SagaSparklinePoint> {
        val orderedSagas = listOf(
            "Infinity" to "Infinity Saga",
            "ABC/TV" to "Marvel Television (ABC/Hulu)",
            "Defenders" to "Defenders Saga",
            "Mutants" to "Fox Mutant Saga",
            "Spidey" to "Spider-Man & Sony Multiverse",
            "Multiverse" to "Multiverse Saga"
        )
        return orderedSagas.mapNotNull { (short, sagaName) ->
            val rated = activeEntries.filter {
                it.catalog.sagaName == sagaName && it.watchState?.personalRating != null
            }
            if (rated.isEmpty()) null
            else SagaSparklinePoint(
                shortLabel = short,
                fullName = sagaName,
                averageRating = rated.mapNotNull { it.watchState?.personalRating }.average().toFloat(),
                ratedCount = rated.size
            )
        }
    }

    /**
     * Wave 9 #6: Trailing 84-day (12-week) viewing activity counts by ISO date.
     */
    fun computeDailyHeatmapCounts(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): List<Pair<LocalDate, Int>> {
        val counts = mutableMapOf<LocalDate, Int>()
        for (entry in activeEntries) {
            val ws = entry.watchState ?: continue
            ws.watchedDate?.takeIf { it.length >= 10 }?.let { raw ->
                runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()?.let { d ->
                    counts[d] = (counts[d] ?: 0) + 1
                }
            }
            ws.rewatchHistoryDates.forEach { raw ->
                if (raw.length >= 10) {
                    runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()?.let { d ->
                        counts[d] = (counts[d] ?: 0) + 1
                    }
                }
            }
        }
        val start = today.minusDays(83)
        return (0L..83L).map { offset ->
            val day = start.plusDays(offset)
            day to (counts[day] ?: 0)
        }
    }

    private fun tierForProgress(cur: Int, b: Int, s: Int, g: Int): MedalTier = when {
        cur >= g -> MedalTier.GOLD
        cur >= s -> MedalTier.SILVER
        cur >= b -> MedalTier.BRONZE
        else -> MedalTier.NONE
    }

    /**
     * Wave 9 #5: 25 Tiered Bronze / Silver / Gold Multiverse Continuity Achievements.
     */
    fun computeTieredAchievements(activeEntries: List<TimelineEntryRelation>): List<TieredAchievementStatus> {
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        val watchedAll = activeEntries.count { it.isWatched }
        val hoursWatched = activeEntries.sumOf { it.watchedRuntimeMinutes } / 60
        val filmsWatched = activeEntries.count { it.catalog.mediaType == MediaType.MOVIE && it.isWatched }
        val tvEpsWatched = activeEntries.filter { it.catalog.mediaType == MediaType.TV }.sumOf { it.effectiveWatchedEpisodes }
        val oneShotsWatched = activeEntries.count { (it.catalog.mediaType == MediaType.SHORT || it.catalog.mediaType == MediaType.SPECIAL) && it.isWatched }

        val infinityWatched = activeEntries.count { it.catalog.sagaName == "Infinity Saga" && it.isWatched }
        val infinityTotal = activeEntries.count { it.catalog.sagaName == "Infinity Saga" }.coerceAtLeast(1)
        val multiverseWatched = activeEntries.count { it.catalog.sagaName == "Multiverse Saga" && it.isWatched }
        val defendersWatched = activeEntries.count { (it.catalog.sagaName == "Defenders Saga" || it.catalog.title.contains("Born Again")) && it.isWatched }
        val shieldWatched = activeEntries.count { (it.catalog.title.contains("S.H.I.E.L.D.") || it.catalog.title.contains("Agent Carter")) && it.isWatched }
        val mutantsWatched = activeEntries.count { (it.catalog.earthId == EarthId.EARTH_10005 || it.catalog.title.contains("X-Men")) && it.isWatched }
        val spideyWatched = activeEntries.count { (it.catalog.title.contains("Spider") || it.catalog.earthId in setOf(EarthId.EARTH_96283, EarthId.EARTH_120703, EarthId.SPIDER_VERSE)) && it.isWatched }
        val tvaWatched = activeEntries.count { (it.catalog.earthId == EarthId.TVA_VOID || it.catalog.title.contains("Loki")) && it.isWatched }
        val animatedWatched = activeEntries.count { (it.catalog.productionStudio.contains("Animation", ignoreCase = true) || it.catalog.earthId == EarthId.SPIDER_VERSE) && it.isWatched }
        val bladeGhostLegacy = activeEntries.count { (it.catalog.title.contains("Blade") || it.catalog.title.contains("Ghost Rider") || it.catalog.title.contains("Fantastic Four")) && it.isWatched }

        val stingersChecked = activeEntries.count { it.watchState?.midCreditsWatched == true || it.watchState?.postCreditsWatched == true }
        val rewatchesTotal = activeEntries.sumOf { it.watchState?.rewatchCount ?: 0 }
        val ratedTotal = activeEntries.count { it.watchState?.personalRating != null }
        val notesTotal = activeEntries.count { !it.watchState?.continuityNotes.isNullOrBlank() }
        val tagsUsedTotal = activeEntries.flatMap { it.watchState?.watchedWithTags.orEmpty() }.distinct().size
        val starredEpsTotal = activeEntries.sumOf { it.watchState?.starredEpisodeNumbers?.size ?: 0 }
        val ownedDiscTotal = activeEntries.count { it.watchState?.ownedFormats?.isNotEmpty() == true }
        val pinnedTotal = activeEntries.count { it.isUserPinned }

        val doomsdayReqs = byId["movie:1003596"]?.catalog?.prerequisiteTmdbIds.orEmpty()
        val doomsdayDone = doomsdayReqs.count { byId[it]?.isWatched == true }
        val doomsdayMax = doomsdayReqs.size.coerceAtLeast(1)

        val secretWarsReqs = byId["movie:1003598"]?.catalog?.prerequisiteTmdbIds.orEmpty()
        val secretWarsDone = secretWarsReqs.count { byId[it]?.isWatched == true }
        val secretWarsMax = secretWarsReqs.size.coerceAtLeast(1)

        val distinctEarths = activeEntries.filter { it.isWatched }.map { it.catalog.earthId }.distinct().size

        fun build(id: String, title: String, desc: String, cur: Int, b: Int, s: Int, g: Int) =
            TieredAchievementStatus(id, title, desc, cur, b, s, g, tierForProgress(cur, b, s, g))

        return listOf(
            build("ach_blocks", "Sacred Timeline Voyager", "Complete Marvel continuity blocks across any Earth", watchedAll, 15, 65, 140),
            build("ach_hours", "Temporal Marathoner", "Log cumulative hours across the Marvel Multiverse", hoursWatched, 25, 120, 300),
            build("ach_films", "Cinema of Marvel", "Complete theatrical Marvel feature films", filmsWatched, 10, 35, 65),
            build("ach_tveps", "Episodic Continuity Master", "Log individual Marvel television episodes", tvEpsWatched, 25, 120, 300),
            build("ach_oneshots", "One-Shot & Special Collector", "Watch Marvel One-Shots & Special Presentations", oneShotsWatched, 2, 5, 7),
            build("ach_infinity", "Infinity Saga Veteran", "Complete Earth-616 Infinity Saga chapters", infinityWatched, 8, 18, infinityTotal),
            build("ach_multiverse", "Multiverse Saga Pioneer", "Complete Phase 4–6 Multiverse Saga blocks", multiverseWatched, 8, 20, 35),
            build("ach_defenders", "Guardian of Hell's Kitchen", "Complete Daredevil, Defenders, Punisher & Born Again blocks", defendersWatched, 3, 8, 15),
            build("ach_shield", "Level 10 Agent of S.H.I.E.L.D.", "Complete Agent Carter & interleaved Agents of S.H.I.E.L.D. pods", shieldWatched, 3, 10, 18),
            build("ach_mutants", "Children of the Atom", "Watch Earth-10005 Fox X-Men, Deadpool & X-Men '97 blocks", mutantsWatched, 4, 10, 18),
            build("ach_spidey", "Web of Destiny", "Complete Raimi, Webb, MCU & Animated Spider-Verse blocks", spideyWatched, 4, 10, 16),
            build("ach_tva", "Glorious Purpose (TVA)", "Watch Loki S1–S2 & Void incursion chapters", tvaWatched, 1, 2, 3),
            build("ach_anim", "Watcher's Animated Prism", "Watch Marvel Animation & Spider-Verse series/films", animatedWatched, 3, 8, 14),
            build("ach_legacy", "Pre-MCU Pioneer", "Watch Blade, Fantastic Four & Ghost Rider legacy films", bladeGhostLegacy, 2, 5, 8),
            build("ach_earths", "Dimension Hopper", "Complete at least 1 project across all 7 Earth designations", distinctEarths, 2, 5, 7),
            build("ach_stingers", "Post-Credits Archivist", "Verify theatrical mid- and post-credits stinger scenes", stingersChecked, 5, 20, 40),
            build("ach_rewatch", "Time-Heist Rewatcher", "Log repeat rewatches in your viewing diary", rewatchesTotal, 1, 5, 15),
            build("ach_ratings", "Multiverse Critic", "Assign personal 0.5–5.0★ ratings for your S–D Tier List", ratedTotal, 5, 25, 60),
            build("ach_notes", "Uatu's Field Scribe", "Write personal continuity or incursion notes", notesTotal, 2, 8, 20),
            build("ach_tags", "Watch-Party Host", "Tag viewing sessions with distinct co-watchers or formats (IMAX, Family)", tagsUsedTotal, 2, 4, 7),
            build("ach_epstars", "Standout Episode Curator", "Star favorite individual TV episodes", starredEpsTotal, 1, 5, 15),
            build("ach_physical", "4K & Steelbook Collector", "Catalog physical/digital library ownership formats", ownedDiscTotal, 1, 5, 15),
            build("ach_pins", "Timeline Architect", "Pin or customize timeline placement slots", pinnedTotal, 1, 3, 8),
            build("ach_doomsday", "Avengers: Doomsday Ready", "Complete direct prerequisites for Avengers: Doomsday", doomsdayDone, (doomsdayMax / 3).coerceAtLeast(1), (doomsdayMax * 2 / 3).coerceAtLeast(1), doomsdayMax),
            build("ach_secretwars", "Battleworld Ready (Secret Wars)", "Complete direct prerequisites for Avengers: Secret Wars", secretWarsDone, (secretWarsMax / 3).coerceAtLeast(1), (secretWarsMax * 2 / 3).coerceAtLeast(1), secretWarsMax)
        )
    }
}
