package com.multiverse.continuity.domain.lore

data class IntercutStep(
    val stepNumber: Int,
    val tmdbId: String,
    val projectLabel: String,
    val timestampCue: String,
    val sceneNote: String
)

data class MicroChronologyGuide(
    val id: String,
    val title: String,
    val eraLabel: String,
    val summary: String,
    val steps: List<IntercutStep>
) {
    val involvedTmdbIds: List<String>
        get() = steps.map { it.tmdbId }.distinct()
}

data class SceneChronologySegment(
    val timestampRange: String,
    val inUniverseEraOrYear: String,
    val locationLabel: String,
    val sceneDescription: String,
    val isTwistSpoiler: Boolean = false
)

data class FilmSceneChronologyBreakdown(
    val tmdbId: String,
    val filmTitle: String,
    val primaryYearLabel: String,
    val overviewNote: String,
    val segments: List<SceneChronologySegment>
)

/**
 * Scene-level simultaneous timestamp intercut guides for overlapping Marvel events ("Fury's Big Week",
 * "Fall of S.H.I.E.L.D.", "The Snap Simultaneous Cut", "2012 Stark Tower Time Heist", etc.)
 * PLUS single-film Timestamped Scene-by-Scene Flashback & Time-Heist breakdowns (Series II • Wave 2).
 */
object MicroChronologyCatalog {

    fun sceneBreakdownFor(tmdbId: String): FilmSceneChronologyBreakdown? =
        SCENE_FLASHBACK_MAP.firstOrNull { it.tmdbId == tmdbId }

    fun intercutGuidesInvolving(tmdbId: String): List<MicroChronologyGuide> =
        GUIDES.filter { tmdbId in it.involvedTmdbIds }

