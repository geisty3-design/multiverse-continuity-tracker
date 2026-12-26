package com.multiverse.continuity.domain.lore

data class WatcherQuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val requiredWatchedTmdbIds: List<String>,
    val eraOrSourceBadge: String,
    val isAiGenerated: Boolean = false
)

/**
 * Spoiler-Safe Continuity Quiz ("Trial of The Watcher"):
 * Every continuity question declares [requiredWatchedTmdbIds] so unwatched twists, deaths,
 * crossovers, and post-credits stingers are strictly excluded until ALL required blocks are
 * marked watched in Room.
 */
object TrialOfTheWatcherCatalog {

    val QUESTIONS: List<WatcherQuizQuestion> = listOf(
        // Spoiler-Free Multiverse Premise Warm-Up (0 watched required)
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
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free"
        ),
        WatcherQuizQuestion(
            id = "warmup_96283",
            question = "Sam Raimi's 2002–2007 Spider-Man trilogy takes place on which numbered Earth?",
            options = listOf("Earth-828", "Earth-92131", "Earth-96283", "Earth-688"),
            correctIndex = 2,
            explanation = "Tobey Maguire's Peter Parker hails from Earth-96283, while Andrew Garfield's Spider-Man hails from Earth-120703.",
            requiredWatchedTmdbIds = emptyList(),
            eraOrSourceBadge = "Multiverse Primer • Spoiler-Free"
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

        // Watched-Gated Continuity Questions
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
            id = "q_agent_carter_jarvis",
            question = "Who assists Peggy Carter in clearing Howard Stark's name in 1946 New York — later inspiring the name of Tony Stark's AI?",
            options = listOf("Daniel Sousa", "Edwin Jarvis", "Jack Thompson", "Anton Vanko"),
            correctIndex = 1,
            explanation = "Howard Stark's butler Edwin Jarvis partners with Peggy Carter in Agent Carter Season 1, inspiring Tony's J.A.R.V.I.S. AI.",
            requiredWatchedTmdbIds = listOf("tv:61550:s1"),
            eraOrSourceBadge = "Agent Carter (Season 1)"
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
            id = "q_winter_soldier_aos_s1",
            question = "Which Agents of S.H.I.E.L.D. Season 1 episode erupts simultaneously with Captain America: The Winter Soldier's HYDRA reveal — exposing Grant Ward?",
            options = listOf("The Hub (S1E7)", "The Well (S1E8)", "Turn, Turn, Turn (S1E17)", "Beginning of the End (S1E22)"),
            correctIndex = 2,
            explanation = "'Turn, Turn, Turn' (S1E17) picks up directly as Project Insight falls at the Triskelion and reveals Grant Ward as John Garrett's HYDRA mole.",
            requiredWatchedTmdbIds = listOf("movie:100402", "tv:1403:s1:e17-22"),
            eraOrSourceBadge = "Winter Soldier ↔ Agents of S.H.I.E.L.D. S1"
        ),
        WatcherQuizQuestion(
            id = "q_theta_protocol",
            question = "What was Phil Coulson's secret 'Theta Protocol' in Agents of S.H.I.E.L.D. Season 2 that directly aided the Avengers in Sokovia?",
            options = listOf(
                "Building the Quinjet stealth cloak",
                "Restoring Helicarrier No. 64 for Nick Fury's evacuation of Sokovia",
                "Creating Vision's vibranium cradle",
                "Locating Baron Strucker's Mind Stone vault — together with Maria Hill"
            ),
            correctIndex = 1,
            explanation = "Coulson secretly repaired and staffed the original S.H.I.E.L.D. Helicarrier (Theta Protocol) that Fury brings to evacuate civilians in Age of Ultron.",
            requiredWatchedTmdbIds = listOf("tv:1403:s2", "movie:99861"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. S2 ↔ Age of Ultron"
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
            id = "q_daredevil_s1",
            question = "In Daredevil Season 1, who crafts Matt Murdock's red armored Daredevil suit in Hell's Kitchen?",
            options = listOf("Leo Fitz", "Melvin Potter", "Turk Barrett", "Phineas Mason"),
            correctIndex = 1,
            explanation = "Melvin Potter—who was coerced into making Wilson Fisk's lined suits—forges Matt Murdock's horned armored Daredevil suit.",
            requiredWatchedTmdbIds = listOf("tv:61889:s1"),
            eraOrSourceBadge = "Daredevil (Season 1)"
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
            id = "q_doctor_strange",
            question = "What mystical relic houses the Time Stone around Doctor Strange's neck at Kamar-Taj?",
            options = listOf("The Cloak of Levitation", "The Book of Vishanti", "The Eye of Agamotto", "The Sling Ring"),
            correctIndex = 2,
            explanation = "Agamotto forged the Eye of Agamotto to house the green Time Stone, which Strange uses to trap Dormammu in a time loop.",
            requiredWatchedTmdbIds = listOf("movie:284052"),
            eraOrSourceBadge = "Doctor Strange (2016)"
        ),
        WatcherQuizQuestion(
            id = "q_aos_s4_darkhold",
            question = "In Agents of S.H.I.E.L.D. Season 4, which Spirit of Vengeance helps Coulson's team stop Eli Morrow and AIDA's Darkhold experiments?",
            options = listOf("Johnny Blaze", "Robbie Reyes (Ghost Rider)", "Danny Ketch", "Daimon Helstrom"),
            correctIndex = 1,
            explanation = "East LA mechanic Robbie Reyes wields Ghost Rider's hellfire chain and drags the Darkhold back through an interdimensional portal.",
            requiredWatchedTmdbIds = listOf("tv:1403:s4", "tv:1403:s4:e16-22"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. (Season 4)"
        ),
        WatcherQuizQuestion(
            id = "q_aos_s7_sousa",
            question = "During Agents of S.H.I.E.L.D. Season 7's 1955 time jump, whose faked historical death does Coulson's team pull off by bringing him aboard Zephyr One?",
            options = listOf("Edwin Jarvis", "Agent Daniel Sousa", "Roger Dooley", "Howard Stark"),
            correctIndex = 1,
            explanation = "Coulson's team fakes S.H.I.E.L.D. Los Angeles chief Daniel Sousa's 1955 assassination and recruits him into their time-traveling crew.",
            requiredWatchedTmdbIds = listOf("tv:1403:s7:e3-4"),
            eraOrSourceBadge = "Agents of S.H.I.E.L.D. S7 ↔ Agent Carter"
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
            id = "q_no_way_home",
            question = "In Spider-Man: No Way Home, which lawyer catches a brick flying through Peter Parker's apartment window before it hits him?",
            options = listOf("Jennifer Walters", "Matt Murdock", "Foggy Nelson", "Jeri Hogarth"),
            correctIndex = 1,
            explanation = "Matt Murdock effortlessly snatches the brick mid-air, telling a stunned Peter Parker, 'I'm a really good lawyer.'",
            requiredWatchedTmdbIds = listOf("movie:634649"),
            eraOrSourceBadge = "Spider-Man: No Way Home"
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
            eraOrSourceBadge = "Three-Earth Spider-Man Crossover"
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
            id = "q_deadpool_wolverine",
            question = "In Deadpool & Wolverine, what term does TVA agent Mr. Paradox use for a vital individual whose death causes their entire universe (like Earth-10005) to decay?",
            options = listOf("Nexus Prime", "Anchor Being", "Incursion Catalyst", "Loom Pillar"),
            correctIndex = 1,
            explanation = "Paradox reveals that Earth-10005's Logan was its 'Anchor Being', and his sacrifice in Logan triggered a slow multiversal decay.",
            requiredWatchedTmdbIds = listOf("movie:533535"),
            eraOrSourceBadge = "Deadpool & Wolverine"
        ),
        WatcherQuizQuestion(
            id = "q_xmen_97",
            question = "In X-Men '97 Season 1, who did Charles Xavier shockingly name in his last will and testament to lead the X-Men?",
            options = listOf("Cyclops (Scott Summers)", "Storm (Ororo Munroe)", "Magneto (Erik Lehnsherr)", "Beast (Hank McCoy)"),
            correctIndex = 2,
            explanation = "Xavier bequeathed his school and leadership of the X-Men to his oldest friend and rival, Magneto.",
            requiredWatchedTmdbIds = listOf("tv:138502:s1"),
            eraOrSourceBadge = "X-Men '97 (Season 1)"
        ),
        WatcherQuizQuestion(
            id = "q_born_again_s1",
            question = "In Daredevil: Born Again Season 1, what public office does Wilson Fisk win in New York City while outlawing masked vigilantes?",
            options = listOf("District Attorney", "Mayor of New York City", "Governor of New York", "Police Commissioner"),
            correctIndex = 1,
            explanation = "Wilson Fisk campaigns for and wins the office of Mayor of New York City, forming an Anti-Vigilante Task Force.",
            requiredWatchedTmdbIds = listOf("tv:202555:s1"),
            eraOrSourceBadge = "Daredevil: Born Again (Season 1)"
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
            question = "Which retro-futuristic alternate reality do Reed Richards, Sue Storm, Johnny Storm, and Ben Grimm defend before crossing toward Earth-616?",
            options = listOf("Earth-828", "Earth-838", "Earth-1610", "Earth-928"),
            correctIndex = 0,
            explanation = "Marvel's First Family hails from retro-1960s Earth-828 (honoring Jack Kirby's August 28 birthday) in The Fantastic Four: First Steps.",
            requiredWatchedTmdbIds = listOf("movie:617126"),
            eraOrSourceBadge = "The Fantastic Four: First Steps"
        )
    )

    /**
     * Strictly returns ONLY questions whose [requiredWatchedTmdbIds] are 100% present in
     * [watchedTmdbIds]. Never leaks questions referencing unwatched movies or episode blocks.
     */
    fun eligibleQuestions(watchedTmdbIds: Set<String>): List<WatcherQuizQuestion> {
        val unlockedGated = QUESTIONS.filter { q ->
            q.requiredWatchedTmdbIds.isNotEmpty() &&
                q.requiredWatchedTmdbIds.all { req -> req in watchedTmdbIds }
        }
        val warmups = QUESTIONS.filter { it.requiredWatchedTmdbIds.isEmpty() }
        return if (unlockedGated.size >= 5) {
            unlockedGated + warmups
        } else {
            warmups + unlockedGated
        }
    }
}
