package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.ui.stats.MultiverseTier
import com.multiverse.continuity.ui.stats.ProgressPosterGenerator
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

enum class EloMatchOutcome {
    LEFT_WINS,
    RIGHT_WINS,
    TIE
}

@Serializable
data class EloEntryRecord(
    val profileId: String = "default",
    val tmdbId: String,
    val eloScore: Float = 1500f,
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val ties: Int = 0,
    val updatedAtEpochMs: Long = 0L
)

data class RankedMultiverseItem(
    val rank: Int,
    val entry: TimelineEntryRelation,
    val effectiveElo: Float,
    val matchesPlayed: Int,
    val wins: Int,
    val losses: Int
)

enum class TierStudioScope(val label: String) {
    ALL_WATCHED("All Ranked"),
    MOVIES_ONLY("Movies Only"),
    TV_ONLY("TV Series"),
    INFINITY_SAGA("Infinity Saga"),
    MULTIVERSE_SAGA("Multiverse Saga"),
    MUTANTS_AND_SPIDER("Mutants & Spider-Verse")
}

@Serializable
data class TierOverrideRecord(
    val profileId: String = "default",
    val tmdbId: String,
    val tierCode: String
)

@Serializable
data class FourPillarSubRating(
    val profileId: String = "default",
    val tmdbId: String,
    val storyScore: Float = 4.0f,
    val actionCraftScore: Float = 4.0f,
    val castVillainScore: Float = 4.0f,
    val multiverseImpactScore: Float = 4.0f,
    val updatedAtEpochMs: Long = 0L
) {
    val exactAverage: Float
        get() = (storyScore + actionCraftScore + castVillainScore + multiverseImpactScore) / 4.0f

    val computedHeadlineStarRating: Float
        get() = ((exactAverage * 2.0f).roundToInt().toFloat() / 2.0f).coerceIn(0.5f, 5.0f)
}

data class FourPillarProfileAverages(
    val ratedProjectsCount: Int,
    val avgStory: Float,
    val avgActionCraft: Float,
    val avgCastVillain: Float,
    val avgMultiverseImpact: Float,
    val strongestPillarLabel: String
)

data class HotTakeOutlier(
    val entry: TimelineEntryRelation,
    val personalRating: Float,
    val globalConsensusRating: Float,
    val delta: Float
)

data class HotTakesReport(
    val totalCompared: Int,
    val averagePersonal: Float,
    val averageConsensus: Float,
    val criticGenerosityDelta: Float,
    val criticPersonaLabel: String,
    val underratedGems: List<HotTakeOutlier>,
    val toughCriticPicks: List<HotTakeOutlier>
)

data class HallOfFameEpisode(
    val tmdbId: String,
    val seriesTitle: String,
    val earthName: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String,
    val runtimeMinutes: Int,
    val isStarred: Boolean,
    val personalNote: String,
    val seriesRating: Float?,
    val hallRankScore: Float
)

data class MultiverseAnniversaryItem(
    val entry: TimelineEntryRelation,
    val historicalDateIso: String,
    val yearsAgo: Int?,
    val daysAgo: Long,
    val milestoneLabel: String,
    val isRewatch: Boolean,
    val venueSnapshot: String?,
    val personalRating: Float?
)

/**
 * Series II • Wave 4 (`v7.4.0` • Overall Wave 14):
 * 1. "Marvel Face-Off" Pairwise Elo Ranking Engine (`K = 32`, soft star-rating seed, profile-isolated)
 * 2. Interactive `S / A / B / C / D` Visual Tier Studio (Movies/TV/Saga scopes + manual overrides + Elo-seed toggle)
 * 3. "Hot Takes" Personal vs. Global Community Consensus Outlier Analytics
 * 4. Optional 4-Pillar Critic Sub-Ratings (`Story`, `Craft/Action`, `Cast/Villain`, `Continuity Impact`)
 * 5. Top Individual TV Episodes Hall of Fame (unified cross-series starred & noted episodes)
 * 6. "On This Day in Your Multiverse" Watch Anniversary Engine
 */
