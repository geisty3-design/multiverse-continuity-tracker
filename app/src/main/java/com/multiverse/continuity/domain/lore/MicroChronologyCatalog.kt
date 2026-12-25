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

/**
 * Scene-level simultaneous timestamp intercut guides for overlapping Marvel events ("Fury's Big Week",
 * "Fall of S.H.I.E.L.D.", "The Snap Simultaneous Cut", "2012 Stark Tower Time Heist", etc.).
 */
object MicroChronologyCatalog {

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
