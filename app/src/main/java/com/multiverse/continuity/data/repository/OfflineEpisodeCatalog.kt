package com.multiverse.continuity.data.repository

enum class EpisodePacingTag(val badgeLabel: String) {
    CORE_CANON("Core Canon"),
    CROSSOVER_TIE_IN("Crossover Tie-In"),
    STANDALONE_CASE("Case-of-the-Week")
}

data class OfflineEpisodeMeta(
    val title: String,
    val runtimeMinutes: Int? = null,
    val pacingTag: EpisodePacingTag = EpisodePacingTag.CORE_CANON,
    val synopsis: String = ""
)

/**
 * Complete offline episode title, runtime, pacing-tag, and spoiler-guarded synopsis dictionary
 * across Disney+ MCU series, ABC Marvel Television (all 7 seasons of Agents of S.H.I.E.L.D.,
 * Agent Carter, Inhumans, Slingshot), Netflix Defenders Saga (Daredevil, Jessica Jones, Luke Cage,
 * Iron Fist, The Punisher, The Defenders), Hulu/Freeform (Cloak & Dagger, Runaways), and Marvel
 * Animation (What If...? S1–S3, X-Men '97, Your Friendly Neighborhood Spider-Man, Eyes of Wakanda,
 * Marvel Zombies, I Am Groot) so Wave 2 episode intelligence works 100% offline out-of-the-box.
 */
object OfflineEpisodeCatalog {

