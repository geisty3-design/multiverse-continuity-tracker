package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.data.local.entity.TimelineEntryRelation

sealed interface ResolvedIncomingShare {
    data class CatalogTarget(
        val entry: TimelineEntryRelation,
        val matchedViaLabel: String
    ) : ResolvedIncomingShare

    data class ChronologyPack(
        val pack: ChronologyCutPack
    ) : ResolvedIncomingShare

    data class CoWatchCode(
        val rawPayload: String
    ) : ResolvedIncomingShare

    data class CustomWatchlistCode(
        val rawPayload: String
    ) : ResolvedIncomingShare
}

/**
 * Major Wave 20 (`v9.0.0`) #4:
 * System-Wide Android Share-Sheet Receiver & Universal Link Resolver.
 *
 * Resolves shared text (`Intent.ACTION_SEND`) or browsable URLs (`Intent.ACTION_VIEW`) from:
 * - TMDB (`themoviedb.org/movie/...`, `themoviedb.org/tv/.../season/...`)
 * - IMDb (`imdb.com/title/tt...` across 100+ curated Marvel IMDb IDs + title fallback)
 * - Disney+ (`disneyplus.com/movies/...`, `disneyplus.com/series/...`)
 * - YouTube trailer shares (`"Marvel Studios' Avengers: Doomsday | Official Trailer https://youtu.be/..."`)
 * - `.mctpack` Chronology Cut share tokens (`MCTPACK1:...` / `multiverse://mctpack?...`)
 * - Co-Watch & Watchlist QR / share links (`multiverse://cowatch`, `MCT2:`, `multiverse://watchlist`, `MWL1:`)
 */
object UniversalMarvelLinkResolver {

