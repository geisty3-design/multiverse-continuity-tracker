package com.multiverse.continuity.core.model

import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import java.net.URLEncoder

data class ComicSourcePointer(
    val storylineTitle: String,
    val keyIssues: String,
    val creators: String,
    val marvelUnlimitedUrl: String
) {
    val formattedSummary: String
        get() = "$storylineTitle ($keyIssues) — $creators"
}

/**
 * Provides MPAA / TV Parental Guideline ratings (`TV-Y7`, `PG`, `PG-13`, `TV-14`, `TV-MA`, `R`),
 * Kid-Safe Family Mode filtering, curated 184-entry Marvel Comics source-run reading pointers,
 * and offline official Trailer & Featurette quick-links (Wave 10).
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
        "tv:67195:",  // Legion
        "tv:156:"     // Blade: The Series
    )

    private val KIDS_ANIMATED_PREFIXES = listOf(
        "tv:114471:", // I Am Groot
        "tv:4574:",   // X-Men: TAS
        "tv:888:",    // Spider-Man: TAS
        "tv:4604:",   // Fantastic Four: TAS (1994)
        "tv:2912:",   // Iron Man: TAS (1994)
        "tv:3486:",   // The Incredible Hulk: TAS (1996)
        "tv:3702:",   // Silver Surfer: TAS (1998)
        "tv:1668:",   // Spider-Man Unlimited (1999)
        "tv:3854:",   // Spectacular Spider-Man
        "tv:15447:",  // Wolverine and the X-Men
        "tv:33623:",  // Avengers: EMH
        "movie:15257", // Thor: Tales of Asgard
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
     * Wave 10 #2: Structured Marvel Comics source-run reading pointer covering all 184 seed entries
     * with storyline title, exact issue citations, creators, and Marvel Unlimited lookup URL.
     */
    fun comicSourcePointerFor(catalog: MediaCatalogEntity): ComicSourcePointer {
        val id = catalog.tmdbId
        val t = catalog.title.lowercase()

        fun pointer(arc: String, issues: String, creators: String, searchTopic: String = arc): ComicSourcePointer {
            val encoded = URLEncoder.encode("Marvel Unlimited $searchTopic comics", "UTF-8")
            return ComicSourcePointer(
                storylineTitle = arc,
                keyIssues = issues,
                creators = creators,
                marvelUnlimitedUrl = "https://www.marvel.com/search?limit=20&query=$encoded"
            )
        }

        return when {
            // Phase 6 & Multiverse Finale Events
            id == "movie:1003596" -> pointer(
                "Time Runs Out & Books of Doom",
                "Avengers (2012) #35–44, New Avengers (2013) #24–33 & Books of Doom (2005) #1–6",
                "Jonathan Hickman, Ed Brubaker & Pablo Raimondi",
                "Avengers Time Runs Out Books of Doom"
            )
            id == "movie:1003598" -> pointer(
                "Secret Wars (Battleworld)",
                "Secret Wars (2015) #1–9 & Marvel Super Heroes Secret Wars (1984) #1–12",
                "Jonathan Hickman, Esad Ribić, Jim Shooter & Mike Zeck",
                "Secret Wars 2015 Hickman"
            )
            id == "movie:617126" -> pointer(
                "The Galactus Trilogy & Fantastic Four: Life Story",
                "Fantastic Four (1961) #1, #48–50 & Fantastic Four: Life Story (2021) #1–6",
                "Stan Lee, Jack Kirby, Mark Russell & Sean Izaakse",
                "Fantastic Four Galactus Trilogy"
            )
            id == "movie:986056" -> pointer(
                "Justice, Like Lightning... & The Sentry",
                "Thunderbolts (1997) #1–12, Dark Avengers (2009) #1–6 & The Sentry (2000) #1–5",
                "Kurt Busiek, Mark Bagley, Paul Jenkins & Jae Lee",
                "Thunderbolts Sentry"
            )
            id == "movie:822119" -> pointer(
                "Symbol of Truth & Red Hulk Saga",
                "Captain America: Symbol of Truth (2022) #1–11, Truth: Red, White & Black (2003) & Hulk (2008) #1–6",
                "Tochi Onyebuchi, Robert Morales, Jeph Loeb & Ed McGuinness",
                "Captain America Symbol of Truth"
            )
            id == "movie:969681" -> pointer(
                "Brand New Day & Gang War",
                "Amazing Spider-Man (1999) #546–564 'Brand New Day' & Devil's Reign (2021) #1–6",
                "Dan Slott, Marc Guggenheim, Chip Zdarsky & Marco Checchetto",
                "Amazing Spider-Man Brand New Day"
            )
            id == "tv:226637:s1" || t.contains("visionquest") -> pointer(
                "Vision Quest & Little Worse Than a Man",
                "West Coast Avengers (1985) #42–45 'Vision Quest' & The Vision (2015) #1–12",
                "John Byrne, Tom King & Gabriel Hernandez Walta",
                "The Vision Tom King"
            )
            id == "tv:197189:s1" || t.contains("wonder man") -> pointer(
                "My Fair Super Hero & Hollywood Wonder Man",
                "Avengers (1963) #9, Wonder Man (1991) #1–12 & Wonder Man: My Fair Super Hero (2006)",
                "Stan Lee, Don Heck, Gerard Jones & Peter David",
                "Wonder Man Avengers"
            )
            id == "tv:114461:s1" || t.contains("ironheart") -> pointer(
                "Riri Williams: Invincible Ironheart",
                "Invincible Iron Man (2016) #1–11 & Ironheart (2018) #1–12",
                "Brian Michael Bendis, Stefano Caselli & Eve L. Ewing",
                "Ironheart Eve Ewing"
            )
            id == "tv:241259:s1" || t.contains("eyes of wakanda") -> pointer(
                "Wakanda: History of the Black Panthers",
                "Wakanda (2022) #1–5 & Rise of the Black Panther (2018) #1–6",
                "Evan Narcisse, Stephanie Williams & Paul Renaud",
                "Rise of the Black Panther"
            )
            id.startsWith("tv:138504:") || t.contains("zombies") -> pointer(
                "Marvel Zombies: Dead Days",
                "Ultimate Fantastic Four (2004) #21–23 & Marvel Zombies (2005) #1–5",
                "Robert Kirkman, Mark Millar & Sean Phillips",
                "Marvel Zombies Kirkman"
            )
            id.startsWith("tv:138503:") || t.contains("friendly neighborhood") -> pointer(
                "Untold Tales of Spider-Man & Lee/Ditko Early Years",
                "Amazing Fantasy (1962) #15, Amazing Spider-Man (1963) #1–20 & Untold Tales of Spider-Man (1995)",
                "Stan Lee, Steve Ditko & Kurt Busiek",
                "Amazing Spider-Man Steve Ditko"
            )

            // Iron Man Trilogy
            id == "movie:1726" -> pointer(
                "Tales of Suspense & Extremis",
                "Tales of Suspense (1959) #39 & Iron Man (2004) #1–6 'Extremis'",
                "Stan Lee, Don Heck, Warren Ellis & Adi Granov",
                "Iron Man Extremis"
            )
            id == "movie:10138" -> pointer(
                "Armor Wars & Demon in a Bottle",
                "Iron Man (1968) #120–128 'Demon in a Bottle' & #225–232 'Armor Wars'",
                "David Michelinie, Bob Layton & John Romita Jr.",
                "Iron Man Armor Wars"
            )
            id == "movie:68721" || id == "short:253980" -> pointer(
                "Extremis & Enter the Mandarin",
                "Iron Man (2004) #1–6 'Extremis' & Iron Man: Enter the Mandarin (2007) #1–6",
                "Warren Ellis, Adi Granov, Joe Casey & Eric Canete",
                "Iron Man Mandarin Extremis"
            )

            // Hulk
            id == "movie:1927" || id == "movie:1724" -> pointer(
                "Return of the Monster & Crossroads",
                "Incredible Hulk (1962) #1–6 & Incredible Hulk (2000) #34–39 'Return of the Monster'",
                "Stan Lee, Jack Kirby, Peter David, Bruce Jones & John Romita Jr.",
                "Incredible Hulk Return of the Monster"
            )

            // Thor Tetralogy
            id == "movie:10195" || id == "short:76535" -> pointer(
                "Journey into Mystery & Reborn from Ragnarok",
                "Journey into Mystery (1952) #83 & Thor (2007) #1–12",
                "Stan Lee, Jack Kirby, J. Michael Straczynski & Olivier Coipel",
                "Thor J Michael Straczynski"
            )
            id == "movie:76338" -> pointer(
                "The Accursed (Malekith & The Casket of Ancient Winters)",
                "Thor (1966) #344–349 & Thor: God of Thunder (2012) #13–17 'The Accursed'",
                "Walt Simonson & Jason Aaron",
                "Thor Malekith Walt Simonson"
            )
            id == "movie:284053" -> pointer(
                "Planet Hulk & The Surtur Saga",
                "Incredible Hulk (2000) #92–105 'Planet Hulk' & Thor (1966) #350–353",
                "Greg Pak, Carlo Pagulayan & Walt Simonson",
                "Incredible Hulk Planet Hulk"
            )
            id == "movie:616037" -> pointer(
                "Gorr the God Butcher & The Mighty Jane Foster",
                "Thor: God of Thunder (2012) #1–11 & The Mighty Thor (2015) #1–23",
                "Jason Aaron, Esad Ribić & Russell Dauterman",
                "Thor God of Thunder God Butcher"
            )

            // Captain America & Falcon/Winter Soldier
            id == "movie:1771" -> pointer(
                "Captain America Origin & Man Out of Time",
                "Captain America Comics (1941) #1, Tales of Suspense #63–68 & Captain America: Man Out of Time (2010)",
                "Joe Simon, Jack Kirby & Mark Waid",
                "Captain America Man Out of Time"
            )
            id == "movie:100402" -> pointer(
                "The Winter Soldier",
                "Captain America (2004) #1–14",
                "Ed Brubaker & Steve Epting",
                "Captain America Winter Soldier Brubaker"
            )
            id == "movie:271110" -> pointer(
                "Civil War",
                "Civil War (2006) #1–7 & Captain America (2004) #22–25",
                "Mark Millar, Steve McNiven & Ed Brubaker",
                "Marvel Civil War 2006"
            )
            id == "tv:88396:s1" -> pointer(
                "Sam Wilson: Captain America & U.S.Agent",
                "Truth: Red, White & Black (2003) #1–7, Captain America (1968) #332–350 & Captain America: Sam Wilson (2015)",
                "Robert Morales, Kyle Baker, Mark Gruenwald & Nick Spencer",
                "Captain America Sam Wilson"
            )

            // Avengers Movies & EMH
            id == "movie:24428" || id.startsWith("tv:33623:") || id == "short:76122" || id == "short:119569" -> pointer(
                "The Coming of the Avengers & The Ultimates",
                "Avengers (1963) #1–4 & The Ultimates (2002) #1–13",
                "Stan Lee, Jack Kirby, Mark Millar & Bryan Hitch",
                "Avengers 1963 Ultimates"
            )
            id == "movie:99861" -> pointer(
                "Ultron Unlimited & Behold... The Vision!",
                "Avengers (1963) #54–58 & Avengers (1998) #19–22 'Ultron Unlimited'",
                "Roy Thomas, John Buscema, Kurt Busiek & George Pérez",
                "Avengers Ultron Unlimited"
            )
            id == "movie:299536" || id == "movie:299534" -> pointer(
                "The Infinity Gauntlet & Infinity",
                "Thanos Quest (1990) #1–2, The Infinity Gauntlet (1991) #1–6 & Infinity (2013) #1–6",
                "Jim Starlin, George Pérez, Ron Lim & Jonathan Hickman",
                "The Infinity Gauntlet Jim Starlin"
            )

            // Guardians of the Galaxy & Groot
            id == "movie:118340" || id == "movie:283995" || id == "movie:447365" || id == "special:774752" -> pointer(
                "Annihilation: Conquest & Modern Guardians",
                "Annihilation: Conquest – Star-Lord (2007) #1–4, Guardians of the Galaxy (2008) #1–25 & Rocket Raccoon (1985) #1–4",
                "Dan Abnett, Andy Lanning, Bill Mantlo & Mike Mignola",
                "Guardians of the Galaxy Abnett Lanning"
            )
            id.startsWith("tv:114471:") -> pointer(
                "I Am Groot & Rocket Raccoon",
                "Groot (2015) #1–6 & I Am Groot (2017) #1–5",
                "Jeff Loveness, Brian Kesinger & Christopher Hastings",
                "Groot 2015 Marvel"
            )

            // Ant-Man Trilogy
            id == "movie:102899" || id == "movie:363088" -> pointer(
                "To Steal an Ant-Man & Astonishing Ant-Man",
                "Marvel Premiere (1972) #47–48 & The Astonishing Ant-Man (2015) #1–13",
                "David Michelinie, John Byrne & Nick Spencer",
                "Astonishing Ant-Man Scott Lang"
            )
            id == "movie:640146" -> pointer(
                "The Microverse & Kang Dynasty",
                "Avengers (1998) #41–55 'Kang Dynasty' & Ant-Man and the Wasp: Lost in the Microverse (2018) #1–5",
                "Kurt Busiek, Alan Davis & Mark Waid",
                "Avengers Kang Dynasty"
            )

            // Black Panther, Black Widow, Shang-Chi, Eternals, Captain Marvel
            id == "movie:284054" || id == "movie:505642" -> pointer(
                "Panther's Rage, Priest's Run & Sub-Mariner War",
                "Jungle Action (1972) #6–18, Black Panther (1998) #1–12 & A Nation Under Our Feet (2016) #1–12",
                "Don McGregor, Christopher Priest & Ta-Nehisi Coates",
                "Black Panther Christopher Priest"
            )
            id == "movie:497698" -> pointer(
                "Homecoming & The Name of the Rose",
                "Black Widow (1999) #1–3, Black Widow (2010) #1–5 & Black Widow (2014) #1–20",
                "Devin Grayson, Marjorie Liu, Nathan Edmondson & Phil Noto",
                "Black Widow Phil Noto"
            )
            id == "movie:566525" -> pointer(
                "Master of Kung Fu & Brothers and Sisters",
                "Master of Kung Fu (1974) #17–50 & Shang-Chi (2020) #1–5",
                "Steve Englehart, Doug Moench, Paul Gulacy & Gene Luen Yang",
                "Shang-Chi Gene Luen Yang"
            )
            id == "movie:524434" -> pointer(
                "Kirby's Fourth Host & Gaiman's Awakening",
                "The Eternals (1976) #1–19 & Eternals (2006) #1–7",
                "Jack Kirby, Neil Gaiman & John Romita Jr.",
                "Eternals Neil Gaiman Jack Kirby"
            )
            id == "movie:299537" || id == "movie:609681" -> pointer(
                "Higher, Further, Faster & The Kree-Skrull War",
                "Avengers (1963) #89–97 'Kree-Skrull War' & Captain Marvel (2012) #1–17",
                "Roy Thomas, Neal Adams, Kelly Sue DeConnick & Dexter Soy",
                "Captain Marvel Kelly Sue DeConnick"
            )

            // Doctor Strange, WandaVision, Agatha
            id == "movie:284052" -> pointer(
                "The Oath & Eternity Saga",
                "Strange Tales (1951) #110–146 & Doctor Strange: The Oath (2006) #1–5",
                "Stan Lee, Steve Ditko, Brian K. Vaughan & Marcos Martín",
                "Doctor Strange The Oath"
            )
            id == "movie:453395" -> pointer(
                "House of M, Darkhold & America Chavez",
                "House of M (2005) #1–8, Young Avengers (2013) #1–15 & Scarlet Witch (2015) #1–15",
                "Brian Michael Bendis, Olivier Coipel, Kieron Gillen & James Robinson",
                "House of M Scarlet Witch"
            )
            id == "tv:85271:s1" -> pointer(
                "The Vision & Nights of Wundagore",
                "Vision and the Scarlet Witch (1985) #1–12, House of M (2005) #1–8 & The Vision (2015) #1–12",
                "Steve Englehart, Brian Michael Bendis & Tom King",
                "Vision and the Scarlet Witch"
            )
            id == "tv:138501:s1" || t.contains("agatha") -> pointer(
                "The Witches' Road",
                "Fantastic Four (1961) #94 & Scarlet Witch (2015) #1–15 'The Witches' Road'",
                "Stan Lee, Jack Kirby & James Robinson",
                "Scarlet Witch Witches Road"
            )

            // Disney+ Phase 4–5 Series & Specials
            id.startsWith("tv:84958:") -> pointer(
                "Agent of Asgard & The Time Variance Authority",
                "Thor (1966) #372, Fantastic Four (1961) #352–354 & Loki: Agent of Asgard (2014) #1–17",
                "Walt Simonson, Al Ewing & Lee Garbett",
                "Loki Agent of Asgard"
            )
            id.startsWith("tv:91363:") -> pointer(
                "What If...? Classic Watcher Chronicles",
                "What If? (1977) #1–47 & What If? (1989) #1–114",
                "Roy Thomas, Jim Valentino & Mark Gruenwald",
                "What If 1977 Marvel"
            )
            id == "tv:88329:s1" -> pointer(
                "My Life as a Weapon",
                "Hawkeye (2012) #1–22",
                "Matt Fraction & David Aja",
                "Hawkeye Matt Fraction David Aja"
            )
            id == "tv:92749:s1" -> pointer(
                "From the Dead & Lunatic",
                "Moon Knight (1980) #1–25, Moon Knight (2014) #1–6 & Moon Knight (2016) #1–14",
                "Doug Moench, Bill Sienkiewicz, Warren Ellis, Jeff Lemire & Greg Smallwood",
                "Moon Knight Jeff Lemire"
            )
            id == "tv:92783:s1" -> pointer(
                "Sensational Fourth-Wall Law",
                "The Sensational She-Hulk (1989) #1–8 & She-Hulk (2004) #1–12",
                "John Byrne, Dan Slott & Juan Bobillo",
                "Sensational She-Hulk John Byrne"
            )
            id == "tv:92782:s1" -> pointer(
                "No Normal",
                "Ms. Marvel (2014) #1–11",
                "G. Willow Wilson & Adrian Alphona",
                "Ms Marvel No Normal"
            )
            id == "special:894205" -> pointer(
                "Legion of Monsters & Giant-Size Man-Thing",
                "Marvel Spotlight (1971) #2–4, Werewolf by Night (1972) #1–15 & Adventure into Fear (1970) #10–19",
                "Gerry Conway, Mike Ploog & Steve Gerber",
                "Werewolf by Night Mike Ploog"
            )
            id == "tv:114472:s1" -> pointer(
                "Secret Invasion & Meet the Skrulls",
                "Secret Invasion (2008) #1–8 & Meet the Skrulls (2019) #1–5",
                "Brian Michael Bendis, Leinil Francis Yu & Robbie Thompson",
                "Secret Invasion 2008"
            )
            id == "tv:122226:s1" -> pointer(
                "Parts of a Hole & Phoenix Song: Echo",
                "Daredevil (1998) #9–15 & #51–55 'Echo / Vision Quest'",
                "David Mack & Joe Quesada",
                "Daredevil Parts of a Hole Echo"
            )

            // ABC, S.H.I.E.L.D., Agent Carter, Freeform & Hulu
            id == "movie:31909" || id.startsWith("tv:1403:") || id.startsWith("tv:69060:") -> pointer(
                "Secret Warriors & Steranko's S.H.I.E.L.D.",
                "Strange Tales (1951) #135–168 & Secret Warriors (2009) #1–28",
                "Jim Steranko, Jonathan Hickman & Stefano Caselli",
                "Secret Warriors Jonathan Hickman"
            )
            id.startsWith("tv:61550:") || id == "short:211387" -> pointer(
                "Operation S.I.N. & Peggy Carter: Agent of the SSR",
                "Operation S.I.N. (2015) #1–5 & Agent Carter: S.H.I.E.L.D. 50th Anniversary (2015) #1",
                "Kathryn Immonen & Rich Ellis",
                "Operation SIN Peggy Carter"
            )
            id.startsWith("tv:68716:") -> pointer(
                "Attilan Royal Family",
                "Fantastic Four (1961) #45–47 & Inhumans (1998) #1–12",
                "Stan Lee, Jack Kirby, Paul Jenkins & Jae Lee",
                "Inhumans Paul Jenkins Jae Lee"
            )
            id.startsWith("tv:66190:") -> pointer(
                "Child of Light and Child of Darkness",
                "Peter Parker, The Spectacular Spider-Man (1976) #64 & Cloak and Dagger (1983) #1–4",
                "Bill Mantlo, Ed Hannigan & Rick Leonardi",
                "Cloak and Dagger 1983"
            )
            id.startsWith("tv:67466:") -> pointer(
                "Pride and Joy",
                "Runaways (2003) #1–18",
                "Brian K. Vaughan & Adrian Alphona",
                "Runaways Brian K Vaughan"
            )
            id.startsWith("tv:88987:") -> pointer(
                "Son of Satan & Prince of Lies",
                "Marvel Spotlight (1971) #12–24 & Hellstorm: Prince of Lies (1993) #12–21",
                "Gary Friedrich, Herb Trimpe & Warren Ellis",
                "Hellstorm Prince of Lies"
            )
            id.startsWith("tv:93289:") -> pointer(
                "Super-Villain Team-Up: M.O.D.O.K.'s 11",
                "Tales of Suspense (1959) #93–94, M.O.D.O.K.'s 11 (2007) #1–5 & M.O.D.O.K.: Head Games (2020) #1–4",
                "Stan Lee, Jack Kirby, Fred Van Lente, Jordan Blum & Patton Oswalt",
                "MODOK Head Games"
            )
            id.startsWith("tv:93288:") -> pointer(
                "Year of the Monkey",
                "Hit-Monkey (2010) #1 & #1–3",
                "Daniel Way & Dalibor Talajić",
                "Hit-Monkey Daniel Way"
            )

            // Defenders Saga & Daredevil: Born Again
            id.startsWith("tv:61889:") || id.startsWith("tv:202555:") || id == "movie:9480" -> pointer(
                "The Man Without Fear, Born Again & Mayor Fisk",
                "Daredevil (1964) #168–191, #227–233 'Born Again', Daredevil (1998) #26–50 & Daredevil (2015) #595–600",
                "Frank Miller, David Mazzucchelli, Brian Michael Bendis, Alex Maleev & Charles Soule",
                "Daredevil Born Again Frank Miller"
            )
            id == "movie:9947" -> pointer(
                "Elektra: Assassin",
                "Daredevil (1964) #168–181 & Elektra: Assassin (1986) #1–8",
                "Frank Miller & Bill Sienkiewicz",
                "Elektra Assassin Frank Miller"
            )
            id.startsWith("tv:38472:") -> pointer(
                "Alias: Jessica Jones",
                "Alias (2001) #1–28",
                "Brian Michael Bendis & Michael Gaydos",
                "Alias Jessica Jones Bendis"
            )
            id.startsWith("tv:62126:") -> pointer(
                "Hero for Hire & Power Man",
                "Luke Cage, Hero for Hire (1972) #1–16 & Power Man and Iron Fist (2016) #1–15",
                "Archie Goodwin, George Tuska & David F. Walker",
                "Luke Cage Hero for Hire"
            )
            id.startsWith("tv:62127:") -> pointer(
                "The Last Iron Fist Story",
                "Marvel Premiere (1972) #15–25 & The Immortal Iron Fist (2006) #1–16",
                "Roy Thomas, Gil Kane, Ed Brubaker, Matt Fraction & David Aja",
                "Immortal Iron Fist Brubaker Fraction"
            )
            id.startsWith("tv:62285:") -> pointer(
                "Diamonds Are Forever (Street-Level Defenders)",
                "The Defenders (2017) #1–10",
                "Brian Michael Bendis & David Marquez",
                "The Defenders 2017"
            )
            id.startsWith("tv:67178:") || id == "movie:8867" || id == "movie:7220" || id == "movie:13056" -> pointer(
                "Welcome Back, Frank & The Slavers",
                "The Punisher (1986) #1–5, The Punisher (2000) #1–12 & Punisher MAX (2004) #1–30",
                "Steven Grant, Mike Zeck, Garth Ennis & Steve Dillon",
                "Punisher Welcome Back Frank"
            )

            // Spider-Man (MCU, Raimi, Webb, Sony & Spider-Verse)
            id == "movie:315635" || id == "movie:429617" -> pointer(
                "If This Be My Destiny...! & Ultimate Peter Parker",
                "Amazing Spider-Man (1963) #2, #13, #31–33 & Ultimate Spider-Man (2000) #1–13",
                "Stan Lee, Steve Ditko & Brian Michael Bendis",
                "Amazing Spider-Man If This Be My Destiny"
            )
            id == "movie:634649" -> pointer(
                "Spider-Verse & One Moment in Time",
                "Amazing Spider-Man (2014) #9–15 'Spider-Verse' & Amazing Spider-Man (1999) #638–641",
                "Dan Slott, Olivier Coipel & Joe Quesada",
                "Amazing Spider-Man Spider-Verse 2014"
            )
            id == "movie:557" || id == "movie:558" || id == "movie:559" || id.startsWith("tv:3854:") || id.startsWith("tv:888:") -> pointer(
                "Spider-Man No More! & The Alien Costume Saga",
                "Amazing Fantasy (1962) #15, Amazing Spider-Man (1963) #39–40, #50 & #252–259",
                "Stan Lee, Steve Ditko, John Romita Sr., Roger Stern & Ron Frenz",
                "Amazing Spider-Man 50 Spider-Man No More"
            )
            id == "movie:1930" || id == "movie:102382" -> pointer(
                "The Night Gwen Stacy Died",
                "Amazing Spider-Man (1963) #6, #121–122 & Ultimate Spider-Man (2000) #33–39",
                "Stan Lee, Gerry Conway, Gil Kane & Brian Michael Bendis",
                "Night Gwen Stacy Died"
            )
            id == "movie:324857" || id == "movie:569094" -> pointer(
                "Miles Morales: Ultimate Fallout & Sitting in a Tree",
                "Ultimate Fallout (2011) #4, Ultimate Comics Spider-Man (2011) #1–18 & Spider-Men (2012) #1–5",
                "Brian Michael Bendis, Sara Pichelli & Stuart Immonen",
                "Miles Morales Ultimate Comics Spider-Man"
            )
            id == "movie:335983" || id == "movie:580489" || id == "movie:912649" -> pointer(
                "Lethal Protector, Maximum Carnage & King in Black",
                "Venom: Lethal Protector (1993) #1–6, Maximum Carnage (1993) & King in Black (2020) #1–5",
                "David Michelinie, Mark Bagley, Donny Cates & Ryan Stegman",
                "Venom Lethal Protector King in Black"
            )
            id == "movie:526896" -> pointer(
                "Morbius, the Living Vampire",
                "Amazing Spider-Man (1963) #101–102 & Morbius: The Living Vampire (1992) #1–12",
                "Roy Thomas, Gil Kane & Len Kaminski",
                "Morbius the Living Vampire"
            )
            id == "movie:634492" -> pointer(
                "Nothing Can Stop the Juggernaut! (Madame Web Debut)",
                "Amazing Spider-Man (1963) #210 & #229–230",
                "Denny O'Neil, Roger Stern & John Romita Jr.",
                "Madame Web Amazing Spider-Man 210"
            )
            id == "movie:539972" -> pointer(
                "Kraven's Last Hunt",
                "Amazing Spider-Man (1963) #15 & Web of Spider-Man #31–32 / Amazing Spider-Man #293–294",
                "Stan Lee, Steve Ditko, J.M. DeMatteis & Mike Zeck",
                "Kravens Last Hunt"
            )

            // Fox X-Men, Deadpool, Animated X-Men '97 & Mutants
            id == "movie:36657" || id == "movie:36658" || id.startsWith("tv:69629:") || id.startsWith("tv:15447:") -> pointer(
                "God Loves, Man Kills & Mutant Genesis",
                "Marvel Graphic Novel (1982) #5 'God Loves, Man Kills' & X-Men (1991) #1–3",
                "Chris Claremont, Brent Anderson & Jim Lee",
                "X-Men God Loves Man Kills"
            )
            id == "movie:36668" || id == "movie:320288" -> pointer(
                "The Dark Phoenix Saga & Gifted (Cure Arc)",
                "Uncanny X-Men (1963) #129–137 & Astonishing X-Men (2004) #1–6 'Gifted'",
                "Chris Claremont, John Byrne, Joss Whedon & John Cassaday",
                "Uncanny X-Men Dark Phoenix Saga"
            )
            id == "movie:2080" || id == "movie:76170" -> pointer(
                "Weapon X & Wolverine (Japan Honor Saga)",
                "Marvel Comics Presents (1988) #72–84 'Weapon X' & Wolverine (1982) #1–4",
                "Barry Windsor-Smith, Chris Claremont & Frank Miller",
                "Wolverine Claremont Frank Miller"
            )
            id == "movie:49538" -> pointer(
                "X-Men: First Class & Magneto Testament",
                "X-Men (1963) #1–12 & X-Men: First Class (2006) #1–8",
                "Stan Lee, Jack Kirby & Jeff Parker",
                "X-Men First Class"
            )
            id == "movie:127585" -> pointer(
                "Days of Future Past",
                "Uncanny X-Men (1963) #141–142",
                "Chris Claremont & John Byrne",
                "Uncanny X-Men Days of Future Past"
            )
            id == "movie:246655" -> pointer(
                "Fall of the Mutants & Age of Apocalypse",
                "X-Factor (1986) #6, #19–26 & X-Men: Alpha / Omega (1995)",
                "Louise Simonson, Walter Simonson & Scott Lobdell",
                "X-Men Age of Apocalypse"
            )
            id == "movie:263115" -> pointer(
                "Old Man Logan & Innocence Lost (X-23)",
                "Wolverine (2003) #66–72 'Old Man Logan' & X-23 (2005) #1–6",
                "Mark Millar, Steve McNiven, Craig Kyle & Christopher Yost",
                "Wolverine Old Man Logan"
            )
            id == "movie:293660" || id == "movie:383498" || id == "movie:533535" -> pointer(
                "The Good, the Bad and the Ugly & Cable & Deadpool",
                "Deadpool (1997) #1–33, Cable & Deadpool (2004) #1–50 & Deadpool (2012) #15–19",
                "Joe Kelly, Fabian Nicieza, Gerry Duggan & Brian Posehn",
                "Deadpool Joe Kelly Cable"
            )
            id == "movie:340102" -> pointer(
                "The Demon Bear Saga",
                "The New Mutants (1983) #18–20",
                "Chris Claremont & Bill Sienkiewicz",
                "New Mutants Demon Bear Saga"
            )
            id.startsWith("tv:67195:") -> pointer(
                "Legion: Son of Xavier",
                "New Mutants (1983) #25–28 & X-Men: Legacy (2012) #1–24",
                "Chris Claremont, Bill Sienkiewicz & Simon Spurrier",
                "X-Men Legacy Legion Simon Spurrier"
            )
            id.startsWith("tv:4574:") || id.startsWith("tv:138502:") -> pointer(
                "Inferno, E Is for Extinction & Operation: Zero Tolerance",
                "Uncanny X-Men (1963) #239–243, New X-Men (2001) #114–116 & X-Men (1991) #65–70",
                "Chris Claremont, Marc Silvestri, Grant Morrison, Frank Quitely & Scott Lobdell",
                "New X-Men E Is for Extinction Inferno"
            )

            // Blade, Ghost Rider, 2000s Fantastic Four & Howard the Duck
            id == "movie:36647" || id == "movie:36586" || id == "movie:36648" -> pointer(
                "The Tomb of Dracula & Nightstalkers",
                "The Tomb of Dracula (1972) #10, #13, #24 & Nightstalkers (1992) #1–18",
                "Marv Wolfman, Gene Colan & D.G. Chichester",
                "Tomb of Dracula Blade"
            )
            id == "movie:1250" || id == "movie:71676" -> pointer(
                "Road to Damnation",
                "Marvel Spotlight (1971) #5 & Ghost Rider (2005) #1–6 'Road to Damnation'",
                "Gary Friedrich, Mike Ploog, Garth Ennis & Clayton Crain",
                "Ghost Rider Road to Damnation"
            )
            id == "movie:9738" || id == "movie:1979" || id == "movie:166424" -> pointer(
                "The Coming of Galactus & Ultimate Fantastic Four",
                "Fantastic Four (1961) #1, #5, #48–50 & Ultimate Fantastic Four (2004) #1–6",
                "Stan Lee, Jack Kirby, Brian Michael Bendis & Mark Millar",
                "Fantastic Four 1961 Lee Kirby"
            )
            id == "movie:10658" -> pointer(
                "Trapped in a World He Never Made!",
                "Adventure into Fear (1970) #19 & Howard the Duck (1976) #1–27",
                "Steve Gerber, Val Mayerik & Gene Colan",
                "Howard the Duck Steve Gerber"
            )
            // Wave 16: 90s Marvel Animated Universe, Yost-Verse, Cult Live-Action & Viral One-Shots
            id == "tv:4604:s1" -> pointer(
                "The Galactus Trilogy & This Man... This Monster!",
                "Fantastic Four (1961) #48–51, #57–60 & #74–77",
                "Stan Lee & Jack Kirby",
                "Fantastic Four Galactus Trilogy Lee Kirby"
            )
            id == "tv:2912:s1" -> pointer(
                "Armor Wars & Force Works",
                "Iron Man (1968) #225–232 'Armor Wars' & Force Works (1994) #1–12",
                "David Michelinie, Bob Layton, Dan Abnett & Andy Lanning",
                "Iron Man Armor Wars Force Works"
            )
            id == "tv:3486:s1" -> pointer(
                "The Incredible Hulk & Savage She-Hulk",
                "Incredible Hulk (1968) #324–346 & Savage She-Hulk (1980) #1",
                "Al Milgrom, Peter David, Stan Lee & John Buscema",
                "Incredible Hulk Grey Hulk She-Hulk"
            )
            id == "tv:3702:s1" -> pointer(
                "Parable & Rebirth of Thanos",
                "Silver Surfer (1968) #1–18, Silver Surfer: Parable (1988) #1–2 & Silver Surfer (1987) #34–38",
                "Stan Lee, John Buscema, Moebius & Jim Starlin",
                "Silver Surfer Stan Lee Buscema Starlin"
            )
            id == "tv:1668:s1" -> pointer(
                "Counter-Earth & High Evolutionary",
                "Marvel Premiere (1972) #1–2 'The Power of Warlock' & Spider-Man Unlimited (1999) #1–5",
                "Roy Thomas, Gil Kane & Mark Bagley",
                "High Evolutionary Counter-Earth Spider-Man"
            )
            id == "movie:14611" -> pointer(
                "And Now... The Wolverine! & Thor vs. Hulk",
                "Incredible Hulk (1968) #180–181, Wolverine (1988) #1–10 & Thor (1966) #385",
                "Len Wein, Herb Trimpe, Chris Claremont & Stan Lee",
                "Incredible Hulk 181 Wolverine Thor"
            )
            id == "movie:15257" -> pointer(
                "Tales of Asgard",
                "Journey into Mystery (1952) #97–125 & Thor: Son of Asgard (2004) #1–12",
                "Stan Lee, Jack Kirby & Akira Yoshida",
                "Thor Tales of Asgard Lee Kirby"
            )
            id.startsWith("tv:71694:") -> pointer(
                "Mutant Underground, Fenris & The Inner Circle",
                "Uncanny X-Men (1963) #141–142, #194, #200 & Exiles (2001) #1–12",
                "Chris Claremont, John Byrne, John Romita Jr. & Judd Winick",
                "Uncanny X-Men Fenris Hellfire Club"
            )
            id == "tv:156:s1" -> pointer(
                "House of Chthon & Nightstalkers",
                "Tomb of Dracula (1972) #10 & Blade: Vampire Hunter (1999) #1–6",
                "Marv Wolfman, Gene Colan & Bart Sears",
                "Blade Vampire Hunter Wolfman Colan"
            )
            id == "tv:2398:s1" -> pointer(
                "Mutant X: Origin of the New Mutants",
                "Marvel Graphic Novel (1982) #4 'The New Mutants' & Mutant X: Origin (2002) #1",
                "Chris Claremont, Bob McLeod & Howard Mackie",
                "New Mutants Chris Claremont"
            )
            id == "short:631132" -> pointer(
                "Spider-Man Street-Level Crime Busts",
                "Amazing Spider-Man (1963) #1, #263 & Friendly Neighborhood Spider-Man (2019) #1–6",
                "Stan Lee, Steve Ditko & Tom Taylor",
                "Friendly Neighborhood Spider-Man Tom Taylor"
            )
            id == "short:413279" || id == "short:441829" || id == "short:498492" -> pointer(
                "Thor on Midgard & Contest of Champions",
                "Thor (2007) #1–6 & Contest of Champions (2015) #1–6",
                "J. Michael Straczynski, Olivier Coipel & Al Ewing",
                "Thor J Michael Straczynski"
            )

            else -> pointer(
                "${catalog.title} Comic Source Run",
                "Marvel Comics ${catalog.earthId.canonicalName} Essentials",
                "Marvel Bullpen Creators",
                catalog.title.substringBefore(" (")
            )
        }
    }

    /**
     * Wave 10 #2: Formatted single-line comic inspiration citation string.
     */
    fun comicSourceInspiration(catalog: MediaCatalogEntity): String =
        comicSourcePointerFor(catalog).formattedSummary

    /**
     * Wave 10 #4: Official YouTube trailer search query URL for 1-tap trailer viewing when offline/no TMDB key.
     */
    fun officialTrailerUrl(catalog: MediaCatalogEntity): String {
        val cleanTitle = catalog.title
            .substringBefore(" (S")
            .substringBefore(" — Ep")
            .trim()
        val yearHint = catalog.releaseDate?.take(4).orEmpty()
        val rawQuery = "$cleanTitle $yearHint Marvel Official Trailer".trim()
        val encoded = URLEncoder.encode(rawQuery, "UTF-8")
        return "https://www.youtube.com/results?search_query=$encoded"
    }

    /**
     * Wave 10 #4: Official Marvel Behind-the-Scenes Featurette & Breakdown YouTube query URL.
     */
    fun officialFeaturetteUrl(catalog: MediaCatalogEntity): String {
        val cleanTitle = catalog.title
            .substringBefore(" (S")
            .substringBefore(" — Ep")
            .trim()
        val yearHint = catalog.releaseDate?.take(4).orEmpty()
        val rawQuery = "$cleanTitle $yearHint Marvel Studios Behind the Scenes Featurette".trim()
        val encoded = URLEncoder.encode(rawQuery, "UTF-8")
        return "https://www.youtube.com/results?search_query=$encoded"
    }
}
