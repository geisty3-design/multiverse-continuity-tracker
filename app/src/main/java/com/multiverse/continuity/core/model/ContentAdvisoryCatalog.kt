package com.multiverse.continuity.core.model

import com.multiverse.continuity.data.local.entity.MediaCatalogEntity

/**
 * Provides MPAA / TV Parental Guideline ratings (`TV-Y7`, `PG`, `PG-13`, `TV-14`, `TV-MA`, `R`)
 * and Kid-Safe Family Mode filtering across all Marvel films, series, and specials, plus curated
 * comic book source-arc reading pointers (Wave 10).
 */
object ContentAdvisoryCatalog {

    private val R_RATED_MOVIE_IDS = setOf(
        "movie:36647",  // Blade
        "movie:36586",  // Blade II
        "movie:36648",  // Blade: Trinity
        "movie:263115", // Logan
        "movie:293660", // Deadpool
        "movie:383498", // Deadpool 2
        "movie:533535", // Deadpool & Wolverine
        "movie:539972", // Kraven the Hunter
        "movie:7220",   // The Punisher (2004)
        "movie:13056",  // Punisher: War Zone
        "movie:8867",   // The Punisher (1989)
        "movie:22592"   // The Punisher (1989 alternate TMDB alias)
    )

    private val TV_MA_SERIES_PREFIXES = listOf(
        "tv:61889:",  // Daredevil
        "tv:38472:",  // Jessica Jones
        "tv:62126:",  // Luke Cage
        "tv:62127:",  // Iron Fist
        "tv:62285:",  // The Defenders
        "tv:67178:",  // The Punisher
        "tv:202555:", // Daredevil: Born Again
        "tv:122226:", // Echo
        "tv:138504:", // Marvel Zombies
        "tv:93289:",  // Marvel's M.O.D.O.K.
        "tv:93288:",  // Marvel's Hit-Monkey
        "tv:88987:",  // Helstrom
        "tv:67195:"   // Legion
    )

    private val KIDS_ANIMATED_PREFIXES = listOf(
        "tv:114471:", // I Am Groot
        "tv:4574:",   // X-Men: TAS
        "tv:888:",    // Spider-Man: TAS
        "tv:3854:",   // Spectacular Spider-Man
        "tv:15447:",  // Wolverine and the X-Men
        "tv:33623:",  // Avengers: EMH
        "movie:324857", // Into the Spider-Verse (PG)
        "movie:569094"  // Across the Spider-Verse (PG)
    )

    fun ratingFor(catalog: MediaCatalogEntity): String {
        if (catalog.contentRating.isNotBlank()) return catalog.contentRating
        val id = catalog.tmdbId
        return when {
            id in R_RATED_MOVIE_IDS -> "R"
            TV_MA_SERIES_PREFIXES.any { id.startsWith(it) } -> "TV-MA"
            id == "movie:324857" || id == "movie:569094" -> "PG"
            KIDS_ANIMATED_PREFIXES.any { id.startsWith(it) } -> "TV-Y7"
            id.startsWith("tv:138502:") || id.startsWith("tv:91363:") || id.startsWith("tv:138503:") -> "TV-14"
            catalog.mediaType == MediaType.TV -> "TV-14"
            else -> "PG-13"
        }
    }

    fun isMatureRestricted(catalog: MediaCatalogEntity): Boolean {
        val rating = ratingFor(catalog)
        return rating == "R" || rating == "TV-MA"
    }

    fun isFamilySafe(catalog: MediaCatalogEntity): Boolean = !isMatureRestricted(catalog)

    fun countMatureItems(items: Iterable<MediaCatalogEntity>): Int =
        items.count { isMatureRestricted(it) }