    private val CURATED_IMDB_TO_TMDB: Map<String, String> = mapOf(
        // MCU Phase 1-3
        "tt0371746" to "movie:1726",   // Iron Man
        "tt0800080" to "movie:1724",   // The Incredible Hulk
        "tt1228705" to "movie:10138",  // Iron Man 2
        "tt0800369" to "movie:10195",  // Thor
        "tt0458339" to "movie:1771",   // Captain America: The First Avenger
        "tt0848228" to "movie:24428",  // The Avengers
        "tt1300854" to "movie:68721",  // Iron Man 3
        "tt1981115" to "movie:76338",  // Thor: The Dark World
        "tt1843866" to "movie:100402", // Captain America: The Winter Soldier
        "tt2015381" to "movie:118340", // Guardians of the Galaxy
        "tt2395427" to "movie:99861",  // Avengers: Age of Ultron
        "tt0478970" to "movie:102899", // Ant-Man
        "tt3498820" to "movie:271110", // Captain America: Civil War
        "tt1211837" to "movie:284052", // Doctor Strange
        "tt3896198" to "movie:283995", // Guardians of the Galaxy Vol. 2
        "tt2250912" to "movie:315635", // Spider-Man: Homecoming
        "tt3501632" to "movie:284053", // Thor: Ragnarok
        "tt1825683" to "movie:284054", // Black Panther
        "tt4154756" to "movie:299536", // Avengers: Infinity War
        "tt5095030" to "movie:363088", // Ant-Man and the Wasp
        "tt4154664" to "movie:299537", // Captain Marvel
        "tt4154796" to "movie:299534", // Avengers: Endgame
        "tt6320628" to "movie:429617", // Spider-Man: Far From Home
        // MCU Phase 4-6 & Disney+
        "tt3480822" to "movie:497698", // Black Widow
        "tt9376612" to "movie:566525", // Shang-Chi
        "tt9032400" to "movie:524434", // Eternals
        "tt10872600" to "movie:634649", // Spider-Man: No Way Home
        "tt9419884" to "movie:453395", // Doctor Strange in the Multiverse of Madness
        "tt10648342" to "movie:616037", // Thor: Love and Thunder
        "tt9114286" to "movie:505642", // Black Panther: Wakanda Forever
        "tt10954600" to "movie:640146", // Ant-Man and the Wasp: Quantumania
        "tt6791350" to "movie:447365", // Guardians of the Galaxy Vol. 3
        "tt10676048" to "movie:609681", // The Marvels
        "tt6263850" to "movie:533535", // Deadpool & Wolverine
        "tt14513804" to "movie:822119", // Captain America: Brave New World
        "tt20969586" to "movie:986056", // Thunderbolts*
        "tt10676052" to "movie:617126", // The Fantastic Four: First Steps
        "tt22084616" to "movie:969681", // Spider-Man: Brand New Day
        "tt21357150" to "movie:1003596", // Avengers: Doomsday
        "tt21361444" to "movie:1003598", // Avengers: Secret Wars
        "tt9140560" to "tv:85271:s1",  // WandaVision
        "tt9208876" to "tv:88396:s1",  // The Falcon and the Winter Soldier
        "tt9140554" to "tv:84958:s1",  // Loki
        "tt10168312" to "tv:91363:s1", // What If...?
        "tt10160804" to "tv:88329:s1", // Hawkeye
        "tt10234724" to "tv:92749:s1", // Moon Knight
        "tt10857164" to "tv:92782:s1", // Ms. Marvel
        "tt10857160" to "tv:92783:s1", // She-Hulk
        "tt15318872" to "special:894205", // Werewolf by Night
        "tt13623136" to "special:774752", // Guardians Holiday Special
        "tt13157618" to "tv:114472:s1", // Secret Invasion
        "tt13966962" to "tv:122226:s1", // Echo
        "tt15571732" to "tv:138501:s1", // Agatha All Along
        "tt19864802" to "tv:202555:s1", // Daredevil: Born Again
        "tt13623148" to "tv:114471:s1", // Ironheart
        "tt21066182" to "tv:204082:s1", // Wonder Man
        "tt27444233" to "tv:241259:s1", // Eyes of Wakanda
        "tt16027014" to "tv:138503:s1", // Marvel Zombies
        "tt16027074" to "tv:138502:s1", // Your Friendly Neighborhood Spider-Man
        "tt16026746" to "tv:138505:s1", // X-Men '97
        "tt27444256" to "tv:241261:s1", // VisionQuest
        // ABC & Netflix Defenders
        "tt2364582" to "tv:1403:s1",   // Agents of S.H.I.E.L.D.
        "tt3475734" to "tv:61550:s1",  // Agent Carter
        "tt3322312" to "tv:61889:s1",  // Daredevil (2015)
        "tt2357547" to "tv:38472:s1",  // Jessica Jones
        "tt3322314" to "tv:62126:s1",  // Luke Cage
        "tt3322310" to "tv:62127:s1",  // Iron Fist
        "tt4230076" to "tv:62285:s1",  // The Defenders
        "tt5675620" to "tv:67178:s1",  // The Punisher
        // Legacy Multiverse (Fox, Raimi, Webb, Spider-Verse, Blade, F4)
        "tt0120611" to "movie:36647",  // Blade
        "tt0187738" to "movie:36586",  // Blade II
        "tt0359013" to "movie:36648",  // Blade: Trinity
        "tt0120903" to "movie:36657",  // X-Men (2000)
        "tt0290334" to "movie:36658",  // X2
        "tt0376994" to "movie:36668",  // X-Men: The Last Stand
        "tt0458525" to "movie:2080",   // X-Men Origins: Wolverine
        "tt1270798" to "movie:49538",  // X-Men: First Class
        "tt1430132" to "movie:76170",  // The Wolverine
        "tt1877832" to "movie:127585", // X-Men: Days of Future Past
        "tt3385516" to "movie:246655", // X-Men: Apocalypse
        "tt6565702" to "movie:320288", // Dark Phoenix
        "tt4682266" to "movie:340102", // The New Mutants
        "tt1431045" to "movie:293660", // Deadpool
        "tt5463162" to "movie:383498", // Deadpool 2
        "tt3315342" to "movie:263115", // Logan
        "tt0145487" to "movie:557",    // Spider-Man (2002)
        "tt0316654" to "movie:558",    // Spider-Man 2
        "tt0413300" to "movie:559",    // Spider-Man 3
        "tt0948470" to "movie:1930",   // The Amazing Spider-Man
        "tt1872181" to "movie:102382", // The Amazing Spider-Man 2
        "tt4633694" to "movie:324857", // Spider-Man: Into the Spider-Verse
        "tt9362722" to "movie:569094", // Spider-Man: Across the Spider-Verse
        "tt16360004" to "movie:911916", // Spider-Man: Beyond the Spider-Verse
        "tt0120667" to "movie:9738",   // Fantastic Four (2005)
        "tt0486576" to "movie:1979",   // Fantastic Four: Rise of the Silver Surfer
        "tt0287978" to "movie:9480",   // Daredevil (2003)
        "tt0357277" to "movie:9947"    // Elektra (2005)
    )

