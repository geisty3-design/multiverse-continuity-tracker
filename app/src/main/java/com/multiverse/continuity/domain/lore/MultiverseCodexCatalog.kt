package com.multiverse.continuity.domain.lore

enum class CodexCategory(val label: String, val sectionSubtitle: String) {
    ORGANIZATION_TEAM(
        label = "Organizations & Teams",
        sectionSubtitle = "TVA, S.H.I.E.L.D., Avengers, Defenders, X-Men, Fantastic Four & Spider-Society"
    ),
    CHARACTER_VARIANT(
        label = "Characters & Variants",
        sectionSubtitle = "Key multiverse heroes, Anchor Beings, and arch-threats across Earths"
    ),
    COSMIC_ARTIFACT(
        label = "Artifacts & Nexus Concepts",
        sectionSubtitle = "Darkhold, Infinity Stones, Ten Rings, Quantum Bangles & Incursion physics"
    )
}

data class CodexEntry(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CodexCategory,
    val loreSummary: String,
    val appearanceTmdbIds: List<String>,
    val searchKeywords: List<String> = emptyList()
)

data class ThematicTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val tmdbIds: List<String>
)

object MultiverseCodexCatalog {

    val CODEX_ENTRIES: List<CodexEntry> = listOf(
        // --- ORGANIZATIONS & TEAMS ---
        CodexEntry(
            id = "tva_organization",
            name = "Time Variance Authority (TVA)",
            subtitle = "Outside Time & Space • Temporal Loom -> Yggdrasil",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Founded by He Who Remains to prune branched timelines, reformed by Loki and Mobius to safeguard free-will multiverse branches, and later rogue-operated by Mr. Paradox in the Void.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("tva", "mobius", "paradox", "tempad", "he who remains")
        ),
        CodexEntry(
            id = "coulson_shield",
            name = "S.H.I.E.L.D., SSR & S.W.O.R.D.",
            subtitle = "SSR 1946 -> Fury's Big Week -> Project T.A.H.I.T.I. & SABER",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Traces Earth-616 global defense from Peggy Carter's post-WWII SSR missions through Nick Fury & Agent Coulson's Avengers Initiative, HYDRA's infiltration, Inhumans, Quantum time jumps, and S.W.O.R.D./SABER.",
            appearanceTmdbIds = listOf(
                "movie:1771", "tv:61550:s1", "tv:61550:s2", "short:211387", "movie:299537",
                "movie:1726", "movie:10138", "short:76535", "movie:10195", "short:76122",
                "movie:24428", "tv:1403:s1", "movie:76338", "tv:1403:s1:e8-16", "movie:100402",
                "tv:1403:s1:e17-22", "tv:1403:s2", "movie:99861", "tv:1403:s2:e20-22",
                "tv:1403:s3", "movie:271110", "tv:1403:s3:e20-22", "tv:1403:s4", "tv:69060:s1",
                "tv:1403:s4:e9-15", "tv:1403:s4:e16-22", "tv:1403:s5", "tv:1403:s5:e11-18",
                "tv:1403:s5:e19-22", "tv:1403:s6", "tv:1403:s7", "tv:1403:s7:e3-4",
                "tv:1403:s7:e5-12", "tv:1403:s7:e13", "tv:85271:s1", "movie:609681"
            ),
            searchKeywords = listOf("coulson", "peggy carter", "shield", "sword", "nick fury", "quake", "daisy")
        ),
        CodexEntry(
            id = "captain_america_thunderbolts",
            name = "The Avengers & New Avengers (Thunderbolts*)",
            subtitle = "Earth's Mightiest Heroes -> Sam Wilson's Squad & Watchtower Team",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "From the original 2012 Battle of New York roster and Endgame's Time Heist to Sam Wilson rebuilding the Avengers in Brave New World while Valentina's Thunderbolts* become the New Avengers.",
            appearanceTmdbIds = listOf("movie:24428", "movie:99861", "movie:271110", "movie:299536", "movie:299534", "tv:88396:s1", "movie:497698", "movie:822119", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("avengers", "captain america", "sam wilson", "bucky", "yelena", "thunderbolts", "sentry")
        ),
        CodexEntry(
            id = "defenders_organization",
            name = "The Defenders & NYC Vigilantes",
            subtitle = "Hell's Kitchen, Harlem & Mayor Fisk's Anti-Vigilante Task Force",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Daredevil, Jessica Jones, Luke Cage, Iron Fist, and The Punisher defending New York across interleaved Netflix episode arcs and reuniting against Mayor Wilson Fisk's martial law in Daredevil: Born Again.",
            appearanceTmdbIds = listOf(
                "tv:61889:s1", "tv:38472:s1", "tv:61889:s2", "tv:62126:s1",
                "tv:61889:s2:e5-13", "tv:62126:s1:e7-13", "tv:62127:s1", "tv:62285:s1",
                "tv:67178:s1", "tv:62126:s2", "tv:62126:s2:e11-13", "tv:62127:s2",
                "tv:61889:s3", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3"
            ),
            searchKeywords = listOf("defenders", "jessica jones", "luke cage", "iron fist", "hell's kitchen")
        ),
        CodexEntry(
            id = "xmen_organization",
            name = "X-Men, X-Force & Xavier's School",
            subtitle = "Earth-10005 & Earth-92131 Mutant Brotherhoods",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Professor X and Magneto's mutant factions across 1962 First Class, Days of Future Past, Wade Wilson's X-Force, and the 1990s Earth-92131 animated X-Men & Spider-Man crossover blocks leading into X-Men '97.",
            appearanceTmdbIds = listOf(
                "movie:36657", "movie:36658", "movie:36668", "movie:49538", "movie:127585",
                "movie:383498", "tv:4574:s1", "tv:888:s1:e17-18", "tv:4574:s1:e27-57",
                "tv:4574:s1:e58-76", "tv:888:s1:e53-65", "tv:138502:s1", "tv:138502:s2",
                "tv:138502:s3", "movie:533535", "movie:1003596"
            ),
            searchKeywords = listOf("x-men", "x-force", "xavier", "magneto", "cyclops", "mutants")
        ),
        CodexEntry(
            id = "fantastic_four",
            name = "The Fantastic Four (Future Foundation)",
            subtitle = "Earth-828 Baxter Building & Legacy Earth-121698",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Reed Richards, Sue Storm, Johnny Storm, Ben Grimm, and cosmic-powered young Franklin Richards bridge retro-futuristic 1960s Earth-828 straight into Earth-616 at the end of Thunderbolts*.",
            appearanceTmdbIds = listOf("movie:9738", "movie:1979", "movie:166424", "movie:453395", "movie:533535", "movie:986056", "movie:617126", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("fantastic four", "reed richards", "franklin", "galactus", "johnny storm")
        ),
        CodexEntry(
            id = "spider_society_organization",
            name = "Spider-Society & Web Warriors",
            subtitle = "Nueva York HQ • Canon Event Guardians",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Miguel O'Hara's interdimensional Spider-Society patrolling anomalies across the Spider-Verse while Miles Morales, Gwen Stacy, and 1990s Earth-92131 Spider-Wars paved the original multiverse web.",
            appearanceTmdbIds = listOf("tv:888:s1:e53-65", "movie:324857", "movie:569094", "movie:634649", "tv:138503:s1", "tv:138503:s2"),
            searchKeywords = listOf("spider-society", "miguel o'hara", "gwen stacy", "miles morales")
        ),
        CodexEntry(
            id = "guardians_organization",
            name = "Guardians of the Galaxy",
            subtitle = "Knowhere HQ • Cosmic Outlaws",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Star-Lord, Gamora, Rocket, Groot, Drax, Nebula, Mantis, and Adam Warlock protecting the cosmic frontier across Vol. 1, I Am Groot Ep 1, Vol. 2, Infinity War, Endgame, Holiday Special & Vol. 3.",
            appearanceTmdbIds = listOf("movie:118340", "tv:114471:s1", "movie:283995", "tv:114471:s1:e2-5", "movie:299536", "movie:299534", "special:774752", "movie:447365"),
            searchKeywords = listOf("guardians", "star-lord", "rocket", "groot", "knowhere")
        ),

        // --- CHARACTERS & MULTIVERSE VARIANTS ---
        CodexEntry(
            id = "doom",
            name = "Doctor Doom (Victor von Doom)",
            subtitle = "Multiverse Saga Arch-Threat • Earth-828 / Latveria",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Teased in The Fantastic Four: First Steps kneeling beside Franklin Richards in the Baxter Building before sparking the multiverse collision of Avengers: Doomsday and Battleworld in Secret Wars.",
            appearanceTmdbIds = listOf("movie:9738", "movie:1979", "movie:166424", "movie:617126", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("doom", "latveria", "battleworld")
        ),
        CodexEntry(
            id = "loki",
            name = "Loki (God of Stories)",
            subtitle = "Earth-616 -> 2012 Branched Variant -> TVA Yggdrasil",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Escaped 2012 New York with the Tesseract during Endgame's Time Heist, dismantled the Temporal Loom, and now sits outside time physically sustaining the Multiverse Yggdrasil branches.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:76338", "movie:284053", "movie:299536", "movie:299534", "tv:84958:s1", "tv:84958:s2", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("loki", "sylvie", "yggdrasil", "tva")
        ),
        CodexEntry(
            id = "wolverine",
            name = "Wolverine (Logan & Variants)",
            subtitle = "Earth-10005 Anchor Being & Void Variant",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "James Howlett's 2029 sacrifice in Logan triggered the slow decay of Earth-10005 until Wade Wilson recruited a guilt-ridden variant Wolverine to save the timeline from Cassandra Nova's Time Ripper.",
            appearanceTmdbIds = listOf("movie:36657", "movie:36658", "movie:36668", "movie:2080", "movie:49538", "movie:76170", "movie:127585", "movie:246655", "movie:263115", "tv:4574:s1", "tv:138502:s1", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("wolverine", "logan", "anchor being", "adamantium", "x-23")
        ),
        CodexEntry(
            id = "deadpool",
            name = "Deadpool (Wade Wilson)",
            subtitle = "Earth-10005 Merc with a Mouth • Cable's Time-Slider",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Used Cable's time-travel device across timelines before Mr. Paradox's TVA cell pulled him into the Void alongside Wolverine, Blade, Elektra, Gambit, and Johnny Storm.",
            appearanceTmdbIds = listOf("movie:2080", "movie:293660", "movie:383498", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("deadpool", "wade wilson", "x-force", "paradox")
        ),
        CodexEntry(
            id = "spidermen",
            name = "Spider-Men Across the Multiverse",
            subtitle = "Earth-616, Earth-96283, Earth-120703, Earth-1610 & Earth-86445",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Three live-action Peter Parkers united at the Statue of Liberty in No Way Home while Miles Morales and Miguel O'Hara's Spider-Society patrol canon events across the animated Spider-Verse.",
            appearanceTmdbIds = listOf("movie:557", "movie:558", "movie:559", "movie:1930", "movie:102382", "movie:271110", "movie:315635", "movie:299536", "movie:299534", "movie:429617", "movie:634649", "movie:324857", "movie:569094", "tv:138503:s1", "tv:138503:s2", "movie:969681", "movie:1003598"),
            searchKeywords = listOf("spider-man", "peter parker", "miles morales", "miguel")
        ),
        CodexEntry(
            id = "wanda",
            name = "Scarlet Witch & Vision Family",
            subtitle = "Wanda, Vision, Billy Maximoff & Agatha Harkness",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "From Sokovia and Westview's Hex to Mount Wundagore, the Witches' Road in Agatha All Along, and White Vision's awakening in VisionQuest.",
            appearanceTmdbIds = listOf("movie:100402", "movie:99861", "movie:271110", "movie:299536", "movie:299534", "tv:85271:s1", "movie:453395", "tv:138501:s1", "tv:226637:s1"),
            searchKeywords = listOf("wanda", "scarlet witch", "vision", "agatha", "wiccan", "billy")
        ),
        CodexEntry(
            id = "strange",
            name = "Doctor Strange & Clea",
            subtitle = "Master of the Mystic Arts • Incursion Walker",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Guarded the Time Stone, dreamwalked across Earth-838, and departed into the Dark Dimension with Clea to repair an incursion.",
            appearanceTmdbIds = listOf("movie:284052", "movie:284053", "movie:299536", "movie:299534", "tv:91363:s1", "movie:634649", "movie:453395", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("doctor strange", "stephen strange", "clea", "wong")
        ),
        CodexEntry(
            id = "daredevil_kingpin",
            name = "Daredevil, Punisher & Mayor Kingpin",
            subtitle = "Earth-616 Hell's Kitchen -> NYC Martial Law",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Matt Murdock, Frank Castle, and Wilson Fisk's decade-long rivalry spanning Netflix's interleaved Defenders episode arcs through Hawkeye, She-Hulk, Echo, and Daredevil: Born Again S1–S3.",
            appearanceTmdbIds = listOf("tv:61889:s1", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:62285:s1", "tv:67178:s1", "tv:61889:s3", "tv:67178:s2", "movie:634649", "tv:88329:s1", "tv:92783:s1", "tv:122226:s1", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3"),
            searchKeywords = listOf("daredevil", "matt murdock", "kingpin", "wilson fisk", "punisher", "frank castle")
        ),
        CodexEntry(
            id = "venom_symbiotes",
            name = "Venom, Knull & The Symbiote Hive-Mind",
            subtitle = "80 Billion Light-Years of Multiverse Hive Knowledge",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Symbiote hive-mind memory across universes pulled Eddie Brock into Earth-616 during No Way Home, leaving a symbiote trace behind before Knull's awakening.",
            appearanceTmdbIds = listOf("movie:559", "movie:335983", "movie:580489", "movie:634649", "movie:912649", "tv:138503:s2"),
            searchKeywords = listOf("venom", "symbiote", "eddie brock", "knull", "carnage")
        ),
        // --- ARTIFACTS & NEXUS CONCEPTS ---
        CodexEntry(
            id = "darkhold",
            name = "The Darkhold (Book of the Damned)",
            subtitle = "Chthon's Corrupting Grimoire Across Television & Film",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Copied from the walls of Mount Wundagore; surfaced with Robbie Reyes & AIDA in Agents of S.H.I.E.L.D. S4, Morgan le Fay in Runaways S3 Ep 5–10, Agatha Harkness in WandaVision, and destroyed across every universe by Wanda in Multiverse of Madness.",
            appearanceTmdbIds = listOf("tv:1403:s4", "tv:1403:s4:e9-15", "tv:1403:s4:e16-22", "tv:67466:s3:e5-10", "tv:85271:s1", "movie:453395", "tv:138501:s1"),
            searchKeywords = listOf("darkhold", "wundagore", "chthon")
        ),
        CodexEntry(
            id = "infinity_stones",
            name = "The Six Infinity Stones",
            subtitle = "Space, Mind, Reality, Power, Time & Soul",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Forged at the Big Bang, weaponized by HYDRA, Ultron, Malekith, Ronan, and Thanos, retrieved across time in Endgame, and rendered inert paperweights outside time inside the TVA.",
            appearanceTmdbIds = listOf("movie:1771", "movie:24428", "movie:76338", "movie:118340", "movie:99861", "movie:284052", "movie:299536", "movie:299537", "movie:299534", "tv:84958:s1", "tv:91363:s1"),
            searchKeywords = listOf("infinity stones", "tesseract", "aether", "time stone")
        ),
        CodexEntry(
            id = "ten_rings_bangles",
            name = "The Ten Rings & Quantum Bangles",
            subtitle = "Ancient Cosmic Beacons & Spacetime Tear Relics",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Wenwu's mystical Ten Rings emit a deep-space beacon while Kamala Khan's Quantum Bangles opened a spacetime rift into an X-Men reality in The Marvels.",
            appearanceTmdbIds = listOf("movie:1726", "movie:68721", "short:253980", "movie:566525", "tv:92782:s1", "movie:609681"),
            searchKeywords = listOf("ten rings", "quantum bangles", "kamala", "shang-chi")
        ),
        CodexEntry(
            id = "incursions_anchor_beings",
            name = "Incursions, Anchor Beings & The Void",
            subtitle = "Core Multiverse Physics Leading Into Doomsday & Secret Wars",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "When boundaries between universes erode — via dreamwalking, spacetime tears, Anchor Being death, or Doctor Doom's machinations — two Earths collide in an Incursion, while pruned remnants gather around Alioth in the Void.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:634649", "movie:453395", "movie:569094", "movie:609681", "movie:533535", "movie:986056", "movie:617126", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("incursion", "anchor being", "void", "alioth", "tva")
        )
    )

    val CURATED_THEMATIC_TRACKS: List<ThematicTrack> = listOf(
        ThematicTrack(
            id = "track_road_to_doomsday",
            title = "Road to Avengers: Doomsday & Secret Wars",
            subtitle = "Essential Multiverse Saga & legacy pillars converging on Doom and Battleworld",
            tmdbIds = listOf(
                "tv:84958:s1", "tv:85271:s1", "movie:634649", "movie:453395",
                "tv:84958:s2", "movie:609681", "movie:263115", "movie:533535",
                "movie:822119", "movie:986056", "movie:617126", "movie:969681",
                "tv:226637:s1", "movie:1003596", "movie:1003598"
            )
        ),
        ThematicTrack(
            id = "track_street_level_nyc",
            title = "Kingpin & Street-Level NYC (Episode-Interleaved)",
            subtitle = "Daredevil S2 & Luke Cage S1–S2 interleaved by episode through Born Again & Brand New Day",
            tmdbIds = listOf(
                "tv:61889:s1", "tv:38472:s1", "tv:61889:s2", "tv:62126:s1",
                "tv:61889:s2:e5-13", "tv:62126:s1:e7-13", "tv:62127:s1", "tv:62285:s1",
                "tv:67178:s1", "tv:62126:s2", "tv:62126:s2:e11-13", "tv:62127:s2",
                "tv:61889:s3", "tv:67178:s2", "tv:88329:s1", "tv:122226:s1",
                "tv:202555:s1", "tv:202555:s2", "movie:969681", "tv:202555:s3"
            )
        ),
        ThematicTrack(
            id = "track_darkhold_mystic",
            title = "The Darkhold & Witchcraft Arc (Episode-Interleaved)",
            subtitle = "AoS S4 Pods, Cloak & Dagger S2 -> Runaways S3 Ep 5–10, WandaVision, Agatha & VisionQuest",
            tmdbIds = listOf(
                "movie:284052", "tv:1403:s4", "tv:1403:s4:e9-15", "tv:1403:s4:e16-22",
                "tv:66190:s2", "tv:67466:s3:e5-10", "tv:85271:s1", "movie:453395",
                "tv:138501:s1", "tv:226637:s1"
            )
        ),
        ThematicTrack(
            id = "track_mutant_multiverse",
            title = "Mutant Multiverse & Earth-92131 Interleave",
            subtitle = "X-Men: TAS & Spider-Man: TAS crossover episodes + Fox X-Men & X-Men '97",
            tmdbIds = listOf(
                "tv:4574:s1", "tv:888:s1:e17-18", "tv:4574:s1:e27-57", "tv:4574:s1:e58-76",
                "tv:888:s1:e53-65", "tv:138502:s1", "movie:36657", "movie:36658",
                "movie:49538", "movie:127585", "movie:293660", "movie:263115",
                "movie:383498", "movie:533535", "tv:138502:s2", "tv:138502:s3"
            )
        ),
        ThematicTrack(
            id = "track_web_of_spider_verse",
            title = "Complete Web of the Spider-Verse",
            subtitle = "1990s Spider-Wars, Raimi, Webb, Earth-616 Holland, Venom & Animated Spider-Society",
            tmdbIds = listOf(
                "tv:888:s1", "tv:888:s1:e17-18", "tv:888:s1:e19-52", "tv:888:s1:e53-65",
                "movie:557", "movie:558", "movie:559", "movie:1930", "movie:102382",
                "movie:315635", "movie:324857", "movie:429617", "movie:580489",
                "movie:634649", "movie:569094", "tv:138503:s1", "movie:969681", "tv:138503:s2"
            )
        ),
        ThematicTrack(
            id = "track_shield_archive",
            title = "S.H.I.E.L.D. Declassified (Exact Movie-Interleaved Episodes)",
            subtitle = "Every AoS episode block paused at the exact MCU movie crossover point",
            tmdbIds = listOf(
                "movie:1771", "tv:61550:s1", "tv:61550:s2", "short:211387",
                "movie:24428", "movie:68721", "tv:1403:s1", "movie:76338",
                "tv:1403:s1:e8-16", "movie:100402", "tv:1403:s1:e17-22",
                "tv:1403:s2", "movie:99861", "tv:1403:s2:e20-22",
                "tv:1403:s3", "movie:271110", "tv:1403:s3:e20-22",
                "movie:284052", "tv:1403:s4", "tv:69060:s1",
                "tv:1403:s4:e9-15", "tv:1403:s4:e16-22",
                "tv:1403:s5", "tv:1403:s5:e11-18", "movie:363088",
                "tv:1403:s5:e19-22", "movie:299536",
                "tv:1403:s6", "tv:1403:s7", "tv:1403:s7:e3-4",
                "tv:1403:s7:e5-12", "tv:1403:s7:e13"
            )
        )
    )
}