    val SCENE_FLASHBACK_MAP: List<FilmSceneChronologyBreakdown> = listOf(
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:1771",
            filmTitle = "Captain America: The First Avenger",
            primaryYearLabel = "1942–1945 (with 2011 Framing)",
            overviewNote = "Modern Arctic recovery bookends Steve Rogers's WWII origin, with the 2011 Times Square wakeup bridging directly into The Avengers.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:03:25",
                    inUniverseEraOrYear = "2011 AD",
                    locationLabel = "Arctic Circle",
                    sceneDescription = "S.H.I.E.L.D. salvage team uncovers the frozen Valkyrie bomber wing and Cap's vibranium shield in the ice."
                ),
                SceneChronologySegment(
                    timestampRange = "0:03:26 – 1:51:40",
                    inUniverseEraOrYear = "March 1942 – Feb 1945",
                    locationLabel = "Tønsberg • Brooklyn • European Theater",
                    sceneDescription = "Johann Schmidt steals the Tesseract in Norway; Steve Rogers undergoes Project Rebirth, leads the Howling Commandos, and ditches the Valkyrie in the Arctic."
                ),
                SceneChronologySegment(
                    timestampRange = "1:51:41 – 1:55:35",
                    inUniverseEraOrYear = "May 2011 AD",
                    locationLabel = "Times Square, NYC",
                    sceneDescription = "Steve awakens in a staged 1940s S.H.I.E.L.D. hospital room, sprints into modern Times Square, and learns from Nick Fury he was asleep for nearly 70 years.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:76338",
            filmTitle = "Thor: The Dark World",
            primaryYearLabel = "2988 BC Prologue → Nov 2013",
            overviewNote = "Opens five millennia earlier during the First Convergence war between Bor's Asgardians and Malekith's Dark Elves.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:03:48",
                    inUniverseEraOrYear = "2988 BC",
                    locationLabel = "Svartalfheim",
                    sceneDescription = "Odin's father King Bor defeats Malekith during the Convergence and seals the Aether (Reality Stone) deep underground."
                ),
                SceneChronologySegment(
                    timestampRange = "0:03:49 – 0:06:15",
                    inUniverseEraOrYear = "May 2012 AD",
                    locationLabel = "Asgard Throne Room",
                    sceneDescription = "Immediately post-Avengers, shackled Loki stands trial before Odin and Frigga and is sentenced to the Asgardian dungeons."
                ),
                SceneChronologySegment(
                    timestampRange = "0:06:16 – 1:47:50",
                    inUniverseEraOrYear = "November 2013 AD",
                    locationLabel = "Asgard • London • Svartalfheim",
                    sceneDescription = "Jane Foster absorbs the Aether via a Greenwich Convergence portal; Thor and Loki ally against Malekith across the Nine Realms."
                ),
                SceneChronologySegment(
                    timestampRange = "1:48:35 – 1:50:15",
                    inUniverseEraOrYear = "November 2013 AD (Mid-Credits)",
                    locationLabel = "Knowhere Museum",
                    sceneDescription = "Sif and Volstagg entrust the Aether to Taneleer Tivan (The Collector) because the Tesseract is already on Asgard.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:118340",
            filmTitle = "Guardians of the Galaxy",
            primaryYearLabel = "1988 Prologue → 2014",
            overviewNote = "Peter Quill's 1988 abduction anchors his Walkman Awesome Mix Vol. 1 before jumping 26 years forward to Morag.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:04:10",
                    inUniverseEraOrYear = "1988 AD",
                    locationLabel = "St. Charles, Missouri",
                    sceneDescription = "Eight-year-old Peter Quill loses his mother Meredith to brain cancer placed by Ego and is abducted by Yondu's Ravager ship."
                ),
                SceneChronologySegment(
                    timestampRange = "0:04:11 – 1:56:40",
                    inUniverseEraOrYear = "2014 AD",
                    locationLabel = "Morag • Xandar • Knowhere",
                    sceneDescription = "Adult Star-Lord retrieves the Orb (Power Stone) on Morag, forms the Guardians with Gamora, Rocket, Groot, and Drax, and defeats Ronan over Xandar."
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:283995",
            filmTitle = "Guardians of the Galaxy Vol. 2",
            primaryYearLabel = "1980 Prologue → Autumn 2014",
            overviewNote = "Set just months after Vol. 1 (2014, despite its 2017 release), opening in 1980 Missouri.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:02:55",
                    inUniverseEraOrYear = "1980 AD",
                    locationLabel = "Missouri Woods",
                    sceneDescription = "Ego courts Meredith Quill and plants a Celestial expansion seedling beneath Dairy Queen."
                ),
                SceneChronologySegment(
                    timestampRange = "0:02:56 – 2:08:15",
                    inUniverseEraOrYear = "October 2014 AD",
                    locationLabel = "Sovereign • Berhert • Ego's Planet",
                    sceneDescription = "Only months after Xandar (Baby Groot era), the Guardians flee Ayesha's Sovereign fleet and uncover Ego's millennia-old Celestial plot."
                ),
                SceneChronologySegment(
                    timestampRange = "2:11:40 – 2:12:30",
                    inUniverseEraOrYear = "2018 AD (Adolescent Groot Stinger)",
                    locationLabel = "Quadrant Cabin",
                    sceneDescription = "Four years later, Peter scolds teenage gamer Groot—bridging directly into the Guardians' appearance in Infinity War.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:271110",
            filmTitle = "Captain America: Civil War",
            primaryYearLabel = "Dec 1991 Flashback → June 2016",
            overviewNote = "The December 16, 1991 HYDRA mission flashback forms the emotional fault line that fractures Tony Stark and Steve Rogers in 2016.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:03:05",
                    inUniverseEraOrYear = "December 16, 1991",
                    locationLabel = "Siberian HYDRA Bunker & Long Island",
                    sceneDescription = "Vasily Karpov awakens the brainwashed Winter Soldier to intercept a shipment of five super-soldier serum pouches."
                ),
                SceneChronologySegment(
                    timestampRange = "0:03:06 – 1:58:15",
                    inUniverseEraOrYear = "May – June 2016",
                    locationLabel = "Lagos • Vienna • Leipzig Airport",
                    sceneDescription = "Lagos collateral damage triggers the Sokovia Accords, T'Chaka's assassination by Zemo, and the Avengers airport clash."
                ),
                SceneChronologySegment(
                    timestampRange = "1:58:16 – 2:02:10",
                    inUniverseEraOrYear = "December 16, 1991 (Surveillance Footage)",
                    locationLabel = "Long Island Road (Shown in Siberia)",
                    sceneDescription = "Zemo plays the 1991 road camera tape proving the Winter Soldier assassinated Howard and Maria Stark—igniting Tony vs. Steve and Bucky.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:497698",
            filmTitle = "Black Widow",
            primaryYearLabel = "1995 Prologue → June 2016 → 2023 Epilogue",
            overviewNote = "Spans three distinct MCU eras: 1995 undercover Ohio childhood, the 2016 Civil War fugitive window, and Yelena's post-Endgame graveside epilogue.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:13:25",
                    inUniverseEraOrYear = "1995 AD",
                    locationLabel = "Ohio & Cuba",
                    sceneDescription = "Young Natasha and Yelena escape S.H.I.E.L.D. pursuit with Alexei Shostakov (Red Guardian) and Melina Vostokoff before Dreykov takes the girls to the Red Room."
                ),
                SceneChronologySegment(
                    timestampRange = "0:13:26 – 2:03:15",
                    inUniverseEraOrYear = "June 2016 AD",
                    locationLabel = "Norway • Budapest • Red Room Sky Fortress",
                    sceneDescription = "Immediately after the Leipzig Airport battle in Civil War (and before freeing Cap's team from the Raft), Natasha reunites with Yelena to destroy Dreykov's airborne Red Room."
                ),
                SceneChronologySegment(
                    timestampRange = "2:03:16 – 2:04:40",
                    inUniverseEraOrYear = "July 2016 AD",
                    locationLabel = "Countryside Rendezvous",
                    sceneDescription = "Two weeks later, blonde-dyed Natasha acquires a Quinjet from Rick Mason to break Sam, Wanda, Clint, and Scott out of the Raft."
                ),
                SceneChronologySegment(
                    timestampRange = "2:11:30 – 2:13:45",
                    inUniverseEraOrYear = "Late 2023 AD (Post-Credits)",
                    locationLabel = "Ohio Gravesite",
                    sceneDescription = "After Natasha's Vormir sacrifice in Endgame, Valentina Allegra de Fontaine hires grieving Yelena Belova to hunt Clint Barton (setting up Hawkeye).",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:284054",
            filmTitle = "Black Panther",
            primaryYearLabel = "Ancient Vibranium → 1992 Oakland → June 2016",
            overviewNote = "Links Wakanda's meteoric birth and King T'Chaka's 1992 Oakland tragedy to T'Challa's coronation one week after Civil War.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:01:45",
                    inUniverseEraOrYear = "2,500,000 BC",
                    locationLabel = "East Africa (Wakanda)",
                    sceneDescription = "A vibranium meteorite strikes Africa; Bast guides the first Black Panther Shaman Warrior to the Heart-Shaped Herb."
                ),
                SceneChronologySegment(
                    timestampRange = "0:01:46 – 0:06:15",
                    inUniverseEraOrYear = "1992 AD",
                    locationLabel = "Oakland, California",
                    sceneDescription = "King T'Chaka confronts his undercover brother Prince N'Jobu and Zuri over Ulysses Klaue's vibranium theft, abandoning young Erik Stevens (Killmonger)."
                ),
                SceneChronologySegment(
                    timestampRange = "0:06:16 – 2:06:20",
                    inUniverseEraOrYear = "June 2016 AD",
                    locationLabel = "Birnin Zana • Busan • UN Vienna",
                    sceneDescription = "One week after T'Chaka's death in Civil War, T'Challa assumes the throne, faces Killmonger's ritual challenge, and opens Wakanda's outreach centers."
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:363088",
            filmTitle = "Ant-Man and the Wasp",
            primaryYearLabel = "1987 Missile Jump → May 2018 (Snap Sync)",
            overviewNote = "Bridges Janet van Dyne's 1987 subatomic disappearance with the exact second of Thanos's Snap in May 2018.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:03:35",
                    inUniverseEraOrYear = "1987 AD",
                    locationLabel = "North Atlantic Sky",
                    sceneDescription = "Hank Pym and Janet van Dyne intercept a Soviet ICBM; Janet disables her regulator and shrinks subatomic into the Quantum Realm."
                ),
                SceneChronologySegment(
                    timestampRange = "0:03:36 – 1:48:30",
                    inUniverseEraOrYear = "April – May 2018 AD",
                    locationLabel = "San Francisco",
                    sceneDescription = "As Scott Lang nears the end of his post-Civil War house arrest, Hank and Hope open a Quantum Tunnel to rescue Janet while evading Ghost and Sonny Burch."
                ),
                SceneChronologySegment(
                    timestampRange = "1:49:45 – 1:51:35",
                    inUniverseEraOrYear = "May 2018 AD (Exact Second of The Snap)",
                    locationLabel = "San Francisco Rooftop & Quantum Realm",
                    sceneDescription = "While Scott harvests Quantum healing particles for Ghost, Thanos snaps in Wakanda—dusting Hank, Janet, and Hope and stranding Scott for five years.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:299537",
            filmTitle = "Captain Marvel",
            primaryYearLabel = "1989 Pegasus Crash → June 1995 → May 2018",
            overviewNote = "Unlocks Carol Danvers's suppressed 1989 Project PEGASUS memories during her 1995 Earth mission with two-eyed Nick Fury.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 1:06:10",
                    inUniverseEraOrYear = "June 1995 AD",
                    locationLabel = "Hala • Torfa • Los Angeles",
                    sceneDescription = "Starforce warrior 'Vers' crash-lands in a 1995 Blockbuster Video and teams up with S.H.I.E.L.D. agent Nick Fury and rookie Phil Coulson."
                ),
                SceneChronologySegment(
                    timestampRange = "1:06:11 – 1:14:20",
                    inUniverseEraOrYear = "1989 AD (Black Box Reconstruction)",
                    locationLabel = "Project PEGASUS & Mojave Desert",
                    sceneDescription = "Carol and Maria Rambeau unlock the black-box recording revealing Dr. Wendy Lawson (Mar-Vell) was assassinated by Yon-Rogg and Carol absorbed the Tesseract Light-Speed Engine blast.",
                    isTwistSpoiler = true
                ),
                SceneChronologySegment(
                    timestampRange = "1:14:21 – 1:54:50",
                    inUniverseEraOrYear = "June 1995 AD",
                    locationLabel = "Louisiana • Mar-Vell's Cloaked Lab",
                    sceneDescription = "Carol breaks the Supreme Intelligence inhibitor, helps Talos's Skrull refugees, Goose scratches Fury's left eye, and Fury drafts the 'Avengers Initiative' from Carol's callsign."
                ),
                SceneChronologySegment(
                    timestampRange = "1:56:10 – 1:57:30",
                    inUniverseEraOrYear = "May 2018 AD (Mid-Credits)",
                    locationLabel = "Avengers Compound, Upstate NY",
                    sceneDescription = "Post-Snap Steve, Natasha, Bruce, and Rhodey watch Fury's modified pager stop blinking as Carol Danvers appears behind them: 'Where's Fury?'",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:299534",
            filmTitle = "Avengers: Endgame",
            primaryYearLabel = "2018 → 2023 → 1970/2012/2013/2014 Time Heist → 1949",
            overviewNote = "The ultimate MCU temporal nexus—visiting six distinct eras across branched timelines via Tony Stark's Quantum GPS.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:22:35",
                    inUniverseEraOrYear = "May – June 2018 AD",
                    locationLabel = "Barton Homestead • Benatar • Titan II",
                    sceneDescription = "Clint's family vanishes during the Snap; Carol rescues Tony and Nebula 22 days later; the Avengers ambush Thanos on The Garden after he destroyed the Stones."
                ),
                SceneChronologySegment(
                    timestampRange = "0:22:36 – 1:07:45",
                    inUniverseEraOrYear = "October 2023 AD",
                    locationLabel = "San Francisco • New Asgard • Tokyo • Avengers Compound",
                    sceneDescription = "Five years later, a rat frees Scott Lang from the Quantum Realm; Tony solves inverted Möbius eigenvalues and the Avengers assemble the Time Heist teams."
                ),
                SceneChronologySegment(
                    timestampRange = "1:07:46 – 1:26:05",
                    inUniverseEraOrYear = "May 4, 2012 (Branched NYC)",
                    locationLabel = "Stark Tower & Bleecker St. Sanctum",
                    sceneDescription = "Bruce convinces the Ancient One to lend the Time Stone; Steve fights 2012 Cap for Loki's Scepter; 2012 Loki steals the Tesseract (spawning Loki S1)."
                ),
                SceneChronologySegment(
                    timestampRange = "1:26:06 – 1:35:10",
                    inUniverseEraOrYear = "November 2013 & 2014 (Asgard & Morag)",
                    locationLabel = "Asgard Palace & Temple Vault on Morag",
                    sceneDescription = "Thor speaks with Frigga on the day of her death while Rocket extracts the Aether; Rhodey and Nebula knock out 2014 Star-Lord for the Orb, but 2014 Thanos intercepts Nebula's memory network."
                ),
                SceneChronologySegment(
                    timestampRange = "1:35:11 – 1:47:15",
                    inUniverseEraOrYear = "April 7, 1970 (Branched Camp Lehigh)",
                    locationLabel = "Camp Lehigh S.H.I.E.L.D. Base, New Jersey",
                    sceneDescription = "Tony and Steve jump further back to 1970: Steve takes Pym Particles from young Hank Pym while seeing Peggy Carter through glass, and Tony embraces his father Howard Stark while taking the Tesseract."
                ),
                SceneChronologySegment(
                    timestampRange = "1:47:16 – 1:55:20",
                    inUniverseEraOrYear = "2014 AD (Branched Vormir)",
                    locationLabel = "Vormir Cliffs",
                    sceneDescription = "Natasha Romanoff and Clint Barton fight to sacrifice themselves so the other lives; Natasha falls so Clint wakes with the Soul Stone.",
                    isTwistSpoiler = true
                ),
                SceneChronologySegment(
                    timestampRange = "1:55:21 – 2:51:40",
                    inUniverseEraOrYear = "October 2023 AD",
                    locationLabel = "Destroyed Avengers Compound",
                    sceneDescription = "Smart Hulk snaps everyone back; 2014 Thanos bombards the Compound; portals open across the cosmos and Tony Stark snaps Thanos's army ('I am Iron Man').",
                    isTwistSpoiler = true
                ),
                SceneChronologySegment(
                    timestampRange = "2:51:41 – 2:56:10",
                    inUniverseEraOrYear = "1949 Branched Life → Oct 2023 Bench",
                    locationLabel = "Lakeside & Washington, D.C. Home",
                    sceneDescription = "Steve returns all six Stones and Mjolnir to their exact timestamps, stays in the late 1940s to live out his life and dance with Peggy Carter, and passes the shield to Sam Wilson as an old man.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:566525",
            filmTitle = "Shang-Chi and the Legend of the Ten Rings",
            primaryYearLabel = "~1000 AD Ancient Prologue → 1996 Ta Lo → April 2024",
            overviewNote = "Traces Xu Wenwu's thousand-year conquest with the Ten Rings down to Shang-Chi's Qingming Festival journey in Spring 2024.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:07:20",
                    inUniverseEraOrYear = "~1000 AD – 1996 AD",
                    locationLabel = "Ancient China & Bamboo Forest of Ta Lo",
                    sceneDescription = "Xu Wenwu discovers the mystical Ten Rings and builds a centuries-spanning empire before meeting Ying Li at the entrance to Ta Lo in 1996."
                ),
                SceneChronologySegment(
                    timestampRange = "0:07:21 – 2:03:50",
                    inUniverseEraOrYear = "March – April 2024 AD (with 2006–2014 Flashbacks)",
                    locationLabel = "San Francisco • Macau • Ta Lo",
                    sceneDescription = "Post-Blip Shaun (Shang-Chi) and Katy travel to Xialing's Golden Daggers club in Macau, rescue Trevor Slattery, and defend Ta Lo from the Dweller-in-Darkness."
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:524434",
            filmTitle = "Eternals",
            primaryYearLabel = "5000 BC Mesopotamia → 1521 Tenochtitlan → Autumn 2024",
            overviewNote = "Covers 7,000 years of hidden Earth-616 history across five ancient flashbacks interleaved with the post-Blip Emergence crisis.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:02:10 – 0:08:40",
                    inUniverseEraOrYear = "5000 BC",
                    locationLabel = "Mesopotamia",
                    sceneDescription = "The Domo arrives on Earth from Olympia/World Forge; the ten Eternals save early humans from Deviants along the Euphrates cliffs."
                ),
                SceneChronologySegment(
                    timestampRange = "0:32:15 – 0:38:45",
                    inUniverseEraOrYear = "575 BC",
                    locationLabel = "Babylon (Ishtar Gate)",
                    sceneDescription = "The Eternals defend Babylon, inspire Gilgamesh and Athena legends, and Sersi and Ikaris fall in love over centuries."
                ),
                SceneChronologySegment(
                    timestampRange = "0:51:10 – 0:53:45",
                    inUniverseEraOrYear = "400 AD",
                    locationLabel = "Gupta Empire, India",
                    sceneDescription = "Ikaris and Sersi marry in Pataliputra during humanity's classical golden age."
                ),
                SceneChronologySegment(
                    timestampRange = "1:04:20 – 1:11:30",
                    inUniverseEraOrYear = "1521 AD",
                    locationLabel = "Tenochtitlan (Aztec Empire)",
                    sceneDescription = "As Spanish conquistadors burn Tenochtitlan while clearing the final Deviants, Druig breaks ranks with Ajak over non-interference and fractures the team."
                ),
                SceneChronologySegment(
                    timestampRange = "1:28:15 – 1:31:05",
                    inUniverseEraOrYear = "August 6, 1945",
                    locationLabel = "Hiroshima, Japan",
                    sceneDescription = "Phastos weeps in the atomic ruins, vowing never again to accelerate human technological warfare."
                ),
                SceneChronologySegment(
                    timestampRange = "0:08:41 – 2:26:50 (Present-Day Spine)",
                    inUniverseEraOrYear = "Autumn 2024 AD",
                    locationLabel = "London • South Dakota • Mumbai • Indian Ocean",
                    sceneDescription = "Hulk's 2023 Blip snap restores 4 billion people, triggering the Celestial Tiamut's Emergence; the reunited Eternals form the Uni-Mind to marbleize Tiamut (creating Celestial Island in Brave New World).",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:533535",
            filmTitle = "Deadpool & Wolverine",
            primaryYearLabel = "2018 Earth-616 Interview → 2024 Earth-10005 → TVA & The Void",
            overviewNote = "Jumps between Wade's Cable time-watch hop to 2018 Earth-616, post-Logan Earth-10005 anchor decay, and the timeless Void.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:11:15",
                    inUniverseEraOrYear = "Post-2029 Decay Site (Earth-10005)",
                    locationLabel = "North Dakota Woods",
                    sceneDescription = "Wade Wilson exhumes Logan's adamantium skeleton from the finale site of Logan (2029) and battles TVA Minutemen."
                ),
                SceneChronologySegment(
                    timestampRange = "0:11:16 – 0:16:10",
                    inUniverseEraOrYear = "March 14, 2018 (Earth-616 Sacred Timeline)",
                    locationLabel = "Avengers Facility • Happy Hogan's Office",
                    sceneDescription = "Six years earlier, Wade uses Cable's repaired time-slide device from Deadpool 2 to interview with Happy Hogan to join the Earth-616 Avengers right before Infinity War."
                ),
                SceneChronologySegment(
                    timestampRange = "0:16:11 – 1:58:45",
                    inUniverseEraOrYear = "2024 Earth-10005 ↔ Outside Time (TVA & The Void)",
                    locationLabel = "TVA Paradox Outpost & Cassandra Nova's Void",
                    sceneDescription = "Mr. Paradox warns Earth-10005 is dying without its Anchor Being; Wade recruits a disgraced Wolverine variant, allies with Void Resistance heroes, and destroys the Time Ripper.",
                    isTwistSpoiler = true
                )
            )
        ),
        FilmSceneChronologyBreakdown(
            tmdbId = "movie:617126",
            filmTitle = "The Fantastic Four: First Steps",
            primaryYearLabel = "1960 Cosmic Flight → 1964 Galactus Crisis → 1968 Doom Stinger",
            overviewNote = "Chronicles four years of retro-futuristic Earth-828 history before Victor von Doom's Baxter Building arrival sets up their Earth-616 jump.",
            segments = listOf(
                SceneChronologySegment(
                    timestampRange = "0:00:00 – 0:12:40",
                    inUniverseEraOrYear = "1960 – 1964 (Earth-828)",
                    locationLabel = "Manhattan • Baxter Building • Excelsior Launchpad",
                    sceneDescription = "Archival broadcast recaps Reed, Sue, Johnny, and Ben's cosmic-ray origin and four years safeguarding retro-futuristic Earth-828 alongside H.E.R.B.I.E."
                ),
                SceneChronologySegment(
                    timestampRange = "0:12:41 – 1:48:20",
                    inUniverseEraOrYear = "1964 (Earth-828)",
                    locationLabel = "Deep Space • Neutron Star • Times Square",
                    sceneDescription = "Shalla-Bal (Silver Surfer) heralds Galactus's judgment; Sue gives birth to Franklin Richards during hyperspace flight and the Four defend Earth-828."
                ),
                SceneChronologySegment(
                    timestampRange = "1:50:10 – 1:52:05",
                    inUniverseEraOrYear = "1968 (Earth-828 • 4 Years Later Mid-Credits)",
                    locationLabel = "Baxter Building Living Room",
                    sceneDescription = "Four years later, Sue Storm returns with a book and discovers a green-cloaked Victor von Doom holding his steel mask beside four-year-old Franklin Richards.",
                    isTwistSpoiler = true
                )
            )
        )
    )

    val GUIDES: List<MicroChronologyGuide> = listOf(
        MicroChronologyGuide(
            id = "furys_big_week",
            title = "Fury's Big Week (Simultaneous 7-Day Phase 1 Cut)",
            eraLabel = "May 2011 • Earth-616",
            summary = "Nick Fury, Natasha Romanoff, and Phil Coulson juggle Tony Stark's palladium poisoning, Mjolnir's crater in New Mexico, and Emil Blonsky's rampage in Harlem all within a single 7-day span.",
            steps = listOf(
                IntercutStep(
                    1,
                    "movie:10138",
                    "Iron Man 2",
                    "0:00:00 – 1:11:35",
                    "Senate hearing, Monaco Grand Prix attack by Whiplash, Tony's birthday fight with Rhodey, and Coulson reassigned to New Mexico."
                ),
                IntercutStep(
                    2,
                    "short:76535",
                    "One-Shot: A Funny Thing Happened on the Way to Thor's Hammer",
                    "0:00:00 – 0:04:04",
                    "Coulson stops a gas-station robbery en route from Malibu to Puente Antiguo, New Mexico."
                ),
                IntercutStep(
                    3,
                    "movie:10195",
                    "Thor",
                    "0:00:00 – 1:09:15",
                    "Thor's banishment, Mjolnir landing in New Mexico, S.H.I.E.L.D. perimeter camp, and Thor's failed attempt to lift Mjolnir."
                ),
                IntercutStep(
                    4,
                    "movie:10138",
                    "Iron Man 2",
                    "1:11:36 – 1:57:10",
                    "Tony synthesizes the new element, defeats Hammer Drones & Vanko at Stark Expo; TV monitors in Fury's safehouse show Culver University news from Hulk."
                ),
                IntercutStep(
                    5,
                    "movie:10195",
                    "Thor",
                    "1:09:16 – 1:54:50",
                    "Destroyer attacks Puente Antiguo, Thor regains his worthiness, shatters the Bifrost, and Erik Selvig meets Fury beneath S.H.I.E.L.D. HQ."
                ),
                IntercutStep(
                    6,
                    "movie:1724",
                    "The Incredible Hulk",
                    "0:58:20 – 1:52:20",
                    "Culver University assault through Abomination's defeat in Harlem."
                ),
                IntercutStep(
                    7,
                    "short:76122",
                    "One-Shot: The Consultant",
                    "0:00:00 – 0:03:56",
                    "Coulson and Sitwell send Tony Stark to sabotage General Ross's request to put Blonsky on the Avengers Initiative."
                )
            )
        ),
        MicroChronologyGuide(
            id = "fall_of_shield_2014",
            title = "The Fall of S.H.I.E.L.D. & Project Insight Uprising",
            eraLabel = "Spring 2014 • Triskelion & The Hub",
            summary = "Jasper Sitwell's transfer order in Agents of S.H.I.E.L.D. S1 Ep 16 leads straight into the opening ship raid of The Winter Soldier and HYDRA's activation signal in Ep 17.",
            steps = listOf(
                IntercutStep(
                    1,
                    "tv:1403:s1:e8-16",
                    "Agents of S.H.I.E.L.D. (S1 • Ep 16 'End of the Beginning')",
                    "Ep 16 • 0:00 – 0:42",
                    "Agent Sitwell is summoned off the Bus to board the Lemurian Star; May's encrypted line to Fury goes dark."
                ),
                IntercutStep(
                    2,
                    "movie:100402",
                    "Captain America: The Winter Soldier",
                    "0:00:00 – 2:08:00",
                    "Steve & Natasha rescue Sitwell on the Lemurian Star, Fury is ambushed, HYDRA is exposed inside S.H.I.E.L.D., and the three Project Insight Helicarriers crash into the Potomac."
                ),
                IntercutStep(
                    3,
                    "tv:1403:s1:e17-22",
                    "Agents of S.H.I.E.L.D. (S1 • Ep 17 'Turn, Turn, Turn')",
                    "Ep 17 • 0:00 – 0:43",
                    "HYDRA's 'Out of the Shadows' signal broadcasts live across the Hub simultaneously with Steve Rogers's Triskelion announcement, exposing Garrett and Ward."
                )
            )
        ),
        MicroChronologyGuide(
            id = "the_snap_simultaneous",
            title = "The Snap: Wakanda, Quantum Rooftop & Chicago Sync",
            eraLabel = "May 2018 • Global Decimation",
            summary = "Three separate projects converge on the exact afternoon Ebony Maw attacks New York and Thanos snaps half of all life across the universe.",
            steps = listOf(
                IntercutStep(
                    1,
                    "movie:299536",
                    "Avengers: Infinity War",
                    "0:00:00 – 0:42:10",
                    "Asgardian refugee distress call, Hulk crashes into the Sanctum Sanctorum, and Ebony Maw's Q-Ship hovers over Greenwich Village."
                ),
                IntercutStep(
                    2,
                    "tv:1403:s5:e19-22",
                    "Agents of S.H.I.E.L.D. (S5 • Ep 19–22)",
                    "Ep 19 – Ep 22 Finale",
                    "Confederacy warns Talbot of Thanos's assault on Earth; news footage shows NYC devastation while Quake defeats Graviton in Chicago hours before the Snap."
                ),
                IntercutStep(
                    3,
                    "movie:363088",
                    "Ant-Man and the Wasp",
                    "0:00:00 – 1:48:30 (Stop before Mid-Credits)",
                    "Scott, Hope, and Hank rescue Janet van Dyne from the Quantum Realm while Avengers are off-grid."
                ),
                IntercutStep(
                    4,
                    "movie:299536",
                    "Avengers: Infinity War",
                    "0:42:11 – 2:16:05",
                    "Titan and Wakanda battles culminate in Thanos snapping the Infinity Gauntlet."
                ),
                IntercutStep(
                    5,
                    "movie:363088",
                    "Ant-Man and the Wasp (Mid-Credits Stinger)",
                    "1:49:45 – 1:51:35",
                    "At the exact second of Thanos's Snap in Wakanda, Hank, Janet, and Hope turn to dust on the San Francisco rooftop, stranding Scott inside the Quantum Realm until 2023."
                )
            )
        ),
        MicroChronologyGuide(
            id = "stark_tower_2012_heist",
            title = "2012 Stark Tower Lobby: Avengers ↔ Endgame ↔ Loki S1",
            eraLabel = "May 4, 2012 (Sacred & Branched)",
            summary = "Watch Loki's arrest in The Avengers seamlessly collide with the 2023 Time Heist and Loki's Tesseract escape into the Gobi Desert.",
            steps = listOf(
                IntercutStep(
                    1,
                    "movie:24428",
                    "The Avengers (2012)",
                    "1:58:00 – 2:09:40",
                    "Hulk smashes Loki in Stark Tower penthouse ('Puny god') and the original six Avengers apprehend him."
                ),
                IntercutStep(
                    2,
                    "movie:299534",
                    "Avengers: Endgame",
                    "1:16:20 – 1:25:45",
                    "2023 Tony, Scott, Steve, and Bruce infiltrate Stark Tower; Hulk takes the stairs, 2012 Tony suffers cardiac arrest, and the Tesseract slides to Loki's feet."
                ),
                IntercutStep(
                    3,
                    "tv:84958:s1",
                    "Loki (Season 1 • Ep 1 'Glorious Purpose')",
                    "Ep 1 • 0:00:45 – 0:05:10",
                    "2012 Variant Loki teleports into Mongolia and is immediately arrested by Hunter B-15 and the TVA."
                )
            )
        ),
        MicroChronologyGuide(
            id = "nyc_christmas_2024",
            title = "NYC Christmas 2024: No Way Home ↔ Hawkeye Overlap",
            eraLabel = "December 2024 • Manhattan",
            summary = "Peter Parker's memory-wipe spell and final winter swing overlap Clint Barton and Kate Bishop's six-day Christmas run against the Tracksuit Mafia and Kingpin.",
            steps = listOf(
                IntercutStep(
                    1,
                    "movie:634649",
                    "Spider-Man: No Way Home",
                    "0:00:00 – 2:12:50",
                    "November 2024 battle on the copper-shielded Statue of Liberty and Strange's forgetting spell."
                ),
                IntercutStep(
                    2,
                    "tv:88329:s1",
                    "Hawkeye (Ep 1–5)",
                    "Dec 19 – Dec 23, 2024",
                    "Yelena Belova tells Kate Bishop she wants to visit the 'new and improved Statue of Liberty' while Maya Lopez & Wilson Fisk step out of the shadows."
                ),
                IntercutStep(
                    3,
                    "movie:634649",
                    "Spider-Man: No Way Home (Final Swing)",
                    "2:12:51 – 2:16:30",
                    "Weeks later in December snow, Peter moves into his new apartment and swings past the lit Rockefeller Center Christmas tree."
                ),
                IntercutStep(
                    4,
                    "tv:88329:s1",
                    "Hawkeye (Ep 6 'So This Is Christmas?')",
                    "Dec 24, 2024 • Rockefeller Tree",
                    "Clint and Kate's Christmas Eve battle brings down the Rockefeller Center Christmas tree Peter just swung over."
                )
            )
        ),
        MicroChronologyGuide(
            id = "excelsior_incursion_handoff",
            title = "The Excelsior Arrival: First Steps ↔ Thunderbolts* ↔ Doomsday",
            eraLabel = "1964 Earth-828 -> 2027–2028 Earth-616",
            summary = "Doctor Doom's Baxter Building appearance in Earth-828 leads directly to the Fantastic Four's interdimensional ship entering Earth-616 airspace in Thunderbolts*.",
            steps = listOf(
                IntercutStep(
                    1,
                    "movie:617126",
                    "The Fantastic Four: First Steps",
                    "Full Film + Mid-Credits",
                    "Reed, Sue, Johnny, and Ben defend Earth-828 from Galactus; four years later, Sue finds Victor von Doom kneeling beside young Franklin Richards."
                ),
                IntercutStep(
                    2,
                    "movie:986056",
                    "Thunderbolts* (Post-Credits Scene)",
                    "2:03:10 – 2:05:30",
                    "Fourteen months after the Void incident in NYC, the New Avengers' Watchtower satellite detects the Fantastic Four's four-finned ship tearing into Earth-616 orbit."
                ),
                IntercutStep(
                    3,
                    "movie:1003596",
                    "Avengers: Doomsday",
                    "Opening Act",
                    "Earth-616's Avengers, New Avengers, Wakandans, Earth-828 Fantastic Four, and Earth-10005 X-Men confront Doom's multiverse incursion crisis."
                )
            )
        )
    )
}
