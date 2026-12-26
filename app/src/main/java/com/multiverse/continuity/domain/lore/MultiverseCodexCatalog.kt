package com.multiverse.continuity.domain.lore

import com.multiverse.continuity.data.local.entity.TimelineEntryRelation

enum class CodexCategory(val label: String, val sectionSubtitle: String) {
    ORGANIZATION_TEAM(
        label = "Organizations & Teams",
        sectionSubtitle = "TVA, S.H.I.E.L.D., Avengers, Defenders, X-Men, Fantastic Four & Spider-Society"
    ),
    CHARACTER_VARIANT(
        label = "Heroes, Villains & Variants",
        sectionSubtitle = "75+ multiverse heroes, Anchor Beings, cosmic threats, and street-level icons"
    ),
    COSMIC_ARTIFACT(
        label = "Relics & Nexus Physics",
        sectionSubtitle = "Darkhold, Infinity Stones, Ten Rings, Vibranium, Adamantium & Incursions"
    ),
    NEXUS_LOCATION(
        label = "Realms & Nexus Locations",
        sectionSubtitle = "Wakanda, Kamar-Taj, Knowhere, Madripoor, Talokan, Westview, Hell's Kitchen & The Void"
    )
}

data class CodexEntry(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CodexCategory,
    val spoilerSafePremise: String,
    val loreSummary: String,
    val appearanceTmdbIds: List<String>,
    val searchKeywords: List<String> = emptyList()
) {
    constructor(
        id: String,
        name: String,
        subtitle: String,
        category: CodexCategory,
        loreSummary: String,
        appearanceTmdbIds: List<String>,
        searchKeywords: List<String> = emptyList()
    ) : this(
        id = id,
        name = name,
        subtitle = subtitle,
        category = category,
        spoilerSafePremise = subtitle,
        loreSummary = loreSummary,
        appearanceTmdbIds = appearanceTmdbIds,
        searchKeywords = searchKeywords
    )
}

data class ThematicTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val tmdbIds: List<String>
)

data class ActorVariantEntry(
    val id: String,
    val actorName: String,
    val rolesSummary: String,
    val crossoverInsight: String,
    val featuredTmdbIds: List<String>
)

data class ContinuityDiscrepancyNote(
    val id: String,
    val title: String,
    val eraTag: String,
    val puzzleSummary: String,
    val officialResolution: String,
    val relatedTmdbIds: List<String>
)

object MultiverseCodexCatalog {

    /**
     * Wave 6 #3: Computes a dynamic spoiler-gated bio & milestone status line from the user's Room watch state.
     */
    fun progressiveBio(
        codex: CodexEntry,
        appearances: List<TimelineEntryRelation>,
        spoilerShieldOn: Boolean = true
    ): Pair<String, String> {
        val watched = appearances.filter { it.isWatched }
        val nextUnwatched = appearances.firstOrNull { !it.isWatched }
        val statusLine = when {
            appearances.isEmpty() -> "Catalog appearances synced"
            watched.isEmpty() -> "Unstarted Arc • Begins in ${appearances.first().catalog.title}"
            nextUnwatched == null -> "Arc 100% Complete through ${watched.last().catalog.title}"
            else -> "Seen through ${watched.last().catalog.title} • Next in ${nextUnwatched.catalog.title}"
        }
        val body = if (spoilerShieldOn && watched.isEmpty()) {
            "${codex.spoilerSafePremise}. Watch ${appearances.firstOrNull()?.catalog?.title ?: "their debut"} to unlock full arc progression notes."
        } else {
            codex.loreSummary
        }
        return statusLine to body
    }