object CriticAndRankingEngine {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Curated normalized 0.5★–5.0★ global community consensus baseline across flagship Marvel entries
    private val GLOBAL_CONSENSUS_5_STAR_MAP: Map<String, Float> = mapOf(
        // Infinity Saga Films
        "movie:1726" to 4.0f,     // Iron Man
        "movie:1724" to 3.3f,     // The Incredible Hulk
        "movie:10138" to 3.4f,    // Iron Man 2
        "movie:10195" to 3.5f,    // Thor
        "movie:1771" to 3.7f,     // Captain America: The First Avenger
        "movie:24428" to 4.1f,    // The Avengers
        "movie:68721" to 3.5f,    // Iron Man 3
        "movie:76338" to 3.1f,    // Thor: The Dark World
        "movie:100402" to 4.3f,   // Captain America: The Winter Soldier
        "movie:118340" to 4.2f,   // Guardians of the Galaxy
        "movie:99861" to 3.6f,    // Avengers: Age of Ultron
        "movie:102899" to 3.7f,   // Ant-Man
        "movie:271110" to 4.1f,   // Captain America: Civil War
        "movie:284052" to 3.8f,   // Doctor Strange
        "movie:283995" to 3.9f,   // Guardians of the Galaxy Vol. 2
        "movie:315635" to 3.9f,   // Spider-Man: Homecoming
        "movie:284053" to 4.1f,   // Thor: Ragnarok
        "movie:284054" to 4.0f,   // Black Panther
        "movie:299536" to 4.4f,   // Avengers: Infinity War
        "movie:363088" to 3.5f,   // Ant-Man and the Wasp
        "movie:299537" to 3.4f,   // Captain Marvel
        "movie:299534" to 4.4f,   // Avengers: Endgame
        "movie:429617" to 3.8f,   // Spider-Man: Far From Home
        // Multiverse Saga Films & Specials
        "movie:497698" to 3.4f,   // Black Widow
        "movie:566525" to 3.9f,   // Shang-Chi and the Legend of the Ten Rings
        "movie:524434" to 3.2f,   // Eternals
        "movie:634649" to 4.2f,   // Spider-Man: No Way Home
        "movie:453395" to 3.5f,   // Doctor Strange in the Multiverse of Madness
        "movie:616037" to 3.1f,   // Thor: Love and Thunder
        "special:894205" to 3.8f, // Werewolf by Night
        "movie:505642" to 3.6f,   // Black Panther: Wakanda Forever
        "special:774752" to 3.9f, // The Guardians of the Galaxy Holiday Special
        "movie:640146" to 3.0f,   // Ant-Man and the Wasp: Quantumania
        "movie:447365" to 4.3f,   // Guardians of the Galaxy Vol. 3
        "movie:609681" to 3.0f,   // The Marvels
        "movie:533535" to 4.0f,   // Deadpool & Wolverine
        "movie:822119" to 3.4f,   // Captain America: Brave New World
        "movie:986056" to 4.0f,   // Thunderbolts*
        "movie:617126" to 4.0f,   // The Fantastic Four: First Steps
        "movie:969681" to 4.1f,   // Spider-Man: Brand New Day
        "movie:1003596" to 4.3f,  // Avengers: Doomsday
        "movie:1003598" to 4.4f,  // Avengers: Secret Wars
        // Disney+ & Marvel Animation Series
        "tv:85271:s1" to 4.1f,    // WandaVision
        "tv:88396:s1" to 3.7f,    // The Falcon and the Winter Soldier
        "tv:84958:s1" to 4.2f,    // Loki S1
        "tv:84958:s2" to 4.3f,    // Loki S2
        "tv:91363:s1" to 3.8f,    // What If...? S1
        "tv:91363:s2" to 3.6f,    // What If...? S2
        "tv:91363:s3" to 3.4f,    // What If...? S3
        "tv:88329:s1" to 3.9f,    // Hawkeye
        "tv:92749:s1" to 3.9f,    // Moon Knight
        "tv:92782:s1" to 3.5f,    // Ms. Marvel
        "tv:92783:s1" to 3.2f,    // She-Hulk: Attorney at Law
        "tv:114472:s1" to 2.5f,   // Secret Invasion
        "tv:122226:s1" to 3.2f,   // Echo
        "tv:138502:s1" to 4.5f,   // X-Men '97 S1
        "tv:138501:s1" to 4.1f,   // Agatha All Along
        "tv:138503:s1" to 3.9f,   // Your Friendly Neighborhood Spider-Man S1
        "tv:202555:s1" to 4.2f,   // Daredevil: Born Again S1
        "tv:114695:s1" to 3.4f,   // Ironheart
        "tv:241259:s1" to 3.7f,   // Eyes of Wakanda
        "tv:138504:s1" to 3.7f,   // Marvel Zombies
        "tv:197189:s1" to 3.8f,   // Wonder Man
        // Legacy Marvel Cinema (Blade, Fox X-Men, Raimi/Webb/Spider-Verse, Sony, F4, Defenders, AoS)
        "movie:36647" to 3.7f,    // Blade (1998)
        "movie:36586" to 3.6f,    // Blade II
        "movie:36648" to 2.8f,    // Blade: Trinity
        "movie:36657" to 3.7f,    // X-Men (2000)
        "movie:36658" to 4.0f,    // X2
        "movie:36668" to 3.1f,    // X-Men: The Last Stand
        "movie:2080" to 2.8f,     // X-Men Origins: Wolverine
        "movie:49538" to 4.0f,    // X-Men: First Class
        "movie:76170" to 3.5f,    // The Wolverine
        "movie:127585" to 4.2f,   // X-Men: Days of Future Past
        "movie:293660" to 4.0f,   // Deadpool
        "movie:246655" to 3.1f,   // X-Men: Apocalypse
        "movie:263115" to 4.4f,   // Logan
        "movie:383498" to 3.9f,   // Deadpool 2
        "movie:320288" to 2.7f,   // Dark Phoenix
        "movie:340102" to 2.8f,   // The New Mutants
        "movie:557" to 3.9f,      // Spider-Man (2002)
        "movie:558" to 4.3f,      // Spider-Man 2 (2004)
        "movie:559" to 3.2f,      // Spider-Man 3 (2007)
        "movie:1930" to 3.5f,     // The Amazing Spider-Man
        "movie:102382" to 3.3f,   // The Amazing Spider-Man 2
        "movie:324857" to 4.5f,   // Spider-Man: Into the Spider-Verse
        "movie:569094" to 4.5f,   // Spider-Man: Across the Spider-Verse
        "movie:9738" to 3.0f,     // Fantastic Four (2005)
        "movie:1979" to 2.9f,     // Fantastic Four: Rise of the Silver Surfer
        "movie:166424" to 2.0f,   // Fantastic Four (2015)
        "movie:9480" to 2.6f,     // Daredevil (2003)
        "movie:9947" to 2.2f,     // Elektra (2005)
        "movie:335983" to 3.3f,   // Venom
        "movie:580489" to 3.0f,   // Venom: Let There Be Carnage
        "movie:912649" to 3.0f,   // Venom: The Last Dance
        "movie:526896" to 2.0f,   // Morbius
        "movie:634492" to 1.8f,   // Madame Web
        "movie:539972" to 2.4f,   // Kraven the Hunter
        // Flagship Defenders & ABC Series
        "tv:61889:s1" to 4.4f,    // Daredevil S1
        "tv:61889:s2" to 4.1f,    // Daredevil S2
        "tv:61889:s3" to 4.5f,    // Daredevil S3
        "tv:38472:s1" to 4.2f,    // Jessica Jones S1
        "tv:67178:s1" to 4.1f,    // The Punisher S1
        "tv:1403:s4" to 4.4f,     // Agents of S.H.I.E.L.D. S4
        "tv:61550:s1" to 4.0f,    // Agent Carter S1
        "tv:68716:s1" to 2.2f     // Inhumans S1
    )