    /**
     * Wave 10: Curated Marvel Comics source-arc reading pointers for every major project/era.
     */
    fun comicSourceInspiration(catalog: MediaCatalogEntity): String {
        val t = catalog.title.lowercase()
        val id = catalog.tmdbId
        return when {
            id == "movie:1003596" || id == "movie:1003598" ->
                "Jonathan Hickman's Avengers / New Avengers: Time Runs Out (2013–2015) & Secret Wars (2015) #1–9"
            id == "movie:617126" ->
                "Fantastic Four (1961) #1, #48–50 (The Galactus Trilogy by Stan Lee & Jack Kirby) & Fantastic Four: Life Story"
            id == "movie:986056" ->
                "Thunderbolts (1997) #1 by Kurt Busiek, Dark Avengers (2009), & The Sentry (2000) #1–5 by Paul Jenkins"
            id == "movie:822119" ->
                "Captain America: Symbol of Truth (2022) & Truth: Red, White & Black (2003)"
            id == "movie:533535" ->
                "Deadpool & Cable (2004), Old Man Logan (2008), & Wolverine vs. Deadpool"
            id == "movie:100402" ->
                "Captain America (2005) #1–14 'The Winter Soldier' by Ed Brubaker & Steve Epting"
            id == "movie:271110" ->
                "Civil War (2006) #1–7 by Mark Millar & Steve McNiven"
            id == "movie:299536" || id == "movie:299534" ->
                "The Infinity Gauntlet (1991) #1–6 by Jim Starlin & George Pérez + Infinity (2013) by Jonathan Hickman"
            id == "movie:634649" || t.contains("spider-verse") ->
                "Amazing Spider-Man: One More Day / Spider-Verse (2014) by Dan Slott & Miles Morales: Ultimate Spider-Man"
            t.contains("daredevil") ->
                "Daredevil: The Man Without Fear (1993), Born Again (1986) by Frank Miller, & Mayor Fisk by Charles Soule"
            t.contains("wandavision") ->
                "The Vision (2015) by Tom King, House of M (2005) by Brian Michael Bendis, & Vision and the Scarlet Witch"
            t.contains("agatha") ->
                "Scarlet Witch (2015) by James Robinson & Avengers: Nights of Wundagore"
            t.contains("loki") ->
                "Loki: Agent of Asgard (2014) by Al Ewing & Walter Simonson's Thor / TVA issues"
            t.contains("x-men '97") || t.contains("x-men: the animated") ->
                "Uncanny X-Men: Inferno (1989), E Is for Extinction (2001), & Fatal Attractions / Operation: Zero Tolerance"
            t.contains("days of future past") ->
                "Uncanny X-Men (1981) #141–142 'Days of Future Past' by Chris Claremont & John Byrne"
            t.contains("logan") ->
                "Wolverine: Old Man Logan (2008) #66–72 by Mark Millar & Steve McNiven"
            t.contains("moon knight") ->
                "Moon Knight (2014) by Warren Ellis & Moon Knight (2016) #1–14 by Jeff Lemire & Greg Smallwood"
            t.contains("hawkeye") ->
                "Hawkeye (2012) #1–22 'My Life as a Weapon' by Matt Fraction & David Aja"
            t.contains("ms. marvel") ->
                "Ms. Marvel (2014) #1–11 'No Normal' by G. Willow Wilson & Adrian Alphona"
            t.contains("guardians") ->
                "Annihilation: Conquest (2007) & Guardians of the Galaxy (2008) #1–25 by Dan Abnett & Andy Lanning"
            t.contains("ragnarok") ->
                "Incredible Hulk: Planet Hulk (2006) by Greg Pak & Thor: Ragnarok / Surtur Saga by Walt Simonson"
            t.contains("s.h.i.e.l.d.") || t.contains("agent carter") ->
                "Secret Warriors (2009) #1–28 by Jonathan Hickman & Nick Fury, Agent of S.H.I.E.L.D. by Jim Steranko"
            t.contains("iron man") ->
                "Iron Man: Extremis (2005) #1–6 by Warren Ellis & Adi Granov + Demon in a Bottle"
            t.contains("black panther") || t.contains("wakanda") ->
                "Black Panther (1998) by Christopher Priest & A Nation Under Our Feet (2016) by Ta-Nehisi Coates"
            t.contains("doctor strange") ->
                "Doctor Strange: The Oath (2006) by Brian K. Vaughan & Strange Tales (1963) by Steve Ditko"
            else ->
                "Marvel Comics ${catalog.earthId.canonicalName} Continuity Archives (${catalog.sagaName})"
        }
    }

    /**
     * Wave 10: Official YouTube trailer search query URL for 1-tap trailer & featurette viewing.
     */
    fun officialTrailerUrl(catalog: MediaCatalogEntity): String {
        val yearHint = catalog.releaseDate?.take(4).orEmpty()
        val rawQuery = "${catalog.title} $yearHint Marvel Official Trailer".trim()
        val encoded = java.net.URLEncoder.encode(rawQuery, "UTF-8")
        return "https://www.youtube.com/results?search_query=$encoded"
    }
}
