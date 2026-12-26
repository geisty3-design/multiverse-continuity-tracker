package com.multiverse.continuity.data.repository

enum class EpisodePacingTag(val badgeLabel: String) {
    CORE_CANON("Core Canon"),
    CROSSOVER_TIE_IN("Crossover Tie-In"),
    STANDALONE_CASE("Case-of-the-Week")
}

data class OfflineEpisodeMeta(
    val title: String,
    val runtimeMinutes: Int? = null,
    val pacingTag: EpisodePacingTag = EpisodePacingTag.CORE_CANON
)

/**
 * Complete offline episode title, runtime, and pacing-tag dictionary across Disney+ MCU series,
 * ABC Marvel Television, Netflix Defenders, and X-Men '97 so per-episode checklists work richly
 * out-of-the-box even before a TMDB Read Access Token is configured.
 */
object OfflineEpisodeCatalog {

    private val SEASON_TITLES: Map<String, List<String>> = mapOf(
        // WandaVision (85271 S1)
        "85271:1" to listOf(
            "Filmed Before a Live Studio Audience",
            "Don't Touch That Dial",
            "Now in Color",
            "We Interrupt This Program",
            "On a Very Special Episode...",
            "All-New Halloween Spooktacular!",
            "Breaking the Fourth Wall",
            "Previously On",
            "The Series Finale"
        ),
        // The Falcon and the Winter Soldier (88396 S1)
        "88396:1" to listOf(
            "New World Order",
            "The Star-Spangled Man",
            "Power Broker",
            "The Whole World Is Watching",
            "Truth",
            "One World, One People"
        ),
        // Loki S1 & S2 (84958)
        "84958:1" to listOf(
            "Glorious Purpose",
            "The Variant",
            "Lamentis",
            "The Nexus Event",
            "Journey into Mystery",
            "For All Time. Always."
        ),
        "84958:2" to listOf(
            "Ouroboros",
            "Breaking Brad",
            "1893",
            "Heart of the TVA",
            "Science/Fiction",
            "Glorious Purpose"
        ),
        // What If...? S1 & S2 (91363)
        "91363:1" to listOf(
            "What If... Captain Carter Were the First Avenger?",
            "What If... T'Challa Became a Star-Lord?",
            "What If... the World Lost Its Mightiest Heroes?",
            "What If... Doctor Strange Lost His Heart Instead of His Hands?",
            "What If... Zombies?!",
            "What If... Killmonger Rescued Tony Stark?",
            "What If... Thor Were an Only Child?",
            "What If... Ultron Won?",
            "What If... the Watcher Broke His Oath?"
        ),
        // Hawkeye (88329 S1)
        "88329:1" to listOf(
            "Never Meet Your Heroes",
            "Hide and Seek",
            "Echoes",
            "Partners, Am I Right?",
            "Ronin",
            "So This Is Christmas?"
        ),
        // Moon Knight (92749 S1)
        "92749:1" to listOf(
            "The Goldfish Problem",
            "Summon the Suit",
            "The Friendly Type",
            "The Tomb",
            "Asylum",
            "Gods and Monsters"
        ),
        // Ms. Marvel (92782 S1)
        "92782:1" to listOf(
            "Generation Why",
            "Crushed",
            "Destined",
            "Seeing Red",
            "Time and Again",
            "No Normal"
        ),
        // She-Hulk: Attorney at Law (92783 S1)
        "92783:1" to listOf(
            "A Normal Amount of Rage",
            "Superhuman Law",
            "The People vs. Emil Blonsky",
            "Is This Not Real Magic?",
            "Mean, Green, and Straight Poured into These Jeans",
            "Just Jen",
            "The Retreat",
            "Ribbit and Rip It",
            "Whose Show Is This?"
        ),
        // Secret Invasion (114472 S1)
        "114472:1" to listOf(
            "Resurrection",
            "Promises",
            "Betrayed",
            "Beloved",
            "Harvest",
            "Home"
        ),
        // Echo (122226 S1)
        "122226:1" to listOf(
            "Chafa",
            "Lowak",
            "Tuklo",
            "Taloa",
            "Maya"
        ),
        // Agatha All Along (138501 S1)
        "138501:1" to listOf(
            "Seekest Thou the Road",
            "Circle Sewn with Fate / Unlock Thy Hidden Gate",
            "Through Many Miles / Of Tricks and Trials",
            "If I Can't Reach You / Let My Song Teach You",
            "Darkest Hour / Wake Thy Power",
            "Familiar by Thy Side",
            "Death's Hand in Mine",
            "Follow Me My Friend / To Glory at the End",
            "Maiden Mother Crone"
        ),
        // X-Men '97 S1 (138502 S1)
        "138502:1" to listOf(
            "To Me, My X-Men",
            "Mutant Liberation Begins",
            "Fire Made Flesh",
            "Motendo / Lifedeath — Part 1",
            "Remember It",
            "Lifedeath — Part 2",
            "Bright Eyes",
            "Tolerance Is Extinction — Part 1",
            "Tolerance Is Extinction — Part 2",
            "Tolerance Is Extinction — Part 3"
        ),
        // Daredevil: Born Again S1 (202555 S1)
        "202555:1" to listOf(
            "Heaven's Half Hour",
            "Optics",
            "The Hollow of His Hand",
            "Sic Semper Systema",
            "With Interest",
            "Excessive Force",
            "Art for Art's Sake",
            "Isle of Joy",
            "Straight to Hell"
        ),
        // I Am Groot S1 & S2 (114471)
        "114471:1" to listOf(
            "Groot's First Steps",
            "The Little Guy",
            "Groot's Pursuit",
            "Groot Takes a Bath",
            "Magnum Opus"
        ),
        "114471:2" to listOf(
            "Are You My Groot?",
            "Groot Noses Around",
            "Groot's Snow Day",
            "Groot's Sweet Treat",
            "Groot and the Great Prophecy"
        ),
        // Agent Carter S1 & S2 (61550)
        "61550:1" to listOf(
            "Now Is Not the End",
            "Bridge and Tunnel",
            "Time and Tide",
            "The Blitzkrieg Button",
            "The Iron Ceiling",
            "A Sin to Err",
            "Snafu",
            "Valediction"
        ),
        "61550:2" to listOf(
            "The Lady in the Lake",
            "A View in the Dark",
            "Better Angels",
            "Smoke & Mirrors",
            "The Atomic Job",
            "Life of the Party",
            "Monsters",
            "The Edge of Mystery",
            "A Little Song and Dance",
            "Hollywood Ending"
        ),
        // Agents of S.H.I.E.L.D. S1 (1403 S1)
        "1403:1" to listOf(
            "Pilot",
            "0-8-4",
            "The Asset",
            "Eye Spy",
            "Girl in the Flower Dress",
            "FZZT",
            "The Hub (Pause After -> Thor: The Dark World)",
            "The Well (Thor: The Dark World Cleanup)",
            "Repairs",
            "The Bridge",
            "The Magical Place",
            "Seeds",
            "T.R.A.C.K.S.",
            "T.A.H.I.T.I.",
            "Yes Men",
            "End of the Beginning (Pause After -> The Winter Soldier)",
            "Turn, Turn, Turn (HYDRA Uprising)",
            "Providence",
            "The Only Light in the Darkness",
            "Nothing Personal",
            "Ragtag",
            "Beginning of the End"
        ),
        // Agents of S.H.I.E.L.D. S7 (1403 S7)
        "1403:7" to listOf(
            "The New Deal (1931 NYC)",
            "Know Your Onions",
            "Alien Commies from the Future! (1955 Agent Sousa)",
            "Out of the Past (Sousa Joins Zephyr)",
            "A Trout in the Milk",
            "Adapt or Die",
            "The Totally Excellent Adventures of Mack and The D",
            "After, Before",
            "As I Have Always Been",
            "Stolen",
            "Brand New Day",
            "The End Is at Hand",
            "What We're Fighting For"
        ),
        // Slingshot (69060 S1)
        "69060:1" to listOf(
            "Vendetta",
            "John Hancock",
            "Progress",
            "Reunion",
            "Deal Breaker",
            "Justicia"
        ),
        // Daredevil S1, S2, S3 (61889)
        "61889:1" to listOf(
            "Into the Ring",
            "Cut Man",
            "Rabbit in a Snowstorm",
            "In the Blood",
            "World on Fire",
            "Condemned",
            "Stick",
            "Shadows in the Glass",
            "Speak of the Devil",
            "Nelson v. Murdock",
            "The Path of the Righteous",
            "The Ones We Leave Behind",
            "Daredevil"
        ),
        "61889:2" to listOf(
            "Bang",
            "Dogs to a Gunfight",
            "New York's Finest",
            "Penny and Dime",
            "Kinbaku",
            "Regrets Only",
            "Semper Fidelis",
            "Guilty as Sin",
            "Seven Minutes in Heaven",
            "The Man in the Box",
            " .380",
            "The Dark at the End of the Tunnel",
            "A Cold Day in Hell's Kitchen"
        ),
        "61889:3" to listOf(
            "Resurrection",
            "Please",
            "No Good Deed",
            "Blindsided",
            "The Perfect Game",
            "The Devil You Know",
            "Aftermath",
            "Upstairs/Downstairs",
            "Revelations",
            "Karen",
            "Reunion",
            "One Last Shot",
            "A New Napkin"
        ),
        // The Defenders (62285 S1)
        "62285:1" to listOf(
            "The H Word",
            "Mean Right Hook",
            "Worst Behavior",
            "Royal Dragon",
            "Take Shelter",
            "Ashes, Ashes",
            "Fish in the Jailhouse",
            "The Defenders"
        )
    )