    // -----------------------------------------------------------------------------------------
    // 1. MARVEL FACE-OFF PAIRWISE ELO RANKING ENGINE
    // -----------------------------------------------------------------------------------------

    fun baseInitialElo(personalRating: Float?): Float {
        if (personalRating == null) return 1500f
        return (1500f + ((personalRating.coerceIn(0.5f, 5.0f) - 3.5f) * 140f))
            .coerceIn(1150f, 1850f)
    }

    fun decodeAllEloRecords(rawJson: String): List<EloEntryRecord> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            jsonCodec.decodeFromString<List<EloEntryRecord>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun eloRecordsForProfile(rawJson: String, profileId: String): Map<String, EloEntryRecord> =
        decodeAllEloRecords(rawJson)
            .filter { it.profileId == profileId }
            .associateBy { it.tmdbId }

    fun computeUpdatedEloPair(
        leftElo: Float,
        rightElo: Float,
        outcome: EloMatchOutcome,
        kFactor: Float = 32f
    ): Pair<Float, Float> {
        val expectedLeft = (1.0 / (1.0 + 10.0.pow(((rightElo - leftElo) / 400.0)))).toFloat()
        val expectedRight = 1.0f - expectedLeft
        val (actualLeft, actualRight) = when (outcome) {
            EloMatchOutcome.LEFT_WINS -> 1.0f to 0.0f
            EloMatchOutcome.RIGHT_WINS -> 0.0f to 1.0f
            EloMatchOutcome.TIE -> 0.5f to 0.5f
        }
        val nextLeft = (leftElo + kFactor * (actualLeft - expectedLeft)).coerceIn(800f, 2400f)
        val nextRight = (rightElo + kFactor * (actualRight - expectedRight)).coerceIn(800f, 2400f)
        return nextLeft to nextRight
    }

