package com.multiverse.continuity.domain.lore

import com.multiverse.continuity.core.model.EarthId

/**
 * Series II • Wave 2 (Overall Wave 12):
 * 1. Spoiler-Shielded Multiverse Cameo & Variant Radar ([MultiverseCameoEntry])
 * 2. Relic & MacGuffin Chain-of-Custody Timelines ([RelicCustodyTimeline])
 * 3. Stan Lee & Comic-Creator Cameo Collectible Checklist ([CreatorCameoEntry])
 * 4. In-Universe Mega-Corp & World-Building Easter Egg Index ([WorldBuildingThread])
 * 5. Musical Leitmotif & Theme Callback Notes ([MusicalLeitmotifNote])
 */

data class MultiverseCameoEntry(
    val id: String,
    val appearingInTmdbId: String,
    val characterOrVariantName: String,
    val portrayedBy: String,
    val originEarthId: EarthId,
    val originUniverseTag: String,
    val priorAppearanceTmdbId: String?,
    val timestampHint: String,
    val safeTeaserLabel: String,
    val cameoContextNote: String
)

data class RelicCustodyStep(
    val stepNumber: Int,
    val yearOrEraLabel: String,
    val holderOrGuardian: String,
    val tmdbId: String,
    val earthId: EarthId,
    val custodyTransitionNote: String,
    val isTwistSpoiler: Boolean = false
)

data class RelicCustodyTimeline(
    val id: String,
    val relicName: String,
    val categoryTag: String,
    val accentSubtitle: String,
    val summary: String,
    val steps: List<RelicCustodyStep>
) {
    val involvedTmdbIds: List<String>
        get() = steps.map { it.tmdbId }.distinct()
}

enum class CreatorCameoType(val badgeLabel: String) {
    STAN_LEE("Stan 'The Man' Lee"),
    COMIC_LEGEND("Comic Creator Legend")
}

data class CreatorCameoEntry(
    val id: String,
    val creatorName: String,
    val creatorType: CreatorCameoType,
    val tmdbId: String,
    val projectLabel: String,
    val releaseYear: Int,
    val timestampHint: String,
    val roleOrQuoteDescription: String
)

data class WorldBuildingThread(
    val id: String,
    val organizationOrMotifName: String,
    val categoryLabel: String,
    val crossStudioSpanLabel: String,
    val summary: String,
    val easterEggHighlights: List<String>,
    val appearanceTmdbIds: List<String>
)

data class MusicalLeitmotifNote(
    val tmdbId: String,
    val composer: String,
    val primaryMotifTitle: String,
    val callbackInsight: String
)

object WorldBuildingAndCameoCatalog {

    fun cameosForProject(tmdbId: String): List<MultiverseCameoEntry> =
        CAMEO_RADAR.filter { it.appearingInTmdbId == tmdbId }

    fun creatorCameosForProject(tmdbId: String): List<CreatorCameoEntry> =
        STAN_LEE_AND_CREATOR_CAMEOS.filter { it.tmdbId == tmdbId }

    fun worldBuildingThreadsForProject(tmdbId: String): List<WorldBuildingThread> =
        WORLD_BUILDING_INDEX.filter { tmdbId in it.appearanceTmdbIds }

    fun relicsInvolvingProject(tmdbId: String): List<RelicCustodyTimeline> =
        RELIC_CUSTODY_TIMELINES.filter { tmdbId in it.involvedTmdbIds }

    fun musicalLeitmotifFor(tmdbId: String): MusicalLeitmotifNote? =
        MUSICAL_LEITMOTIFS.firstOrNull { it.tmdbId == tmdbId }