    private val TMDB_MOVIE_REGEX = Regex("""(?:themoviedb\.org|tmdb\.org)/movie/(\d+)""", RegexOption.IGNORE_CASE)
    private val TMDB_TV_REGEX = Regex("""(?:themoviedb\.org|tmdb\.org)/tv/(\d+)(?:-[^/\s?#]+)?(?:/season/(\d+))?""", RegexOption.IGNORE_CASE)
    private val IMDB_TT_REGEX = Regex("""\b(tt\d{7,9})\b""", RegexOption.IGNORE_CASE)
    private val SEASON_NUM_REGEX = Regex("""(?:\b|/)(?:season|s)[\s/_-]*(\d{1,2})\b""", RegexOption.IGNORE_CASE)

    private val URL_SLUG_REGEX = Regex(
        """(?:disneyplus\.com/(?:[\w-]+/)?(?:movies|series|browse)/|marvel\.com/(?:movies|tv-shows)/|letterboxd\.com/film/|themoviedb\.org/(?:movie|tv)/\d+-)([a-z0-9-]+)""",
        RegexOption.IGNORE_CASE
    )

    private val NOISE_WORDS = setOf(
        "marvel", "studios", "official", "trailer", "teaser", "clip", "featurette",
        "disney", "disneyplus", "youtube", "watch", "imdb", "tmdb", "4k", "hd",
        "exclusive", "final", "new", "episode", "streaming", "theatrical"
    )