    fun recordEloMatchResult(
        rawJson: String,
        profileId: String,
        leftEntry: TimelineEntryRelation,
        rightEntry: TimelineEntryRelation,
        outcome: EloMatchOutcome,
        nowEpochMs: Long = System.currentTimeMillis()
    ): String {
        val all = decodeAllEloRecords(rawJson).toMutableList()
        val leftIdx = all.indexOfFirst { it.profileId == profileId && it.tmdbId == leftEntry.catalog.tmdbId }
        val rightIdx = all.indexOfFirst { it.profileId == profileId && it.tmdbId == rightEntry.catalog.tmdbId }

        val curLeft = if (leftIdx >= 0) {
            all[leftIdx]
        } else {
            EloEntryRecord(
                profileId = profileId,
                tmdbId = leftEntry.catalog.tmdbId,
                eloScore = baseInitialElo(leftEntry.watchState?.personalRating)
            )
        }
        val curRight = if (rightIdx >= 0) {
            all[rightIdx]
        } else {
            EloEntryRecord(
                profileId = profileId,
                tmdbId = rightEntry.catalog.tmdbId,
                eloScore = baseInitialElo(rightEntry.watchState?.personalRating)
            )
        }

        val (newLeftElo, newRightElo) = computeUpdatedEloPair(
            leftElo = curLeft.eloScore,
            rightElo = curRight.eloScore,
            outcome = outcome
        )

        val updatedLeft = curLeft.copy(
            eloScore = newLeftElo,
            matchesPlayed = curLeft.matchesPlayed + 1,
            wins = curLeft.wins + if (outcome == EloMatchOutcome.LEFT_WINS) 1 else 0,
            losses = curLeft.losses + if (outcome == EloMatchOutcome.RIGHT_WINS) 1 else 0,
            ties = curLeft.ties + if (outcome == EloMatchOutcome.TIE) 1 else 0,
            updatedAtEpochMs = nowEpochMs
        )
        val updatedRight = curRight.copy(
            eloScore = newRightElo,
            matchesPlayed = curRight.matchesPlayed + 1,
            wins = curRight.wins + if (outcome == EloMatchOutcome.RIGHT_WINS) 1 else 0,
            losses = curRight.losses + if (outcome == EloMatchOutcome.LEFT_WINS) 1 else 0,
            ties = curRight.ties + if (outcome == EloMatchOutcome.TIE) 1 else 0,
            updatedAtEpochMs = nowEpochMs
        )

        if (leftIdx >= 0) all[leftIdx] = updatedLeft else all += updatedLeft
        val refreshedRightIdx = all.indexOfFirst { it.profileId == profileId && it.tmdbId == rightEntry.catalog.tmdbId }
        if (refreshedRightIdx >= 0) all[refreshedRightIdx] = updatedRight else all += updatedRight

        return runCatching { jsonCodec.encodeToString(all) }.getOrDefault(rawJson)
    }

    fun resetProfileEloRecords(rawJson: String, profileId: String): String {
        val remaining = decodeAllEloRecords(rawJson).filterNot { it.profileId == profileId }
        if (remaining.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(remaining) }.getOrDefault(rawJson)
    }

    fun pickNextFaceOffPair(
        candidates: List<TimelineEntryRelation>,
        eloByTmdbId: Map<String, EloEntryRecord>,
        lastPairKey: String? = null,
        randomSeed: Long = System.nanoTime()
    ): Pair<TimelineEntryRelation, TimelineEntryRelation>? {
        if (candidates.size < 2) return null
        val rng = Random(randomSeed)

        fun effectiveElo(e: TimelineEntryRelation): Float =
            eloByTmdbId[e.catalog.tmdbId]?.eloScore ?: baseInitialElo(e.watchState?.personalRating)

        fun matches(e: TimelineEntryRelation): Int =
            eloByTmdbId[e.catalog.tmdbId]?.matchesPlayed ?: 0

        // Prefer an anchor from the lower-played half so every watched title gets calibrated quickly
        val sortedByMatches = candidates.sortedBy { matches(it) }
        val anchorPool = sortedByMatches.take((candidates.size / 2).coerceAtLeast(2))
        val left = anchorPool[rng.nextInt(anchorPool.size)]
        val leftElo = effectiveElo(left)

        val otherCandidates = candidates.filter { it.catalog.tmdbId != left.catalog.tmdbId }
        val closeRivals = otherCandidates
            .sortedBy { abs(effectiveElo(it) - leftElo) }
            .take(6.coerceAtMost(otherCandidates.size))
            .filter { cand ->
                val key1 = "${left.catalog.tmdbId}|${cand.catalog.tmdbId}"
                val key2 = "${cand.catalog.tmdbId}|${left.catalog.tmdbId}"
                lastPairKey == null || (key1 != lastPairKey && key2 != lastPairKey)
            }

        val pool = closeRivals.ifEmpty { otherCandidates }
        val right = pool[rng.nextInt(pool.size)]
        return if (rng.nextBoolean()) left to right else right to left
    }