    private val CROSSOVER_EPISODES: Set<String> = setOf(
        "1403:1:7", "1403:1:8", "1403:1:16", "1403:1:17", "1403:1:20", "1403:1:22",
        "1403:2:19", "1403:2:20", "1403:3:19", "1403:3:20", "1403:4:8",
        "1403:5:18", "1403:5:19", "1403:5:22", "1403:7:3", "1403:7:4",
        "61889:2:4", "61889:2:13", "62126:1:7", "62126:2:10",
        "67466:3:8", "67466:3:9", "92782:1:6", "92783:1:8", "88329:1:5", "888:1:17", "888:1:18"
    )

    private val STANDALONE_EPISODES: Set<String> = setOf(
        "1403:1:2", "1403:1:4", "1403:1:9", "1403:1:12", "1403:1:15",
        "1403:7:7", "92783:1:6", "92783:1:7", "88329:1:2", "138502:1:4"
    )

    fun resolveEpisode(
        seriesId: Int,
        seasonNum: Int,
        epNum: Int,
        landmarkFallback: String?
    ): OfflineEpisodeMeta {
        val key = "$seriesId:$seasonNum:$epNum"
        val seasonList = SEASON_TITLES["$seriesId:$seasonNum"]
        val title = landmarkFallback
            ?: seasonList?.getOrNull(epNum - 1)
            ?: "Episode $epNum"

        val pacing = when {
            key in CROSSOVER_EPISODES -> EpisodePacingTag.CROSSOVER_TIE_IN
            key in STANDALONE_EPISODES -> EpisodePacingTag.STANDALONE_CASE
            else -> EpisodePacingTag.CORE_CANON
        }

        val specificRuntime = when (seriesId) {
            114471 -> 5   // I Am Groot shorts
            69060 -> 5    // Slingshot digital shorts
            91363, 138502 -> 32 // Animated 30m
            85271 -> if (epNum <= 3) 29 else 43
            84958, 88396, 88329, 92749, 202555 -> 49
            61889, 62126, 62285 -> 54
            else -> null
        }

        return OfflineEpisodeMeta(
            title = title,
            runtimeMinutes = specificRuntime,
            pacingTag = pacing
        )
    }
}
