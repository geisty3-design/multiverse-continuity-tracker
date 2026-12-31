package com.multiverse.continuity.ui.stats

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

enum class MedalTier(val label: String, val badgeHexRgb: Int) {
    NONE("Locked", 0xFF64748B.toInt()),
    BRONZE("Bronze", 0xFFD97706.toInt()),
    SILVER("Silver", 0xFFCBD5E1.toInt()),
    GOLD("Gold", 0xFFFBBF24.toInt())
}

enum class CreatorRoleCategory(val label: String) {
    ALL("All Creators"),
    DIRECTORS("Directors"),
    SHOWRUNNERS("Showrunners"),
    COMPOSERS("Composers")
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

    val nextTierLabel: String
        get() = when (tier) {
            MedalTier.NONE -> "Bronze"
            MedalTier.BRONZE -> "Silver"
            MedalTier.SILVER -> "Gold"
            MedalTier.GOLD -> "Max Gold"
        }

    val remainingToNextTier: Int
        get() = (nextTarget - currentValue).coerceAtLeast(0)

    val nextTierProgressFraction: Float
        get() = (currentValue.toFloat() / nextTarget.toFloat()).coerceIn(0f, 1f)

    val progressFraction: Float
        get() = (currentValue.toFloat() / goldTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class VelocityForecastReport(
    val blocksLast30Days: Int,
    val minutesLast30Days: Int,
    val remainingMinutes: Int,
    val weeklyHoursPace: Float,
    val estimatedDaysRemaining: Int?,
    val projectedCompletionDate: LocalDate?,
    val activeDaysLast30: Int = 0,
    val doomsdayPrereqMinutesLeft: Int = 0,
    val doomsdayRequiredWeeklyHours: Float = 0f,
    val isOnTrackForDoomsday: Boolean = true,
    val secretWarsPrereqMinutesLeft: Int = 0,
    val secretWarsRequiredWeeklyHours: Float = 0f,
    val isOnTrackForSecretWars: Boolean = true
)

data class CreatorAffinityRow(
    val creatorName: String,
    val roleSubtitle: String,
    val watchedCount: Int,
    val totalCount: Int,
    val averageRating: Float?,
    val category: CreatorRoleCategory = CreatorRoleCategory.DIRECTORS,
    val creditTmdbIds: List<String> = emptyList(),
    val topRatedTitle: String? = null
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
    val ratedCount: Int,
    val topRatedTitle: String? = null,
    val topRating: Float? = null
)

data class DailyRuntimeHeatmapCell(
    val date: LocalDate,
    val sessionCount: Int,
    val minutesWatched: Int,
    val titles: List<String>
)

data class HeatmapStreakSummary(
    val cells: List<DailyRuntimeHeatmapCell>,
    val activeDaysLast84: Int,
    val totalMinutesLast84: Int,
    val longestActiveDayStreak: Int,
    val busiestDayDate: LocalDate?,
    val busiestDayMinutes: Int
)

data class SagaStingerHeatmapRow(
    val sagaName: String,
    val verifiedStingerTitles: Int,
    val watchedStingerTitles: Int,
    val totalStingerTitles: Int
) {
    val unverifiedWatchedCount: Int
        get() = (watchedStingerTitles - verifiedStingerTitles).coerceAtLeast(0)

    val verifiedOfWatchedFraction: Float
        get() = if (watchedStingerTitles == 0) 0f
        else (verifiedStingerTitles.toFloat() / watchedStingerTitles.toFloat()).coerceIn(0f, 1f)
}

object MultiverseAnalyticsCalculator {

    private data class CreatorCatalogSpec(
        val name: String,
        val category: CreatorRoleCategory,
        val subtitle: String,
        val tmdbIds: List<String>
    )

    // Wave 9 #2: 28 Curated Marvel Directors, Showrunners & Iconic Film/TV Composers
    private val CREATOR_CATALOG_CREDITS: List<CreatorCatalogSpec> = listOf(
        // Directors (12)
        CreatorCatalogSpec(
            "Anthony & Joe Russo",
            CreatorRoleCategory.DIRECTORS,
            "Director • Winter Soldier, Civil War, Infinity War, Endgame, Doomsday & Secret Wars",
            listOf("movie:100402", "movie:271110", "movie:299536", "movie:299534", "movie:1003596", "movie:1003598")
        ),
        CreatorCatalogSpec(
            "James Gunn",
            CreatorRoleCategory.DIRECTORS,
            "Director • Guardians of the Galaxy Vol. 1–3 & Holiday Special",
            listOf("movie:118340", "movie:283995", "special:774752", "movie:447365")
        ),
        CreatorCatalogSpec(
            "Ryan Coogler",
            CreatorRoleCategory.DIRECTORS,
            "Director • Black Panther, Wakanda Forever & Eyes of Wakanda",
            listOf("movie:284054", "movie:505642", "tv:241259:s1")
        ),
        CreatorCatalogSpec(
            "Sam Raimi",
            CreatorRoleCategory.DIRECTORS,
            "Director • Spider-Man Trilogy (Earth-96283) & Multiverse of Madness",
            listOf("movie:557", "movie:558", "movie:559", "movie:453395")
        ),
        CreatorCatalogSpec(
            "Jon Favreau",
            CreatorRoleCategory.DIRECTORS,
            "Director • Iron Man & Iron Man 2 (Founding Earth-616 Architect)",
            listOf("movie:1726", "movie:10138")
        ),
        CreatorCatalogSpec(
            "Destin Daniel Cretton & Jon Watts",
            CreatorRoleCategory.DIRECTORS,
            "Director • Homecoming Trilogy, Shang-Chi & Spider-Man: Brand New Day",
            listOf("movie:315635", "movie:429617", "movie:634649", "movie:566525", "movie:969681")
        ),
        CreatorCatalogSpec(
            "Matt Shakman",
            CreatorRoleCategory.DIRECTORS,
            "Director • WandaVision & The Fantastic Four: First Steps",
            listOf("tv:85271:s1", "movie:617126")
        ),
        CreatorCatalogSpec(
            "Jake Schreier",
            CreatorRoleCategory.DIRECTORS,
            "Director • Thunderbolts* (The New Avengers)",
            listOf("movie:986056")
        ),
        CreatorCatalogSpec(
            "Shawn Levy, Tim Miller & David Leitch",
            CreatorRoleCategory.DIRECTORS,
            "Director • Deadpool, Deadpool 2 & Deadpool & Wolverine",
            listOf("movie:293660", "movie:383498", "movie:533535")
        ),
        CreatorCatalogSpec(
            "James Mangold & Matthew Vaughn",
            CreatorRoleCategory.DIRECTORS,
            "Director • X-Men: First Class, The Wolverine & Logan",
            listOf("movie:49538", "movie:76170", "movie:263115")
        ),
        CreatorCatalogSpec(
            "Bryan Singer & Simon Kinberg",
            CreatorRoleCategory.DIRECTORS,
            "Director • X-Men, X2: X-Men United & Days of Future Past",
            listOf("movie:36657", "movie:36658", "movie:127585")
        ),
        CreatorCatalogSpec(
            "Phil Lord, Chris Miller & Joaquim Dos Santos",
            CreatorRoleCategory.DIRECTORS,
            "Filmmakers • Into the Spider-Verse & Across the Spider-Verse",
            listOf("movie:324857", "movie:569094")
        ),
        CreatorCatalogSpec(
            "Taika Waititi & Kenneth Branagh",
            CreatorRoleCategory.DIRECTORS,
            "Director • Thor, Thor: Ragnarok & Love and Thunder",
            listOf("movie:10195", "movie:284053", "movie:616037")
        ),

        // Showrunners & Series Architects (6)
        CreatorCatalogSpec(
            "Drew Goddard, Erik Oleson & Dario Scardapane",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • Daredevil S1–S3, The Punisher & Daredevil: Born Again",
            listOf("tv:61889:s1", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:61889:s3", "tv:67178:s1", "tv:202555:s1", "tv:202555:s2")
        ),
        CreatorCatalogSpec(
            "Jac Schaeffer & Terry Matalas",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • WandaVision, Agatha All Along & VisionQuest",
            listOf("tv:85271:s1", "tv:138501:s1", "tv:226637:s1")
        ),
        CreatorCatalogSpec(
            "Eric Martin, Michael Waldron & Benson/Moorhead",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • Loki S1–S2 & Moon Knight",
            listOf("tv:84958:s1", "tv:84958:s2", "tv:92749:s1")
        ),
        CreatorCatalogSpec(
            "Jed Whedon & Maurissa Tancharoen",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • Agents of S.H.I.E.L.D. S1–S7",
            listOf("tv:1403:s1", "tv:1403:s1:e8-16", "tv:1403:s1:e17-22", "tv:1403:s2", "tv:1403:s3", "tv:1403:s4", "tv:1403:s5", "tv:1403:s7:e13")
        ),
        CreatorCatalogSpec(
            "Beau DeMayo, Matthew Chauncey & Jake Castorena",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • X-Men '97 S1–S3 & What If...?",
            listOf("tv:138502:s1", "tv:138502:s2", "tv:138502:s3", "tv:91363:s1")
        ),
        CreatorCatalogSpec(
            "Melissa Rosenberg & Noah Hawley",
            CreatorRoleCategory.SHOWRUNNERS,
            "Showrunners • Jessica Jones S1–S3 & Legion S1–S3",
            listOf("tv:38472:s1", "tv:38472:s2", "tv:38472:s3", "tv:67195:s1", "tv:67195:s2", "tv:67195:s3")
        ),

        // Iconic Marvel Film & Television Composers (9)
        CreatorCatalogSpec(
            "Alan Silvestri",
            CreatorRoleCategory.COMPOSERS,
            "Composer • First Avenger, The Avengers, Infinity War, Endgame & Doomsday",
            listOf("movie:1771", "movie:24428", "movie:299536", "movie:299534", "movie:1003596", "movie:1003598")
        ),
        CreatorCatalogSpec(
            "Michael Giacchino",
            CreatorRoleCategory.COMPOSERS,
            "Composer • Doctor Strange, Spider-Man Trilogy, Werewolf by Night & First Steps",
            listOf("movie:284052", "movie:315635", "movie:429617", "movie:634649", "movie:616037", "special:894205", "movie:617126")
        ),
        CreatorCatalogSpec(
            "Ludwig Göransson",
            CreatorRoleCategory.COMPOSERS,
            "Composer • Black Panther & Black Panther: Wakanda Forever",
            listOf("movie:284054", "movie:505642")
        ),
        CreatorCatalogSpec(
            "Natalie Holt",
            CreatorRoleCategory.COMPOSERS,
            "Composer • Loki Season 1 & Season 2 (TVA Theremin & Yggdrasil Suite)",
            listOf("tv:84958:s1", "tv:84958:s2")
        ),
        CreatorCatalogSpec(
            "Christophe Beck",
            CreatorRoleCategory.COMPOSERS,
            "Composer • Ant-Man Trilogy, WandaVision, Hawkeye & Agatha All Along",
            listOf("movie:102899", "movie:363088", "movie:640146", "tv:85271:s1", "tv:88329:s1", "tv:138501:s1")
        ),
        CreatorCatalogSpec(
            "Henry Jackman",
            CreatorRoleCategory.COMPOSERS,
            "Composer • X-Men: First Class, Winter Soldier, Civil War & Falcon/Winter Soldier",
            listOf("movie:49538", "movie:100402", "movie:271110", "tv:88396:s1")
        ),
        CreatorCatalogSpec(
            "Daniel Pemberton",
            CreatorRoleCategory.COMPOSERS,
            "Composer • Spider-Man: Into the Spider-Verse & Across the Spider-Verse",
            listOf("movie:324857", "movie:569094")
        ),
        CreatorCatalogSpec(
            "Brian Tyler & Danny Elfman",
            CreatorRoleCategory.COMPOSERS,
            "Composers • Raimi Spider-Man 1–2, Iron Man 3, Dark World, Age of Ultron & MoM",
            listOf("movie:557", "movie:558", "movie:68721", "movie:76338", "movie:99861", "movie:453395")
        ),
        CreatorCatalogSpec(
            "Laura Karpman, John Paesano & Bear McCreary",
            CreatorRoleCategory.COMPOSERS,
            "Composers • Agents of S.H.I.E.L.D., Daredevil, What If...?, The Marvels & Brave New World",
            listOf("tv:1403:s1", "tv:61889:s1", "tv:61889:s3", "tv:91363:s1", "tv:92782:s1", "movie:609681", "movie:822119")
        )
    )

    /**
     * Wave 9 #1: Computes 30-day viewing velocity, projected 100% completion calendar date,
     * and Avengers: Doomsday / Secret Wars premiere-deadline pace readiness.
     */
    fun computeVelocityForecast(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): VelocityForecastReport {
        val windowStart = today.minusDays(29)
        var recentBlocks = 0
        var recentMinutes = 0
        val activeDates = mutableSetOf<LocalDate>()

        for (entry in activeEntries) {
            val ws = entry.watchState ?: continue
            val firstDate = ws.watchedDate?.takeIf { it.length >= 10 }
                ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
            if (ws.isWatched && firstDate != null && !firstDate.isBefore(windowStart) && !firstDate.isAfter(today)) {
                recentBlocks++
                recentMinutes += entry.catalog.runtimeMinutes.coerceAtLeast(15)
                activeDates.add(firstDate)
            }
            for (rwRaw in ws.rewatchHistoryDates) {
                val rwDate = rwRaw.takeIf { it.length >= 10 }
                    ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
                if (rwDate != null && !rwDate.isBefore(windowStart) && !rwDate.isAfter(today)) {
                    recentBlocks++
                    recentMinutes += entry.catalog.runtimeMinutes.coerceAtLeast(15)
                    activeDates.add(rwDate)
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

        // Premiere deadline readiness checks for Avengers: Doomsday & Avengers: Secret Wars
        fun computeEventDeadline(targetTmdbId: String, fallbackDateIso: String): Triple<Int, Float, Boolean> {
            val targetEntry = activeEntries.firstOrNull { it.catalog.tmdbId == targetTmdbId }
            val plan = ContinuityGraphAnalyzer.computePrepPlan(
                targetTmdbId = targetTmdbId,
                allActiveEntries = activeEntries,
                includeTransitiveChain = false,
                unwatchedOnly = true,
                dailyHoursBudget = 1.0f,
                today = today
            )
            val prereqMinsLeft = plan?.remainingRuntimeMinutes ?: 0
            if (prereqMinsLeft <= 0) return Triple(0, 0f, true)
            val releaseDate = targetEntry?.catalog?.releaseDate
                ?.takeIf { it.length >= 10 }
                ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
                ?: LocalDate.parse(fallbackDateIso)
            val daysUntilPremiere = ChronoUnit.DAYS.between(today, releaseDate).coerceAtLeast(7L)
            val reqWeeklyHrs = ((prereqMinsLeft / 60.0) / (daysUntilPremiere / 7.0)).toFloat()
            val onTrack = weeklyHours >= reqWeeklyHrs
            return Triple(prereqMinsLeft, reqWeeklyHrs, onTrack)
        }

        val (doomsdayMins, doomsdayReqPace, doomsdayOk) =
            computeEventDeadline("movie:1003596", "2026-12-18")
        val (secretWarsMins, secretWarsReqPace, secretWarsOk) =
            computeEventDeadline("movie:1003598", "2027-12-17")

        return VelocityForecastReport(
            blocksLast30Days = recentBlocks,
            minutesLast30Days = recentMinutes,
            remainingMinutes = remainingMinutes,
            weeklyHoursPace = weeklyHours,
            estimatedDaysRemaining = estDays,
            projectedCompletionDate = estDays?.let { today.plusDays(it.toLong()) },
            activeDaysLast30 = activeDates.size,
            doomsdayPrereqMinutesLeft = doomsdayMins,
            doomsdayRequiredWeeklyHours = doomsdayReqPace,
            isOnTrackForDoomsday = doomsdayOk,
            secretWarsPrereqMinutesLeft = secretWarsMins,
            secretWarsRequiredWeeklyHours = secretWarsReqPace,
            isOnTrackForSecretWars = secretWarsOk
        )
    }

    /**
     * Wave 9 #1: Interactive target pace simulator (`1h/wk` – `25h/wk`) projecting exact completion date.
     */
    fun projectCompletionForWeeklyHours(
        remainingMinutes: Int,
        weeklyHoursTarget: Float,
        today: LocalDate = LocalDate.now()
    ): Pair<Int, LocalDate>? {
        if (remainingMinutes <= 0) return 0 to today
        if (weeklyHoursTarget <= 0.1f) return null
        val exactDays = (remainingMinutes.toDouble() * 7.0) / (weeklyHoursTarget.toDouble() * 60.0)
        val daysNeeded = ceil(exactDays - 1e-9).toInt().coerceIn(1, 3650)
        return daysNeeded to today.plusDays(daysNeeded.toLong())
    }

    /**
     * Wave 9 #2: Ranks favorite Marvel directors, showrunners, and composers by personal ★ rating & watched count.
     */
    fun computeCreatorAffinity(
        activeEntries: List<TimelineEntryRelation>,
        roleFilter: CreatorRoleCategory = CreatorRoleCategory.ALL
    ): List<CreatorAffinityRow> {
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        return CREATOR_CATALOG_CREDITS
            .filter { roleFilter == CreatorRoleCategory.ALL || it.category == roleFilter }
            .mapNotNull { spec ->
                val matched = spec.tmdbIds.mapNotNull { byId[it] }
                if (matched.isEmpty()) return@mapNotNull null
                val watched = matched.filter { it.isWatched }
                val ratedItems = matched.filter { it.watchState?.personalRating != null }
                val ratings = ratedItems.mapNotNull { it.watchState?.personalRating }
                val avg = if (ratings.isNotEmpty()) ratings.average().toFloat() else null
                val topItem = ratedItems.maxByOrNull { it.watchState?.personalRating ?: 0f }
                CreatorAffinityRow(
                    creatorName = spec.name,
                    roleSubtitle = spec.subtitle,
                    watchedCount = watched.size,
                    totalCount = matched.size,
                    averageRating = avg,
                    category = spec.category,
                    creditTmdbIds = matched.map { it.catalog.tmdbId },
                    topRatedTitle = topItem?.catalog?.title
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
     * Wave 9 #3: Saga Average Rating Sparkline points with top-rated title metadata.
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
            else {
                val best = rated.maxByOrNull { it.watchState?.personalRating ?: 0f }
                SagaSparklinePoint(
                    shortLabel = short,
                    fullName = sagaName,
                    averageRating = rated.mapNotNull { it.watchState?.personalRating }.average().toFloat(),
                    ratedCount = rated.size,
                    topRatedTitle = best?.catalog?.title,
                    topRating = best?.watchState?.personalRating
                )
            }
        }
    }

    /**
     * Wave 9 #3: Chronological MCU Phase & Multiverse Release-Era Rating Sparkline points
     * (Pre-MCU Legacy → Phase 1 → Phase 2 → ABC/Defenders → Phase 3 → Phase 4 → Phase 5 → Phase 6).
     */
    fun computePhaseEraRatingSparkline(activeEntries: List<TimelineEntryRelation>): List<SagaSparklinePoint> {
        fun releaseYearOf(e: TimelineEntryRelation): Int =
            e.catalog.releaseDate?.take(4)?.toIntOrNull() ?: e.catalog.inUniverseYearStart

        fun classifyPhaseBucket(e: TimelineEntryRelation): Pair<String, String> {
            val relYr = releaseYearOf(e)
            val saga = e.catalog.sagaName
            return when {
                saga in setOf("Fox Mutant Saga", "Spider-Man & Sony Multiverse", "Legacy & Animated Classics") && relYr < 2018 ->
                    "Legacy" to "Pre-MCU & Legacy Multiverse"
                saga in setOf("Defenders Saga", "Marvel Television (ABC/Hulu)") ->
                    "TV/Def" to "ABC & Defenders Television Era"
                relYr <= 2012 -> "Ph 1" to "MCU Phase 1 (2008–2012)"
                relYr in 2013..2015 -> "Ph 2" to "MCU Phase 2 (2013–2015)"
                relYr in 2016..2020 -> "Ph 3" to "MCU Phase 3 (2016–2019)"
                relYr in 2021..2022 -> "Ph 4" to "Multiverse Phase 4 (2021–2022)"
                relYr in 2023..2024 || e.catalog.tmdbId in setOf("movie:822119", "movie:986056", "tv:202555:s1", "tv:138504:s1") ->
                    "Ph 5" to "Multiverse Phase 5 (2023–2025)"
                else -> "Ph 6" to "Multiverse Phase 6 (First Steps → Secret Wars)"
            }
        }

        val orderedPhaseKeys = listOf(
            "Legacy" to "Pre-MCU & Legacy Multiverse",
            "Ph 1" to "MCU Phase 1 (2008–2012)",
            "Ph 2" to "MCU Phase 2 (2013–2015)",
            "TV/Def" to "ABC & Defenders Television Era",
            "Ph 3" to "MCU Phase 3 (2016–2019)",
            "Ph 4" to "Multiverse Phase 4 (2021–2022)",
            "Ph 5" to "Multiverse Phase 5 (2023–2025)",
            "Ph 6" to "Multiverse Phase 6 (First Steps → Secret Wars)"
        )
        val ratedAll = activeEntries.filter { it.watchState?.personalRating != null }
        val grouped = ratedAll.groupBy { classifyPhaseBucket(it).first }

        return orderedPhaseKeys.mapNotNull { (short, full) ->
            val items = grouped[short].orEmpty()
            if (items.isEmpty()) null
            else {
                val best = items.maxByOrNull { it.watchState?.personalRating ?: 0f }
                SagaSparklinePoint(
                    shortLabel = short,
                    fullName = full,
                    averageRating = items.mapNotNull { it.watchState?.personalRating }.average().toFloat(),
                    ratedCount = items.size,
                    topRatedTitle = best?.catalog?.title,
                    topRating = best?.watchState?.personalRating
                )
            }
        }
    }

    /**
     * Wave 9 #6: Trailing 84-day (12-week) viewing activity counts by ISO date.
     */
    fun computeDailyHeatmapCounts(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): List<Pair<LocalDate, Int>> =
        computeDailyRuntimeHeatmap(activeEntries, today).cells.map { it.date to it.sessionCount }

    /**
     * Wave 9 #6: Rich 84-day Runtime & Viewing Session Calendar Heatmap with streaks and peak marathon day.
     */
    fun computeDailyRuntimeHeatmap(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): HeatmapStreakSummary {
        val sessionsByDate = mutableMapOf<LocalDate, MutableList<Pair<String, Int>>>()
        for (entry in activeEntries) {
            val ws = entry.watchState ?: continue
            val runtime = entry.catalog.runtimeMinutes.coerceAtLeast(20)
            ws.watchedDate?.takeIf { it.length >= 10 }?.let { raw ->
                runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()?.let { d ->
                    sessionsByDate.getOrPut(d) { mutableListOf() }.add(entry.catalog.title to runtime)
                }
            }
            ws.rewatchHistoryDates.forEach { raw ->
                if (raw.length >= 10) {
                    runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()?.let { d ->
                        sessionsByDate.getOrPut(d) { mutableListOf() }
                            .add("${entry.catalog.title} (↻)" to runtime)
                    }
                }
            }
        }

        val start = today.minusDays(83)
        val cells = (0L..83L).map { offset ->
            val day = start.plusDays(offset)
            val hits = sessionsByDate[day].orEmpty()
            DailyRuntimeHeatmapCell(
                date = day,
                sessionCount = hits.size,
                minutesWatched = hits.sumOf { it.second },
                titles = hits.map { it.first }
            )
        }

        var currentRun = 0
        var longestStreak = 0
        for (cell in cells) {
            if (cell.sessionCount > 0) {
                currentRun++
                if (currentRun > longestStreak) longestStreak = currentRun
            } else {
                currentRun = 0
            }
        }
        val busiest = cells.filter { it.minutesWatched > 0 }.maxByOrNull { it.minutesWatched }

        return HeatmapStreakSummary(
            cells = cells,
            activeDaysLast84 = cells.count { it.sessionCount > 0 },
            totalMinutesLast84 = cells.sumOf { it.minutesWatched },
            longestActiveDayStreak = longestStreak,
            busiestDayDate = busiest?.date,
            busiestDayMinutes = busiest?.minutesWatched ?: 0
        )
    }

    /**
     * Wave 9 #6: Saga-by-Saga Post-Credits Stinger Completion Heatmap Matrix + Unverified Watched Audit.
     */
    fun computeSagaStingerCompletionMatrix(
        activeEntries: List<TimelineEntryRelation>
    ): List<SagaStingerHeatmapRow> {
        val orderedSagas = listOf(
            "Infinity Saga",
            "Multiverse Saga",
            "Fox Mutant Saga",
            "Spider-Man & Sony Multiverse",
            "Defenders Saga",
            "Marvel Television (ABC/Hulu)"
        )
        return orderedSagas.mapNotNull { saga ->
            val withStingers = activeEntries.filter {
                it.catalog.sagaName == saga && it.catalog.postCreditsCount > 0
            }
            if (withStingers.isEmpty()) null
            else {
                val watched = withStingers.filter { it.isWatched }
                val verified = watched.count { entry ->
                    val midOk = entry.watchState?.midCreditsWatched == true
                    val postOk = entry.catalog.postCreditsCount < 2 || entry.watchState?.postCreditsWatched == true
                    midOk && postOk
                }
                SagaStingerHeatmapRow(
                    sagaName = saga,
                    verifiedStingerTitles = verified,
                    watchedStingerTitles = watched.size,
                    totalStingerTitles = withStingers.size
                )
            }
        }
    }

    fun findWatchedWithUnverifiedStingers(
        activeEntries: List<TimelineEntryRelation>
    ): List<TimelineEntryRelation> =
        activeEntries
            .filter { entry ->
                if (!entry.isWatched || entry.catalog.postCreditsCount <= 0) return@filter false
                val midOk = entry.watchState?.midCreditsWatched == true
                val postOk = entry.catalog.postCreditsCount < 2 || entry.watchState?.postCreditsWatched == true
                !(midOk && postOk)
            }
            .sortedBy { it.effectiveNarrativeSortKey }

    fun findClosestNextAchievement(
        achievements: List<TieredAchievementStatus>
    ): TieredAchievementStatus? =
        achievements
            .filter { it.tier != MedalTier.GOLD }
            .maxWithOrNull(
                compareBy<TieredAchievementStatus> { it.nextTierProgressFraction }
                    .thenBy { -it.remainingToNextTier }
            )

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

    data class CollectorLibrarySummary(
        val totalOwnedTitles: Int,
        val physicalDiscTitles: Int,
        val fourKUhdCount: Int,
        val steelbookCount: Int,
        val bluRayCount: Int,
        val dvdCount: Int,
        val digitalVodCount: Int,
        val watchedMoviesMissingPhysicalDisc: List<TimelineEntryRelation>
    )

    private val PHYSICAL_DISC_FORMATS = setOf("4K UHD", "Steelbook", "Blu-ray", "DVD")

    fun isPhysicalDiscOwned(entry: TimelineEntryRelation): Boolean =
        entry.watchState?.ownedFormats?.any { fmt ->
            PHYSICAL_DISC_FORMATS.any { it.equals(fmt, ignoreCase = true) }
        } == true

    /**
     * Wave 10 #1: Aggregates physical disc (`4K UHD`, `Steelbook`, `Blu-ray`, `DVD`) and digital ownership
     * across the catalog, plus a wishlist of watched feature films not yet owned on physical disc.
     */
    fun computeCollectorLibrarySummary(
        activeEntries: List<TimelineEntryRelation>
    ): CollectorLibrarySummary {
        fun countFormat(target: String): Int = activeEntries.count { entry ->
            entry.watchState?.ownedFormats?.any { it.equals(target, ignoreCase = true) } == true
        }

        val totalOwned = activeEntries.count { it.watchState?.ownedFormats?.isNotEmpty() == true }
        val physicalOwned = activeEntries.count { isPhysicalDiscOwned(it) }
        val missingDiscWishlist = activeEntries
            .filter {
                it.catalog.mediaType == MediaType.MOVIE &&
                    it.isWatched &&
                    !isPhysicalDiscOwned(it)
            }
            .sortedByDescending { it.watchState?.personalRating ?: 0f }

        return CollectorLibrarySummary(
            totalOwnedTitles = totalOwned,
            physicalDiscTitles = physicalOwned,
            fourKUhdCount = countFormat("4K UHD"),
            steelbookCount = countFormat("Steelbook"),
            bluRayCount = countFormat("Blu-ray"),
            dvdCount = countFormat("DVD"),
            digitalVodCount = countFormat("Digital"),
            watchedMoviesMissingPhysicalDisc = missingDiscWishlist
        )
    }
}