    fun buildEloLeaderboard(
        activeEntries: List<TimelineEntryRelation>,
        rawEloJson: String,
        profileId: String,
        scope: TierStudioScope = TierStudioScope.ALL_WATCHED,
        requireWatchedOrPlayed: Boolean = true
    ): List<RankedMultiverseItem> {
        val eloMap = eloRecordsForProfile(rawEloJson, profileId)
        val filtered = filterByStudioScope(activeEntries, scope).filter { entry ->
            val rec = eloMap[entry.catalog.tmdbId]
            if (!requireWatchedOrPlayed) true
            else entry.isWatched || entry.watchState?.personalRating != null || (rec != null && rec.matchesPlayed > 0)
        }
        val sorted = filtered.sortedWith(
            compareByDescending<TimelineEntryRelation> { entry ->
                eloMap[entry.catalog.tmdbId]?.eloScore ?: baseInitialElo(entry.watchState?.personalRating)
            }
                .thenByDescending { eloMap[it.catalog.tmdbId]?.wins ?: 0 }
                .thenByDescending { it.watchState?.personalRating ?: 0f }
                .thenBy { it.effectiveNarrativeSortKey }
        )
        return sorted.mapIndexed { idx, entry ->
            val rec = eloMap[entry.catalog.tmdbId]
            RankedMultiverseItem(
                rank = idx + 1,
                entry = entry,
                effectiveElo = rec?.eloScore ?: baseInitialElo(entry.watchState?.personalRating),
                matchesPlayed = rec?.matchesPlayed ?: 0,
                wins = rec?.wins ?: 0,
                losses = rec?.losses ?: 0
            )
        }
    }

    // -----------------------------------------------------------------------------------------
    // 2. VISUAL TIER LIST STUDIO & CUSTOM OVERRIDES
    // -----------------------------------------------------------------------------------------

    fun filterByStudioScope(
        entries: List<TimelineEntryRelation>,
        scope: TierStudioScope
    ): List<TimelineEntryRelation> = entries.filter { e ->
        when (scope) {
            TierStudioScope.ALL_WATCHED -> true
            TierStudioScope.MOVIES_ONLY -> e.catalog.mediaType == MediaType.MOVIE
            TierStudioScope.TV_ONLY -> e.catalog.mediaType == MediaType.TV
            TierStudioScope.INFINITY_SAGA -> e.catalog.sagaName == "Infinity Saga"
            TierStudioScope.MULTIVERSE_SAGA -> e.catalog.sagaName == "Multiverse Saga"
            TierStudioScope.MUTANTS_AND_SPIDER ->
                e.catalog.earthId in setOf(
                    EarthId.EARTH_10005,
                    EarthId.EARTH_96283,
                    EarthId.EARTH_120703,
                    EarthId.SPIDER_VERSE
                ) || e.catalog.sagaName.contains("Mutant", ignoreCase = true) ||
                    e.catalog.sagaName.contains("Spider", ignoreCase = true)
        }
    }

    fun decodeAllTierOverrides(rawJson: String): List<TierOverrideRecord> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            jsonCodec.decodeFromString<List<TierOverrideRecord>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun tierOverridesForProfile(rawJson: String, profileId: String): Map<String, String> =
        decodeAllTierOverrides(rawJson)
            .filter { it.profileId == profileId }
            .associate { it.tmdbId to it.tierCode }

    fun upsertTierOverride(
        rawJson: String,
        profileId: String,
        tmdbId: String,
        tierCode: String?
    ): String {
        val current = decodeAllTierOverrides(rawJson)
            .filterNot { it.profileId == profileId && it.tmdbId == tmdbId }
            .toMutableList()
        if (!tierCode.isNullOrBlank()) {
            current += TierOverrideRecord(
                profileId = profileId,
                tmdbId = tmdbId,
                tierCode = tierCode.uppercase()
            )
        }
        if (current.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(current) }.getOrDefault(rawJson)
    }

    fun clearProfileTierOverrides(rawJson: String, profileId: String): String {
        val remaining = decodeAllTierOverrides(rawJson).filterNot { it.profileId == profileId }
        if (remaining.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(remaining) }.getOrDefault(rawJson)
    }

    fun tierForEloScore(elo: Float): MultiverseTier = when {
        elo >= 1630f -> MultiverseTier.S
        elo >= 1545f -> MultiverseTier.A
        elo >= 1465f -> MultiverseTier.B
        elo >= 1375f -> MultiverseTier.C
        else -> MultiverseTier.D
    }