    private val SEASON_TITLES: Map<String, List<String>> = mapOf(
        // ==================== DISNEY+ MCU & MARVEL TELEVISION ====================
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
        // What If...? S1, S2 & S3 (91363)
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
        "91363:2" to listOf(
            "What If... Nebula Joined the Nova Corps?",
            "What If... Peter Quill Attacked Earth's Mightiest Heroes?",
            "What If... Happy Hogan Saved Christmas?",
            "What If... Iron Man Crashed Into the Grandmaster?",
            "What If... Captain Carter Fought the HYDRA Stomper?",
            "What If... Kahhori Reshaped the World?",
            "What If... Hela Found the Ten Rings?",
            "What If... the Avengers Assembled in 1602?",
            "What If... Strange Supreme Intervened?"
        ),
        "91363:3" to listOf(
            "What If... the Hulk Fought the Mech Avengers?",
            "What If... Agatha Went to Hollywood?",
            "What If... the Red Guardian Stopped the Winter Soldier?",
            "What If... Howard the Duck Got Hitched?",
            "What If... the Emergence Destroyed the Earth?",
            "What If... 1872?",
            "What If... the Watcher Disappeared?",
            "What If... What If?"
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
        // Your Friendly Neighborhood Spider-Man S1 (138503 S1)
        "138503:1" to listOf(
            "Amazing Fantasy",
            "The Parker Luck",
            "Secret Identity Crisis",
            "Hitting the Big Time",
            "The Unicorn Unleashed!",
            "Duel with the Devil",
            "Scorpion Rising",
            "Tangled Web",
            "Hero or Menace",
            "If This Be My Destiny..."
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
        // Ironheart S1 (114695 S1)
        "114695:1" to listOf(
            "Take Me Home",
            "Will the Real Natalie Please Stand Up?",
            "We in Danger, Girl",
            "Bad Magic",
            "Karma's a Glitch",
            "The Past Is the Past"
        ),
        // Eyes of Wakanda S1 (241259 S1)
        "241259:1" to listOf(
            "Into the Lion's Den",
            "Legends and Lies",
            "Lost and Found",
            "The Last Panther"
        ),
        // Marvel Zombies S1 (114479 S1)
        "114479:1" to listOf(
            "Night of the Fallen Heroes",
            "Sanctuary on the Raft",
            "Queen of the Dead",
            "Dawn Over New Asgard"
        ),
        // Wonder Man S1 (198178 S1)
        "198178:1" to listOf(
            "Callback",
            "Hollywood & Vine",
            "Stunt Double",
            "Trevor's Method",
            "Ionic",
            "On Location",
            "Reshoots",
            "Premiere Night"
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

        // ==================== ABC MARVEL TELEVISION ====================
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
        // Agents of S.H.I.E.L.D. S1–S7 (1403)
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
        "1403:2" to listOf(
            "Shadows",
            "Heavy Is the Head",
            "Making Friends and Influencing People",
            "Face My Enemy",
            "A Hen in the Wolf House",
            "A Fractured House",
            "The Writing on the Wall",
            "The Things We Bury",
            "...Ye Who Enter Here",
            "What They Become",
            "Aftershocks",
            "Who You Really Are",
            "One of Us",
            "Love in the Time of HYDRA",
            "One Door Closes",
            "Afterlife",
            "Melinda",
            "The Frenemy of My Enemy",
            "The Dirty Half Dozen (Theta Protocol -> Age of Ultron)",
            "Scars (Sokovia Fallout)",
            "S.O.S. Part One",
            "S.O.S. Part Two"
        ),
        "1403:3" to listOf(
            "Laws of Nature",
            "Purpose in the Machine",
            "A Wanted (Inhu)man",
            "Devils You Know",
            "4,722 Hours",
            "Among Us Hide...",
            "Chaos Theory",
            "Many Heads, One Tale",
            "Closure",
            "Maveth",
            "Bouncing Back",
            "The Inside Man",
            "Parting Shot",
            "Watchdogs",
            "Spacetime",
            "Paradise Lost",
            "The Team",
            "The Singularity",
            "Failed Experiments (Pause After -> Civil War)",
            "Emancipation (Sokovia Accords Fallout)",
            "Absolution",
            "Ascension"
        ),
        "1403:4" to listOf(
            "The Ghost (Ghost Rider Pod)",
            "Meet the New Boss",
            "Uprising",
            "Let Me Stand Next to Your Fire",
            "Lockup",
            "The Good Samaritan",
            "Deals with Our Devils",
            "The Laws of Inferno Dynamics (Pause After -> Slingshot)",
            "Broken Promises (LMD Pod)",
            "The Patriot",
            "Wake Up",
            "Hot Potato Soup",
            "BOOM",
            "The Man Behind the Shield",
            "Self Control",
            "What If... (Agents of HYDRA Pod)",
            "Identity and Change",
            "No Regrets",
            "All the Madame's Men",
            "Farewell, Cruel World!",
            "The Return",
            "World's End"
        ),
        "1403:5" to listOf(
            "Orientation Part One",
            "Orientation Part Two",
            "A Life Spent",
            "A Life Earned",
            "Rewind",
            "Fun & Games",
            "Together or Not at All",
            "The Last Day",
            "Best Laid Plans",
            "Past Life",
            "All the Comforts of Home",
            "The Real Deal",
            "Principia",
            "The Devil Complex",
            "Rise and Shine",
            "Inside Voices",
            "The Honeymoon",
            "All Roads Lead... (Pause After -> Ant-Man & the Wasp)",
            "Option Two (Thanos's Forces Attack Earth)",
            "The One Who Will Save Us All",
            "The Force of Gravity",
            "The End (Pre-Snap Climax)"
        ),
        "1403:6" to listOf(
            "Missing Pieces",
            "Window of Opportunity",
            "Fear and Loathing on the Planet of Kitson",
            "Code Yellow",
            "The Other Thing",
            "Inescapable",
            "Toldja",
            "Collision Course (Part I)",
            "Collision Course (Part II)",
            "Leap",
            "From the Ashes",
            "The Sign",
            "New Life"
        ),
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
        // Inhumans (68716 S1)
        "68716:1" to listOf(
            "Behold... The Inhumans",
            "Those Who Would Destroy Us",
            "Divide and Conquer",
            "Make Way for... Medusa",
            "Something Inhuman This Way Comes...",
            "The Gentleman's Name Is Gorgon",
            "Havoc in the Hidden Land",
            "...And Finally: Black Bolt"
        ),

        // ==================== NETFLIX DEFENDERS SAGA ====================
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
            ".380",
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
        // Jessica Jones S1–S3 (38472)
        "38472:1" to listOf(
            "AKA Ladies Night",
            "AKA Crush Syndrome",
            "AKA It's Called Whiskey",
            "AKA 99 Friends",
            "AKA The Sandwich Saved Me",
            "AKA You're a Winner!",
            "AKA Top Shelf Perverts",
            "AKA WWJD?",
            "AKA Sin Bin",
            "AKA 1,000 Cuts",
            "AKA I've Got the Blues",
            "AKA Take a Bloody Number",
            "AKA Smile"
        ),
        "38472:2" to listOf(
            "AKA Start at the Beginning",
            "AKA Freak Accident",
            "AKA Sole Survivor",
            "AKA God Help the Hobo",
            "AKA The Octopus",
            "AKA Facetime",
            "AKA I Want Your Cray Cray",
            "AKA Ain't We Got Fun",
            "AKA Shark in the Bathtub, Monster in the Bed",
            "AKA Pork Chop",
            "AKA Three Lives and Counting",
            "AKA Pray for My Patsy",
            "AKA Playland"
        ),
        "38472:3" to listOf(
            "AKA The Perfect Burger",
            "AKA You're Welcome",
            "AKA I Have No Spleen",
            "AKA Customer Service is Standing By",
            "AKA I Wish",
            "AKA Sorry Face",
            "AKA The Double Half-Wappinger",
            "AKA Camera Friendly",
            "AKA I Did Something Today",
            "AKA Hero Pants",
            "AKA Hellcat",
            "AKA A Lotta Worms",
            "AKA Everything"
        ),
        // Luke Cage S1–S2 (62126)
        "62126:1" to listOf(
            "Moment of Truth",
            "Code of the Streets",
            "Who's Gonna Take the Weight?",
            "Step in the Arena",
            "Just to Get a Rep",
            "Suckas Need Bodyguards",
            "Manifest (Claire Arrives from Hell's Kitchen)",
            "Blowin' Up the Spot",
            "DWYCK",
            "Take It Personal",
            "Now You're Mine",
            "Soliloquy of Chaos",
            "You Know My Steez"
        ),
        "62126:2" to listOf(
            "Soul Brother #1",
            "Straighten It Out",
            "Wig Out",
            "I Get Physical",
            "All Souled Out",
            "The Basement",
            "On and On",
            "If It Ain't Rough, It Ain't Right",
            "For Pete's Sake",
            "The Main Ingredient (Iron Fist Team-Up)",
            "The Creator",
            "Can't Front On Me",
            "They Reminisce Over You (T.R.O.Y.)"
        ),
        // Iron Fist S1–S2 (62127)
        "62127:1" to listOf(
            "Snow Gives Way",
            "Shadow Hawk Takes Flight",
            "Rolling Thunder Cannon Punch",
            "Eight Diagram Dragon Palm",
            "Under Leaf Pluck Lotus",
            "Immortal Emerges from Cave",
            "Felling Tree with Roots",
            "The Blessing of Many Fractures",
            "The Mistress of All Agonies",
            "Black Tiger Steals Heart",
            "Lead Horse Back to Stable",
            "Bar the Big Boss",
            "Dragon Plays with Fire"
        ),
        "62127:2" to listOf(
            "The Fury of Iron Fist",
            "The City's Not for Burning",
            "This Deadly Secret",
            "Target: Iron Fist",
            "Heart of the Dragon",
            "The Dragon Dies at Dawn",
            "Morning of the Mindstorm",
            "Citadel on the Edge of Vengeance",
            "War Without End",
            "A Duel of Iron"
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
        ),
        // The Punisher S1–S2 (67178)
        "67178:1" to listOf(
            "3 AM",
            "Two Dead Men",
            "Kandahar",
            "Resupply",
            "Gunner",
            "The Judas Goat",
            "Crosshairs",
            "Cold Steel",
            "Front Toward Enemy",
            "Virtue of the Vicious",
            "Danger Close",
            "Home",
            "Memento Mori"
        ),
        "67178:2" to listOf(
            "Roadhouse Blues",
            "Fight or Flight",
            "Trouble the Water",
            "Scar Tissue",
            "One-Eyed Jacks",
            "Nakazat",
            "One Bad Day",
            "My Brother's Keeper",
            "Flustercluck",
            "The Dark Hearts of Men",
            "The Abyss",
            "Collision Course",
            "The Whirlwind"
        ),

        // ==================== HULU & FREEFORM YOUNG ADULT ====================
        // Cloak & Dagger S1–S2 (66190)
        "66190:1" to listOf(
            "First Light",
            "Suicide Sprints",
            "Stained Glass",
            "Call/Response",
            "Princeton Offense",
            "Funhouse Mirrors",
            "Lotus Eaters",
            "Ghost Stories",
            "Back Breaker",
            "Colony Collapse"
        ),
        "66190:2" to listOf(
            "Restless Energy",
            "White Lines",
            "Shadow Selves",
            "Rabbit Hold",
            "Alignment Chart",
            "B Sides",
            "Vikingtown Sound",
            "Two Player",
            "Blue Note",
            "Level Up"
        ),
        // Runaways S1–S3 (67466)
        "67466:1" to listOf(
            "Reunion",
            "Rewind",
            "Destiny",
            "Fifteen",
            "Kingdom",
            "Metamorphosis",
            "Refraction",
            "Tsunami",
            "Doomsday",
            "Hostile"
        ),
        "67466:2" to listOf(
            "Gimmie Shelter",
            "Radio On",
            "Double Zeros",
            "Old School",
            "Rock Bottom",
            "Bury Another",
            "Last Rites",
            "Past Life",
            "Big Shot",
            "Hostile Takeover",
            "Last Waltz",
            "Earth Angel",
            "Split Up"
        ),
        "67466:3" to listOf(
            "Smoke and Mirrors",
            "The Great Escape",
            "Lord of Lies",
            "Rite of Thunder",
            "Enter the Dreamland",
            "Merry Meet Again",
            "Left-Hand Path",
            "Devil's Torture Chamber (Cloak & Dagger Crossover Pt. 1)",
            "Left Your Eyeballs (Cloak & Dagger Crossover Pt. 2)",
            "Cheat the Gallows"
        )
    )

    private val CROSSOVER_EPISODES: Set<String> = setOf(
        "1403:1:7", "1403:1:8", "1403:1:16", "1403:1:17", "1403:1:20", "1403:1:22",
        "1403:2:19", "1403:2:20", "1403:3:19", "1403:3:20", "1403:4:7", "1403:4:8",
        "1403:4:15", "1403:4:16", "1403:5:18", "1403:5:19", "1403:5:22",
        "1403:7:3", "1403:7:4", "1403:7:13",
        "61889:2:4", "61889:2:13", "62126:1:7", "62126:2:10", "62127:2:6",
        "67466:3:8", "67466:3:9", "66190:2:10",
        "85271:1:4", "85271:1:9", "84958:1:6", "84958:2:6",
        "92782:1:6", "92783:1:8", "88329:1:5", "88329:1:6",
        "138501:1:8", "138501:1:9", "138502:1:5", "138502:1:10",
        "138503:1:6", "138503:1:10", "202555:1:4", "202555:1:9",
        "888:1:17", "888:1:18"
    )

    private val STANDALONE_EPISODES: Set<String> = setOf(
        "1403:1:2", "1403:1:4", "1403:1:6", "1403:1:9", "1403:1:12", "1403:1:15",
        "1403:2:3", "1403:2:6", "1403:2:13",
        "1403:3:4", "1403:3:6", "1403:3:12", "1403:3:14",
        "1403:6:3", "1403:7:2", "1403:7:7",
        "38472:2:4", "38472:2:7", "62127:1:4", "67178:2:4",
        "92783:1:5", "92783:1:6", "92783:1:7", "88329:1:2",
        "91363:1:7", "91363:2:3", "91363:3:4", "138502:1:4"
    )

    /**
     * Curated landmark synopses for pivotal episodes; all other episodes automatically receive
     * a series-and-pacing-aware synopsis so Wave 2 #3 Spoiler-Guarded Per-Episode Synopses work 100% offline.
     */
    private val LANDMARK_SYNOPSES: Map<String, String> = mapOf(
        "85271:1:1" to "Wanda and Vision settle into 1950s suburban Westview while trying to host Vision's boss Mr. Hart for dinner without exposing their powers.",
        "85271:1:4" to "Monica Rambeau returns from the Blip and teams up with FBI Agent Jimmy Woo and Dr. Darcy Lewis outside the Westview Hex anomaly.",
        "85271:1:8" to "Agatha Harkness forces Wanda to relive her memories from Sokovia, HYDRA's Mind Stone experiments, and the creation of the Westview Hex.",
        "85271:1:9" to "Wanda confronts Agatha Harkness and S.W.O.R.D.'s White Vision above Westview, claiming the Darkhold as the Scarlet Witch.",
        "84958:1:6" to "Loki and Sylvie reach the Citadel at the End of Time and confront He Who Remains over the fate of the Sacred Timeline.",
        "84958:2:5" to "As the Temporal Loom shatters realities into spaghetti, Loki learns to control his time-slipping across his friends' branched lives.",
        "84958:2:6" to "Loki sacrifices centuries mastering temporal physics to destroy the Loom and weave the Multiverse branches together as a living Yggdrasil.",
        "1403:1:7" to "Fitz and Ward undertake a Level 8 mission in South Ossetia right before Malekith's Convergence crisis erupts in Greenwich.",
        "1403:1:8" to "Coulson's team cleans up Asgardian debris in Greenwich following Thor: The Dark World and tracks a deadly Berserker staff.",
        "1403:1:16" to "Coulson, Garrett, and Hand close in on the Clairvoyant just as Nick Fury faces HYDRA's infiltration inside the Triskelion.",
        "1403:1:17" to "HYDRA activates its sleeper cells across S.H.I.E.L.D. during the fall of the Triskelion, exposing a traitor inside Coulson's own Bus.",
        "1403:2:19" to "Coulson reunites his original six team members to raid Baron Strucker's Arctic base and transmit Loki's Scepter coordinates to Maria Hill for Avengers: Age of Ultron.",
        "1403:2:20" to "Theta Protocol is revealed as the restored Helicarrier used at Sokovia while Jiaying's Afterlife peace talks with S.H.I.E.L.D. collapse.",
        "1403:3:19" to "Hive attempts to recreate Kree Inhuman experiments while the Sokovia Accords divide Earth's enhanced heroes.",
        "1403:3:20" to "In the wake of Captain America: Civil War, General Talbot demands Coulson register S.H.I.E.L.D.'s undercover Inhuman operatives under the Sokovia Accords.",
        "1403:4:8" to "Coulson, Quake, and Robbie Reyes's Ghost Rider battle Eli Morrow's quantum matter core before Yo-Yo launches her secret Slingshot mission.",
        "1403:4:15" to "Trapped inside the Playground base with Life Model Decoys replacing top agents, Fitz and Simmons struggle to tell who is still human.",
        "1403:4:16" to "Daisy and Simmons jack into Aida's virtual Framework reality, discovering a world where HYDRA rules and Ward is a resistance double agent.",
        "1403:5:18" to "Hale's Confederacy ultimatum collides with Ruby's gravitonium chamber right as Quantum Realm events unfold in Ant-Man and the Wasp.",
        "1403:5:19" to "With Thanos's Black Order assaulting New York, Talbot absorbs the gravitonium and besieges the Lighthouse bunker.",
        "1403:5:22" to "Coulson's team races to stop Graviton from cracking Earth apart in Chicago moments before Thanos's Snap in Wakanda.",
        "1403:7:3" to "Jumping to 1955 Area 51, Coulson's team crosses paths with SSR Chief Daniel Sousa from Agent Carter while hunting Chronicom infiltrators.",
        "1403:7:9" to "With the Zephyr trapped in a collapsing time-storm loop, Daisy and Coulson relive each reset trying to save the crew from Enoch's sacrifice.",
        "1403:7:13" to "Leo Fitz opens a Quantum Realm bridge back to the prime timeline so S.H.I.E.L.D. can defeat the Chronicom fleet.",
        "61889:1:2" to "Badly wounded by the Russians, Matt Murdock is rescued by night nurse Claire Temple and fights through a brutal hallway ambush to save a kidnapped boy.",
        "61889:2:4" to "Frank Castle recounts the Central Park tragedy to Matt Murdock after escaping the Irish mob's torture warehouse.",
        "61889:2:13" to "Daredevil and Elektra make a final rooftop stand against Nobu and the Hand, prompting Claire Temple to leave Metro-General for Harlem.",
        "61889:3:4" to "Disguised as his blind lawyer persona inside Ryker's Island prison, Matt Murdock fights his way out of an eleven-minute Kingpin riot ambush.",
        "62126:1:7" to "Claire Temple arrives in Harlem to treat gunshot traumas while Cottonmouth corners Luke Cage with a Judas bullet.",
        "62126:2:10" to "Danny Rand brings the Iron Fist to Harlem to help Luke Cage dismantle Bushmaster's Nightshade operation.",
        "88329:1:5" to "Yelena Belova confronts Kate Bishop over Natasha's death and texts Eleanor's photo of her secret employer: Wilson Fisk.",
        "92783:1:8" to "Matt Murdock comes to Los Angeles in his gold-and-crimson Daredevil suit, clashing and teaming up with Jennifer Walters.",
        "138502:1:5" to "Genosha celebrates UN recognition with a gala until a catastrophic Wild Sentinel attack shatters mutantkind.",
        "202555:1:4" to "Matt Murdock crosses paths with Frank Castle in his underground armory over corrupt NYPD officers misusing the Punisher skull.",
        "202555:1:9" to "Mayor Wilson Fisk declares martial law across New York City, forcing Daredevil to rally an underground resistance."
    )

    private val SERIES_LABELS: Map<Int, String> = mapOf(
        85271 to "WandaVision",
        88396 to "The Falcon and the Winter Soldier",
        84958 to "Loki",
        91363 to "What If...?",
        88329 to "Hawkeye",
        92749 to "Moon Knight",
        92782 to "Ms. Marvel",
        92783 to "She-Hulk: Attorney at Law",
        114472 to "Secret Invasion",
        122226 to "Echo",
        138501 to "Agatha All Along",
        138502 to "X-Men '97",
        138503 to "Your Friendly Neighborhood Spider-Man",
        202555 to "Daredevil: Born Again",
        114695 to "Ironheart",
        241259 to "Eyes of Wakanda",
        114479 to "Marvel Zombies",
        198178 to "Wonder Man",
        114471 to "I Am Groot",
        61550 to "Agent Carter",
        1403 to "Agents of S.H.I.E.L.D.",
        69060 to "Agents of S.H.I.E.L.D.: Slingshot",
        68716 to "Inhumans",
        61889 to "Daredevil",
        38472 to "Jessica Jones",
        62126 to "Luke Cage",
        62127 to "Iron Fist",
        62285 to "The Defenders",
        67178 to "The Punisher",
        66190 to "Cloak & Dagger",
        67466 to "Runaways",
        4574 to "X-Men: The Animated Series",
        888 to "Spider-Man: The Animated Series"
    )

    fun seriesTitleFor(seriesId: Int): String? = SERIES_LABELS[seriesId]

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
            4574, 888 -> 22 // Classic 90s animated
            138503, 241259 -> 30 // Animated 30m
            91363, 138502, 114479, 198178 -> 33 // Animated / half-hour
            92783 -> 34   // She-Hulk half-hour legal comedy
            85271 -> if (epNum <= 3) 29 else 43
            138501, 122226, 92782 -> 42
            1403, 61550, 68716, 66190 -> 43 // Broadcast / cable 1-hour
            67466, 114695 -> 47
            84958, 88396, 88329, 92749, 114472, 202555 -> 49
            61889, 38472, 62126, 62127, 62285, 67178 -> 54 // Netflix Defenders 1-hour
            else -> null
        }

        val seriesName = SERIES_LABELS[seriesId] ?: "Marvel Series"
        val synopsis = LANDMARK_SYNOPSES[key] ?: when (pacing) {
            EpisodePacingTag.CROSSOVER_TIE_IN ->
                "$seriesName S${seasonNum}E$epNum (\"$title\") directly bridges into a crossover film or sister Marvel series continuity handoff."
            EpisodePacingTag.STANDALONE_CASE ->
                "$seriesName S${seasonNum}E$epNum (\"$title\") focuses on a self-contained character or mission spotlight alongside the main Season $seasonNum arc."
            EpisodePacingTag.CORE_CANON ->
                "$seriesName S${seasonNum}E$epNum (\"$title\") advances the primary Season $seasonNum serialized continuity arc."
        }

        return OfflineEpisodeMeta(
            title = title,
            runtimeMinutes = specificRuntime,
            pacingTag = pacing,
            synopsis = synopsis
        )
    }
}