    // -----------------------------------------------------------------------------------------
    // 1. SPOILER-SHIELDED MULTIVERSE CAMEO & VARIANT RADAR
    // -----------------------------------------------------------------------------------------
    val CAMEO_RADAR: List<MultiverseCameoEntry> = listOf(
        MultiverseCameoEntry(
            id = "cameo_nwh_murdock",
            appearingInTmdbId = "movie:634649",
            characterOrVariantName = "Matt Murdock ('A Really Good Lawyer')",
            portrayedBy = "Charlie Cox",
            originEarthId = EarthId.EARTH_616,
            originUniverseTag = "Earth-616 • Hell's Kitchen",
            priorAppearanceTmdbId = "tv:61889:s3",
            timestampHint = "0:09:42",
            safeTeaserLabel = "Street-Level Legal Defense Cameo",
            cameoContextNote = "Catches a brick thrown through Aunt May's window before Peter's Spider-Sense finishes firing, uniting Netflix's Daredevil with Marvel Studios."
        ),
        MultiverseCameoEntry(
            id = "cameo_nwh_peter2_tobey",
            appearingInTmdbId = "movie:634649",
            characterOrVariantName = "Peter Parker / Friendly Neighborhood Spider-Man ('Peter-2')",
            portrayedBy = "Tobey Maguire",
            originEarthId = EarthId.EARTH_96283,
            originUniverseTag = "Earth-96283 • Raimi Trilogy",
            priorAppearanceTmdbId = "movie:559",
            timestampHint = "1:27:55",
            safeTeaserLabel = "Earth-96283 Legacy Web-Slinger",
            cameoContextNote = "Steps out of Ned's Sling Ring portal fifteen years after Spider-Man 3, prevents Earth-616 Peter from killing Norman Osborn, and reunites with Otto Octavius."
        ),
        MultiverseCameoEntry(
            id = "cameo_nwh_peter3_andrew",
            appearingInTmdbId = "movie:634649",
            characterOrVariantName = "Peter Parker / The Amazing Spider-Man ('Peter-3')",
            portrayedBy = "Andrew Garfield",
            originEarthId = EarthId.EARTH_120703,
            originUniverseTag = "Earth-120703 • Marc Webb Duology",
            priorAppearanceTmdbId = "movie:102382",
            timestampHint = "1:24:30",
            safeTeaserLabel = "Earth-120703 Redemption Crossover",
            cameoContextNote = "Arrives through Ned's first portal in Lola's kitchen and catches falling MJ at the Statue of Liberty—redeeming Gwen Stacy's tragic fall in The Amazing Spider-Man 2."
        ),
        MultiverseCameoEntry(
            id = "cameo_nwh_venom_eddie",
            appearingInTmdbId = "movie:634649",
            characterOrVariantName = "Eddie Brock & Venom Symbiote",
            portrayedBy = "Tom Hardy",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-688 • Sony Symbiote Universe",
            priorAppearanceTmdbId = "movie:580489",
            timestampHint = "2:18:10 (Mid-Credits)",
            safeTeaserLabel = "Cross-Universe Symbiote Bartender Stinger",
            cameoContextNote = "Gets briefed on Iron Man, Hulk, and Thanos in a Mexico bar before Strange's spell sends him home—leaving a tiny black symbiote droplet on Earth-616's counter."
        ),
        MultiverseCameoEntry(
            id = "cameo_mom_xavier_838",
            appearingInTmdbId = "movie:453395",
            characterOrVariantName = "Professor Charles Xavier (Earth-838 Illuminati)",
            portrayedBy = "Patrick Stewart",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-838 (X-Men '97 Hoverchair Homage)",
            priorAppearanceTmdbId = "movie:263115",
            timestampHint = "1:00:50",
            safeTeaserLabel = "Earth-838 Telepathic Illuminati Chair",
            cameoContextNote = "Enters in the iconic yellow hoverchair to a brief orchestral quote of the 1992 X-Men: The Animated Series theme and quotes Days of Future Past ('Just because someone stumbles...')."
        ),
        MultiverseCameoEntry(
            id = "cameo_mom_reed_838",
            appearingInTmdbId = "movie:453395",
            characterOrVariantName = "Reed Richards / Mister Fantastic (Earth-838)",
            portrayedBy = "John Krasinski",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-838 • Baxter Foundation",
            priorAppearanceTmdbId = null,
            timestampHint = "0:59:15",
            safeTeaserLabel = "Earth-838 Smartest Man Alive",
            cameoContextNote = "Teleports onto the Illuminati dais via a Doctor Doom-inspired Time Platform to warn Strange about Incursions caused by Dreamwalking."
        ),
        MultiverseCameoEntry(
            id = "cameo_mom_captain_carter_838",
            appearingInTmdbId = "movie:453395",
            characterOrVariantName = "Captain Peggy Carter (Earth-838)",
            portrayedBy = "Hayley Atwell",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-838 • First Avenger",
            priorAppearanceTmdbId = "tv:91363:s1",
            timestampHint = "0:58:20",
            safeTeaserLabel = "Earth-838 Super-Soldier Shieldbearer",
            cameoContextNote = "Live-action debut of Captain Carter wielding the Union Jack vibranium shield and jetpack ('I can do this all day')."
        ),
        MultiverseCameoEntry(
            id = "cameo_mom_black_bolt_838",
            appearingInTmdbId = "movie:453395",
            characterOrVariantName = "Blackagar Boltagon / Black Bolt (Earth-838)",
            portrayedBy = "Anson Mount",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-838 • Attilan Inhumans",
            priorAppearanceTmdbId = "tv:68716:s1",
            timestampHint = "0:58:45",
            safeTeaserLabel = "Earth-838 Royal Inhuman King",
            cameoContextNote = "Anson Mount reprises his ABC Inhumans role in comic-accurate tuning-fork regalia as one of the six Illuminati judges."
        ),
        MultiverseCameoEntry(
            id = "cameo_marvels_beast_10005",
            appearingInTmdbId = "movie:609681",
            characterOrVariantName = "Dr. Hank McCoy / Beast & Maria Rambeau / Binary",
            portrayedBy = "Kelsey Grammer & Lashana Lynch",
            originEarthId = EarthId.EARTH_10005,
            originUniverseTag = "Adjacent X-Mansion Reality (Earth-10005 Wing)",
            priorAppearanceTmdbId = "movie:127585",
            timestampHint = "1:38:15 (Mid-Credits)",
            safeTeaserLabel = "Sub-Basement X-Door Medical Exam Stinger",
            cameoContextNote = "Monica Rambeau wakes up beneath an X-door medical bay examined by Kelsey Grammer's Beast (mentioning Charles) alongside Binary Maria Rambeau."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_johnny_storm",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Johnny Storm / Human Torch (2005 Fox Variant)",
            portrayedBy = "Chris Evans",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "2005 Tim Story Fantastic Four Reality",
            priorAppearanceTmdbId = "movie:1979",
            timestampHint = "0:49:10",
            safeTeaserLabel = "Fake-Out 'Avengers Assemble' Flame-On Variant",
            cameoContextNote = "Subverts Wade's expectation of Steve Rogers by shouting 'Flame On!' in his 2005 Fantastic Four suit inside the Void."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_blade",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Eric Brooks / Blade ('Only Ever Gonna Be One Blade')",
            portrayedBy = "Wesley Snipes",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "1998 New Line Blade Trilogy Reality",
            priorAppearanceTmdbId = "movie:36648",
            timestampHint = "1:14:05",
            safeTeaserLabel = "1998 Daywalker Void Resistance Fighter",
            cameoContextNote = "Returns 20 years after Blade: Trinity as a Void Resistance survivor alongside Elektra, X-23, and Gambit."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_elektra",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Elektra Natchios",
            portrayedBy = "Jennifer Garner",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "2003 Fox Daredevil / Elektra Reality",
            priorAppearanceTmdbId = "movie:9947",
            timestampHint = "1:13:50",
            safeTeaserLabel = "2003 Sai Assassin Resistance Fighter",
            cameoContextNote = "Reprises her 2003/2005 Fox Marvel role with twin sais, shrugging off Wade's condolence about her universe's Daredevil."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_x23_laura",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Laura / X-23",
            portrayedBy = "Dafne Keen",
            originEarthId = EarthId.EARTH_10005,
            originUniverseTag = "Earth-10005 • Post-2029 Logan Survivor",
            priorAppearanceTmdbId = "movie:263115",
            timestampHint = "1:14:25",
            safeTeaserLabel = "Grown-Up Adamantium Daughter Reunion",
            cameoContextNote = "Convinces the 'worst Wolverine' around the Void campfire to wear the yellow mask and be the hero her own Logan died proving he was."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_gambit",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Remy LeBeau / Gambit",
            portrayedBy = "Channing Tatum",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Unborn Fox Gambit Branch • The Void",
            priorAppearanceTmdbId = null,
            timestampHint = "1:14:15",
            safeTeaserLabel = "Cajun Kinetic Card-Dealer Debut",
            cameoContextNote = "Pays off Channing Tatum's decade-in-development Fox solo film in comic-accurate purple armor and Cajun dialect."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_cavillrine",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "The 'Cavillrine' (Cigar-Chomping Logan Variant)",
            portrayedBy = "Henry Cavill",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Alternate Wolverine Timeline",
            priorAppearanceTmdbId = null,
            timestampHint = "0:32:10",
            safeTeaserLabel = "Meta Cross-Studio Wolverine Variant",
            cameoContextNote = "Reloads his biceps during Wade's multiverse montage hunting for a replacement Anchor Being."
        ),
        MultiverseCameoEntry(
            id = "cameo_dpw_happy_b15",
            appearingInTmdbId = "movie:533535",
            characterOrVariantName = "Happy Hogan & TVA Leader Hunter B-15",
            portrayedBy = "Jon Favreau & Wunmi Mosaku",
            originEarthId = EarthId.EARTH_616,
            originUniverseTag = "Earth-616 & Post-Loki S2 TVA",
            priorAppearanceTmdbId = "tv:84958:s2",
            timestampHint = "0:11:20 & 1:54:30",
            safeTeaserLabel = "Earth-616 Avengers HR & Reformed TVA Chief",
            cameoContextNote = "Happy interviews Wade in March 2018 Earth-616 while Hunter B-15 enforces the compassionate post-Loki S2 TVA mandate."
        ),
        MultiverseCameoEntry(
            id = "cameo_wandavision_bohner",
            appearingInTmdbId = "tv:85271:s1",
            characterOrVariantName = "'Pietro Maximoff' / Ralph Bohner",
            portrayedBy = "Evan Peters",
            originEarthId = EarthId.EARTH_616,
            originUniverseTag = "Earth-616 Westview (Meta Fox Quicksilver Nod)",
            priorAppearanceTmdbId = "movie:320288",
            timestampHint = "Ep 5 • 0:36:40",
            safeTeaserLabel = "Meta Silver-Haired Speedster Doorbell Twist",
            cameoContextNote = "Agatha Harkness bewitches Westview actor Ralph Bohner—played by Earth-10005 Quicksilver actor Evan Peters—to gaslight Wanda inside the Hex."
        ),
        MultiverseCameoEntry(
            id = "cameo_atsv_mrs_chen_donald_prowler",
            appearingInTmdbId = "movie:569094",
            characterOrVariantName = "Mrs. Chen (Earth-688) & Live-Action Aaron Davis / Prowler",
            portrayedBy = "Peggy Lu & Donald Glover",
            originEarthId = EarthId.SPIDER_VERSE,
            originUniverseTag = "Earth-688 Convenience Store & Spider-Society HQ",
            priorAppearanceTmdbId = "movie:315635",
            timestampHint = "0:37:50 & 1:21:15",
            safeTeaserLabel = "Live-Action Convenience Store & Prowler Cell Cameos",
            cameoContextNote = "The Spot pops into Venom's convenience store in front of Mrs. Chen, while Donald Glover appears in full Prowler armor inside Miguel O'Hara's anomaly cages."
        ),
        MultiverseCameoEntry(
            id = "cameo_shehulk_daredevil",
            appearingInTmdbId = "tv:92783:s1",
            characterOrVariantName = "Matt Murdock / Daredevil (Gold & Red Suit)",
            portrayedBy = "Charlie Cox",
            originEarthId = EarthId.EARTH_616,
            originUniverseTag = "Earth-616 • Los Angeles Visit",
            priorAppearanceTmdbId = "movie:634649",
            timestampHint = "Ep 8 • 0:08:15",
            safeTeaserLabel = "Yellow-Helmet Hallway Brawl Guest Star",
            cameoContextNote = "Faces Jennifer Walters in court defending tailor Luke Jacobson before teaming up in a classic hallway fight wearing his comic-original yellow-and-red suit."
        ),
        MultiverseCameoEntry(
            id = "cameo_xmen97_finale_heroes",
            appearingInTmdbId = "tv:138502:s1",
            characterOrVariantName = "Captain America, Spider-Man & MJ, Daredevil, Doctor Strange & T'Chaka",
            portrayedBy = "90s Animated Universe Ensemble",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-92131 • 1990s Animated Continuity",
            priorAppearanceTmdbId = "tv:888:s1:e53-65",
            timestampHint = "Ep 7–10",
            safeTeaserLabel = "90s Animated Marvel Universe Crossover Roster",
            cameoContextNote = "Unites the 1990s animated universe—including Peter Parker finally reunited with Mary Jane Watson after the 1998 Spider-Man: TAS cliffhanger—during Bastion's global EMP."
        ),
        MultiverseCameoEntry(
            id = "cameo_first_steps_doom",
            appearingInTmdbId = "movie:617126",
            characterOrVariantName = "Victor von Doom / Doctor Doom",
            portrayedBy = "Latverian Monarch",
            originEarthId = EarthId.ALTERNATE,
            originUniverseTag = "Earth-828 • Baxter Building (1968)",
            priorAppearanceTmdbId = null,
            timestampHint = "1:50:35 (Mid-Credits)",
            safeTeaserLabel = "Green-Cloaked Baxter Building Visitor",
            cameoContextNote = "Four years after Galactus's defeat, Sue discovers Victor von Doom kneeling beside young Franklin Richards with his steel mask in hand, igniting the path to Avengers: Doomsday."
        ),
        MultiverseCameoEntry(
            id = "cameo_aos_s7_sousa",
            appearingInTmdbId = "tv:1403:s7:e3-4",
            characterOrVariantName = "SSR Chief Daniel Sousa",
            portrayedBy = "Enver Gjokaj",
            originEarthId = EarthId.EARTH_616,
            originUniverseTag = "1955 Area 51 (Agent Carter Crossover)",
            priorAppearanceTmdbId = "tv:61550:s2",
            timestampHint = "S7 Ep 3 • 0:11:10",
            safeTeaserLabel = "1955 SSR Veteran Rescue Crossover",
            cameoContextNote = "Coulson's time-traveling Zephyr fakes Daniel Sousa's historical 1955 assassination and brings the Agent Carter fan-favorite aboard the team into the future."
        )
    )

    // -----------------------------------------------------------------------------------------
    // 2. RELIC & MACGUFFIN CHAIN-OF-CUSTODY TIMELINES
    // -----------------------------------------------------------------------------------------
    val RELIC_CUSTODY_TIMELINES: List<RelicCustodyTimeline> = listOf(
        RelicCustodyTimeline(
            id = "relic_space_stone_tesseract",
            relicName = "Space Stone (The Tesseract)",
            categoryTag = "Infinity Stone • Blue",
            accentSubtitle = "Odin's Vault → Tønsberg → Red Skull → Project PEGASUS → Asgard → Thanos (& 2012 TVA Branch)",
            summary = "The most traveled artifact in Earth-616 history—fueling HYDRA weaponry, Mar-Vell's Light-Speed Engine, the 2012 Chitauri portal, and Loki's branched escape.",
            steps = listOf(
                RelicCustodyStep(1, "965 AD – 1942", "Odin's Vault → Tønsberg Church Keepers", "movie:1771", EarthId.EARTH_616, "Hidden on Earth by Odin; seized in March 1942 by Johann Schmidt (Red Skull) to power Arnim Zola's HYDRA weapons."),
                RelicCustodyStep(2, "1945 – 1970", "Howard Stark & Camp Lehigh S.H.I.E.L.D. Vault", "movie:299534", EarthId.EARTH_616, "Recovered from the Atlantic floor by Howard Stark while searching for Steve Rogers; stored at Camp Lehigh (where 2023 Tony borrows the 1970 branched copy)."),
                RelicCustodyStep(3, "1989 – June 1995", "Dr. Wendy Lawson (Mar-Vell) → Goose → Nick Fury", "movie:299537", EarthId.EARTH_616, "Powers Project PEGASUS's Light-Speed Engine (imbuing Carol Danvers), swallowed by Goose the Flerken, and coughed onto Nick Fury's desk."),
                RelicCustodyStep(4, "2011 – May 2012", "S.H.I.E.L.D. Phase 2 → Loki → Thor", "movie:24428", EarthId.EARTH_616, "Stolen by Loki from Joint Dark Energy Mission to open the Stark Tower portal; returned to Asgard's vault by Thor."),
                RelicCustodyStep(5, "2012 Branched Heist", "2012 Variant Loki → TVA Evidence Drawer", "tv:84958:s1", EarthId.TVA_VOID, "Kicked loose during the 2023 Time Heist; 2012 Loki teleports to Mongolia where Casey tosses it into a drawer full of inert TVA Infinity Stones.", isTwistSpoiler = true),
                RelicCustodyStep(6, "Nov 2017 – May 2018", "Loki (Surtur's Vault) → Thanos → Atomized", "movie:299536", EarthId.EARTH_616, "Pocketed by Loki right before Surtur destroys Asgard in Ragnarok, surrendered to Thanos to save Thor on the Statesman, and destroyed on Titan II.", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_mind_stone_scepter",
            relicName = "Mind Stone (Loki's Chitauri Scepter)",
            categoryTag = "Infinity Stone • Yellow",
            accentSubtitle = "Thanos → Loki → HYDRA Strucker (Twins) → Ultron → Vision → Thanos",
            summary = "Encased in a blue gem inside Loki's Scepter, it unlocked Wanda Maximoff's Chaos Magic, birthed Ultron, and gave sentient life to Vision.",
            steps = listOf(
                RelicCustodyStep(1, "May 2012", "Thanos / The Other → Loki → S.H.I.E.L.D. STRIKE", "movie:24428", EarthId.EARTH_616, "Gifted to Loki for the Battle of New York; collected afterward by HYDRA sleepers Jasper Sitwell and Brock Rumlow."),
                RelicCustodyStep(2, "2013 – Spring 2015", "Baron Wolfgang von Strucker (Sokovia)", "movie:100402", EarthId.EARTH_616, "Smuggled to Sokovia to unlock Pietro's speed and amplify Wanda Maximoff's latent Witchcraft before the Avengers raid Strucker's fortress."),
                RelicCustodyStep(3, "May 2015", "Tony & Bruce → Ultron → Vision's Forehead", "movie:99861", EarthId.EARTH_616, "Tony and Bruce find a neural matrix inside the Scepter; Ultron cracks the blue casing to expose the yellow Mind Stone and embeds it in the vibranium Synthezoid Vision."),
                RelicCustodyStep(4, "May 2018", "Vision → Wanda (Shattered) → Thanos (Rewound)", "movie:299536", EarthId.EARTH_616, "Wanda destroys the Stone in Wakanda to stop Thanos, who uses the Time Stone to rewind time and rip it from Vision's brow.", isTwistSpoiler = true),
                RelicCustodyStep(5, "Nov 2023 Echo", "Wanda's Chaos Magic Hex Memory Recreation", "tv:85271:s1", EarthId.EARTH_616, "Though the physical Stone was atomized in 2018, the piece of the Mind Stone living inside Wanda births Hex Vision inside Westview.", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_time_stone_eye",
            relicName = "Time Stone (Eye of Agamotto)",
            categoryTag = "Infinity Stone • Green",
            accentSubtitle = "Agamotto → The Ancient One → Doctor Strange → Thanos (& 2012 Rooftop Loan)",
            summary = "Sworn guard of the Masters of the Mystic Arts in Kamar-Taj across centuries to defend Earth-616 against Dormammu and extra-dimensional threats.",
            steps = listOf(
                RelicCustodyStep(1, "Antiquity – May 2012", "Agamotto → The Ancient One (Bleecker St. Sanctum)", "movie:299534", EarthId.EARTH_616, "Worn by the Ancient One during the 2012 Battle of New York, where she loans the branched Stone to Smart Hulk after learning Strange willingly gave it up."),
                RelicCustodyStep(2, "2016 – 2017", "Stephen Strange (Kamar-Taj & Hong Kong Sanctum)", "movie:284052", EarthId.EARTH_616, "Strange masters the Book of Cagliostro and traps Dormammu in an infinite time loop ('Dormammu, I've come to bargain')."),
                RelicCustodyStep(3, "May 2018", "Doctor Strange → Thanos on Titan", "movie:299536", EarthId.EARTH_616, "After viewing 14,000,605 futures, Strange trades the Time Stone for Tony Stark's life so the single winning Endgame timeline can unfold.", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_reality_power_soul",
            relicName = "Reality (Aether), Power (Orb) & Soul Stones",
            categoryTag = "Infinity Stones • Red, Purple & Orange",
            accentSubtitle = "Svartalfheim/Knowhere • Morag/Nova Corps • Vormir Sacrifices",
            summary = "Tracks the cosmic triad across Svartalfheim, Knowhere, Xandar's Nova Corps vault, and Red Skull's Vormir vigil.",
            steps = listOf(
                RelicCustodyStep(1, "2988 BC – Nov 2013", "Reality: King Bor → Jane Foster → The Collector", "movie:76338", EarthId.EARTH_616, "Sealed by Bor, absorbed by Jane Foster in London, reclaimed from Malekith, and stored with Taneleer Tivan on Knowhere."),
                RelicCustodyStep(2, "2014 – May 2018", "Power: Morag Vault → Star-Lord / Ronan → Nova Corps → Thanos", "movie:118340", EarthId.EARTH_616, "Retrieved by Quill on Morag, wielded by the Guardians together to destroy Ronan, locked on Xandar, and decimated by Thanos a week before Infinity War."),
                RelicCustodyStep(3, "1945 – May 2018", "Soul: Red Skull (Stonekeeper) → Thanos (via Gamora)", "movie:299536", EarthId.EARTH_616, "Exiled Red Skull guides seekers on Vormir; Thanos sacrifices Gamora in 2018 (and Natasha sacrifices herself for Clint in the 2014 Time Heist branch).", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_caps_shield",
            relicName = "Captain America's Vibranium Shield",
            categoryTag = "Iconic Weapon • Wakandan Vibranium",
            accentSubtitle = "Howard Stark → Steve Rogers → Tony Stark → Sam Wilson → John Walker → Captain Sam Wilson",
            summary = "Forged from every gram of Wakandan vibranium Howard Stark possessed in 1943—broken by Thanos's double-edged sword and restored via Steve's timeline return.",
            steps = listOf(
                RelicCustodyStep(1, "1943 – 1945", "Howard Stark (SSR) → Steve Rogers (Arctic Ice)", "movie:1771", EarthId.EARTH_616, "Chosen by Steve from under Howard's workbench; buried beneath the Arctic ice for 66 years."),
                RelicCustodyStep(2, "2011 – June 2016", "Steve Rogers → Dropped in Siberia for Tony Stark", "movie:271110", EarthId.EARTH_616, "Carried through New York, Triskelion, and Sokovia until Tony shouts 'My father made that shield!' and Steve leaves it on the Siberian bunker floor."),
                RelicCustodyStep(3, "2016 – Oct 2023", "Tony Stark Storage → Returned to Steve → Shattered by Thanos → Intact Alternate Shield", "movie:299534", EarthId.EARTH_616, "Packed during Homecoming's Stark Tower move, returned by Tony in 2023, hacked in half by 2014 Thanos, and replaced when elderly Steve gifts Sam an intact shield.", isTwistSpoiler = true),
                RelicCustodyStep(4, "Spring 2024", "Sam Wilson → Smithsonian → John Walker → Reclaimed by Captain America (Sam)", "tv:88396:s1", EarthId.EARTH_616, "Donated by Sam to the Smithsonian, reassigned by the government to John Walker, stained in Latvia, and reclaimed by Sam and Bucky."),
                RelicCustodyStep(5, "2027", "Captain America (Sam Wilson) vs. Red Hulk", "movie:822119", EarthId.EARTH_616, "Paired with Wakandan vibranium wings during the Celestial Island Adamantium summit and White House battle.")
            )
        ),
        RelicCustodyTimeline(
            id = "relic_the_darkhold",
            relicName = "The Darkhold (Book of the Damned)",
            categoryTag = "Eldritch Grimoire • Mount Wundagore Copy",
            accentSubtitle = "Chthon's Wundagore Carvings → AoS / Morgan le Fay → Agatha Harkness → Scarlet Witch",
            summary = "Transcribed from Chthon's stone walls atop Mount Wundagore, corrupting every reader across ABC, Hulu, and Phase 4–5 supernatural arcs.",
            steps = listOf(
                RelicCustodyStep(1, "2016 – 2017", "Momentum Labs → AIDA / Ghost Rider → Morgan le Fay", "tv:1403:s4", EarthId.EARTH_616, "Used by Radcliffe and AIDA to construct the Framework before Robbie Reyes (Ghost Rider) drags it into the Dark Dimension, where Morgan le Fay later surfaces with a copy in Runaways S3."),
                RelicCustodyStep(2, "Centuries – Nov 2023", "Agatha Harkness (Westview Basement)", "tv:85271:s1", EarthId.EARTH_616, "Agatha brings the Darkhold to Westview to study the Scarlet Witch prophecy before Wanda defeats her and claims the tome."),
                RelicCustodyStep(3, "Late 2024", "Wanda Maximoff → Burned Across Every Universe & Wundagore Collapsed", "movie:453395", EarthId.EARTH_616, "After Sara destroys the Earth-616 book at Kamar-Taj, Wanda flies to Mount Wundagore's original stone throne and collapses the temple to erase every Darkhold across the multiverse.", isTwistSpoiler = true),
                RelicCustodyStep(4, "2026", "Charred Remnant Echo on The Witches' Road", "tv:138501:s1", EarthId.EARTH_616, "Teen (Billy Maximoff) breaks Wanda's spell on Agatha, whose blackened fingertips fade without the destroyed Darkhold.")
            )
        ),
        RelicCustodyTimeline(
            id = "relic_mjolnir_stormbreaker",
            relicName = "Mjolnir & Stormbreaker",
            categoryTag = "Uru Weapons • Nidavellir Forged",
            accentSubtitle = "Odin & Hela → Thor → Shattered in Norway → 2013 Loan (Cap) → Reassembled Mighty Thor → Love",
            summary = "Twin Uru weapons forged in the heart of a dying star at Nidavellir by Eitri the Dwarf King.",
            steps = listOf(
                RelicCustodyStep(1, "Ancient Asgard – 2011", "Hela → Odin's Worthiness Enchantment → Thor (New Mexico)", "movie:10195", EarthId.EARTH_616, "Odin whispers 'Whosoever holds this hammer, if he be worthy...' before banishing Mjolnir to Puente Antiguo."),
                RelicCustodyStep(2, "May 2015 – Nov 2017", "Lifted by Vision → Crushed by Hela in Norway", "movie:284053", EarthId.EARTH_616, "Vision casually hands Mjolnir to Thor in Age of Ultron; two years later Hela catches and shatters Mjolnir bare-handed on a Norwegian cliff."),
                RelicCustodyStep(3, "May 2018 – Oct 2023", "Stormbreaker Forged at Nidavellir & 2013 Mjolnir Wielded by Captain America", "movie:299534", EarthId.EARTH_616, "Thor and Groot forge Stormbreaker in 2018; Thor pulls 2013 Mjolnir through the Time Heist so Steve Rogers can summon lightning against Thanos ('I knew it!').", isTwistSpoiler = true),
                RelicCustodyStep(4, "2025", "Reforged Mjolnir chooses Jane Foster (Mighty Thor) → Returned to Thor & Love", "movie:616037", EarthId.EARTH_616, "Cracked New Asgard shards reassemble for Dr. Jane Foster against Gorr; afterward Thor wields Mjolnir again while Gorr's daughter Love carries Stormbreaker.", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_ten_rings_bangles",
            relicName = "The Ten Rings & Kamala's Quantum Bangles",
            categoryTag = "Cosmic / Extra-Dimensional Relics",
            accentSubtitle = "Xu Wenwu (1,000 Years) → Fake Mandarin Co-Opt → Shang-Chi Beacon & Ms. Marvel's Noor Bangles",
            summary = "Ancient alien/dimensional artifacts predating Kamar-Taj records, broadcasting a deep-space beacon upon Shang-Chi's first use.",
            steps = listOf(
                RelicCustodyStep(1, "~1000 AD – 2013", "Xu Wenwu (The Real Ten Rings) vs. Killian's 'Mandarin' Psy-Op", "short:253980", EarthId.EARTH_616, "Wenwu rules in the shadows for a millennium; Aldrich Killian hijacks his iconography via actor Trevor Slattery until Wenwu's operative abducts Trevor from Seagate."),
                RelicCustodyStep(2, "April 2024", "Xu Wenwu's Final Gift → Shang-Chi & Kamar-Taj Beacon Analysis", "movie:566525", EarthId.EARTH_616, "Dying Wenwu bequeaths the Rings to Shang-Chi; Wong, Bruce Banner, and Carol Danvers discover the Rings are transmitting an ancient deep-space beacon."),
                RelicCustodyStep(3, "1942 India → 2025–2026", "Aisha's Quantum Bangle → Kamala Khan & Dar-Benn's Jump-Point Tear", "movie:609681", EarthId.EARTH_616, "Kamala inherits one Quantum Band in Jersey City while Kree supremacist Dar-Benn unearths its twin—ripping open the hole into the X-Men universe.", isTwistSpoiler = true)
            )
        ),
        RelicCustodyTimeline(
            id = "relic_tva_tempad_handbook",
            relicName = "TVA TemPad & The Ouroboros Guidebook",
            categoryTag = "Multiverse Tech • Outside Time",
            accentSubtitle = "O.B. ↔ 1893 Victor Timely Bootstrap Loop → Sylvie's Citadel TemPad → Void Paradox Network",
            summary = "A closed causal bootstrap paradox powering every Timedoor across the Time Variance Authority.",
            steps = listOf(
                RelicCustodyStep(1, "Outside Time – Citadel", "He Who Remains's Personal TemPad → Sylvie", "tv:84958:s1", EarthId.TVA_VOID, "Sylvie uses He Who Remains's gold Citadel TemPad to shove Loki into a reset TVA before killing He Who Remains and unleashing the branching multiverse.", isTwistSpoiler = true),
                RelicCustodyStep(2, "1868 / 1893 Chicago ↔ TVA Basement", "Ouroboros (O.B.) ↔ Young Victor Timely Causal Loop", "tv:84958:s2", EarthId.TVA_VOID, "O.B. wrote the TVA Guidebook based on Victor Timely's designs, while Victor Timely only invented temporal mechanics because Ravonna dropped O.B.'s TVA Guidebook through his 1868 window."),
                RelicCustodyStep(3, "Post-Yggdrasil TVA", "Hunter B-15's Reformed TVA & Wade Wilson's Borrowed TemPad", "movie:533535", EarthId.TVA_VOID, "Wade steals a TVA TemPad from Mr. Paradox's Rogue Time Ripper cell to scour dozens of realities for a Wolverine variant.")
            )
        )
    )

    // -----------------------------------------------------------------------------------------
    // 3. STAN LEE & COMIC-CREATOR CAMEO COLLECTIBLE CHECKLIST
    // -----------------------------------------------------------------------------------------
    val STAN_LEE_AND_CREATOR_CAMEOS: List<CreatorCameoEntry> = listOf(
        // Legacy Pre-MCU Stan Lee Cameos
        CreatorCameoEntry("stan_xmen_2000", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:36657", "X-Men (2000)", 2000, "0:23:10", "Hot-dog vendor on the beach staring as mutated Senator Kelly walks out of the ocean."),
        CreatorCameoEntry("stan_sm1_2002", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:557", "Spider-Man (2002)", 2002, "0:57:40", "Pulls a little girl clear of falling masonry during Green Goblin's World Unity Festival attack."),
        CreatorCameoEntry("stan_dd_2003", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:9480", "Daredevil (2003)", 2003, "0:13:05", "Absent-minded newspaper reader stopped from stepping in front of a NYC bus by young blind Matt Murdock."),
        CreatorCameoEntry("stan_hulk_2003", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1927", "Hulk (2003)", 2003, "0:20:45", "Berkeley lab security guard walking out alongside 1970s TV Hulk Lou Ferrigno."),
        CreatorCameoEntry("stan_sm2_2004", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:558", "Spider-Man 2 (2004)", 2004, "0:51:15", "Yanks a bystander away from falling rubble during Spider-Man and Doc Ock's clock-tower bank battle."),
        CreatorCameoEntry("stan_f4_2005", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:9738", "Fantastic Four (2005)", 2005, "0:22:30", "Plays beloved comic character Willie Lumpkin, the Baxter Building's cheerful mailman greeting Reed Richards!"),
        CreatorCameoEntry("stan_x3_2006", "Stan Lee & Chris Claremont", CreatorCameoType.STAN_LEE, "movie:36668", "X-Men: The Last Stand", 2006, "0:03:15", "Stan waters his lawn next door to X-Men scribe Chris Claremont (mowing his grass) as young Jean Grey floats the water upward."),
        CreatorCameoEntry("stan_sm3_2007", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:559", "Spider-Man 3 (2007)", 2007, "0:24:10", "Stops beside Peter Parker in Times Square: 'You know, I guess one person can make a difference. 'Nuff said.'"),
        CreatorCameoEntry("stan_f4_2007", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1979", "Fantastic Four: Rise of the Silver Surfer", 2007, "0:46:20", "Turned away at Reed and Sue's wedding door after claiming 'I'm Stan Lee!' (homage to Fantastic Four Annual #3)."),

        // MCU Phase 1–3 & TV Stan Lee Cameos
        CreatorCameoEntry("stan_im1_2008", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1726", "Iron Man", 2008, "1:04:45", "Mistaken by Tony Stark for Hugh Hefner in a smoking jacket at the Stark charity gala."),
        CreatorCameoEntry("stan_tih_2008", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1724", "The Incredible Hulk", 2008, "0:32:50", "Milwaukee man who accidentally drinks the green soda bottle contaminated with a drop of Bruce Banner's gamma blood."),
        CreatorCameoEntry("stan_im2_2010", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:10138", "Iron Man 2", 2010, "0:09:40", "Wears suspenders and thick glasses at Stark Expo, where Tony mistakes him for Larry King."),
        CreatorCameoEntry("stan_thor1_2011", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:10195", "Thor", 2011, "0:31:55", "Chains his pickup truck to Mjolnir in the New Mexico crater ('Did it work?') and rips off his truck bed."),
        CreatorCameoEntry("stan_cap1_2011", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1771", "Captain America: The First Avenger", 2011, "0:51:30", "WWII four-star general in the Medal of Honor audience: 'I thought he'd be taller.'"),
        CreatorCameoEntry("stan_av1_2012", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:24428", "The Avengers", 2012, "2:11:10", "Chess player on news montage scoffing: 'Superheroes in New York? Give me a break!'"),
        CreatorCameoEntry("stan_tasm1_2012", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:1930", "The Amazing Spider-Man", 2012, "1:28:15", "Midtown High librarian blissfully listening to classical music on headphones while Spider-Man and the Lizard smash bookshelves behind him."),
        CreatorCameoEntry("stan_im3_2013", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:68721", "Iron Man 3", 2013, "1:04:15", "Enthusiastic Christmas beauty-pageant judge holding up a gleaming '10' scorecard."),
        CreatorCameoEntry("stan_tdw_2013", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:76338", "Thor: The Dark World", 2013, "0:57:50", "Psychiatric ward patient asking Erik Selvig: 'Can I have my shoe back?'"),
        CreatorCameoEntry("stan_aos_s1", "Stan Lee", CreatorCameoType.STAN_LEE, "tv:1403:s1:e8-16", "Agents of S.H.I.E.L.D. (S1 Ep 13 'T.R.A.C.K.S.')", 2014, "Ep 13 • 0:11:20", "Dapper Italian train passenger admiring Jemma Simmons's cover story and scolding Phil Coulson!"),
        CreatorCameoEntry("stan_tws_2014", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:100402", "Captain America: The Winter Soldier", 2014, "1:33:45", "Smithsonian night guard discovering Steve's stolen WWII uniform: 'Oh man, I am so fired.'"),
        CreatorCameoEntry("stan_tasm2_2014", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:102382", "The Amazing Spider-Man 2", 2014, "0:12:40", "Graduation guest spotting Peter Parker changing out of his mask: 'I think I know that guy!'"),
        CreatorCameoEntry("stan_gotg1_2014", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:118340", "Guardians of the Galaxy", 2014, "0:16:20", "Xandarian ladies' man spotted through Rocket Raccoon's holographic scanner."),
        CreatorCameoEntry("stan_ac_s1", "Stan Lee", CreatorCameoType.STAN_LEE, "tv:61550:s1", "Agent Carter (S1 Ep 4 'The Blitzkrieg Button')", 2015, "Ep 4 • 0:28:10", "1946 shoeshine patron seated beside Howard Stark asking to borrow the sports section."),
        CreatorCameoEntry("stan_aou_2015", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:99861", "Avengers: Age of Ultron", 2015, "0:25:15", "WWII veteran who insists on drinking Thor's thousand-year-old Asgardian liquor and gets carried out slurring 'Excelsior...'"),
        CreatorCameoEntry("stan_ant1_2015", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:102899", "Ant-Man", 2015, "1:47:10", " 'Crazy stupid fine' bartender inside Luis's rapid-fire lip-synced story finale."),
        CreatorCameoEntry("stan_dp1_2016", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:293660", "Deadpool", 2016, "1:06:05", "No5 Orange club DJ hyping the stage ('You cannot buy love, validation, or intimacy—well, you can here!')."),
        CreatorCameoEntry("stan_cw_2016", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:271110", "Captain America: Civil War", 2016, "2:14:25", "FedEx courier delivering Steve's flip-phone package to 'Tony Stank' at Avengers Compound."),
        CreatorCameoEntry("stan_apoc_2016", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:246655", "X-Men: Apocalypse", 2016, "1:18:50", "Holds his real-life wife Joan Lee in awe as every nuclear missile on Earth launches skyward."),
        CreatorCameoEntry("stan_ds1_2016", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:284052", "Doctor Strange", 2016, "0:59:35", "Bus passenger chuckling over Aldous Huxley's The Doors of Perception while Strange and Mordo slam against the window."),
        CreatorCameoEntry("stan_gotg2_2017", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:283995", "Guardians of the Galaxy Vol. 2", 2017, "1:35:25", "Astronaut recounting his FedEx cameo to the Watchers—canonically confirming Stan Lee plays a single Watchers Informant across realities!"),
        CreatorCameoEntry("stan_smh_2017", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:315635", "Spider-Man: Homecoming", 2017, "0:19:40", "Queens neighbor Gary yelling out his window: 'Don't make me come down there, you punk!'"),
        CreatorCameoEntry("stan_rag_2017", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:284053", "Thor: Ragnarok", 2017, "0:46:45", "Sakaaran cyber-barber with a whirling blade claw who cuts off Thor's golden locks."),
        CreatorCameoEntry("stan_bp1_2018", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:284054", "Black Panther", 2018, "0:54:50", "Thirsty Busan casino gambler pocketing T'Challa's winning chips 'for safekeeping.'"),
        CreatorCameoEntry("stan_iw_2018", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:299536", "Avengers: Infinity War", 2018, "0:17:45", "Midtown school-bus driver glaring at kids staring at Ebony Maw's Q-Ship: 'What's the matter with you kids? You never seen a spaceship before?'"),
        CreatorCameoEntry("stan_amatw_2018", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:363088", "Ant-Man and the Wasp", 2018, "1:20:30", "Watches his car shrink when hit by Wasp's Pym disc: 'Well, the '60s were fun, but now I'm paying for it.'"),
        CreatorCameoEntry("stan_venom_2018", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:335983", "Venom", 2018, "1:33:15", "Dog-walker encouraging Eddie Brock outside Anne's apartment ('Don't give up on her—either of you!')."),
        CreatorCameoEntry("stan_itsv_2018", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:324857", "Spider-Man: Into the Spider-Verse", 2018, "0:35:20", "Costume shop owner selling Miles his Spider-Man suit: 'It always fits. Eventually.'"),
        CreatorCameoEntry("stan_cm_2019", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:299537", "Captain Marvel", 2019, "0:25:35", "1995 Los Angeles Metro rider rehearsing his real-life Mallrats script ('Trust me, True Believer') alongside a poignant Marvel Studios tribute logo."),
        CreatorCameoEntry("stan_eg_2019", "Stan Lee", CreatorCameoType.STAN_LEE, "movie:299534", "Avengers: Endgame", 2019, "1:36:10", "Final theatrical cameo: 1970 muscle-car driver speeding past Camp Lehigh with a 'Nuff Said' bumper sticker shouting 'Hey man, make love, not war!'"),

        // Legendary Marvel Comic Creators
        CreatorCameoEntry("creator_straczynski_thor", "J. Michael Straczynski", CreatorCameoType.COMIC_LEGEND, "movie:10195", "Thor", 2011, "0:30:10", "Legendary 2007 Thor comic relaunch writer plays the very first New Mexico townsman who discovers Mjolnir in the crater and fails to lift it."),
        CreatorCameoEntry("creator_simonson_thor", "Walt Simonson", CreatorCameoType.COMIC_LEGEND, "movie:10195", "Thor", 2011, "1:46:40", "Iconic Beta Ray Bill / Surtur Saga writer-artist dines as an Asgardian elder beside Lady Sif at the victory banquet."),
        CreatorCameoEntry("creator_brubaker_tws", "Ed Brubaker", CreatorCameoType.COMIC_LEGEND, "movie:100402", "Captain America: The Winter Soldier", 2014, "1:08:30", "Co-creator of the modern Winter Soldier comic arc plays the lead HYDRA cryogenics handler supervising Bucky Barnes's mind-wipe chair."),
        CreatorCameoEntry("creator_claremont_wein_dofp", "Chris Claremont & Len Wein", CreatorCameoType.COMIC_LEGEND, "movie:127585", "X-Men: Days of Future Past", 2014, "0:21:40", "Giant-Size X-Men #1 & Wolverine co-creator Len Wein and 16-year Uncanny X-Men architect Chris Claremont sit side-by-side as U.S. Congressmen questioning Bolivar Trask."),
        CreatorCameoEntry("creator_liefeld_dp1", "Rob Liefeld", CreatorCameoType.COMIC_LEGEND, "movie:293660", "Deadpool", 2016, "0:18:10", "Deadpool & Cable co-creator sits at Sister Margaret's bar ('Hey, Liefeld!')—plus gets the 'Liefeld's Just Feet' storefront tribute in Deadpool & Wolverine."),
        CreatorCameoEntry("creator_deconnick_cm", "Kelly Sue DeConnick", CreatorCameoType.COMIC_LEGEND, "movie:299537", "Captain Marvel", 2019, "0:26:40", "Writer who transformed Carol Danvers into modern Captain Marvel exchanges a knowing glance with Carol on the 1995 train platform."),
        CreatorCameoEntry("creator_starlin_endgame", "Jim Starlin", CreatorCameoType.COMIC_LEGEND, "movie:299534", "Avengers: Endgame", 2019, "0:25:10", "Creator of Thanos, Drax, Gamora, Shang-Chi, and The Infinity Gauntlet shares his post-Snap grief next to Steve Rogers and director Joe Russo in the Brooklyn support circle.")
    )

    // -----------------------------------------------------------------------------------------
    // 4. IN-UNIVERSE MEGA-CORP & WORLD-BUILDING EASTER EGG INDEX
    // -----------------------------------------------------------------------------------------
    val WORLD_BUILDING_INDEX: List<WorldBuildingThread> = listOf(
        WorldBuildingThread(
            id = "wb_roxxon_corp",
            organizationOrMotifName = "Roxxon Energy Corporation",
            categoryLabel = "Mega-Corporation • 1940s–2050",
            crossStudioSpanLabel = "Spans Marvel Studios, One-Shots, ABC, Netflix, Freeform & Disney+",
            summary = "The ultimate quiet connective tissue across almost every corner of Earth-616—from Hugh Jones's 1940s nitramene refineries to Gulf Coast Darkforce rigs and 2050 Roxxcart.",
            easterEggHighlights = listOf(
                "Iron Man 1–3: Illuminated Roxxon building behind Iron Monger's freeway fight, Roxxon sponsorship on Monaco cars, and the 'Roxxon Norco' oil tanker rig finale in Iron Man 3.",
                "Agent Carter & Agents of S.H.I.E.L.D.: Roxxon President Hugh Jones sits on the Council of Nine; Cybertek operates as a Roxxon subsidiary.",
                "Daredevil & Cloak & Dagger: Matt & Foggy interned against Roxxon; Elektra raids Roxxon's Tokyo ledger; a 2009 Roxxon Gulf rig collapse gives Tyrone and Tandy their Darkforce/Lightforce powers.",
                "Loki S1 & Echo: Sylvie hides inside a 2050 hurricane at 'Roxxcart' superstore in Alabama; Maya Lopez fights inside a Roxxon gas depot."
            ),
            appearanceTmdbIds = listOf(
                "movie:1726",
                "movie:10138",
                "short:76535",
                "movie:68721",
                "tv:61550:s1",
                "tv:61550:s2",
                "tv:1403:s1",
                "tv:61889:s2:e5-13",
                "tv:66190:s1",
                "tv:84958:s1",
                "tv:122226:s1"
            )
        ),
        WorldBuildingThread(
            id = "wb_damage_control_dodc",
            organizationOrMotifName = "U.S. Department of Damage Control (DODC)",
            categoryLabel = "Federal Agency • Alien & Superhuman Enforcement",
            crossStudioSpanLabel = "Spans Spider-Man Trilogy, Ms. Marvel, She-Hulk, Secret Invasion & Wonder Man",
            summary = "Originally co-founded by Tony Stark and the federal government in 2012 to clean up Chitauri wreckage—gradually morphing into an aggressive anti-enhanced surveillance agency.",
            easterEggHighlights = listOf(
                "Spider-Man: Homecoming: Anne Marie Hoag and DODC revoke Adrian Toomes's Grand Central salvage contract, creating the Vulture.",
                "Spider-Man: No Way Home: Agent P. Cleary interrogates Peter, MJ, Ned, and Aunt May, and seizes Stark EDITH drones.",
                "Ms. Marvel & She-Hulk: Agent Cleary and Sadie Deever hunt Kamala Khan with Stark sonic cannons and lock Emil Blonsky & supervillains inside the DODC Supermax.",
                "Wonder Man: Agent P. Cleary returns to monitor Simon Williams's ionic powers in Hollywood."
            ),
            appearanceTmdbIds = listOf(
                "movie:315635",
                "movie:634649",
                "tv:92782:s1",
                "tv:92783:s1",
                "tv:114472:s1",
                "tv:197189:s1"
            )
        ),
        WorldBuildingThread(
            id = "wb_hammer_industries",
            organizationOrMotifName = "Hammer Industries & Seagate Underground",
            categoryLabel = "Black-Market Weapons Manufacturer",
            crossStudioSpanLabel = "Spans Iron Man 2, All Hail the King, Luke Cage & What If...?",
            summary = "Even after Justin Hammer is locked inside Seagate Penitentiary in 2010, surplus Hammer tech floods Harlem street gangs and underground black markets.",
            easterEggHighlights = listOf(
                "Iron Man 2: Justin Hammer unveils the infamous 'Ex-Wife' bunker-buster and Vanko's hijacked Hammer Drones at Stark Expo.",
                "One-Shot: All Hail the King: Hammer complains from Seagate Prison cafeteria as Trevor Slattery steals his spotlight.",
                "Luke Cage S1: Willis Stryker (Diamondback) arms Cottonmouth's gang with Chitauri-metal 'Judas Bullets' manufactured by Hammer Industries specifically to pierce bulletproof skin."
            ),
            appearanceTmdbIds = listOf(
                "movie:10138",
                "short:253980",
                "tv:62126:s1",
                "tv:62126:s1:e7-13",
                "tv:91363:s2"
            )
        ),
        WorldBuildingThread(
            id = "wb_the_raft_supermax",
            organizationOrMotifName = "The Raft Submersible Supermax Prison",
            categoryLabel = "Sokovia Accords Black-Site Facility",
            crossStudioSpanLabel = "Spans Civil War, Jessica Jones S2–S3, Falcon & Winter Soldier & Brave New World",
            summary = "Thaddeus 'Thunderbolt' Ross's mid-Atlantic submerged fortress built to hold enhanced Sokovia Accords violators and super-powered criminals without public visibility.",
            easterEggHighlights = listOf(
                "Captain America: Civil War: Holds Sam, Wanda (in shock-collar straitjacket), Clint, and Scott until Steve Rogers breaks them out.",
                "Jessica Jones S2 & S3: Alisa Jones and later Trish Walker (Hellcat) are transferred directly to the Raft—explicitly tying Netflix street-level consequences to the Accords prison.",
                "The Falcon and the Winter Soldier: Valentina and Bucky have Baron Zemo escorted by the Dora Milaje to the Raft.",
                "Captain America: Brave New World: Houses Samuel Sterns (The Leader) and ultimately defeated Red Hulk Thaddeus Ross, visited by Sam and Betty Ross."
            ),
            appearanceTmdbIds = listOf(
                "movie:271110",
                "tv:38472:s2",
                "tv:38472:s3",
                "tv:88396:s1",
                "movie:822119"
            )
        ),
        WorldBuildingThread(
            id = "wb_madripoor_power_broker",
            organizationOrMotifName = "Madripoor, Brass Monkey & The Power Broker",
            categoryLabel = "Lawless Criminal Archipelago",
            crossStudioSpanLabel = "Spans Falcon & Winter Soldier, Wolverine Lore, X-Men '97 & Deadpool & Wolverine",
            summary = "Marvel's neon-soaked Southeast Asian pirate sovereign state divided into wealthy Hightown and cutthroat Lowtown—historic haunt of Wolverine ('Patch') and Sharon Carter.",
            easterEggHighlights = listOf(
                "The Falcon and the Winter Soldier: Sam ('Smiling Tiger'), Bucky, and Zemo visit Lowtown's Princess Bar while Sharon Carter secretly rules Hightown as the Power Broker.",
                "X-Men '97 & Wolverine Lore: Classic mutant haven where Logan operates in white-tuxedo 'Patch' disguise ( glimpsed during Deadpool's multiverse hunt in Deadpool & Wolverine)."
            ),
            appearanceTmdbIds = listOf(
                "tv:88396:s1",
                "tv:15447:s1",
                "tv:138502:s1",
                "movie:533535"
            )
        ),
        WorldBuildingThread(
            id = "wb_pym_tech_particles",
            organizationOrMotifName = "Pym Technologies & Quantum Pym Particles",
            categoryLabel = "Subatomic Science & Heist Tech",
            crossStudioSpanLabel = "Spans Ant-Man Trilogy, Endgame, Hawkeye & Deadpool & Wolverine",
            summary = "Hank Pym's fiercely guarded size-altering formula becomes the linchpin of the 2023 Time Heist, Clint Barton's trick arrows, and Cassandra Nova's giant Ant-Man skull base.",
            easterEggHighlights = listOf(
                "Ant-Man & Ant-Man and the Wasp: Darren Cross rebrands Pym Tech for Yellowjacket suits before Hank shrinks his entire San Francisco lab into a rolling carry-on.",
                "Avengers: Endgame: Powers Quantum Realm time navigation and forces Steve & Tony's 1970 Camp Lehigh detour to steal four extra vials from young Dr. Pym.",
                "Hawkeye Ep 3 & 6: Clint fires a Pym-branded trick arrow to turn a standard arrow giant on the Manhattan Bridge and shrinks a Trust-A-Bro moving van (scooped away by an owl!).",
                "Deadpool & Wolverine: Cassandra Nova's fortress in the Void is built inside the colossal helmeted skeleton of a Giant-Man variant."
            ),
            appearanceTmdbIds = listOf(
                "movie:102899",
                "movie:271110",
                "movie:363088",
                "movie:299534",
                "tv:88329:s1",
                "movie:640146",
                "movie:533535"
            )
        ),
        WorldBuildingThread(
            id = "wb_whih_ny_bulletin",
            organizationOrMotifName = "WHIH World News, NY Bulletin & DailyBugle.net",
            categoryLabel = "In-Universe Media & Journalism Network",
            crossStudioSpanLabel = "Spans Iron Man 2, Defenders Saga, WandaVision, Far From Home & Born Again",
            summary = "Recurring news tickers and investigative newsrooms that broadcast superhero fallout across every film and series.",
            easterEggHighlights = listOf(
                "WHIH World News (Christine Everhart): Anchors coverage from Iron Man 1–2 through Ant-Man (Scott Lang's VistaCorp exposé), Civil War, WandaVision, and Eternals.",
                "New York Bulletin (Ben Urich & Karen Page): Publishes 'Battle of NY' front pages on its office walls across Daredevil S1–S3, The Punisher, Defenders, and Born Again.",
                "TheDailyBugle.net (J. Jonah Jameson): J.K. Simmons crosses universes as a viral Earth-616 media host doxxing Peter Parker in Far From Home, No Way Home, and Venom: Let There Be Carnage."
            ),
            appearanceTmdbIds = listOf(
                "movie:10138",
                "tv:61889:s1",
                "movie:102899",
                "tv:61889:s3",
                "movie:429617",
                "tv:85271:s1",
                "movie:580489",
                "movie:634649",
                "tv:202555:s1"
            )
        ),
        WorldBuildingThread(
            id = "wb_stark_legacy_tech",
            organizationOrMotifName = "Stark Industries Displaced Engineers (B.A.R.F., EDITH & Arc Tech)",
            categoryLabel = "Technological Domino Effect",
            crossStudioSpanLabel = "Spans Iron Man, Civil War, Far From Home, WandaVision, Armor Wars & Ironheart",
            summary = "Tony Stark's discarded inventions repeatedly spawn new heroes and grievances across Phases 3–6.",
            easterEggHighlights = listOf(
                "B.A.R.F. Holographics: Introduced at MIT in Civil War—designed by bitter ex-Stark engineer Quentin Beck, who recruits William Ginter Riva (the Iron Man 1 'box of scraps' scientist!) to stage Mysterio illusions in Far From Home.",
                "Stark Industries Toast-Mate & Bomb: Traumatized 10-year-old Wanda & Pietro in Sokovia, inspiring WandaVision's Ep 1 commercial.",
                "MIT Grant & Riri Williams: Riri builds her Mark I–III Ironheart suits starting at Tony's alma mater MIT in Wakanda Forever and Ironheart."
            ),
            appearanceTmdbIds = listOf(
                "movie:1726",
                "movie:271110",
                "movie:315635",
                "movie:429617",
                "tv:85271:s1",
                "movie:505642",
                "tv:114461:s1"
            )
        ),
        WorldBuildingThread(
            id = "wb_knowhere_celestial_head",
            organizationOrMotifName = "Knowhere (Severed Celestial Mining Colony & Guardians HQ)",
            categoryLabel = "Cosmic Hub • Deep Space",
            crossStudioSpanLabel = "Spans Thor: The Dark World, Guardians 1–3, Infinity War & Holiday Special",
            summary = "The severed cranium of an ancient Celestial—evolving from Taneleer Tivan's lawless black-market mining colony into the rebuilt home of the new Guardians of the Galaxy.",
            easterEggHighlights = listOf(
                "Thor: The Dark World & Guardians Vol. 1: Houses the Collector's Museum (holding Cosmo the Spacedog, Howard the Duck, and the Aether).",
                "Avengers: Infinity War: Thanos burns Tivan's collection and traps the Guardians with a Reality Stone illusion.",
                "Holiday Special & Guardians Vol. 3: Purchased from the Collector by the Guardians and rebuilt with Nebula, Rocket, Kraglin, and Cosmo."
            ),
            appearanceTmdbIds = listOf(
                "movie:76338",
                "movie:118340",
                "movie:299536",
                "special:774752",
                "movie:447365"
            )
        ),
        WorldBuildingThread(
            id = "wb_watchtower_avengers_tower",
            organizationOrMotifName = "Stark Tower → Avengers Tower → Valentina's Watchtower",
            categoryLabel = "Manhattan Skyline Landmark • 200 Park Ave",
            crossStudioSpanLabel = "Spans The Avengers, Age of Ultron, Homecoming, Hawkeye & Thunderbolts*",
            summary = "Tracks the seven-year mystery of who bought Tony Stark's iconic Midtown Manhattan skyscraper after Homecoming.",
            easterEggHighlights = listOf(
                "2012–2015: Retrofitted from Stark Tower to Avengers Tower after Chitauri damage knocked off all letters except the 'A'.",
                "2016 (Spider-Man: Homecoming): Happy Hogan packs up the tower on Moving Day after Tony sells the building.",
                "2027 (Thunderbolts*): Revealed to have been purchased and renovated by CIA Director Valentina Allegra de Fontaine as the 'Watchtower'—headquarters of the New Avengers!",
                "Post-Credits Link: From the Watchtower lab, the New Avengers detect the Earth-828 Fantastic Four ship arriving."
            ),
            appearanceTmdbIds = listOf(
                "movie:24428",
                "movie:99861",
                "movie:315635",
                "tv:88329:s1",
                "movie:986056"
            )
        )
    )

    // -----------------------------------------------------------------------------------------
    // 5. MUSICAL LEITMOTIF & THEME CALLBACK NOTES
    // -----------------------------------------------------------------------------------------
    val MUSICAL_LEITMOTIFS: List<MusicalLeitmotifNote> = listOf(
        MusicalLeitmotifNote(
            tmdbId = "movie:1771",
            composer = "Alan Silvestri & Alan Menken",
            primaryMotifTitle = "Captain America March & 'Star Spangled Man'",
            callbackInsight = "Silvestri's noble brass 'Captain America March' becomes Steve's lifelong signature—quoted again in The Avengers, mischievously played when Loki morphs into Cap in Thor: The Dark World, and soaring over 'Portals' in Endgame."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:24428",
            composer = "Alan Silvestri",
            primaryMotifTitle = "The Avengers Main Theme (Rising Fifth Horn Call)",
            callbackInsight = "Debuts in full during the 360-degree Battle of New York circle shot—establishing the iconic 7-note horn fanfare quoted across Age of Ultron, Ant-Man, Captain Marvel's tribute logo, Infinity War, Endgame, and Thunderbolts*."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:100402",
            composer = "Henry Jackman",
            primaryMotifTitle = "'Taking a Stand' & The Winter Soldier Metallic Shriek",
            callbackInsight = "Contrasts Steve's earnest snare-and-horn 'Taking a Stand' motif with Bucky's tortured industrial metallic scream—which returns whenever the Winter Soldier's trigger words surface in Civil War and The Falcon and the Winter Soldier."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:118340",
            composer = "Tyler Bates (+ Awesome Mix Vol. 1)",
            primaryMotifTitle = "'Black Tears' Heroic Chorus & Meredith's 70s Pop Anchor",
            callbackInsight = "Pairs Redbone's 'Come and Get Your Love' with Tyler Bates's soaring 'Black Tears' brass theme as the four Guardians clasp hands around the Power Stone—reprised by John Murphy in Guardians Vol. 3's emotional hallway charge."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:102899",
            composer = "Christophe Beck",
            primaryMotifTitle = "7/4 Heist Bassline ('Theme from Ant-Man')",
            callbackInsight = "Written in a sneaky 7/4 time signature inspired by Lalo Schifrin's Mission: Impossible—reappearing across Civil War (Giant-Man airport reveal), Ant-Man and the Wasp, Endgame's storage-unit van scene, and Quantumania."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:284052",
            composer = "Michael Giacchino",
            primaryMotifTitle = "Master of the Mystic End Credits (Harpsichord & Sitar)",
            callbackInsight = "Giacchino's baroque harpsichord motif mirrors Stephen Strange's surgeon hands—later collided against Danny Elfman's electric-guitar Scarlet Witch cues during the literal musical-note duel in Multiverse of Madness!"
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:315635",
            composer = "Michael Giacchino",
            primaryMotifTitle = "1967 Cartoon Fanfare & MCU Spider-Man Suite",
            callbackInsight = "Opens the Marvel Studios logo with a lush orchestral arrangement of Paul Francis Webster & Bob Harris's classic 1967 animated Spider-Man theme before introducing Tom Holland's earnest coming-of-age horn theme."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:284053",
            composer = "Mark Mothersbaugh",
            primaryMotifTitle = "80s Sakaar Synthwave + Patrick Doyle 'Thor' Farewell",
            callbackInsight = "Blends Devo frontman Mark Mothersbaugh's retro synthesizers and Led Zeppelin's 'Immigrant Song' with a poignant callback to Patrick Doyle's original 2011 'Earth to Asgard' theme during Asgard's evacuation."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:284054",
            composer = "Ludwig Göransson (feat. Baaba Maal)",
            primaryMotifTitle = "Wakanda Talking-Drum Motif & Killmonger's Fula Flute",
            callbackInsight = "Oscar-winning score recorded in Senegal: pairs Senegalese sabar talking drums ('Yibambe!') for T'Challa—immediately reprised when Cap arrives in Wakanda in Infinity War—with a haunting Fula flute + 808 trap beat for Killmonger."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:299536",
            composer = "Alan Silvestri",
            primaryMotifTitle = "'Porch' (Thanos's Inevitability Strings)",
            callbackInsight = "Strips away heroic brass in the final act for a mournful, quiet cello elegy ('Porch') as Thanos sits watching the sunrise—echoed darkly at the opening of Avengers: Endgame."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:299534",
            composer = "Alan Silvestri",
            primaryMotifTitle = "'Portals' & 'It's Been a Long, Long Time'",
            callbackInsight = "Builds from a solitary trumpet as Sam whispers 'On your left' into the grandest full-orchestra statement of the Avengers theme ever recorded—before closing on Harry James's 1945 'It's Been a Long, Long Time' from The Winter Soldier."
        ),
        MusicalLeitmotifNote(
            tmdbId = "tv:85271:s1",
            composer = "Christophe Beck, Kristen Anderson-Lopez & Robert Lopez",
            primaryMotifTitle = "4-Note Tritone 'Wanda's Grief' & Scarlet Witch Motif",
            callbackInsight = "Hides a dark four-note tritone interval inside every decade's cheerful sitcom theme song (1950s–2000s), blossoming into the full gothic Scarlet Witch theme picked up by Danny Elfman in Multiverse of Madness."
        ),
        MusicalLeitmotifNote(
            tmdbId = "tv:84958:s1",
            composer = "Natalie Holt",
            primaryMotifTitle = "'TVA' Clockwork Theremin & 'Loki Green Theme'",
            callbackInsight = "Combines ticking mechanical percussion, Norwegian Hardanger fiddle, and eerie live theremin (played by Charlie Draper)—culminating in 'History Is Now' as Loki ascends the Yggdrasil throne in Season 2."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:634649",
            composer = "Michael Giacchino",
            primaryMotifTitle = "Triple Spider-Man Theme Convergence (' Arachnoverture')",
            callbackInsight = "Weaves Danny Elfman's 2002 Raimi theme (for Tobey Maguire), James Horner's 2012 Amazing Spider-Man theme (for Andrew Garfield), and Giacchino's own MCU theme together on the Statue of Liberty!"
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:453395",
            composer = "Danny Elfman",
            primaryMotifTitle = "'97 X-Men Sting & Beethoven vs. Bach Note Battle",
            callbackInsight = "Quotes Ron Wasserman's 1992 X-Men animated riff as Patrick Stewart's Professor X enters, and stages an actual sorcerous duel between Strange and Sinister Strange using Bach's Toccata & Fugue vs. Beethoven's 5th Symphony."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:505642",
            composer = "Ludwig Göransson & Rihanna",
            primaryMotifTitle = "Conch-Shell Talokan Theme vs. T'Challa Silence",
            callbackInsight = "Opens the Marvel Studios tribute in complete, reverent silence for Chadwick Boseman before colliding ancient Mayan clay flutes and conch shells (for Namor's Talokan) against Wakanda's talking drums."
        ),
        MusicalLeitmotifNote(
            tmdbId = "tv:138502:s1",
            composer = "The Newton Brothers (arr. Ron Wasserman / Haim Saban / Shuki Levy)",
            primaryMotifTitle = "1992 Electric Guitar Bell Theme + 'Happy Nation'",
            callbackInsight = "Modernizes the iconic 1992 animated guitar riff with choral grandeur—while Ace of Base's 1992 hit 'Happy Nation' haunts the Genosha gala massacre and Cable's time-travel warning."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:533535",
            composer = "Rob Simonsen (+ Madonna 'Like a Prayer' Choir)",
            primaryMotifTitle = "Choral 'Like a Prayer' Time-Ripper Sacrifice",
            callbackInsight = "Transforms Madonna's 1989 'Like a Prayer' into a full gospel-orchestral superhero anthem as Deadpool and yellow-masked Wolverine hold hands across the antimatter/matter Time Ripper leads."
        ),
        MusicalLeitmotifNote(
            tmdbId = "movie:617126",
            composer = "Michael Giacchino",
            primaryMotifTitle = "Space-Age 'Fantastic Four!' Choral Fanfare",
            callbackInsight = "Channels 1960s Apollo-era optimism with soaring brass, Mid-Century vibraphone, and an exuberant four-syllable 'Fan-tas-tic Four!' choir chant across retro-futuristic Earth-828."
        ),
        MusicalLeitmotifNote(
            tmdbId = "tv:61889:s1",
            composer = "John Paesano",
            primaryMotifTitle = "Heartbeat Piano & Weeping Cello Main Title",
            callbackInsight = "Built around a pulsing radar-sense heartbeat ostinato and mournful solo violin—reprised by The Newton Brothers ten years later in Daredevil: Born Again!"
        ),
        MusicalLeitmotifNote(
            tmdbId = "tv:1403:s1",
            composer = "Bear McCreary",
            primaryMotifTitle = "Coulson's Heroic French Horn Overture",
            callbackInsight = "Bear McCreary's five-note brass theme for Coulson's team evolves across seven seasons—warped into a menacing minor march inside the HYDRA Framework (S4) and retro-scored with 1930s–1980s synths during the S7 time jumps."
        )
    )
}