    fun buildStudioTierBuckets(
        activeEntries: List<TimelineEntryRelation>,
        rawTierOverridesJson: String,
        rawEloJson: String,
        profileId: String,
        scope: TierStudioScope = TierStudioScope.ALL_WATCHED,
        seedFromElo: Boolean = false
    ): Map<MultiverseTier, List<TimelineEntryRelation>> {
        val overrides = tierOverridesForProfile(rawTierOverridesJson, profileId)
        val eloMap = eloRecordsForProfile(rawEloJson, profileId)
        val scoped = filterByStudioScope(activeEntries, scope)

        val buckets = linkedMapOf<MultiverseTier, MutableList<TimelineEntryRelation>>()
        MultiverseTier.entries.forEach { buckets[it] = mutableListOf() }

        for (entry in scoped) {
            val overrideTier = overrides[entry.catalog.tmdbId]?.let { code ->
                MultiverseTier.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            }
            val eloRec = eloMap[entry.catalog.tmdbId]
            val rating = entry.watchState?.personalRating

            val resolvedTier: MultiverseTier? = when {
                overrideTier != null -> overrideTier
                seedFromElo && (eloRec != null || rating != null) ->
                    tierForEloScore(eloRec?.eloScore ?: baseInitialElo(rating))
                rating != null -> ProgressPosterGenerator.tierForRating(rating)
                else -> null
            }
            if (resolvedTier != null) {
                buckets.getValue(resolvedTier) += entry
            }
        }

        return buckets.mapValues { (_, list) ->
            list.sortedWith(
                compareByDescending<TimelineEntryRelation> {
                    eloMap[it.catalog.tmdbId]?.eloScore ?: baseInitialElo(it.watchState?.personalRating)
                }
                    .thenByDescending { it.watchState?.personalRating ?: 0f }
                    .thenBy { it.effectiveNarrativeSortKey }
            )
        }
    }

    // -----------------------------------------------------------------------------------------
    // 3. OPTIONAL 4-PILLAR CRITIC SUB-RATINGS
    // -----------------------------------------------------------------------------------------

    fun decodeAllFourPillarRatings(rawJson: String): List<FourPillarSubRating> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            jsonCodec.decodeFromString<List<FourPillarSubRating>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun findFourPillarSubRating(
        rawJson: String,
        profileId: String,
        tmdbId: String
    ): FourPillarSubRating? =
        decodeAllFourPillarRatings(rawJson).firstOrNull {
            it.profileId == profileId && it.tmdbId == tmdbId
        }

    fun upsertFourPillarSubRating(rawJson: String, updated: FourPillarSubRating): String {
        val current = decodeAllFourPillarRatings(rawJson)
            .filterNot { it.profileId == updated.profileId && it.tmdbId == updated.tmdbId }
            .toMutableList()
        current += updated
        return runCatching { jsonCodec.encodeToString(current) }.getOrDefault(rawJson)
    }

    fun deleteFourPillarSubRating(rawJson: String, profileId: String, tmdbId: String): String {
        val remaining = decodeAllFourPillarRatings(rawJson).filterNot {
            it.profileId == profileId && it.tmdbId == tmdbId
        }
        if (remaining.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(remaining) }.getOrDefault(rawJson)
    }

    fun computeFourPillarProfileAverages(
        rawJson: String,
        profileId: String
    ): FourPillarProfileAverages? {
        val mine = decodeAllFourPillarRatings(rawJson).filter { it.profileId == profileId }
        if (mine.isEmpty()) return null
        val story = mine.map { it.storyScore }.average().toFloat()
        val craft = mine.map { it.actionCraftScore }.average().toFloat()
        val cast = mine.map { it.castVillainScore }.average().toFloat()
        val impact = mine.map { it.multiverseImpactScore }.average().toFloat()
        val best = listOf(
            "Story & Writing" to story,
            "Action & Craft" to craft,
            "Cast & Villain" to cast,
            "Multiverse Impact" to impact
        ).maxByOrNull { it.second }?.first ?: "Story & Writing"

        return FourPillarProfileAverages(
            ratedProjectsCount = mine.size,
            avgStory = story,
            avgActionCraft = craft,
            avgCastVillain = cast,
            avgMultiverseImpact = impact,
            strongestPillarLabel = best
        )
    }

    // -----------------------------------------------------------------------------------------
    // 4. "HOT TAKES" PERSONAL VS. GLOBAL CONSENSUS ANALYTICS
    // -----------------------------------------------------------------------------------------