    fun resolveIncomingPayload(
        rawText: String,
        subjectText: String = "",
        entries: List<TimelineEntryRelation>
    ): ResolvedIncomingShare? {
        val combined = listOf(subjectText.trim(), rawText.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .trim()
        if (combined.isEmpty()) return null

        // 1. Check .mctpack Chronology Cut tokens or deep-links
        if (combined.contains("MCTPACK1:", ignoreCase = true) ||
            combined.startsWith("multiverse://mctpack", ignoreCase = true)
        ) {
            ChronologyCutWorkshopEngine.decodeMctPack(combined)?.let { pack ->
                return ResolvedIncomingShare.ChronologyPack(pack)
            }
        }

        // 2. Check Co-Watch / Watchlist QR or text tokens
        if (combined.startsWith("multiverse://cowatch", ignoreCase = true) ||
            combined.startsWith("MCT2:", ignoreCase = true)
        ) {
            return ResolvedIncomingShare.CoWatchCode(combined)
        }
        if (combined.startsWith("multiverse://watchlist", ignoreCase = true) ||
            combined.startsWith("MWL1:", ignoreCase = true)
        ) {
            return ResolvedIncomingShare.CustomWatchlistCode(combined)
        }

        if (entries.isEmpty()) return null
        val byId = entries.associateBy { it.catalog.tmdbId }

        // 3. Direct TMDB Movie URL
        TMDB_MOVIE_REGEX.find(combined)?.let { match ->
            val numericId = match.groupValues[1].toIntOrNull()
            if (numericId != null) {
                val found = byId["movie:$numericId"]
                    ?: byId["special:$numericId"]
                    ?: byId["short:$numericId"]
                    ?: entries.firstOrNull { it.catalog.rawTmdbNumericId == numericId }
                if (found != null) {
                    return ResolvedIncomingShare.CatalogTarget(found, "TMDB #$numericId")
                }
            }
        }

        // 4. Direct TMDB TV / Season URL
        TMDB_TV_REGEX.find(combined)?.let { match ->
            val seriesId = match.groupValues[1].toIntOrNull()
            val explicitSeason = match.groupValues.getOrNull(2)?.toIntOrNull()
                ?: SEASON_NUM_REGEX.find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (seriesId != null) {
                val found = if (explicitSeason != null) {
                    byId["tv:$seriesId:s$explicitSeason"]
                        ?: entries.firstOrNull {
                            it.catalog.parentSeriesTmdbId == seriesId && it.catalog.seasonNumber == explicitSeason
                        }
                } else {
                    null
                } ?: byId["tv:$seriesId:s1"]
                    ?: entries.filter {
                        it.catalog.parentSeriesTmdbId == seriesId ||
                            it.catalog.rawTmdbNumericId == seriesId ||
                            it.catalog.tmdbId.startsWith("tv:$seriesId:")
                    }.minByOrNull { if (!it.isWatched) 0 else 1 }

                if (found != null) {
                    return ResolvedIncomingShare.CatalogTarget(found, "TMDB TV #$seriesId")
                }
            }
        }

        // 5. IMDb Title ID (`tt...`)
        IMDB_TT_REGEX.find(combined)?.let { match ->
            val ttId = match.groupValues[1].lowercase()
            val mappedTmdbId = CURATED_IMDB_TO_TMDB[ttId]
            if (mappedTmdbId != null) {
                val explicitSeason = SEASON_NUM_REGEX.find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val targetId = if (explicitSeason != null && mappedTmdbId.startsWith("tv:") && mappedTmdbId.endsWith(":s1")) {
                    mappedTmdbId.removeSuffix(":s1") + ":s$explicitSeason"
                } else {
                    mappedTmdbId
                }
                val found = byId[targetId] ?: byId[mappedTmdbId]
                if (found != null) {
                    return ResolvedIncomingShare.CatalogTarget(found, "IMDb $ttId")
                }
            }
        }

        // 6. Disney+ / Marvel.com / Letterboxd URL Slug or YouTube Trailer Headline Fuzzy Matcher
        val slugCandidate = URL_SLUG_REGEX.find(combined)?.groupValues?.getOrNull(1)
            ?.replace('-', ' ')
            .orEmpty()

        val cleanedQuery = sanitizeTitleQuery(
            if (slugCandidate.isNotBlank() && subjectText.isBlank()) slugCandidate else "$subjectText $slugCandidate $rawText"
        )
        if (cleanedQuery.length < 3) return null

        val requestedSeason = SEASON_NUM_REGEX.find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val queryTokens = tokenize(cleanedQuery)
        if (queryTokens.isEmpty()) return null

        var bestEntry: TimelineEntryRelation? = null
        var bestScore = 0

        for (entry in entries) {
            val normTitle = normalizeAlphaNum(entry.catalog.title)
            val baseSeriesTitle = normalizeAlphaNum(
                entry.catalog.title
                    .substringBefore(" (Eps")
                    .substringBefore(" - Season")
                    .substringBefore(" Season")
            )
            val titleTokens = tokenize(entry.catalog.title)
            if (titleTokens.isEmpty()) continue

            var score = 0
            if (cleanedQuery == normTitle) {
                score += 140
            } else if (normTitle.length >= 5 && cleanedQuery.contains(normTitle)) {
                score += 95 + normTitle.length.coerceAtMost(30)
            } else if (baseSeriesTitle.length >= 5 && cleanedQuery.contains(baseSeriesTitle)) {
                score += 80 + baseSeriesTitle.length.coerceAtMost(25)
            }

            val overlap = titleTokens.count { it in queryTokens }
            if (overlap > 0) {
                val coveragePct = (overlap * 100) / titleTokens.size
                score += overlap * 16 + (if (coveragePct >= 75) 35 else 0)
            }

            if (requestedSeason != null && entry.catalog.seasonNumber != null) {
                if (entry.catalog.seasonNumber == requestedSeason) {
                    score += 35
                } else {
                    score -= 20
                }
            } else if (requestedSeason == null && entry.catalog.seasonNumber == 1) {
                score += 6
            }

            if (score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }

        return if (bestEntry != null && bestScore >= 48) {
            val sourceTag = when {
                combined.contains("youtu.be", ignoreCase = true) || combined.contains("youtube.com", ignoreCase = true) ->
                    "YouTube Trailer Share"
                combined.contains("disneyplus.com", ignoreCase = true) ->
                    "Disney+ Link"
                combined.contains("imdb.com", ignoreCase = true) ->
                    "IMDb Share"
                else -> "Shared Link"
            }
            ResolvedIncomingShare.CatalogTarget(bestEntry, sourceTag)
        } else {
            null
        }
    }

    private fun sanitizeTitleQuery(raw: String): String {
        val withoutUrls = raw.replace(Regex("""https?://\S+"""), " ")
        return normalizeAlphaNum(withoutUrls)
    }

    private fun normalizeAlphaNum(input: String): String =
        input.lowercase()
            .replace("&", " and ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun tokenize(input: String): Set<String> =
        normalizeAlphaNum(input)
            .split(' ')
            .filter { tok -> tok.length >= 2 && tok !in NOISE_WORDS }
            .toSet()
}