    val CODEX_ENTRIES: List<CodexEntry> = listOf(
        // ==================== 1. ORGANIZATIONS & TEAMS (15) ====================
        CodexEntry(
            id = "tva_organization",
            name = "Time Variance Authority (TVA)",
            subtitle = "Outside Time & Space • Temporal Loom -> Yggdrasil",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Founded by He Who Remains to prune branched timelines, reformed by Loki and Mobius to safeguard free-will multiverse branches, and later rogue-operated by Mr. Paradox in the Void.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("tva", "mobius", "paradox", "tempad", "he who remains", "b-15")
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
            searchKeywords = listOf("fantastic four", "reed richards", "franklin", "galactus", "johnny storm", "sue storm", "ben grimm")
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
        CodexEntry(
            id = "hydra_organization",
            name = "HYDRA & Project Insight",
            subtitle = "Red Skull -> Arnim Zola -> Gideon Malick & Hive",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "From Johann Schmidt's WWII Tesseract division and Zola's secret infiltration inside S.H.I.E.L.D. to Project Insight's fall, Baron Strucker's Sokovia experiments, and Ancient Inhuman Hive.",
            appearanceTmdbIds = listOf("movie:1771", "tv:1403:s1:e8-16", "movie:100402", "tv:1403:s1:e17-22", "movie:99861", "tv:1403:s3", "movie:271110", "tv:1403:s4:e16-22", "tv:1403:s7:e5-12"),
            searchKeywords = listOf("hydra", "red skull", "zola", "grant ward", "project insight", "winter soldier")
        ),
        CodexEntry(
            id = "illuminati_838",
            name = "The Illuminati (Earth-838)",
            subtitle = "Professor X, Captain Carter, Black Bolt, Captain Marvel, Reed Richards & Mordo",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Earth-838's secret council founded by Stephen Strange to safeguard against multiverse incursions after defeating Thanos on Titan using the Book of Vishanti.",
            appearanceTmdbIds = listOf("tv:91363:s1", "tv:68716:s1", "movie:453395"),
            searchKeywords = listOf("illuminati", "earth-838", "black bolt", "captain carter", "mordo")
        ),
        CodexEntry(
            id = "eternals_celestials",
            name = "The Eternals & Celestials",
            subtitle = "Arishem the Judge • Tiamut Island (Celestial Adamantium)",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Immortal synthetic beings sent to Earth in 5000 BC by Arishem; stopped the Emergence of Tiamut in the Indian Ocean—whose petrified body later yields Earth-616's Adamantium in Brave New World.",
            appearanceTmdbIds = listOf("movie:118340", "movie:524434", "movie:822119"),
            searchKeywords = listOf("eternals", "celestials", "arishem", "tiamut", "sersi", "ikaris", "adamantium")
        ),
        CodexEntry(
            id = "young_avengers_champions",
            name = "Young Avengers / Champions Initiative",
            subtitle = "Kamala Khan, Kate Bishop, Billy Maximoff, Cassie Lang, America Chavez & Riri Williams",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Next-generation heroes quietly assembling after Kamala Khan recruits Kate Bishop at the end of The Marvels alongside Wiccan, Stature, Ironheart, and America Chavez.",
            appearanceTmdbIds = listOf("tv:85271:s1", "tv:88329:s1", "movie:453395", "tv:92782:s1", "movie:505642", "movie:640146", "movie:609681", "tv:138501:s1", "tv:114461:s1"),
            searchKeywords = listOf("young avengers", "champions", "kamala", "kate bishop", "cassie lang", "billy maximoff", "ironheart")
        ),
        CodexEntry(
            id = "ten_rings_syndicate",
            name = "The Ten Rings Organization",
            subtitle = "Xu Wenwu's Thousand-Year Empire -> Xu Xialing's New Regime",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Shadow empire wielded by Xu Wenwu for a millennium, impersonated by Aldrich Killian's Mandarin psy-op, and restructured under Xu Xialing after Ta Lo.",
            appearanceTmdbIds = listOf("movie:1726", "movie:68721", "short:253980", "movie:566525"),
            searchKeywords = listOf("ten rings", "wenwu", "mandarin", "trevor slattery", "xialing")
        ),
        CodexEntry(
            id = "void_resistance",
            name = "The Void Resistance (Pruned Legends)",
            subtitle = "Blade, Elektra, Gambit, X-23 & Human Torch",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Forgotten legacy heroes pruned to the End of Time who rally alongside Deadpool and Wolverine to storm Cassandra Nova's Ant-Man compound.",
            appearanceTmdbIds = listOf("movie:36647", "movie:9480", "movie:9947", "movie:9738", "movie:263115", "movie:533535"),
            searchKeywords = listOf("void resistance", "blade", "elektra", "gambit", "x-23", "laura")
        ),
        CodexEntry(
            id = "wakanda_war_dogs",
            name = "Dora Milaje, Hatut Zeraze & War Dogs",
            subtitle = "Okoye, Ayo, Nakia & Ancient Wakandan Artifact Hunters",
            category = CodexCategory.ORGANIZATION_TEAM,
            loreSummary = "Wakanda's elite protectors spanning centuries in Eyes of Wakanda through the Battle of Wakanda, Talokan's war, and Dora Milaje global operations.",
            appearanceTmdbIds = listOf("tv:241259:s1", "movie:271110", "movie:284054", "movie:299536", "tv:88396:s1", "movie:505642"),
            searchKeywords = listOf("dora milaje", "okoye", "nakia", "eyes of wakanda", "war dogs")
        ),

        // ==================== 2. HEROES, VILLAINS & VARIANTS (38) ====================
        CodexEntry(
            id = "iron_man_stark",
            name = "Iron Man (Tony Stark)",
            subtitle = "Earth-616 Founding Avenger • Mark I -> Mark LXXXV",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Genius inventor whose 2008 cave escape launched the modern age of heroes, funded the Avengers, solved time-space GPS for the Time Heist, and snapped Thanos's army out of existence.",
            appearanceTmdbIds = listOf("movie:1726", "movie:1724", "movie:10138", "movie:24428", "movie:68721", "movie:99861", "movie:271110", "movie:315635", "movie:299536", "movie:299534"),
            searchKeywords = listOf("iron man", "tony stark", "jarvis", "stark")
        ),
        CodexEntry(
            id = "steve_rogers",
            name = "Captain America (Steve Rogers)",
            subtitle = "WWII Super-Soldier • Shield Bearer -> Time-Heist Keeper",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Transformed by Dr. Erskine's serum in 1943, thawed after 70 years on ice, exposed HYDRA inside S.H.I.E.L.D., wielded Mjolnir against Thanos, and passed the vibranium shield to Sam Wilson.",
            appearanceTmdbIds = listOf("movie:1771", "movie:24428", "movie:100402", "movie:99861", "movie:271110", "movie:299536", "movie:299534"),
            searchKeywords = listOf("steve rogers", "captain america", "first avenger")
        ),
        CodexEntry(
            id = "thor_odinson",
            name = "Thor Odinson",
            subtitle = "God of Thunder • Mjolnir & Stormbreaker",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Asgardian prince humbled on Earth during Fury's Big Week, survived Ragnarok and Thanos's snap, forged Stormbreaker at Nidavellir, and adopted Love after defeating Gorr the God Butcher.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:76338", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:616037"),
            searchKeywords = listOf("thor", "odinson", "mjolnir", "stormbreaker", "asgard")
        ),
        CodexEntry(
            id = "bruce_banner_hulk",
            name = "Bruce Banner (Smart Hulk)",
            subtitle = "Gamma Physicist • Sakaar Champion -> Time-Heist Snapper",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Exposed to gamma radiation replicating the Super-Soldier Serum, fought on Sakaar in Ragnarok, merged brain and brawn into Smart Hulk, undid the Blip, and trained cousin Jennifer Walters.",
            appearanceTmdbIds = listOf("movie:1724", "movie:24428", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:566525", "tv:92783:s1"),
            searchKeywords = listOf("hulk", "bruce banner", "gamma", "skarr")
        ),
        CodexEntry(
            id = "black_widow_natasha",
            name = "Black Widow (Natasha Romanoff)",
            subtitle = "Red Room Defector -> Avengers Anchor",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Recruited by Clint Barton into S.H.I.E.L.D., dismantled General Dreykov's airborne Red Room alongside sister Yelena Belova, held the Avengers together during the Blip, and gave her life on Vormir.",
            appearanceTmdbIds = listOf("movie:10138", "movie:24428", "movie:100402", "movie:99861", "movie:271110", "movie:497698", "movie:299536", "movie:299534"),
            searchKeywords = listOf("black widow", "natasha romanoff", "red room")
        ),
        CodexEntry(
            id = "hawkeye_barton",
            name = "Hawkeye (Clint Barton) & Kate Bishop",
            subtitle = "Avenger Archer & Protégé",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Founding Avenger who operated as Ronin during the five-year Blip before partnering with young archer Kate Bishop in New York against the Tracksuit Mafia and Wilson Fisk.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:99861", "movie:271110", "movie:299534", "tv:88329:s1", "movie:609681"),
            searchKeywords = listOf("hawkeye", "clint barton", "kate bishop", "ronin")
        ),
        CodexEntry(
            id = "sam_wilson_cap",
            name = "Captain America (Sam Wilson)",
            subtitle = "Falcon -> Earth-616 Captain America",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Former pararescueman who stood by Steve Rogers during HYDRA's uprising, claimed the mantle of Captain America, and stopped Samuel Sterns & Red Hulk's Adamantium crisis in Brave New World.",
            appearanceTmdbIds = listOf("movie:100402", "movie:99861", "movie:102899", "movie:271110", "movie:299536", "movie:299534", "tv:88396:s1", "movie:822119", "movie:1003596"),
            searchKeywords = listOf("sam wilson", "falcon", "captain america", "joaquin torres")
        ),
        CodexEntry(
            id = "bucky_barnes",
            name = "Winter Soldier (Bucky Barnes)",
            subtitle = "Howling Commando -> Wakandan White Wolf -> Congressman & New Avenger",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Brainwashed HYDRA assassin freed from his trigger words in Wakanda, fought alongside Sam Wilson, and rallied the Thunderbolts* / New Avengers against the Void.",
            appearanceTmdbIds = listOf("movie:1771", "movie:100402", "movie:271110", "movie:284054", "movie:299536", "movie:299534", "tv:88396:s1", "movie:822119", "movie:986056", "movie:1003596"),
            searchKeywords = listOf("bucky", "winter soldier", "white wolf")
        ),
        CodexEntry(
            id = "yelena_belova",
            name = "Yelena Belova (White Widow)",
            subtitle = "Red Room Liberator -> New Avengers Field Lead",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Freed surviving Black Widows across the globe, confronted Clint Barton over Natasha's death, and led the Thunderbolts* into Bob Reynolds's Void mindscape.",
            appearanceTmdbIds = listOf("movie:497698", "tv:88329:s1", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("yelena", "yelena belova", "red guardian", "alexei")
        ),
        CodexEntry(
            id = "sentry_bob_void",
            name = "The Sentry / The Void (Bob Reynolds)",
            subtitle = "Project Sentry Golden Guardian & Shadow Entity",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Sole survivor of O.X.E. Group's superhuman trials possessing the power of a million exploding suns—balanced precariously against his inner shadow persona, The Void.",
            appearanceTmdbIds = listOf("movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("sentry", "bob reynolds", "the void", "valentina")
        ),
        CodexEntry(
            id = "doom",
            name = "Doctor Doom (Victor von Doom)",
            subtitle = "Multiverse Saga Arch-Threat • Earth-828 / Latveria",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Teased in The Fantastic Four: First Steps kneeling beside Franklin Richards in the Baxter Building before sparking the multiverse collision of Avengers: Doomsday and Battleworld in Secret Wars.",
            appearanceTmdbIds = listOf("movie:9738", "movie:1979", "movie:166424", "movie:617126", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("doom", "victor von doom", "latveria", "battleworld")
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
            name = "Daredevil & Mayor Wilson Fisk (Kingpin)",
            subtitle = "Earth-616 Hell's Kitchen -> NYC Martial Law",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Matt Murdock and Wilson Fisk's decade-long rivalry spanning Netflix's interleaved Defenders episode arcs through Hawkeye, She-Hulk, Echo, and Daredevil: Born Again S1–S3.",
            appearanceTmdbIds = listOf("tv:61889:s1", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:62285:s1", "tv:61889:s3", "movie:634649", "tv:88329:s1", "tv:92783:s1", "tv:122226:s1", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3"),
            searchKeywords = listOf("daredevil", "matt murdock", "kingpin", "wilson fisk")
        ),
        CodexEntry(
            id = "punisher_castle",
            name = "The Punisher (Frank Castle)",
            subtitle = "Marine Force Recon Veteran • One-Man War on Crime",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Collided with Matt Murdock on Hell's Kitchen rooftops in Daredevil S2, uncovered Operation Cerberus in The Punisher S1–S2, and returns against corrupt cops misusing his skull symbol in Born Again & Brand New Day.",
            appearanceTmdbIds = listOf("movie:8867", "movie:7220", "movie:13056", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:67178:s1", "tv:67178:s2", "tv:202555:s1", "tv:202555:s2", "movie:969681"),
            searchKeywords = listOf("punisher", "frank castle", "jigsaw", "billy russo")
        ),
        CodexEntry(
            id = "jessica_jones_alias",
            name = "Jessica Jones (Alias Investigations)",
            subtitle = "Hell's Kitchen Private Investigator • Defender",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Hard-boiled powered PI who broke free from Kilgrave's mind control, fought alongside Daredevil, Luke Cage, and Iron Fist against The Hand, and closed major NYC investigations across three seasons.",
            appearanceTmdbIds = listOf("tv:38472:s1", "tv:62285:s1", "tv:38472:s2", "tv:38472:s3", "tv:202555:s2"),
            searchKeywords = listOf("jessica jones", "kilgrave", "alias", "trish walker")
        ),
        CodexEntry(
            id = "luke_cage_harlem",
            name = "Luke Cage (Power Man)",
            subtitle = "Hero of Harlem -> Boss of Harlem's Paradise",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Unbreakable hero of Harlem whose interleaved seasons cross directly with Claire Temple, Danny Rand (Heroes for Hire), Cottonmouth, Mariah Stokes, and Bushmaster.",
            appearanceTmdbIds = listOf("tv:38472:s1", "tv:62126:s1", "tv:62126:s1:e7-13", "tv:62285:s1", "tv:62126:s2", "tv:62126:s2:e11-13"),
            searchKeywords = listOf("luke cage", "harlem", "cottonmouth", "claire temple")
        ),
        CodexEntry(
            id = "shang_chi",
            name = "Shang-Chi",
            subtitle = "Master of Ta Lo Martial Arts & Bearer of the Ten Rings",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Confronted his father Xu Wenwu in the mystical realm of Ta Lo, claimed the cosmic Ten Rings, and caught the immediate attention of Wong, Bruce Banner, and Carol Danvers.",
            appearanceTmdbIds = listOf("movie:566525", "tv:91363:s3", "tv:138504:s1", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("shang-chi", "katy", "ta lo", "wenwu")
        ),
        CodexEntry(
            id = "moon_knight_khonshu",
            name = "Moon Knight (Marc Spector / Steven Grant / Jake Lockley)",
            subtitle = "Fist of Khonshu • Midnight Mission",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Avatar of the Egyptian moon god Khonshu balancing dissociative alters Marc Spector, Steven Grant, and Jake Lockley while stopping Arthur Harrow from unleashing Ammit.",
            appearanceTmdbIds = listOf("tv:92749:s1", "tv:91363:s3"),
            searchKeywords = listOf("moon knight", "marc spector", "steven grant", "jake lockley", "khonshu")
        ),
        CodexEntry(
            id = "black_panther_wakanda",
            name = "Black Panther (T'Challa & Shuri)",
            subtitle = "Protectors of Wakanda & Heart-Shaped Herb Legacy",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "King T'Challa opened Wakanda's vibranium borders to the world before Princess Shuri synthesized a new Heart-Shaped Herb to defend Wakanda and forge peace with Namor's Talokan.",
            appearanceTmdbIds = listOf("movie:271110", "movie:284054", "movie:299536", "movie:299534", "movie:505642", "movie:1003596"),
            searchKeywords = listOf("black panther", "t'challa", "shuri", "mbaku")
        ),
        CodexEntry(
            id = "namor_kukulkan",
            name = "Namor (K'uk'ulkan of Talokan)",
            subtitle = "Mutant Sub-Mariner • Feathered Serpent God",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Centuries-old vibranium-mutated ruler of the underwater Mesoamerican kingdom Talokan who clashed with—and later allied cautiously alongside—Shuri's Wakanda.",
            appearanceTmdbIds = listOf("movie:505642", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("namor", "talokan", "mutant", "sub-mariner")
        ),
        CodexEntry(
            id = "captain_marvel_monica_kamala",
            name = "Captain Marvel, Monica Rambeau & Ms. Marvel",
            subtitle = "Carol Danvers, Photon (Stranded in X-Men Reality) & Kamala Khan",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Quantum-entangled trio whose battle with Dar-Benn ended with Monica Rambeau sealing a spacetime tear from the other side—awakening in an X-Men medical lab beside Beast and Binary.",
            appearanceTmdbIds = listOf("movie:299537", "movie:299534", "tv:85271:s1", "tv:92782:s1", "movie:609681", "movie:1003596"),
            searchKeywords = listOf("captain marvel", "carol danvers", "monica rambeau", "ms. marvel", "kamala khan", "binary", "beast")
        ),
        CodexEntry(
            id = "ant_man_wasp",
            name = "Ant-Man & The Wasp (Scott Lang & Hope van Dyne)",
            subtitle = "Pym Particle Pioneers & Quantum Realm Veterans",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Mastered Hank Pym's shrinking tech, unlocked the Endgame Time Heist through the Quantum Realm, and defeated an exiled Kang variant in Quantumania.",
            appearanceTmdbIds = listOf("movie:102899", "movie:271110", "movie:363088", "movie:299534", "movie:640146", "movie:1003596"),
            searchKeywords = listOf("ant-man", "scott lang", "wasp", "hope van dyne", "hank pym")
        ),
        CodexEntry(
            id = "quake_daisy_johnson",
            name = "Quake (Daisy Johnson / Skye)",
            subtitle = "Inhuman S.H.I.E.L.D. Director-in-Space & Destroyer of Worlds Breaker",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Rising from Rising Tide hacker Skye to Inhuman vibration powerhouse Quake, breaking the 2091 Broken-Earth time loop against Graviton and commanding Zephyr Three in deep space.",
            appearanceTmdbIds = listOf("tv:1403:s1", "tv:1403:s2", "tv:1403:s3", "tv:1403:s4", "tv:1403:s5", "tv:1403:s5:e19-22", "tv:1403:s6", "tv:1403:s7:e13"),
            searchKeywords = listOf("quake", "daisy johnson", "skye", "inhuman")
        ),
        CodexEntry(
            id = "she_hulk_walters",
            name = "She-Hulk (Jennifer Walters)",
            subtitle = "GLK&H Superhuman Law Division • Fourth-Wall Breaker",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Defense attorney empowered by Bruce Banner's blood who represented Emil Blonsky, teamed up with Matt Murdock in Los Angeles, and rewrote her own finale via K.E.V.I.N.",
            appearanceTmdbIds = listOf("tv:92783:s1"),
            searchKeywords = listOf("she-hulk", "jennifer walters", "abomination", "blonsky")
        ),
        CodexEntry(
            id = "wonder_man_simon",
            name = "Wonder Man (Simon Williams) & Trevor Slattery",
            subtitle = "Ionic-Powered Hollywood Stuntman & Returning Thespian",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Hollywood actor/stuntman Simon Williams navigates superhero casting rules alongside veteran Mandarin decoy Trevor Slattery.",
            appearanceTmdbIds = listOf("movie:68721", "short:253980", "movie:566525", "tv:197189:s1"),
            searchKeywords = listOf("wonder man", "simon williams", "trevor slattery")
        ),
        CodexEntry(
            id = "blade_daywalker",
            name = "Blade (Eric Brooks — The Daywalker)",
            subtitle = "1998 Legacy Vampire Hunter -> Void Resistance & Midnight Sons",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Half-vampire Daywalker who launched the modern Marvel cinema era in 1998, warned Dane Whitman off-screen in Eternals, and returned in the Void declaring 'There's only ever gonna be one Blade.'",
            appearanceTmdbIds = listOf("movie:36647", "movie:36586", "movie:36648", "movie:524434", "movie:533535", "tv:138504:s1"),
            searchKeywords = listOf("blade", "daywalker", "eric brooks", "ebony blade")
        ),
        CodexEntry(
            id = "ghost_rider_spirits",
            name = "Ghost Rider (Johnny Blaze & Robbie Reyes)",
            subtitle = "Spirits of Vengeance Across Legacy Film & S.H.I.E.L.D.",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Motorcyclist Johnny Blaze passed the Spirit of Vengeance in flashbacks to East LA mechanic Robbie Reyes, who dragged the Darkhold into Hell's dimension in Agents of S.H.I.E.L.D. S4.",
            appearanceTmdbIds = listOf("movie:1250", "movie:71676", "tv:1403:s4", "tv:1403:s4:e16-22"),
            searchKeywords = listOf("ghost rider", "robbie reyes", "johnny blaze", "spirit of vengeance")
        ),
        CodexEntry(
            id = "werewolf_man_thing",
            name = "Werewolf by Night (Jack Russell), Elsa Bloodstone & Man-Thing",
            subtitle = "Supernatural Monster Hunters • Bloodstone Manor",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Lycanthrope Jack Russell, monster-hunter heiress Elsa Bloodstone, and empathetic swamp guardian Ted (Man-Thing) anchor Earth-616's gothic supernatural corner.",
            appearanceTmdbIds = listOf("special:894205"),
            searchKeywords = listOf("werewolf by night", "jack russell", "elsa bloodstone", "man-thing")
        ),
        CodexEntry(
            id = "thanos_mad_titan",
            name = "Thanos (The Mad Titan)",
            subtitle = "Infinity Saga Arch-Villain • Titan Survivor",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Orchestrated Loki and Ronan's campaigns from the shadows before gathering all six Infinity Stones in 2018 to erase half of all life—forcing the 2023 Time Heist.",
            appearanceTmdbIds = listOf("movie:24428", "movie:118340", "movie:99861", "movie:299536", "movie:299534", "tv:91363:s1"),
            searchKeywords = listOf("thanos", "mad titan", "black order", "snap", "blip")
        ),
        CodexEntry(
            id = "ultron_vision_ai",
            name = "Ultron & White Vision",
            subtitle = "Mind-Stone Rogue AI & Reconstructed Synthezoid",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Born from Stark and Banner's Mind Stone experiments in Sokovia, conquered the cosmos in an alternate What If...? reality, and returns in digital/philosophical echoes alongside White Vision in VisionQuest.",
            appearanceTmdbIds = listOf("movie:99861", "tv:85271:s1", "tv:91363:s1", "tv:226637:s1"),
            searchKeywords = listOf("ultron", "white vision", "visionquest", "sokovia")
        ),
        CodexEntry(
            id = "galactus_silver_surfer",
            name = "Galactus & Silver Surfer (Shalla-Bal / Norrin Radd)",
            subtitle = "Devourer of Worlds & Cosmic Heralds",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Cosmic entity devouring planets across realities; threatened Earth-828 in The Fantastic Four: First Steps heralded by Shalla-Bal, echoing Norrin Radd's 2007 legacy arrival.",
            appearanceTmdbIds = listOf("movie:1979", "movie:617126", "movie:1003598"),
            searchKeywords = listOf("galactus", "silver surfer", "shalla-bal", "norrin radd")
        ),
        CodexEntry(
            id = "kang_he_who_remains",
            name = "He Who Remains, Kang & Victor Timely",
            subtitle = "31st-Century Temporal Variants • Cleared by the Rebuilt TVA",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Multiversal scientist whose variants waged war across timelines until Loki stabilized Yggdrasil and the reformed TVA quietly neutralized remaining Kang temporal anomalies.",
            appearanceTmdbIds = listOf("tv:84958:s1", "movie:640146", "tv:84958:s2"),
            searchKeywords = listOf("kang", "he who remains", "victor timely")
        ),
        CodexEntry(
            id = "magneto_xavier",
            name = "Professor X (Charles Xavier) & Magneto (Erik Lehnsherr)",
            subtitle = "Dueling Architects of Mutantkind • Earth-10005, Earth-838 & Earth-92131",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Lifelong friends and ideological rivals fighting for mutant survival across 1962 Cuba, 1973 Paris, Genosha's tragedy in X-Men '97, and Avengers: Doomsday.",
            appearanceTmdbIds = listOf("movie:36657", "movie:36658", "movie:36668", "movie:49538", "movie:127585", "movie:246655", "movie:263115", "movie:453395", "tv:4574:s1", "tv:138502:s1", "tv:138502:s2", "movie:1003596"),
            searchKeywords = listOf("magneto", "professor x", "charles xavier", "erik lehnsherr", "genosha")
        ),
        CodexEntry(
            id = "cassandra_nova",
            name = "Cassandra Nova",
            subtitle = "Warlord of the Void • Charles Xavier's Twin",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Omega-level telepath pruned in utero to the Void who ruled from Giant-Man's skull and nearly unraveled every timeline using Mr. Paradox's Time Ripper.",
            appearanceTmdbIds = listOf("movie:533535"),
            searchKeywords = listOf("cassandra nova", "time ripper", "alioth")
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
        CodexEntry(
            id = "norman_osborn_goblin",
            name = "Green Goblin (Norman Osborn)",
            subtitle = "Earth-96283 Oscorp Nemesis & Earth-86445 Mentor Variant",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Earth-96283 Norman Osborn crossed into Earth-616 during No Way Home, shattering Peter Parker's life before being cured, while an alternate Norman mentors Peter in Your Friendly Neighborhood Spider-Man.",
            appearanceTmdbIds = listOf("movie:557", "movie:634649", "tv:138503:s1", "tv:138503:s2"),
            searchKeywords = listOf("green goblin", "norman osborn", "oscorp")
        ),
        CodexEntry(
            id = "doc_ock_octavius",
            name = "Doctor Octopus (Otto Octavius)",
            subtitle = "Earth-96283 Fusion Physicist",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Brilliant mentor corrupted by neural-inhibitor failure in Spider-Man 2; pulled into Earth-616 and cured by Tony Stark's nanotechnology, reuniting warmly with Tobey Maguire's Peter.",
            appearanceTmdbIds = listOf("movie:558", "movie:634649", "tv:138503:s1"),
            searchKeywords = listOf("doc ock", "otto octavius", "tritium")
        ),
        CodexEntry(
            id = "spot_anomaly",
            name = "The Spot (Dr. Jonathan Ohnn)",
            subtitle = "Alchemax Collider Multiverse Hole-Walker",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Former Alchemax scientist transformed by Kingpin's Brooklyn super-collider into a living interdimensional portal threat across every Spider-Verse reality.",
            appearanceTmdbIds = listOf("movie:324857", "movie:569094"),
            searchKeywords = listOf("the spot", "jonathan ohnn", "alchemax", "collider")
        ),
        CodexEntry(
            id = "zemo_helmut",
            name = "Baron Helmut Zemo",
            subtitle = "Sokovian Intelligence Tactician • Avengers Splitter",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Fractured the Avengers from within without superpowers in Civil War, later aiding Sam and Bucky in Madripoor against the Flag Smashers before moving to the Raft.",
            appearanceTmdbIds = listOf("movie:271110", "tv:88396:s1"),
            searchKeywords = listOf("zemo", "helmut zemo", "sokovia accords")
        ),
        CodexEntry(
            id = "red_hulk_ross",
            name = "Thaddeus 'Thunderbolt' Ross (Red Hulk) & The Leader",
            subtitle = "U.S. President Gamma Transformation • Samuel Sterns's Payoff",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Seventeen years after Samuel Sterns's exposure to Banner's blood in Harlem, Sterns secretly dosed President Thaddeus Ross with gamma pills, unleashing Red Hulk in Washington, D.C.",
            appearanceTmdbIds = listOf("movie:1724", "movie:271110", "movie:299536", "movie:497698", "movie:822119"),
            searchKeywords = listOf("red hulk", "thunderbolt ross", "samuel sterns", "the leader")
        ),
        CodexEntry(
            id = "high_evolutionary_adam",
            name = "High Evolutionary & Adam Warlock",
            subtitle = "Counter-Earth Bio-Engineer & Sovereign Golden Champion",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Rocket Raccoon's cruel creator defeated by the Guardians on his starship Arête, inspiring Sovereign creation Adam Warlock to join Rocket's new Guardians squad.",
            appearanceTmdbIds = listOf("movie:283995", "movie:447365"),
            searchKeywords = listOf("high evolutionary", "adam warlock", "rocket", "counter-earth")
        ),
        CodexEntry(
            id = "hela_gorr",
            name = "Hela (Goddess of Death) & Gorr the God Butcher",
            subtitle = "Odin's Firstborn & Wielder of the Necrosword",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Hela shattered Mjolnir and forced Asgard's destruction by Surtur to save its people, while Gorr marched to Eternity's altar before entrusting his resurrected daughter Love to Thor.",
            appearanceTmdbIds = listOf("movie:284053", "movie:616037", "tv:91363:s2"),
            searchKeywords = listOf("hela", "gorr", "necrosword", "eternity")
        ),
        CodexEntry(
            id = "uatu_the_watcher",
            name = "Uatu The Watcher",
            subtitle = "Fifth-Dimensional Chronicler of the Multiverse",
            category = CodexCategory.CHARACTER_VARIANT,
            loreSummary = "Sworn to observe and never interfere across infinite branched realities—until Infinity Ultron forced him to assemble the Guardians of the Multiverse and defend Captain Carter.",
            appearanceTmdbIds = listOf("movie:283995", "tv:91363:s1", "tv:91363:s2", "tv:91363:s3", "tv:138502:s1"),
            searchKeywords = listOf("uatu", "the watcher", "what if")
        ),

        // ==================== 3. RELICS & NEXUS PHYSICS (12) ====================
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
            searchKeywords = listOf("infinity stones", "tesseract", "aether", "time stone", "mind stone", "orb")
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
        ),
        CodexEntry(
            id = "vibranium_talokan_wakanda",
            name = "Vibranium (Wakanda & Talokan Meteorites)",
            subtitle = "Sound-Absorbing Cosmic Metal • Cap's Shield, Panther Habit & Vision",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Extraterrestrial ore enriching both Wakanda's Great Mound and Talokan's ocean floor; forged into Captain America's shield, Black Panther's weave, Vision's body, and Sam Wilson's flight suit.",
            appearanceTmdbIds = listOf("movie:1771", "movie:99861", "movie:271110", "movie:284054", "tv:88396:s1", "movie:505642", "tv:241259:s1", "movie:822119"),
            searchKeywords = listOf("vibranium", "shield", "wakanda", "talokan")
        ),
        CodexEntry(
            id = "adamantium_celestial",
            name = "Adamantium (Weapon X & Celestial Tiamut)",
            subtitle = "Indestructible Alloy Across Earth-10005 & Earth-616",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Bonded to Wolverine's skeleton in Earth-10005's Weapon X program and newly mined on Earth-616 from the petrified Celestial Tiamut in the Indian Ocean in Brave New World.",
            appearanceTmdbIds = listOf("movie:36658", "movie:2080", "movie:263115", "movie:524434", "movie:533535", "movie:822119"),
            searchKeywords = listOf("adamantium", "weapon x", "tiamut", "claws")
        ),
        CodexEntry(
            id = "mjolnir_stormbreaker",
            name = "Mjolnir & Stormbreaker",
            subtitle = "Uru Forged in the Heart of Dying Star Nidavellir",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Enchanted by Odin so only the worthy (Thor, Vision, Steve Rogers, Jane Foster) may wield Mjolnir, while Eitri forged Stormbreaker to channel the Bifrost itself.",
            appearanceTmdbIds = listOf("movie:10195", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:616037"),
            searchKeywords = listOf("mjolnir", "stormbreaker", "uru", "nidavellir", "jane foster")
        ),
        CodexEntry(
            id = "pym_particles_tempads",
            name = "Pym Particles, Quantum GPS & TVA TemPads",
            subtitle = "Subatomic Time-Space Navigation Hardware",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Hank Pym's subatomic particles enabled Avengers time travel through the Quantum Realm, while TVA TemPads slice Timedoors directly between branched realities.",
            appearanceTmdbIds = listOf("movie:102899", "movie:363088", "movie:299534", "tv:1403:s7:e13", "tv:84958:s1", "tv:84958:s2", "movie:640146", "movie:533535"),
            searchKeywords = listOf("pym particles", "tempad", "timedoor", "quantum realm")
        ),
        CodexEntry(
            id = "super_soldier_serum",
            name = "Super-Soldier Serum & Extremis / Centipede Lineage",
            subtitle = "Erskine -> Isaiah Bradley -> Nagel -> Sentry",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Every attempt to recreate Abraham Erskine's 1943 formula spawned major MCU conflicts: Bruce Banner's gamma accident, Abomination, Centipede, Isaiah Bradley, Flag Smashers, and Sentry.",
            appearanceTmdbIds = listOf("movie:1771", "movie:1724", "movie:68721", "tv:1403:s1", "movie:271110", "tv:88396:s1", "movie:822119", "movie:986056"),
            searchKeywords = listOf("super soldier serum", "erskine", "isaiah bradley", "extremis")
        ),
        CodexEntry(
            id = "eye_of_agamotto_vishanti",
            name = "Eye of Agamotto, Sling Rings & Book of Vishanti",
            subtitle = "Supreme Relics of Kamar-Taj",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Mystic tools allowing Masters of the Mystic Arts to bridge space and safeguard reality against Dormammu and Darkhold dreamwalking.",
            appearanceTmdbIds = listOf("movie:284052", "movie:299536", "movie:634649", "movie:453395"),
            searchKeywords = listOf("eye of agamotto", "book of vishanti", "sling ring", "cloak of levitation")
        ),
        CodexEntry(
            id = "terrigen_crystals_monoliths",
            name = "Terrigen Crystals, Kree Obelisks & Space-Time Monoliths",
            subtitle = "Ancient Kree Genetic Catalysts & 2091 Time-Loop Stone",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Unlocked Inhuman powers in Daisy Johnson and Yo-Yo Rodriguez while the White Monolith propelled Coulson's team to the shattered Earth of 2091.",
            appearanceTmdbIds = listOf("tv:1403:s2", "tv:1403:s2:e20-22", "tv:1403:s3", "tv:68716:s1", "tv:1403:s5", "tv:1403:s6"),
            searchKeywords = listOf("terrigen", "monolith", "kree", "inhumans")
        ),
        CodexEntry(
            id = "ebony_blade_bloodstone",
            name = "The Ebony Blade & The Bloodstone Relic",
            subtitle = "Cursed Arthurian Sword & Monster-Slaying Gem",
            category = CodexCategory.COSMIC_ARTIFACT,
            loreSummary = "Dane Whitman's cursed family heirloom blade (interrupted by Blade's voice) alongside Ulysses Bloodstone's crimson gem wielded by Elsa Bloodstone.",
            appearanceTmdbIds = listOf("movie:524434", "special:894205"),
            searchKeywords = listOf("ebony blade", "dane whitman", "black knight", "bloodstone")
        ),

        // ==================== 4. REALMS & NEXUS LOCATIONS (11) ====================
        CodexEntry(
            id = "loc_wakanda",
            name = "Wakanda & Birnin Zana",
            subtitle = "East African Vibranium Kingdom • Earth-616",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Hidden behind holographic rainforests for millennia atop a massive vibranium mound; site of the 2018 Infinity War stand against Thanos's Outriders.",
            appearanceTmdbIds = listOf("tv:241259:s1", "movie:271110", "movie:284054", "movie:299536", "movie:505642"),
            searchKeywords = listOf("wakanda", "birnin zana", "vibranium")
        ),
        CodexEntry(
            id = "loc_kamar_taj_sanctums",
            name = "Kamar-Taj & The Three Sanctums",
            subtitle = "Kathmandu, New York (177A Bleecker St), London & Hong Kong",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Mystical shield network founded by Agamotto protecting Earth-616 from dimensional threats like Dormammu and Scarlet Witch's siege.",
            appearanceTmdbIds = listOf("movie:284052", "movie:284053", "movie:299536", "movie:634649", "movie:453395"),
            searchKeywords = listOf("kamar-taj", "sanctum sanctorum", "bleecker street")
        ),
        CodexEntry(
            id = "loc_knowhere",
            name = "Knowhere (Severed Celestial Skull)",
            subtitle = "Mining Colony -> Collector's Museum -> Guardians Headquarters",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Drifting skull of an ancient decapitated Celestial transformed from Taneleer Tivan's black-market outpost into the thriving home base of the Guardians of the Galaxy.",
            appearanceTmdbIds = listOf("movie:76338", "movie:118340", "movie:299536", "special:774752", "movie:447365"),
            searchKeywords = listOf("knowhere", "collector", "celestial head")
        ),
        CodexEntry(
            id = "loc_madripoor",
            name = "Madripoor (Lowtown & Hightown)",
            subtitle = "Lawless Southeast Asian Island • Power Broker's Haven",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Neon criminal sanctuary where Sharon Carter operated as the Power Broker during the Blip—long tied in Marvel lore to Wolverine and mutant underworlds.",
            appearanceTmdbIds = listOf("tv:88396:s1"),
            searchKeywords = listOf("madripoor", "power broker", "sharon carter")
        ),
        CodexEntry(
            id = "loc_hells_kitchen",
            name = "Hell's Kitchen & Harlem (NYC Street-Level)",
            subtitle = "Nelson, Murdock & Page • Josie's Bar • Harlem's Paradise",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Gritty Manhattan neighborhoods rebuilt after the 2012 Battle of New York ('The Incident'), patrolled by Daredevil, Jessica Jones, Luke Cage, and Punisher.",
            appearanceTmdbIds = listOf("tv:61889:s1", "tv:38472:s1", "tv:62126:s1", "tv:62285:s1", "tv:61889:s3", "tv:88329:s1", "tv:202555:s1", "tv:202555:s2"),
            searchKeywords = listOf("hell's kitchen", "harlem", "josie's", "new york")
        ),
        CodexEntry(
            id = "loc_westview_witches_road",
            name = "Westview, New Jersey & The Witches' Road",
            subtitle = "Site of the 2023 WandaVision Hex & Agatha's Coven Trial",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Suburban town reshaped by Wanda Maximoff's sitcom Hex where Vision and Billy Maximoff were reborn and Agatha Harkness later opened the Witches' Road.",
            appearanceTmdbIds = listOf("tv:85271:s1", "tv:138501:s1", "tv:226637:s1"),
            searchKeywords = listOf("westview", "witches' road", "hex")
        ),
        CodexEntry(
            id = "loc_talokan",
            name = "Talokan",
            subtitle = "Subterranean Atlantic Vibranium Civilization",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Vibrant underwater Maya-rooted empire lit by an artificial vibranium sun and ruled by Namor since the 16th century.",
            appearanceTmdbIds = listOf("movie:505642"),
            searchKeywords = listOf("talokan", "underwater", "namor")
        ),
        CodexEntry(
            id = "loc_the_void_end_of_time",
            name = "The Void & Citadel at the End of Time",
            subtitle = "TVA Pruning Wasteland Guarded by Alioth",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Temporal junkyard at the end of time where pruned variants, Fox 20th Century ruins, Thanos-copters, and Cassandra Nova's fortress coexist beneath Alioth's storm.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003598"),
            searchKeywords = listOf("the void", "citadel at the end of time", "alioth", "battleworld")
        ),
        CodexEntry(
            id = "loc_asgard_new_asgard",
            name = "Asgard & New Asgard (Tønsberg, Norway)",
            subtitle = "Realm Eternal -> Coastal Norwegian Kingdom Under King Valkyrie",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Destroyed by Surtur during Ragnarok to defeat Hela; its surviving people resettled in Tønsberg, Norway—the exact village where Odin once hid the Tesseract.",
            appearanceTmdbIds = listOf("movie:10195", "movie:1771", "movie:76338", "movie:284053", "movie:299534", "movie:616037"),
            searchKeywords = listOf("asgard", "new asgard", "valkyrie", "tonsberg")
        ),
        CodexEntry(
            id = "loc_watchtower_avengers_tower",
            name = "Stark Tower -> Avengers Tower -> Valentina's Watchtower",
            subtitle = "Midtown Manhattan Skyline Landmark (2012–2027)",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Site of Loki's 2012 portal and Ultron's 2015 birth; sold by Tony Stark in Homecoming and revealed in Thunderbolts* as Valentina's Watchtower HQ for the New Avengers.",
            appearanceTmdbIds = listOf("movie:24428", "movie:99861", "movie:315635", "movie:299534", "movie:986056"),
            searchKeywords = listOf("stark tower", "avengers tower", "watchtower")
        ),
        CodexEntry(
            id = "loc_earth_828_baxter",
            name = "Earth-828 Retro-Futuristic New York & Baxter Building",
            subtitle = "Home Reality of Marvel's First Family",
            category = CodexCategory.NEXUS_LOCATION,
            loreSummary = "Optimistic 1960s space-age alternate Earth protected by Reed, Sue, Johnny, and Ben before Galactus's arrival and their Excelsior flight into Earth-616.",
            appearanceTmdbIds = listOf("movie:617126", "movie:986056", "movie:1003596"),
            searchKeywords = listOf("earth-828", "baxter building", "excelsior")
        )
    )

    // Wave 6 #5: Multiverse Actor & Variant Crossover Directory
    val ACTOR_VARIANT_DIRECTORY: List<ActorVariantEntry> = listOf(
        ActorVariantEntry(
            id = "actor_rdj",
            actorName = "Robert Downey Jr.",
            rolesSummary = "Tony Stark / Iron Man (Earth-616) ↔ Victor von Doom / Doctor Doom (Multiverse Saga)",
            crossoverInsight = "Anchored the Infinity Saga from Iron Man (2008) through Endgame (2019), returning across the multiverse veil as Victor von Doom in Avengers: Doomsday & Secret Wars.",
            featuredTmdbIds = listOf("movie:1726", "movie:24428", "movie:299534", "movie:1003596", "movie:1003598")
        ),
        ActorVariantEntry(
            id = "actor_chris_evans",
            actorName = "Chris Evans",
            rolesSummary = "Johnny Storm / Human Torch (2005–2007 & Void) ↔ Steve Rogers / Captain America (Earth-616)",
            crossoverInsight = "Starred as the 2000s Fantastic Four's Human Torch before portraying Earth-616 Steve Rogers—then hilariously reprised Johnny Storm ('Flame On!') inside the Void in Deadpool & Wolverine.",
            featuredTmdbIds = listOf("movie:9738", "movie:1979", "movie:1771", "movie:299534", "movie:533535")
        ),
        ActorVariantEntry(
            id = "actor_hugh_jackman",
            actorName = "Hugh Jackman",
            rolesSummary = "Earth-10005 Logan (2000–2017) ↔ Classic Yellow-Suit Void Wolverine & Variants",
            crossoverInsight = "Played Earth-10005's Anchor Being through his 2029 farewell in Logan, then returned as multiple variants (including Comic-Accurate Patch, Old Man, and the yellow-cowl Wolverine) in Deadpool & Wolverine.",
            featuredTmdbIds = listOf("movie:36657", "movie:127585", "movie:263115", "movie:533535")
        ),
        ActorVariantEntry(
            id = "actor_patrick_stewart",
            actorName = "Patrick Stewart",
            rolesSummary = "Professor Charles Xavier (Earth-10005 X-Men ↔ Earth-838 Illuminati)",
            crossoverInsight = "Led the Fox X-Men across two timelines before appearing in his iconic yellow hover-chair on Earth-838's Illuminati council in Multiverse of Madness and returning for Avengers: Doomsday.",
            featuredTmdbIds = listOf("movie:36657", "movie:127585", "movie:263115", "movie:453395", "movie:1003596")
        ),
        ActorVariantEntry(
            id = "actor_charlie_vincent",
            actorName = "Charlie Cox & Vincent D'Onofrio",
            rolesSummary = "Matt Murdock / Daredevil & Wilson Fisk / Kingpin (Netflix Defenders → MCU Disney+ & Film)",
            crossoverInsight = "Bridged Netflix's 2015–2018 street-level saga seamlessly into Spider-Man: No Way Home, Hawkeye, She-Hulk, Echo, Your Friendly Neighborhood Spider-Man, and Daredevil: Born Again.",
            featuredTmdbIds = listOf("tv:61889:s1", "tv:61889:s3", "movie:634649", "tv:88329:s1", "tv:202555:s1")
        ),
        ActorVariantEntry(
            id = "actor_evan_peters",
            actorName = "Evan Peters",
            rolesSummary = "Peter Maximoff / Quicksilver (Earth-10005) ↔ 'Pietro' / Ralph Bohner (Westview, Earth-616)",
            crossoverInsight = "Played Fox's speedster Quicksilver in Days of Future Past & Apocalypse before Agatha Harkness weaponized his likeness to gaslight Wanda inside Westview.",
            featuredTmdbIds = listOf("movie:127585", "movie:246655", "tv:85271:s1", "tv:138501:s1")
        ),
        ActorVariantEntry(
            id = "actor_josh_brolin",
            actorName = "Josh Brolin",
            rolesSummary = "Thanos (Earth-616 Infinity Saga) ↔ Cable (Earth-10005 Deadpool 2)",
            crossoverInsight = "Portrayed both the Mad Titan Thanos and time-traveling cyborg soldier Nathan Summers (Cable) in the exact same theatrical summer of 2018.",
            featuredTmdbIds = listOf("movie:299536", "movie:383498", "movie:299534")
        ),
        ActorVariantEntry(
            id = "actor_mahershala_ali",
            actorName = "Mahershala Ali",
            rolesSummary = "Cornell 'Cottonmouth' Stokes (Luke Cage S1) ↔ Eric Brooks / Blade (Eternals Voice)",
            crossoverInsight = "Dominated Harlem's Paradise in Luke Cage Season 1 Ep 1–7 before debuting off-camera as Earth-616's Daywalker warning Dane Whitman in Eternals.",
            featuredTmdbIds = listOf("tv:62126:s1", "movie:524434")
        ),
        ActorVariantEntry(
            id = "actor_oscar_isaac",
            actorName = "Oscar Isaac",
            rolesSummary = "En Sabah Nur / Apocalypse (Earth-10005) ↔ Marc Spector / Moon Knight (Earth-616) ↔ Miguel O'Hara / Spider-Man 2099",
            crossoverInsight = "Holds a rare three-universe Marvel trifecta across Fox X-Men, MCU Disney+, and leading the animated Spider-Society.",
            featuredTmdbIds = listOf("movie:246655", "tv:92749:s1", "movie:569094")
        ),
        ActorVariantEntry(
            id = "actor_michael_b_jordan",
            actorName = "Michael B. Jordan",
            rolesSummary = "Johnny Storm (2015 Fantastic Four) ↔ Erik 'Killmonger' Stevens (Earth-616 Black Panther)",
            crossoverInsight = "Transitioned from Fox's 2015 Human Torch to one of Earth-616's most acclaimed antagonists in Black Panther and Wakanda Forever.",
            featuredTmdbIds = listOf("movie:166424", "movie:284054", "movie:505642")
        )
    )

    // Wave 6 #7: Curated Timeline Discrepancy & Retcon Field Notes
    val TIMELINE_DISCREPANCY_NOTES: List<ContinuityDiscrepancyNote> = listOf(
        ContinuityDiscrepancyNote(
            id = "retcon_homecoming_8_years",
            title = "Spider-Man: Homecoming's '8 Years Later' Title Card",
            eraTag = "2012 -> 2016 (Earth-616)",
            puzzleSummary = "Homecoming opens during Adrian Toomes's 2012 Battle of New York cleanup and flashes '8 Years Later', which would erroneously place Civil War & Homecoming in 2020 after Infinity War.",
            officialResolution = "Marvel Studios' official timeline book confirmed the card was a 4-year arithmetic slip: Homecoming takes place in Fall 2016, four years after The Avengers (2012) and two months after Civil War.",
            relatedTmdbIds = listOf("movie:24428", "movie:271110", "movie:315635")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_aos_snap_branch",
            title = "Agents of S.H.I.E.L.D. Seasons 5–7 & Thanos's Attack",
            eraTag = "2018 -> 1931–1983 -> 2020",
            puzzleSummary = "AoS Season 5 Ep 19–22 references Thanos's 2018 assault on New York simultaneously with Infinity War, yet Season 6 (one year later in 2019) shows no dialogue about the five-year Blip.",
            officialResolution = "After breaking the 2091 Broken-Earth loop and riding Leo Fitz's Quantum Realm tunnel back from the branched 1983 Chronicom timeline in S7E13, Coulson's team bridges branched-timeline mechanics identical to Endgame.",
            relatedTmdbIds = listOf("tv:1403:s5:e19-22", "movie:299536", "tv:1403:s7:e13")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_earth_10005_logan",
            title = "Earth-10005 Timeline Reset & Logan's 2029 Anchor Death",
            eraTag = "1973 -> 2024 -> 2029 (Earth-10005)",
            puzzleSummary = "X-Men: Days of Future Past erased the dark 2023 Sentinel timeline to create a bright 2023 Xavier school, while Logan takes place later in 2029—yet Deadpool & Wolverine (set in 2024) already treats Logan's 2029 death as decaying Earth-10005.",
            officialResolution = "Because the TVA views an entire timeline outside linear time simultaneously, an Anchor Being's eventual 2029 death ripples backward and forward across Earth-10005's temporal thread.",
            relatedTmdbIds = listOf("movie:127585", "movie:263115", "movie:533535")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_iron_man_3_christmas",
            title = "Iron Man 3: Christmas 2012 vs. December 2013",
            eraTag = "Post-Avengers Phase 2",
            puzzleSummary = "Dialogue mentions 'six months since New York' (May 2012) while a newspaper prop shows December 2013.",
            officialResolution = "Disney+ and Marvel Studios' official chronology lock Iron Man 3 in December 2013—19 months after New York—giving Tony Stark time to build Marks VIII through XLII.",
            relatedTmdbIds = listOf("movie:24428", "movie:68721", "short:253980")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_thor_eyepatch_week",
            title = "Fury's Big Week Simultaneous Overlap (2011)",
            eraTag = "May–June 2011",
            puzzleSummary = "The Incredible Hulk was released in 2008 before Iron Man 2 (2010) and Thor (2011), making Harlem look years earlier in release order.",
            officialResolution = "Stark's news ticker in Iron Man 2 shows Banner's Culver University battle happening live during the exact same 7-day window as Iron Man 2 and Thor ('Fury's Big Week').",
            relatedTmdbIds = listOf("movie:10138", "short:76535", "movie:10195", "movie:1724", "short:76122")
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