    fun globalConsensusBaselineFor(entry: TimelineEntryRelation): Float {
        // Strip split-block suffixes (e.g. tv:1403:s1_part2 -> tv:1403:s1) before fallback
        val baseId = entry.catalog.tmdbId.substringBefore("_")
        GLOBAL_CONSENSUS_5_STAR_MAP[entry.catalog.tmdbId]?.let { return it }
        GLOBAL_CONSENSUS_5_STAR_MAP[baseId]?.let { return it }
        return when {
            entry.catalog.earthId == EarthId.SPIDER_VERSE -> 4.3f
            entry.catalog.sagaName == "Infinity Saga" -> 3.8f
            entry.catalog.sagaName == "Defenders Saga" -> 3.8f
            else -> 3.6f
        }
    }

    fun computeHotTakes(
        activeEntries: List<TimelineEntryRelation>,
        minAbsDeltaForOutlier: Float = 0.5f
    ): HotTakesReport {
        val rated = activeEntries.mapNotNull { entry ->
            val personal = entry.watchState?.personalRating ?: return@mapNotNull null
            val consensus = globalConsensusBaselineFor(entry)
            HotTakeOutlier(
                entry = entry,
                personalRating = personal,
                globalConsensusRating = consensus,
                delta = personal - consensus
            )
        }
        if (rated.isEmpty()) {
            return HotTakesReport(
                totalCompared = 0,
                averagePersonal = 0f,
                averageConsensus = 0f,
                criticGenerosityDelta = 0f,
                criticPersonaLabel = "Rate watched titles to unlock Hot Takes",
                underratedGems = emptyList(),
                toughCriticPicks = emptyList()
            )
        }

        val avgPersonal = rated.map { it.personalRating }.average().toFloat()
        val avgConsensus = rated.map { it.globalConsensusRating }.average().toFloat()
        val generosity = avgPersonal - avgConsensus
        val persona = when {
            generosity >= 0.45f -> "True Believer Enthusiast (+${"%.2f".format(generosity)}★ vs. Consensus)"
            generosity >= 0.15f -> "Generous Multiverse Optimist (+${"%.2f".format(generosity)}★ vs. Consensus)"
            generosity <= -0.45f -> "No-Mercy TVA Tough Critic (${"%.2f".format(generosity)}★ vs. Consensus)"
            generosity <= -0.15f -> "Selective Continuity Purist (${"%.2f".format(generosity)}★ vs. Consensus)"
            else -> "Balanced Consensus Calibration (${if (generosity >= 0f) "+" else ""}${"%.2f".format(generosity)}★)"
        }

        val gems = rated
            .filter { it.delta >= minAbsDeltaForOutlier }
            .sortedByDescending { it.delta }
            .take(6)
        val tough = rated
            .filter { it.delta <= -minAbsDeltaForOutlier }
            .sortedBy { it.delta }
            .take(6)

        return HotTakesReport(
            totalCompared = rated.size,
            averagePersonal = avgPersonal,
            averageConsensus = avgConsensus,
            criticGenerosityDelta = generosity,
            criticPersonaLabel = persona,
            underratedGems = gems,
            toughCriticPicks = tough
        )
    }

    // -----------------------------------------------------------------------------------------
    // 5. TOP INDIVIDUAL TV EPISODES HALL OF FAME
    // -----------------------------------------------------------------------------------------

    fun buildTopEpisodesHallOfFame(
        activeEntries: List<TimelineEntryRelation>
    ): List<HallOfFameEpisode> {
        val results = mutableListOf<HallOfFameEpisode>()

        for (entry in activeEntries) {
            if (entry.catalog.mediaType != MediaType.TV) continue
            val ws = entry.watchState ?: continue
            val starredSet = ws.starredEpisodeNumbers.toSet()
            val notesMap: Map<String, String> = runCatching {
                val raw = ws.episodeNotesJson
                if (raw.isBlank() || raw == "{}") emptyMap()
                else jsonCodec.decodeFromString<Map<String, String>>(raw)
            }.getOrDefault(emptyMap())

            val candidateEpNums = (starredSet + notesMap.keys.mapNotNull { it.toIntOrNull() })
                .distinct()
                .sorted()
            if (candidateEpNums.isEmpty()) continue

            val seriesId = entry.catalog.parentSeriesTmdbId ?: entry.catalog.rawTmdbNumericId ?: 0
            val seasonNum = entry.catalog.seasonNumber ?: 1
            val bounds = MultiverseRepository.parseEpisodeBounds(entry.catalog)

            for (epNum in candidateEpNums) {
                if (epNum !in bounds) continue
                val offlineMeta = OfflineEpisodeCatalog.resolveEpisode(
                    seriesId = seriesId,
                    seasonNum = seasonNum,
                    epNum = epNum,
                    landmarkFallback = null
                )
                val isStarred = epNum in starredSet
                val note = notesMap[epNum.toString()]?.trim().orEmpty()
                val baseSeriesStars = ws.personalRating ?: 4.0f
                val rankScore = baseSeriesStars +
                    (if (isStarred) 1.5f else 0f) +
                    (if (note.isNotBlank()) 0.35f else 0f)

                results += HallOfFameEpisode(
                    tmdbId = entry.catalog.tmdbId,
                    seriesTitle = entry.catalog.title,
                    earthName = entry.catalog.earthId.canonicalName,
                    seasonNumber = seasonNum,
                    episodeNumber = epNum,
                    episodeTitle = offlineMeta.title,
                    runtimeMinutes = offlineMeta.runtimeMinutes ?: 45,
                    isStarred = isStarred,
                    personalNote = note,
                    seriesRating = ws.personalRating,
                    hallRankScore = rankScore
                )
            }
        }

        return results.sortedWith(
            compareByDescending<HallOfFameEpisode> { it.isStarred }
                .thenByDescending { it.hallRankScore }
                .thenBy { it.seriesTitle }
                .thenBy { it.episodeNumber }
        )
    }

