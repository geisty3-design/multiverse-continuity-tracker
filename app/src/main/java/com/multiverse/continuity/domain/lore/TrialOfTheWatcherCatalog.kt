package com.multiverse.continuity.domain.lore

enum class QuizFocusCategory(val label: String) {
    ALL("All Unlocked"),
    UNMASTERED("Unmastered"),
    MCU_DISNEY_PLUS("MCU & Disney+"),
    AGENTS_DEFENDERS("Agents & Defenders"),
    MUTANTS_SPIDER_VERSE("Mutants & Spider-Verse")
}

data class WatcherQuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val requiredWatchedTmdbIds: List<String>,
    val eraOrSourceBadge: String,
    val isAiGenerated: Boolean = false,
    val categoryTag: QuizFocusCategory = QuizFocusCategory.MCU_DISNEY_PLUS
)

/**
 * Wave 7 #6: Spoiler-Safe Continuity Quiz ("Trial of The Watcher" 2.0 — 52 Curated Questions):
 * Every continuity question declares [requiredWatchedTmdbIds] so unwatched twists, deaths,
 * crossovers, and post-credits stingers are strictly excluded until ALL required blocks are
 * marked watched in Room.
 */
object TrialOfTheWatcherCatalog {

    val QUESTIONS: List<WatcherQuizQuestion> = listOf(
        // ==================== SPOILER-FREE MULTIVERSE WARM-UPS (4) ====================
        WatcherQuizQuestion(
            id = "warmup_616",
            question = "Which Earth designation identifies the primary Sacred Timeline MCU continuity?",
            options = listOf("Earth-616", "Earth-10005", "Earth-96283", "Earth-120703"),
            correctIndex = 0,
            explanation = "The main Marvel Cinematic Universe reality is designated Earth-616 by both the TVA and Earth-838's Christine Palmer.",
            requiredWatchedTmdbIds = emptyList(),
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free"
        ),
        WatcherQuizQuestion(
            id = "warmup_10005",
            question = "Which legacy Marvel film franchise inhabits Earth-10005?",
            options = listOf(
                "Sam Raimi's Spider-Man Trilogy",
                "20th Century Fox's X-Men & Deadpool Universe",
                "Marc Webb's Amazing Spider-Man Duology",
                "1990s X-Men: The Animated Series"
            ),
            correctIndex = 1,
            explanation = "Earth-10005 is the designated reality of the Fox X-Men, Logan, and Deadpool films.",
            requiredWatchedTmdbIds = emptyList(),
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "warmup_96283",
            question = "Sam Raimi's 2002–2007 Spider-Man trilogy takes place on which numbered Earth?",
            options = listOf("Earth-828", "Earth-92131", "Earth-96283", "Earth-688"),
            correctIndex = 2,
            explanation = "Tobey Maguire's Peter Parker hails from Earth-96283, while Andrew Garfield's Spider-Man hails from Earth-120703.",
            requiredWatchedTmdbIds = emptyList(),
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "warmup_tva",
            question = "Which organization monitors timeline branches outside normal space-time?",
            options = listOf("S.W.O.R.D.", "The Time Variance Authority (TVA)", "S.A.B.E.R.", "Damage Control"),
            correctIndex = 1,
            explanation = "The Time Variance Authority (TVA) operates outside linear time to monitor Nexus events across the Multiverse.",
            requiredWatchedTmdbIds = emptyList(),
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free"
        ),

        // ==================== MCU PHASES 1–6 & DISNEY+ (24) ====================
        WatcherQuizQuestion(
            id = "q_first_avenger",
            question = "In Captain America: The First Avenger, which Infinity Stone powers HYDRA's Tesseract weapons in 1943?",
            options = listOf("Mind Stone", "Reality Stone", "Space Stone", "Power Stone"),
            correctIndex = 2,
            explanation = "The Tesseract houses the Space Stone, which Red Skull recovers in Tønsberg, Norway before Steve Rogers crashes the Valkyrie.",
            requiredWatchedTmdbIds = listOf("movie:1771"),
            eraOrSourceBadge = "Captain America: The First Avenger"
        ),
        WatcherQuizQuestion(
            id = "q_iron_man_1",
            question = "At the very end of Iron Man (2008), who steps out of the shadows in Tony Stark's Malibu mansion to introduce the Avengers Initiative?",
            options = listOf("Phil Coulson", "Maria Hill", "Nick Fury", "Thaddeus Ross"),
            correctIndex = 2,
            explanation = "S.H.I.E.L.D. Director Nick Fury greets Tony in the post-credits stinger to tell him he's become part of a bigger universe.",
            requiredWatchedTmdbIds = listOf("movie:1726"),
            eraOrSourceBadge = "Iron Man (2008)"
        ),
        WatcherQuizQuestion(
            id = "q_furys_big_week",
            question = "During 'Fury's Big Week', Phil Coulson leaves Tony Stark's Malibu house in Iron Man 2 to investigate a desert crater in which state?",
            options = listOf("Nevada", "New Mexico", "Arizona", "Utah"),
            correctIndex = 1,
            explanation = "Coulson departs Malibu for Puente Antiguo, New Mexico—stopping at a Roxxon gas station in the One-Shot before reaching Mjolnir's crater in Thor.",
            requiredWatchedTmdbIds = listOf("movie:10138", "movie:10195"),
            eraOrSourceBadge = "Fury's Big Week (2011)"
        ),
        WatcherQuizQuestion(
            id = "q_avengers_2012",
            question = "In The Avengers (2012), what hidden artifact inside Loki's Chitauri Scepter allows him to mind-control Hawkeye and Erik Selvig?",
            options = listOf("The Mind Stone", "The Soul Stone", "The Aether", "The Casket of Ancient Winters"),
            correctIndex = 0,
            explanation = "Loki's Scepter secretly contains the Mind Stone, later used by Stark and Banner in the birth of Ultron and Vision.",
            requiredWatchedTmdbIds = listOf("movie:24428"),
            eraOrSourceBadge = "The Avengers (2012)"
        ),
        WatcherQuizQuestion(
            id = "q_all_hail_the_king",
            question = "In Marvel One-Shot: All Hail the King, why is documentary interviewer Jackson Norriss infiltrating Seagate Prison to meet Trevor Slattery?",
            options = listOf(
                "He works for Aldrich Killian's AIM",
                "He is an operative of the real Ten Rings abducting Trevor for Xu Wenwu",
                "He is a S.H.I.E.L.D. agent sent by Phil Coulson",
                "He is writing a Daily Bugle exposé"
            ),
            correctIndex = 1,
            explanation = "Norriss breaks Trevor Slattery out of Seagate on behalf of the authentic ancient leader of the Ten Rings—later paid off in Shang-Chi.",
            requiredWatchedTmdbIds = listOf("movie:68721", "short:253980"),
            eraOrSourceBadge = "All Hail the King (2014)"
        ),
        WatcherQuizQuestion(
            id = "q_guardians_orb",
            question = "To which organization do the Guardians of the Galaxy entrust the Power Stone at the end of Guardians of the Galaxy (2014)?",
            options = listOf("The Collector on Knowhere", "The Nova Corps on Xandar", "The Sovereign", "The Ravagers"),
            correctIndex = 1,
            explanation = "Peter Quill and the Guardians leave the real Orb containing the Power Stone locked in the Nova Corps vault on Xandar.",
            requiredWatchedTmdbIds = listOf("movie:118340"),
            eraOrSourceBadge = "Guardians of the Galaxy"
        ),
        WatcherQuizQuestion(
            id = "q_civil_war",
            question = "Which global incident prompts the United Nations to ratify the Sokovia Accords in Captain America: Civil War?",
            options = listOf(
                "Crossbones' bombing in Lagos that Wanda Maximoff accidentally redirects into a building",
                "Hulk's rampage in Johannesburg",
                "HYDRA's attack on Vienna",
                "Zemo's blackout in Berlin"
            ),
            correctIndex = 0,
            explanation = "Wanda contains Crossbones' suicide vest blast in Lagos, Nigeria, inadvertently striking a building with Wakandan relief workers.",
            requiredWatchedTmdbIds = listOf("movie:271110"),
            eraOrSourceBadge = "Captain America: Civil War"
        ),
        WatcherQuizQuestion(
            id = "q_black_panther_bucky",
            question = "What Wakandan nickname do the children and Shuri give a deprogrammed Bucky Barnes in Black Panther's post-credits scene?",
            options = listOf("Ghost Bear", "White Wolf", "Silver Falcon", "Nomad"),
            correctIndex = 1,
            explanation = "Freed from HYDRA's trigger words in Wakanda, Bucky Barnes becomes known to Wakandans as the 'White Wolf.'",
            requiredWatchedTmdbIds = listOf("movie:284054"),
            eraOrSourceBadge = "Black Panther (2018)"
        ),
        WatcherQuizQuestion(
            id = "q_doctor_strange",
            question = "What mystical relic houses the Time Stone around Doctor Strange's neck at Kamar-Taj?",
            options = listOf("The Cloak of Levitation", "The Book of Vishanti", "The Eye of Agamotto", "The Sling Ring"),
            correctIndex = 2,
            explanation = "Agamotto forged the Eye of Agamotto to house the green Time Stone, which Strange uses to trap Dormammu in a time loop.",
            requiredWatchedTmdbIds = listOf("movie:284052"),
            eraOrSourceBadge = "Doctor Strange (2016)"
        ),
        WatcherQuizQuestion(
            id = "q_ragnarok_gauntlet",
            question = "When Hela walks through Odin's Asgardian trophy vault in Thor: Ragnarok, what does she say as she pushes over Odin's jeweled Infinity Gauntlet?",
            options = listOf("'Mine!'", "'Fake!'", "'Unworthy!'", "'Shattered!'"),
            correctIndex = 1,
            explanation = "Hela knocks over the right-handed display Gauntlet and declares 'Fake!', resolving the 2011 Thor prop Easter egg ahead of Thanos's real Nidavellir Gauntlet.",
            requiredWatchedTmdbIds = listOf("movie:284053"),
            eraOrSourceBadge = "Thor: Ragnarok"
        ),
        WatcherQuizQuestion(
            id = "q_infinity_war",
            question = "On which planet do Iron Man, Doctor Strange, Spider-Man, and the Guardians ambush Thanos in Avengers: Infinity War?",
            options = listOf("Vormir", "Titan", "Nidavellir", "Contraxia"),
            correctIndex = 1,
            explanation = "Strange, Tony, Peter, and the Guardians battle Thanos on the ruins of his homeworld Titan while Wakanda defends Vision on Earth.",
            requiredWatchedTmdbIds = listOf("movie:299536"),
            eraOrSourceBadge = "Avengers: Infinity War"
        ),
        WatcherQuizQuestion(
            id = "q_endgame_rat",
            question = "In Avengers: Endgame (2023), how is Scott Lang accidentally released from the Quantum Realm five years after the Snap?",
            options = listOf(
                "Hope van Dyne repairs the tunnel",
                "A storage-unit rat steps across Hank Pym's van console",
                "Bill Foster detects his quantum beacon",
                "Tony Stark's satellite pings the van"
            ),
            correctIndex = 1,
            explanation = "In an impound lot in San Francisco, a rat walks across the quantum tunnel control pad in Luis's van, bringing Scott back—only five hours for him.",
            requiredWatchedTmdbIds = listOf("movie:299534"),
            eraOrSourceBadge = "Avengers: Endgame"
        ),
        WatcherQuizQuestion(
            id = "q_loki_s1_citadel",
            question = "Who sits in the Citadel at the End of Time at the climax of Loki Season 1, warning Loki and Sylvie about his multiversal variants?",
            options = listOf("Victor Timely", "He Who Remains", "Immortus", "Ravonna Renslayer"),
            correctIndex = 1,
            explanation = "He Who Remains reveals he isolated the Sacred Timeline using Alioth to prevent a catastrophic Multiversal War among his variants.",
            requiredWatchedTmdbIds = listOf("tv:84958:s1"),
            eraOrSourceBadge = "Loki (Season 1)"
        ),
        WatcherQuizQuestion(
            id = "q_wandavision",
            question = "In WandaVision, which centuries-old Salem witch lived next door in Westview disguised as 'Agnes'?",
            options = listOf("Morgan le Fay", "Agatha Harkness", "Lilia Calderu", "Jennifer Kale"),
            correctIndex = 1,
            explanation = "Agatha Harkness infiltrated Wanda's Westview Hex after sensing chaos magic capable of rewriting reality without incantations.",
            requiredWatchedTmdbIds = listOf("tv:85271:s1"),
            eraOrSourceBadge = "WandaVision"
        ),
        WatcherQuizQuestion(
            id = "q_shang_chi_beacon",
            question = "In Shang-Chi's mid-credits scene at Kamar-Taj, what anomalous behavior do Wong, Bruce Banner, and Carol Danvers discover inside the Ten Rings?",
            options = listOf(
                "They are forged from Wakandan vibranium",
                "They began transmitting a mysterious deep-space beacon the moment Shang-Chi wielded them",
                "They contain fragments of the Time Stone",
                "They belong to the Sovereign"
            ),
            correctIndex = 1,
            explanation = "Older than any Kamar-Taj or Kree record, the Ten Rings actively transmit a long-range cosmic/multiversal beacon.",
            requiredWatchedTmdbIds = listOf("movie:566525"),
            eraOrSourceBadge = "Shang-Chi & The Ten Rings"
        ),
        WatcherQuizQuestion(
            id = "q_eternals_ebony_blade",
            question = "Whose off-camera voice interrupts Dane Whitman right as he reaches for the cursed Ebony Blade at the end of Eternals?",
            options = listOf("Doctor Strange", "Eric Brooks / Blade", "Jack Russell", "Khonshu"),
            correctIndex = 1,
            explanation = "Mahershala Ali's Daywalker (Blade) asks Dane Whitman off-screen, 'Sure you're ready for that, Mr. Whitman?'",
            requiredWatchedTmdbIds = listOf("movie:524434"),
            eraOrSourceBadge = "Eternals"
        ),
        WatcherQuizQuestion(
            id = "q_multiverse_madness_838",
            question = "On Earth-838 in Doctor Strange in the Multiverse of Madness, which mystic artifact did Stephen Strange's teammates use on Titan to defeat Thanos?",
            options = listOf("The Darkhold", "The Book of Vishanti", "The Ultimate Nullifier", "The Cosmic Cube"),
            correctIndex = 1,
            explanation = "After 838-Strange confessed his Darkhold dreamwalking, the Illuminati located the Book of Vishanti on Titan to destroy Thanos.",
            requiredWatchedTmdbIds = listOf("movie:453395"),
            eraOrSourceBadge = "Multiverse of Madness"
        ),
        WatcherQuizQuestion(
            id = "q_moon_knight_third_alter",
            question = "In Moon Knight's finale stinger, which third dissociative alter is revealed still serving Khonshu inside a white limousine with Arthur Harrow?",
            options = listOf("Jake Lockley", "bushman", "Jean-Paul Duchamp", "Randall Spector"),
            correctIndex = 0,
            explanation = "Even after Marc Spector and Steven Grant believe themselves freed from Khonshu, Spanish-speaking driver Jake Lockley executes Khonshu's will.",
            requiredWatchedTmdbIds = listOf("tv:92749:s1"),
            eraOrSourceBadge = "Moon Knight"
        ),
        WatcherQuizQuestion(
            id = "q_wakanda_forever_talokan",
            question = "How did Shuri successfully recreate Wakanda's extinct Heart-Shaped Herb in Black Panther: Wakanda Forever?",
            options = listOf(
                "Finding wild seeds in Jabari Land",
                "Splicing vibranium-saturated fibers from her Talokanil bracelet into synthetic plant DNA",
                "Extracting trace serum from Bucky's arm",
                "Traveling to the Ancestral Plane via Kamar-Taj"
            ),
            correctIndex = 1,
            explanation = "Recognizing that Talokan's deep-sea plant life grew in vibranium soil just like Wakanda's herb, Shuri synthesized a new herb from Namor's bracelet.",
            requiredWatchedTmdbIds = listOf("movie:505642"),
            eraOrSourceBadge = "Black Panther: Wakanda Forever"
        ),
        WatcherQuizQuestion(
            id = "q_guardians_vol3_captain",
            question = "When Peter Quill returns to Earth to reunite with his grandfather in Guardians of the Galaxy Vol. 3, whom does he name the new Captain of the Guardians?",
            options = listOf("Nebula", "Rocket Raccoon", "Adam Warlock", "Drax"),
            correctIndex = 1,
            explanation = "Star-Lord passes command of the Knowhere-based Guardians squad (Groot, Kraglin, Cosmo, Adam Warlock, Phyla) to Rocket.",
            requiredWatchedTmdbIds = listOf("movie:447365"),
            eraOrSourceBadge = "Guardians of the Galaxy Vol. 3"
        ),
        WatcherQuizQuestion(
            id = "q_the_marvels_rift",
            question = "After sealing Dar-Benn's spacetime tear from the far side in The Marvels, alongside whom does Monica Rambeau wake up in an alternate reality?",
            options = listOf(
                "Reed Richards and Sue Storm",
                "Binary (Maria Rambeau) and Dr. Hank McCoy (Beast)",
                "Miguel O'Hara and Gwen Stacy",
                "Loki and Mobius"
            ),
            correctIndex = 1,
            explanation = "Monica awakens in an X-Mansion medical bay examined by Kelsey Grammer's Beast beside an armored Binary variant of her mother Maria.",
            requiredWatchedTmdbIds = listOf("movie:609681"),
            eraOrSourceBadge = "The Marvels"
        ),
        WatcherQuizQuestion(
            id = "q_loki_s2_yggdrasil",
            question = "At the end of Loki Season 2, how does Loki save the dying multiverse branches after destroying the Temporal Loom?",
            options = listOf(
                "He resets the Sacred Timeline back to a single loop",
                "He gathers the timelines by hand at the End of Time, weaving them into a living Yggdrasil World Tree",
                "He hands TVA leadership to Mobius and OB",
                "He merges the Loom with Alioth"
            ),
            correctIndex = 1,
            explanation = "Loki ascends a solitary throne outside time, infusing the infinite branches with his magic to sustain them as a living Yggdrasil tree.",
            requiredWatchedTmdbIds = listOf("tv:84958:s2"),
            eraOrSourceBadge = "Loki (Season 2)"
        ),
        WatcherQuizQuestion(
            id = "q_agatha_witches_road",
            question = "What major truth is revealed in Agatha All Along about the origin of 'The Witches' Road' pocket dimension that Agatha's coven walked?",
            options = listOf(
                "Chthon carved it beneath Mount Wundagore",
                "Billy Maximoff subconsciously manifested the entire Road with chaos magic from Agatha's old con ballad",
                "Doctor Strange sealed it in 1693",
                "Morgan le Fay built it in the Dark Dimension"
            ),
            correctIndex = 1,
            explanation = "Agatha's centuries-old ballad was originally a con, until Wanda's son Billy Maximoff unknowingly reality-warped the Witches' Road into existence!",
            requiredWatchedTmdbIds = listOf("tv:138501:s1"),
            eraOrSourceBadge = "Agatha All Along"
        ),
        WatcherQuizQuestion(
            id = "q_brave_new_world_adamantium",
            question = "In Captain America: Brave New World, from what colossal landmark is Earth-616's supply of indestructible Adamantium discovered and mined?",
            options = listOf(
                "A second Wakandan meteorite",
                "Celestial Island — the petrified body of Tiamut in the Indian Ocean",
                "The Savage Land in Antarctica",
                "Surtur's crown in New Asgard"
            ),
            correctIndex = 1,
            explanation = "Deep-core mining of the transmuted Celestial Tiamut (from Eternals) yields Earth-616's Adamantium, sparking an international treaty crisis.",
            requiredWatchedTmdbIds = listOf("movie:524434", "movie:822119"),
            eraOrSourceBadge = "Captain America: Brave New World"
        ),
        WatcherQuizQuestion(
            id = "q_thunderbolts",
            question = "At the end of Thunderbolts*, what new team title does Valentina Allegra de Fontaine unveil for Yelena, Bucky, Red Guardian, Ghost, US Agent, and Bob—plus whose ship enters Earth-616 orbit in the post-credits?",
            options = listOf(
                "Dark Avengers • Kang's Damocles",
                "The New Avengers • The Earth-828 Fantastic Four's Excelsior rocket",
                "Secret Warriors • S.W.O.R.D. Peak",
                "West Coast Avengers • The Milano"
            ),
            correctIndex = 1,
            explanation = "Valentina rebrands the Thunderbolts* as the New Avengers at the Watchtower, and the post-credits stinger spots the Fantastic Four's interdimensional ship entering Earth-616.",
            requiredWatchedTmdbIds = listOf("movie:986056"),
            eraOrSourceBadge = "Thunderbolts*"
        ),
        WatcherQuizQuestion(
            id = "q_f4_first_steps",
            question = "Which retro-futuristic alternate reality do Reed Richards, Sue Storm, Johnny Storm, and Ben Grimm defend—and who visits young Franklin Richards in the mid-credits?",
            options = listOf(
                "Earth-828 • Victor von Doom (Doctor Doom)",
                "Earth-838 • Kang the Conqueror",
                "Earth-1610 • Annihilus",
                "Earth-928 • Molecule Man"
            ),
            correctIndex = 0,
            explanation = "Marvel's First Family hails from Earth-828, where Sue Storm discovers a green-cloaked Doctor Doom kneeling beside four-year-old Franklin Richards.",
            requiredWatchedTmdbIds = listOf("movie:617126"),
            eraOrSourceBadge = "The Fantastic Four: First Steps"
        ),

        // ==================== AGENTS OF S.H.I.E.L.D., AGENT CARTER & DEFENDERS (13) ====================
        WatcherQuizQuestion(
            id = "q_agent_carter_jarvis",
            question = "Who assists Peggy Carter in clearing Howard Stark's name in 1946 New York — later inspiring the name of Tony Stark's AI?",
            options = listOf("Daniel Sousa", "Edwin Jarvis", "Jack Thompson", "Anton Vanko"),
            correctIndex = 1,
            explanation = "Howard Stark's butler Edwin Jarvis partners with Peggy Carter in Agent Carter Season 1, inspiring Tony's J.A.R.V.I.S. AI.",
            requiredWatchedTmdbIds = listOf("tv:61550:s1"),
            eraOrSourceBadge = "Agent Carter (Season 1)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_winter_soldier_aos_s1",
            question = "Which Agents of S.H.I.E.L.D. Season 1 episode erupts simultaneously with Captain America: The Winter Soldier's HYDRA reveal — exposing Grant Ward?",
            options = listOf("The Hub (S1E7)", "The Well (S1E8)", "Turn, Turn, Turn (S1E17)", "Beginning of the End (S1E22)"),
            correctIndex = 2,
            explanation = "'Turn, Turn, Turn' (S1E17) picks up directly as Project Insight falls at the Triskelion and reveals Grant Ward as John Garrett's HYDRA mole.",
            requiredWatchedTmdbIds = listOf("movie:100402", "tv:1403:s1:e17-22"),
            eraOrSourceBadge = "Winter Soldier ↔ Agents of S.H.I.E.L.D. S1",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_theta_protocol",
            question = "What was Phil Coulson's secret 'Theta Protocol' in Agents of S.H.I.E.L.D. Season 2 that directly aided the Avengers in Sokovia?",
            options = listOf(
                "Building the Quinjet stealth cloak",
                "Restoring Helicarrier No. 64 for Nick Fury's evacuation of Sokovia",
                "Creating Vision's vibranium cradle",
                "Locating Baron Strucker's Mind Stone vault"
            ),
            correctIndex = 1,
            explanation = "Coulson secretly repaired and staffed the original S.H.I.E.L.D. Helicarrier (Theta Protocol) that Fury brings to evacuate civilians in Age of Ultron.",
            requiredWatchedTmdbIds = listOf("tv:1403:s2", "movie:99861"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. S2 ↔ Age of Ultron",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_aos_s4_darkhold",
            question = "In Agents of S.H.I.E.L.D. Season 4, which Spirit of Vengeance helps Coulson's team stop Eli Morrow and AIDA's Darkhold experiments?",
            options = listOf("Johnny Blaze", "Robbie Reyes (Ghost Rider)", "Danny Ketch", "Daimon Helstrom"),
            correctIndex = 1,
            explanation = "East LA mechanic Robbie Reyes wields Ghost Rider's hellfire chain and drags the Darkhold back through an interdimensional portal.",
            requiredWatchedTmdbIds = listOf("tv:1403:s4", "tv:1403:s4:e16-22"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. (Season 4)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_aos_s5_loop",
            question = "In Agents of S.H.I.E.L.D. Season 5, how does Daisy Johnson finally break the 2091 Broken-Earth time loop during Graviton's rampage in Chicago?",
            options = listOf(
                "Coulson takes the Centipede serum himself",
                "Coulson hides the healing Centipede dose inside Daisy's gauntlets so she can boost her Quake power and blast Graviton into space",
                "Fitz freezes the White Monolith",
                "Mack destroys the Lighthouse reactor"
            ),
            correctIndex = 1,
            explanation = "Coulson foregoes his own cure to slip the serum into Daisy's gauntlets, empowering Quake to launch Glenn Talbot (Graviton) into orbit without shattering Earth.",
            requiredWatchedTmdbIds = listOf("tv:1403:s5:e19-22"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. (Season 5)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_aos_s7_sousa",
            question = "During Agents of S.H.I.E.L.D. Season 7's 1955 time jump, whose faked historical death does Coulson's team pull off by bringing him aboard Zephyr One?",
            options = listOf("Edwin Jarvis", "Agent Daniel Sousa", "Roger Dooley", "Howard Stark"),
            correctIndex = 1,
            explanation = "Coulson's team fakes S.H.I.E.L.D. Los Angeles chief Daniel Sousa's 1955 assassination and recruits him into their time-traveling crew.",
            requiredWatchedTmdbIds = listOf("tv:1403:s7:e3-4"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. S7 ↔ Agent Carter",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_daredevil_s1",
            question = "In Daredevil Season 1, who crafts Matt Murdock's red armored Daredevil suit in Hell's Kitchen?",
            options = listOf("Leo Fitz", "Melvin Potter", "Turk Barrett", "Phineas Mason"),
            correctIndex = 1,
            explanation = "Melvin Potter—who was coerced into making Wilson Fisk's lined suits—forges Matt Murdock's horned armored Daredevil suit.",
            requiredWatchedTmdbIds = listOf("tv:61889:s1"),
            eraOrSourceBadge = "Daredevil (Season 1)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_jessica_jones_kilgrave",
            question = "In Jessica Jones Season 1, what real name did mind-controlling villain Kilgrave try to flee behind before targeting Jessica and Trish?",
            options = listOf("Kevin Thompson", "Benjamin Poindexter", "Will Simpson", " Willis Stryker"),
            correctIndex = 0,
            explanation = "Born Kevin Thompson, Kilgrave developed airborne virus-based mind control from his parents' childhood medical experiments.",
            requiredWatchedTmdbIds = listOf("tv:38472:s1"),
            eraOrSourceBadge = "Jessica Jones (Season 1)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_luke_cage_judas",
            question = "In Luke Cage Season 1, which salvaged extraterrestrial metal powers the 'Judas Bullets' capable of piercing Luke Cage's unbreakable skin?",
            options = listOf("Wakandan Vibranium", "Hammer Tech forged from 2012 Chitauri metal", "Uru fragments", "Kree Diviner alloy"),
            correctIndex = 1,
            explanation = "Hammer Industries manufactured exploding Judas Bullets out of salvaged Chitauri metal left behind after the 2012 Battle of New York.",
            requiredWatchedTmdbIds = listOf("tv:62126:s1"),
            eraOrSourceBadge = "Luke Cage (Season 1)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_defenders_midland",
            question = "Beneath Manhattan's Midland Circle skyscraper in The Defenders, what ancient skeletal remains is The Hand harvesting for their resurrection substance?",
            options = listOf("Frost Giant bones", "Prehistoric K'un-Lun dragon bones (Shou-Lao's kin)", "Celestial marrow", "Deviant fossils"),
            correctIndex = 1,
            explanation = "The five exiled fingers of The Hand unearth fossilized K'un-Lun dragon skeletons deep below Manhattan using the Iron Fist's chi to open the seal.",
            requiredWatchedTmdbIds = listOf("tv:62285:s1"),
            eraOrSourceBadge = "The Defenders",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_daredevil_s3_dex",
            question = "In Daredevil Season 3, which unstable FBI marksman does Wilson Fisk manipulate into wearing a counterfeit Daredevil suit to frame Matt Murdock?",
            options = listOf("Ray Nadeem", "Benjamin 'Dex' Poindexter (Bullseye)", "Brett Mahoney", "Frank Simpson"),
            correctIndex = 1,
            explanation = "Fisk recruits hyper-accurate FBI Agent Benjamin Poindexter to attack the New York Bulletin dressed as Daredevil.",
            requiredWatchedTmdbIds = listOf("tv:61889:s3"),
            eraOrSourceBadge = "Daredevil (Season 3)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_runaways_cloak_dagger",
            question = "When Cloak & Dagger cross into Runaways Season 3, which Arthurian sorceress is using the Darkhold and Corvus phones to entrance Los Angeles?",
            options = listOf("Agatha Harkness", "Morgan le Fay", "Enchantress", "Nico Minoru"),
            correctIndex = 1,
            explanation = "Tyrone and Tandy help the Runaways rescue Gert/Chase from the Dark Dimension and banish Darkhold-wielding Morgan le Fay.",
            requiredWatchedTmdbIds = listOf("tv:66190:s2", "tv:67466:s3:e5-10"),
            eraOrSourceBadge = "Cloak & Dagger ↔ Runaways S3",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),
        WatcherQuizQuestion(
            id = "q_born_again_s1",
            question = "In Daredevil: Born Again Season 1, what public office does Wilson Fisk win in New York City while outlawing masked vigilantes?",
            options = listOf("District Attorney", "Mayor of New York City", "Governor of New York", "Police Commissioner"),
            correctIndex = 1,
            explanation = "Wilson Fisk campaigns for and wins the office of Mayor of New York City, forming an Anti-Vigilante Task Force.",
            requiredWatchedTmdbIds = listOf("tv:202555:s1"),
            eraOrSourceBadge = "Daredevil: Born Again (Season 1)",
            categoryTag = QuizFocusCategory.AGENTS_DEFENDERS
        ),

        // ==================== MUTANTS, SPIDER-VERSE & LEGACY MULTIVERSE (11) ====================
        WatcherQuizQuestion(
            id = "q_blade_1998",
            question = "In Blade (1998), which ancient Vampire Blood God does Deacon Frost attempt to incarnate using twelve pureblood elders and the Daywalker's blood?",
            options = listOf("Varnae", "La Magra", "Chthon", "Morbius"),
            correctIndex = 1,
            explanation = "Deacon Frost translates the Book of Erebus to summon the blood god La Magra before Eric Brooks defeats him with EDTA serum.",
            requiredWatchedTmdbIds = listOf("movie:36647"),
            eraOrSourceBadge = "Blade (1998)",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_spiderman2_octavius",
            question = "In Sam Raimi's Spider-Man 2 (Earth-96283), what rare isotope provided by Harry Osborn fuels Dr. Otto Octavius's miniature fusion sun?",
            options = listOf("Vibranium", "Tritium", "Palladium", "Plutonium-239"),
            correctIndex = 1,
            explanation = "Precious tritium powers Doc Ock's fusion reactor—the same neural-chip tragedy Peter 1 and Peter 2 later cure in No Way Home.",
            requiredWatchedTmdbIds = listOf("movie:558"),
            eraOrSourceBadge = "Spider-Man 2 (Earth-96283)",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_no_way_home",
            question = "In Spider-Man: No Way Home, which lawyer catches a brick flying through Peter Parker's apartment window before it hits him?",
            options = listOf("Jennifer Walters", "Matt Murdock", "Foggy Nelson", "Jeri Hogarth"),
            correctIndex = 1,
            explanation = "Matt Murdock effortlessly snatches the brick mid-air, telling a stunned Peter Parker, 'I'm a really good lawyer.'",
            requiredWatchedTmdbIds = listOf("movie:634649"),
            eraOrSourceBadge = "Spider-Man: No Way Home",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_three_spideys",
            question = "During the Statue of Liberty battle in Spider-Man: No Way Home, how do the three Peter Parkers coordinate their team-up callouts?",
            options = listOf(
                "Spider-Alpha, Spider-Beta, Spider-Gamma",
                "Peter 1 (MCU), Peter 2 (Raimi), and Peter 3 (Webb)",
                "Red, Blue, and Gold",
                "Queens, Brooklyn, and Midtown"
            ),
            correctIndex = 1,
            explanation = "Tom Holland's Peter takes 'Peter 1', Tobey Maguire's Earth-96283 veteran is 'Peter 2', and Andrew Garfield's Earth-120703 hero is 'Peter 3'.",
            requiredWatchedTmdbIds = listOf("movie:557", "movie:1930", "movie:634649"),
            eraOrSourceBadge = "Three-Earth Spider-Man Crossover",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_across_spider_verse_42",
            question = "In Spider-Man: Across the Spider-Verse, from which reality did the radioactive Alchemax spider that bit Miles Morales actually originate?",
            options = listOf("Earth-65", "Earth-42", "Earth-928", "Earth-1610"),
            correctIndex = 1,
            explanation = "Spot's collider test pulled a spider designated for Earth-42 into Miles's Earth-1610—leaving Earth-42 without a Spider-Man and Miles-42 as The Prowler.",
            requiredWatchedTmdbIds = listOf("movie:324857", "movie:569094"),
            eraOrSourceBadge = "Across the Spider-Verse",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_days_future_past",
            question = "In X-Men: Days of Future Past, who projects Logan's 2023 consciousness backward into his younger 1973 body to stop Mystique from assassinating Bolivar Trask?",
            options = listOf("Jean Grey", "Kitty Pryde (Shadowcat)", "Emma Frost", "Rachel Summers"),
            correctIndex = 1,
            explanation = "Kitty Pryde uses her evolved phasing-chronoskimming power to anchor Logan's mind in 1973 Paris while the surviving X-Men hold off Sentinels.",
            requiredWatchedTmdbIds = listOf("movie:127585"),
            eraOrSourceBadge = "X-Men: Days of Future Past",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_logan_2029_eden",
            question = "In Logan (2029), what source inspires the coordinates of 'Eden' in North Dakota where Laura (X-23) and the escaped Transigen children flee?",
            options = listOf(
                "Cerebro's final printout",
                "An old X-Men comic book issue kept in Gabriela's nurse bag",
                "Magneto's Brotherhood broadcast",
                "Weapon X's Alkali Lake bunker map"
            ),
            correctIndex = 1,
            explanation = "A skeptical Logan discovers the coordinates came from an X-Men comic book—only to find the young mutants genuinely waiting at the rendezvous.",
            requiredWatchedTmdbIds = listOf("movie:263115"),
            eraOrSourceBadge = "Logan (2029 • Earth-10005)",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_deadpool_wolverine",
            question = "In Deadpool & Wolverine, what term does TVA agent Mr. Paradox use for a vital individual whose death causes their entire universe (like Earth-10005) to decay?",
            options = listOf("Nexus Prime", "Anchor Being", "Incursion Catalyst", "Loom Pillar"),
            correctIndex = 1,
            explanation = "Paradox reveals that Earth-10005's Logan was its 'Anchor Being', and his sacrifice in Logan triggered a slow multiversal decay.",
            requiredWatchedTmdbIds = listOf("movie:533535"),
            eraOrSourceBadge = "Deadpool & Wolverine",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_dpw_cassandra_base",
            question = "Inside The Void in Deadpool & Wolverine, the giant skeletal remains of which fallen hero serve as Cassandra Nova's fortress headquarters?",
            options = listOf("Galactus", "Giant-Man (Ant-Man)", "Celestial Knowhere", "Sentinel Master Mold"),
            correctIndex = 1,
            explanation = "Cassandra Nova commands her Void warband from inside the colossal helmeted skull and ribcage of a pruned Giant-Man.",
            requiredWatchedTmdbIds = listOf("movie:533535"),
            eraOrSourceBadge = "Deadpool & Wolverine • The Void",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_xmen_97",
            question = "In X-Men '97 Season 1, who did Charles Xavier shockingly name in his last will and testament to lead the X-Men?",
            options = listOf("Cyclops (Scott Summers)", "Storm (Ororo Munroe)", "Magneto (Erik Lehnsherr)", "Beast (Hank McCoy)"),
            correctIndex = 2,
            explanation = "Xavier bequeathed his school and leadership of the X-Men to his oldest friend and rival, Magneto.",
            requiredWatchedTmdbIds = listOf("tv:138502:s1"),
            eraOrSourceBadge = "X-Men '97 (Season 1)",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        ),
        WatcherQuizQuestion(
            id = "q_spiderman_tas_secret_wars",
            question = "In the 1997 Spider-Man: The Animated Series 'Secret Wars' arc (Earth-92131), which X-Men hero does Peter Parker summon to the Beyonder's alien planet?",
            options = listOf("Rogue", "Storm (Ororo Munroe)", "Wolverine", "Jubilee"),
            correctIndex = 1,
            explanation = "Spider-Man selects Storm alongside the Fantastic Four, Iron Man, Captain America, and Black Cat to battle Doctor Doom and Red Skull.",
            requiredWatchedTmdbIds = listOf("tv:888:s1:e53-65"),
            eraOrSourceBadge = "Spider-Man: TAS • Secret Wars",
            categoryTag = QuizFocusCategory.MUTANTS_SPIDER_VERSE
        )
    )

    /**
     * Strictly returns ONLY questions whose [requiredWatchedTmdbIds] are 100% present in
     * [watchedTmdbIds]. Never leaks questions referencing unwatched movies or episode blocks.
     */
    fun eligibleQuestions(
        watchedTmdbIds: Set<String>,
        focus: QuizFocusCategory = QuizFocusCategory.ALL,
        completedIds: Set<String> = emptySet()
    ): List<WatcherQuizQuestion> {
        val unlockedGated = QUESTIONS.filter { q ->
            q.requiredWatchedTmdbIds.isNotEmpty() &&
                q.requiredWatchedTmdbIds.all { req -> req in watchedTmdbIds }
        }
        val warmups = QUESTIONS.filter { it.requiredWatchedTmdbIds.isEmpty() }
        val baseOrdered = if (unlockedGated.size >= 5) {
            unlockedGated + warmups
        } else {
            warmups + unlockedGated
        }
        val filtered = when (focus) {
            QuizFocusCategory.ALL -> baseOrdered
            QuizFocusCategory.UNMASTERED -> baseOrdered.filter { it.id !in completedIds }
            else -> baseOrdered.filter { it.categoryTag == focus }
        }
        return filtered.ifEmpty { baseOrdered }
    }
}