    // -----------------------------------------------------------------------------------------
    // 6. "ON THIS DAY IN YOUR MULTIVERSE" WATCH ANNIVERSARY ENGINE
    // -----------------------------------------------------------------------------------------

    private val MILESTONE_DAY_COUNTS = setOf(30L, 100L, 180L, 500L, 1000L)

    fun findWatchAnniversaries(
        activeEntries: List<TimelineEntryRelation>,
        ticketStubs: List<TicketStubMemory> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): List<MultiverseAnniversaryItem> {
        val stubsByTmdbId = ticketStubs.associateBy { it.tmdbId }
        val hits = mutableListOf<MultiverseAnniversaryItem>()

        fun evaluateDate(
            entry: TimelineEntryRelation,
            rawIso: String,
            isRewatch: Boolean,
            venueHint: String?
        ) {
            if (rawIso.length < 10) return
            val past = runCatching { LocalDate.parse(rawIso.take(10)) }.getOrNull() ?: return
            if (!past.isBefore(today)) return

            val daysBetween = ChronoUnit.DAYS.between(past, today)
            val isSameMonthDay = past.monthValue == today.monthValue &&
                past.dayOfMonth == today.dayOfMonth &&
                past.year < today.year

            val yearsAgo = if (isSameMonthDay) (today.year - past.year) else null
            val milestoneLabel = when {
                yearsAgo != null && yearsAgo == 1 -> "1 Year Ago Today"
                yearsAgo != null && yearsAgo > 1 -> "$yearsAgo Years Ago Today"
                daysBetween in MILESTONE_DAY_COUNTS -> "$daysBetween Days Ago Milestone"
                else -> null
            } ?: return

            hits += MultiverseAnniversaryItem(
                entry = entry,
                historicalDateIso = past.toString(),
                yearsAgo = yearsAgo,
                daysAgo = daysBetween,
                milestoneLabel = milestoneLabel,
                isRewatch = isRewatch,
                venueSnapshot = venueHint,
                personalRating = entry.watchState?.personalRating
            )
        }

        for (entry in activeEntries) {
            val ws = entry.watchState
            val stub = stubsByTmdbId[entry.catalog.tmdbId]
            val venueHint = stub?.let {
                listOfNotNull(
                    it.resolvedFormat.label,
                    it.venueOrTheater.takeIf { v -> v.isNotBlank() }
                ).joinToString(" • ")
            }

            val seenDates = mutableSetOf<String>()
            ws?.watchedDate?.takeIf { it.length >= 10 }?.take(10)?.let { d ->
                seenDates += d
                evaluateDate(entry, d, isRewatch = false, venueHint = venueHint)
            }
            ws?.rewatchHistoryDates?.forEach { rw ->
                val clean = rw.take(10)
                if (clean.length == 10 && seenDates.add(clean)) {
                    evaluateDate(entry, clean, isRewatch = true, venueHint = venueHint)
                }
            }
            stub?.screeningDateIso?.takeIf { it.length >= 10 }?.take(10)?.let { sd ->
                if (seenDates.add(sd)) {
                    evaluateDate(entry, sd, isRewatch = false, venueHint = venueHint)
                }
            }
        }

        return hits.sortedWith(
            compareByDescending<MultiverseAnniversaryItem> { it.yearsAgo != null }
                .thenByDescending { it.yearsAgo ?: 0 }
                .thenByDescending { it.personalRating ?: 0f }
        )
    }
}
