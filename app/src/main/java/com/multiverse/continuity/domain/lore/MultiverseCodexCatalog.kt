package com.multiverse.continuity.domain.lore

import com.multiverse.continuity.data.local.entity.TimelineEntryRelation

enum class CodexCategory(val label: String, val sectionSubtitle: String) {
    ORGANIZATION_TEAM(
        label = "Organizations & Teams",
        sectionSubtitle = "TVA, S.H.I.E.L.D., Avengers, Defenders, X-Men, Fantastic Four, DODC, Hand & Spider-Society"
    ),
    CHARACTER_VARIANT(
        label = "Heroes, Villains & Variants",
        sectionSubtitle = "50+ multiverse heroes, Anchor Beings, cosmic threats, and street-level icons"
    ),
    COSMIC_ARTIFACT(
        label = "Relics & Nexus Physics",
        sectionSubtitle = "Darkhold, Infinity Stones, Ten Rings, Vibranium, Adamantium, LMDs & Incursions"
    ),
    NEXUS_LOCATION(
        label = "Realms & Nexus Locations",
        sectionSubtitle = "Wakanda, Kamar-Taj, Knowhere, Quantum Realm, Ta Lo, Madripoor, Westview & The Void"
    )
}

/**
 * Wave 6 #3: Individual watch-gated chapter in a character, organization, or relic's evolution.
 * Only unlocks when [unlockAfterTmdbId] is marked watched (or when Spoiler Shield is toggled off).
 */
data class CodexBioMilestone(
    val unlockAfterTmdbId: String,
    val chapterTitle: String,
    val chapterSummary: String
)

data class CodexProgressiveReport(
    val statusLine: String,
    val visibleBio: String,
    val unlockedChapters: List<CodexBioMilestone>,
    val lockedChaptersCount: Int,
    val isPartiallyShielded: Boolean
)

data class CodexEntry(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CodexCategory,
    val spoilerSafePremise: String,
    val loreSummary: String,
    val appearanceTmdbIds: List<String>,
    val searchKeywords: List<String> = emptyList(),
    val milestones: List<CodexBioMilestone> = emptyList()
) {
    constructor(
        id: String,
        name: String,
        subtitle: String,
        category: CodexCategory,
        loreSummary: String,
        appearanceTmdbIds: List<String>,
        searchKeywords: List<String> = emptyList(),
        milestones: List<CodexBioMilestone> = emptyList()
    ) : this(
        id = id,
        name = name,
        subtitle = subtitle,
        category = category,
        spoilerSafePremise = subtitle,
        loreSummary = loreSummary,
        appearanceTmdbIds = appearanceTmdbIds,
        searchKeywords = searchKeywords,
        milestones = milestones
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
    val featuredTmdbIds: List<String>,
    val spoilerSafeHook: String = rolesSummary,
    val twistGateTmdbId: String? = null
)

data class ContinuityDiscrepancyNote(
    val id: String,
    val title: String,
    val eraTag: String,
    val puzzleSummary: String,
    val officialResolution: String,
    val relatedTmdbIds: List<String>
)

enum class StingerPayoffStatus(val label: String) {
    PAID_OFF("Paid Off"),
    PENDING_DOOMSDAY_CLIMAX("Doomsday / Secret Wars Thread"),
    OPEN_FUTURE_THREAD("Open Future Thread"),
    EPILOGUE_COMEDY("Epilogue / Gag")
}

data class CuratedStingerOverride(
    val status: StingerPayoffStatus,
    val payoffTmdbIds: List<String> = emptyList(),
    val payoffNote: String = ""
)

data class StingerVaultAnalysis(
    val status: StingerPayoffStatus,
    val payoffTmdbIds: List<String>,
    val payoffNote: String,
    val isFullyVerifiedByViewer: Boolean
)

object MultiverseCodexCatalog {

    /**
     * Wave 6 #3: Computes multi-stage spoiler-gated progressive bio + chapter unlock ledger
     * from the active viewer profile's Room watch state.
     *
     * Guarantee: Watching an early appearance (e.g., Iron Man 2008) unlocks early chapters ONLY
     * and never leaks Infinity War, Endgame, Blip, or Multiverse Saga endings while later appearances
     * remain unwatched and [spoilerShieldOn] is enabled.
     */
    fun progressiveReport(
        codex: CodexEntry,
        appearances: List<TimelineEntryRelation>,
        spoilerShieldOn: Boolean = true
    ): CodexProgressiveReport {
        val watched = appearances.filter { it.isWatched }
        val watchedIds = watched.mapTo(HashSet()) { it.catalog.tmdbId }
        val nextUnwatched = appearances.firstOrNull { !it.isWatched }

        val statusLine = when {
            appearances.isEmpty() -> "Catalog appearances synced"
            watched.isEmpty() -> "Unstarted Arc • Begins in ${appearances.first().catalog.title}"
            nextUnwatched == null -> "Arc 100% Complete through ${watched.last().catalog.title}"
            else -> "Seen through ${watched.last().catalog.title} (${watched.size}/${appearances.size}) • Next: ${nextUnwatched.catalog.title}"
        }

        if (!spoilerShieldOn || (appearances.isNotEmpty() && nextUnwatched == null)) {
            return CodexProgressiveReport(
                statusLine = statusLine,
                visibleBio = codex.loreSummary,
                unlockedChapters = codex.milestones,
                lockedChaptersCount = 0,
                isPartiallyShielded = false
            )
        }

        if (watched.isEmpty()) {
            val debutTitle = appearances.firstOrNull()?.catalog?.title ?: "their debut"
            return CodexProgressiveReport(
                statusLine = statusLine,
                visibleBio = "${codex.spoilerSafePremise}. Watch $debutTitle to begin unlocking progressive arc notes.",
                unlockedChapters = emptyList(),
                lockedChaptersCount = codex.milestones.size.coerceAtLeast(if (appearances.isNotEmpty()) 1 else 0),
                isPartiallyShielded = appearances.isNotEmpty()
            )
        }

        // Partially watched arc (0 < watched.size < appearances.size) with Spoiler Shield ON
        if (codex.milestones.isNotEmpty()) {
            val unlocked = codex.milestones.filter { it.unlockAfterTmdbId in watchedIds }
            val lockedCount = (codex.milestones.size - unlocked.size).coerceAtLeast(1)
            val synthesized = if (unlocked.isEmpty()) {
                "${codex.spoilerSafePremise}. Logged ${watched.first().catalog.title}; watch ${nextUnwatched?.catalog?.title ?: "upcoming chapters"} to unlock the next milestone."
            } else {
                unlocked.joinToString(" ") { "[${it.chapterTitle}] ${it.chapterSummary}" }
            }
            return CodexProgressiveReport(
                statusLine = statusLine,
                visibleBio = synthesized,
                unlockedChapters = unlocked,
                lockedChaptersCount = lockedCount,
                isPartiallyShielded = true
            )
        }

        val recentWatchedTitles = watched.takeLast(2).joinToString(" & ") { it.catalog.title }
        val remainingCount = appearances.size - watched.size
        val safePartialSummary = "${codex.spoilerSafePremise}. Progress logged through $recentWatchedTitles — " +
            "$remainingCount later chapter(s) starting with ${nextUnwatched?.catalog?.title ?: "their next appearance"} remain spoiler-shielded."
        return CodexProgressiveReport(
            statusLine = statusLine,
            visibleBio = safePartialSummary,
            unlockedChapters = emptyList(),
            lockedChaptersCount = remainingCount,
            isPartiallyShielded = true
        )
    }

    fun progressiveBio(
        codex: CodexEntry,
        appearances: List<TimelineEntryRelation>,
        spoilerShieldOn: Boolean = true
    ): Pair<String, String> {
        val report = progressiveReport(codex, appearances, spoilerShieldOn)
        return report.statusLine to report.visibleBio
    }

    private val CURATED_STINGER_OVERRIDES: Map<String, CuratedStingerOverride> = mapOf(
        "movie:1726" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:10138", "movie:24428"),
            "Nick Fury's Avengers Initiative pitch pays off directly across Iron Man 2 and The Avengers."
        ),
        "movie:1724" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("short:76122", "movie:24428"),
            "Contextualized by Marvel One-Shot: The Consultant—Coulson & Sitwell sent Stark to guarantee Ross refused Abomination's release."
        ),
        "movie:10138" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("short:76535", "movie:10195"),
            "Coulson's New Mexico arrival leads directly into Thor during Fury's Big Week."
        ),
        "movie:10195" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:24428"),
            "Loki influencing Erik Selvig around the Tesseract opens The Avengers (2012)."
        ),
        "movie:1771" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:24428"),
            "Awakened Steve Rogers joins Nick Fury's 2012 Tesseract crisis."
        ),
        "movie:24428" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:118340", "movie:299536"),
            "Thanos's 'courting death' grin debuts the Infinity Saga's overarching threat; end-credits shawarma epilogue."
        ),
        "movie:68721" to CuratedStingerOverride(
            StingerPayoffStatus.EPILOGUE_COMEDY,
            listOf("movie:99861"),
            "Frames Iron Man 3's narration as Tony venting to a dozing Bruce Banner."
        ),
        "movie:76338" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:118340", "movie:299536"),
            "Entrusting the Aether (Reality Stone) to the Collector on Knowhere sets up Guardians Vol. 1 and Thanos's 2018 raid."
        ),
        "movie:100402" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:99861", "movie:271110"),
            "Introduces Wanda & Pietro Maximoff in Sokovia (Age of Ultron) and Bucky researching his past at the Smithsonian."
        ),
        "movie:118340" to CuratedStingerOverride(
            StingerPayoffStatus.EPILOGUE_COMEDY,
            listOf("tv:114471:s1", "movie:283995"),
            "Potted Baby Groot dancing leads into I Am Groot Ep 1 & Vol. 2; Howard the Duck cameos in the ruined museum."
        ),
        "movie:283995" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299536", "movie:447365"),
            "Ayesha's birthing pod ('Adam') pays off with Adam Warlock in Guardians Vol. 3; Teen Groot carries into Infinity War."
        ),
        "movie:99861" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:284053", "movie:299536"),
            "Thanos claiming the Nidavellir Infinity Gauntlet ('Fine, I'll do it myself') launches his active Stone crusade."
        ),
        "movie:102899" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:271110", "movie:363088"),
            "Hope van Dyne's Wasp suit debuts for Ant-Man and the Wasp; Sam & Steve holding Bucky is an exact scene from Civil War."
        ),
        "movie:271110" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:284054", "movie:315635"),
            "Wakanda sanctuary sets up Black Panther & Bucky's healing; Peter's spider-signal sets up Homecoming."
        ),
        "movie:497698" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("tv:88329:s1", "movie:986056"),
            "Valentina sending Yelena after Clint Barton drives Hawkeye Ep 4–6 and Yelena's alliance in Thunderbolts*."
        ),
        "movie:284054" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299536"),
            "T'Challa opens Wakanda at the UN; Shuri greets a trigger-free 'White Wolf' Bucky Barnes ahead of Infinity War."
        ),
        "movie:315635" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:969681"),
            "Mac Gargan (Scorpion) prison tease pays off in street-level NYC (Your Friendly Neighborhood Spider-Man & Brand New Day)."
        ),
        "movie:284052" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            listOf("movie:284053", "movie:453395"),
            "Thor beer scene splices directly into Ragnarok; Earth-616 Baron Mordo's 'too many sorcerers' crusade remains partially off-screen."
        ),
        "movie:284053" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299536"),
            "Thanos's Sanctuary II looming over the Statesman leads straight into the opening distress call of Infinity War."
        ),
        "movie:363088" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299534"),
            "Scott Lang's Quantum Realm stranding during the Snap becomes the catalyst for Endgame's Time Heist."
        ),
        "movie:299536" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299537", "movie:299534"),
            "Fury's 1990s cosmic pager summons Carol Danvers directly to Avengers Compound."
        ),
        "movie:299537" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:299534"),
            "Carol arriving at Avengers Compound ('Where's Fury?') bridges straight into Endgame Act I; Goose coughs up the Tesseract."
        ),
        "tv:84958:s1" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("tv:84958:s2"),
            "TVA stamp confirms Loki Season 2 immediately following He Who Remains's death."
        ),
        "tv:85271:s1" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:453395", "movie:609681"),
            "Monica's SABER summons leads into The Marvels; Wanda studying the Darkhold while hearing Billy & Tommy drives Multiverse of Madness."
        ),
        "movie:566525" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:1003596", "movie:1003598"),
            "The Ten Rings' mysterious deep-space beacon analyzed by Wong, Banner & Carol converges in Avengers: Doomsday; Xialing rebuilds the Ten Rings."
        ),
        "tv:88396:s1" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            emptyList(),
            "Pardoned Sharon Carter operates inside U.S. intelligence as Madripoor's Power Broker."
        ),
        "movie:429617" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:634649", "tv:114472:s1"),
            "Mysterio unmasking Peter Parker opens No Way Home; Talos & Soren standing in for Fury sets up SABER and Secret Invasion."
        ),
        "movie:524434" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            emptyList(),
            "Eros (Starfox) & Pip board the Domo to locate Arishem's captives; Mahershala Ali's Blade warns Dane Whitman over the Ebony Blade."
        ),
        "movie:335983" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:580489", "movie:324857"),
            "Cletus Kasady prison interview sets up Let There Be Carnage; animated clip previews Into the Spider-Verse."
        ),
        "movie:580489" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:634649", "movie:912649"),
            "Strange's spell transports Eddie & Venom into Earth-616 right before No Way Home."
        ),
        "movie:634649" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:453395", "movie:912649"),
            "Eddie returns home leaving a symbiote drop behind; second teaser previews Doctor Strange in the Multiverse of Madness."
        ),
        "movie:526896" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            emptyList(),
            "Displaced Adrian Toomes (Vulture) proposes a team-up in Sony's alternate universe."
        ),
        "movie:912649" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            emptyList(),
            "Knull vows cosmic vengeance from Klyntar while a surviving symbiote vessel escapes Area 51's ruins."
        ),
        "movie:453395" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:1003596", "movie:1003598"),
            "Clea recruits three-eyed Doctor Strange into the Dark Dimension to stop an active Multiverse Incursion leading into Doomsday."
        ),
        "movie:505642" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            listOf("movie:1003596"),
            "Introduces T'Challa and Nakia's young son Prince Toussaint (T'Challa II) in Haiti as Wakanda's future heir."
        ),
        "movie:616037" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            emptyList(),
            "Zeus dispatches Hercules to hunt Thor; Heimdall welcomes Jane Foster into Valhalla."
        ),
        "movie:640146" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("tv:84958:s2"),
            "Victor Timely's 1893 presentation leads directly into Loki Season 2 Ep 3, after which the reformed TVA monitors Kang variants."
        ),
        "movie:447365" to CuratedStingerOverride(
            StingerPayoffStatus.OPEN_FUTURE_THREAD,
            listOf("movie:1003596"),
            "Rocket's new Guardians protect cosmic frontiers while 'The Legendary Star-Lord Will Return' on Earth."
        ),
        "movie:609681" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:1003596", "movie:1003598"),
            "Kamala recruits Kate Bishop for Young Avengers; Monica wakes in an X-Men lab beside Kelsey Grammer's Beast & Binary ahead of Doomsday!"
        ),
        "movie:36668" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:76170", "movie:127585"),
            "Xavier's transferred consciousness explains his living return in The Wolverine and Days of Future Past."
        ),
        "movie:76170" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:127585"),
            "Magneto & Xavier recruiting Logan at airport security sets up the Sentinel war of Days of Future Past."
        ),
        "movie:127585" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:246655"),
            "Young En Sabah Nur raising pyramids in ancient Egypt directly sets up X-Men: Apocalypse."
        ),
        "movie:383498" to CuratedStingerOverride(
            StingerPayoffStatus.PAID_OFF,
            listOf("movie:533535"),
            "Wade tampering with timelines via Cable's time-slider triggers Mr. Paradox's TVA intervention in Deadpool & Wolverine."
        ),
        "movie:533535" to CuratedStingerOverride(
            StingerPayoffStatus.EPILOGUE_COMEDY,
            emptyList(),
            "TVA monitor footage hilariously vindicates Deadpool's claim about Johnny Storm's rant against Cassandra Nova."
        ),
        "movie:822119" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:1003596", "movie:1003598"),
            "From the Raft, Samuel Sterns warns Sam Wilson of probability equations pointing toward a collision with heroes from other worlds."
        ),
        "movie:986056" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:617126", "movie:1003596"),
            "14 months later inside the Watchtower, the New Avengers detect the Fantastic Four's extra-dimensional ship entering Earth-616 orbit!"
        ),
        "movie:617126" to CuratedStingerOverride(
            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX,
            listOf("movie:1003596", "movie:1003598"),
            "Sue Storm discovers a cloaked Doctor Doom holding his iron mask beside young Franklin Richards—igniting Avengers: Doomsday!"
        )
    )

    /**
     * Wave 6 #4: Classifies any post-credits entry into its Multiverse Payoff Status,
     * resolves linked payoff projects, and checks whether the viewer has verified all scenes.
     */
    fun resolveStingerVaultAnalysis(
        entry: TimelineEntryRelation,
        activeEntries: List<TimelineEntryRelation>
    ): StingerVaultAnalysis {
        val ws = entry.watchState
        val count = entry.catalog.postCreditsCount
        val isVerified = ws?.midCreditsWatched == true && (count < 2 || ws.postCreditsWatched)

        val curated = CURATED_STINGER_OVERRIDES[entry.catalog.tmdbId]
        if (curated != null) {
            return StingerVaultAnalysis(
                status = curated.status,
                payoffTmdbIds = curated.payoffTmdbIds,
                payoffNote = curated.payoffNote,
                isFullyVerifiedByViewer = isVerified
            )
        }

        val graphDownstream = activeEntries
            .filter { entry.catalog.tmdbId in it.catalog.prerequisiteTmdbIds }
            .map { it.catalog.tmdbId }
        val status = when {
            graphDownstream.any { it == "movie:1003596" || it == "movie:1003598" } ->
                StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX
            graphDownstream.isNotEmpty() -> StingerPayoffStatus.PAID_OFF
            else -> StingerPayoffStatus.OPEN_FUTURE_THREAD
        }
        return StingerVaultAnalysis(
            status = status,
            payoffTmdbIds = graphDownstream,
            payoffNote = if (graphDownstream.isNotEmpty()) {
                "Connects directly into downstream continuity prerequisites."
            } else {
                "Open post-credits thread awaiting future Marvel Studios / Multiverse payoff."
            },
            isFullyVerifiedByViewer = isVerified
        )
    }

    val CODEX_ENTRIES: List<CodexEntry> = listOf(
        // ==================== 1. ORGANIZATIONS & TEAMS (20) ====================
        CodexEntry(
            id = "tva_organization",
            name = "Time Variance Authority (TVA)",
            subtitle = "Outside Time & Space • Temporal Loom -> Yggdrasil",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Bureaucratic agency existing outside linear time tasked with monitoring branched timelines and Nexus events",
            loreSummary = "Founded by He Who Remains to prune branched timelines, reformed by Loki and Mobius to safeguard free-will multiverse branches around Loki's Yggdrasil tree, and later challenged by rogue agent Mr. Paradox in the Void.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("tva", "mobius", "paradox", "tempad", "he who remains", "b-15"),
            milestones = listOf(
                CodexBioMilestone("tv:84958:s1", "Sacred Timeline & Citadel", "Exposed as He Who Remains's firewall against Kang variants; pruning ceases when Sylvie shatters the threshold."),
                CodexBioMilestone("tv:84958:s2", "Yggdrasil Reformation", "Loki destroys the Temporal Loom and sustains infinite free-will branches while B-15 and Mobius reform the TVA to protect timelines."),
                CodexBioMilestone("movie:533535", "Paradox's Rogue Cell", "Hunter B-15 shuts down Mr. Paradox's unauthorized Time Ripper operation on Earth-10005.")
            )
        ),
        CodexEntry(
            id = "coulson_shield",
            name = "S.H.I.E.L.D., SSR & S.W.O.R.D.",
            subtitle = "SSR 1946 -> Fury's Big Week -> Project T.A.H.I.T.I. & SABER",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Earth-616's premier strategic intelligence lineage evolving from WWII's SSR into Nick Fury & Phil Coulson's global defense network",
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
            spoilerSafePremise = "Earth-616's frontline superhero coalition assembled to fight threats no single hero could withstand",
            loreSummary = "From the original 2012 Battle of New York roster and Endgame's Time Heist to Sam Wilson rebuilding the Avengers in Brave New World while Valentina's Thunderbolts* become the Watchtower-based New Avengers.",
            appearanceTmdbIds = listOf("movie:24428", "movie:99861", "movie:271110", "movie:299536", "movie:299534", "tv:88396:s1", "movie:497698", "movie:822119", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("avengers", "captain america", "sam wilson", "bucky", "yelena", "thunderbolts", "sentry")
        ),
        CodexEntry(
            id = "defenders_organization",
            name = "The Defenders & NYC Vigilantes",
            subtitle = "Hell's Kitchen, Harlem & Mayor Fisk's Anti-Vigilante Task Force",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Street-level coalition of New York vigilantes defending Hell's Kitchen and Harlem from organized crime and ancient syndicates",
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
            spoilerSafePremise = "Charles Xavier's mutant academy and strike teams fighting for peaceful coexistence across Earth-10005 and Earth-92131",
            loreSummary = "Professor X and Magneto's mutant factions across 1962 First Class, Days of Future Past, Wade Wilson's X-Force, and the 1990s Earth-92131 animated X-Men & Spider-Man crossover blocks leading into X-Men '97 and Doomsday.",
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
            spoilerSafePremise = "Cosmic-ray-empowered explorers Reed Richards, Sue Storm, Johnny Storm, and Ben Grimm",
            loreSummary = "Reed Richards, Sue Storm, Johnny Storm, Ben Grimm, and cosmic-powered young Franklin Richards bridge retro-futuristic 1960s Earth-828 straight into Earth-616 orbit at the end of Thunderbolts*.",
            appearanceTmdbIds = listOf("movie:9738", "movie:1979", "movie:166424", "movie:453395", "movie:533535", "movie:986056", "movie:617126", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("fantastic four", "reed richards", "franklin", "galactus", "johnny storm", "sue storm", "ben grimm")
        ),
        CodexEntry(
            id = "spider_society_organization",
            name = "Spider-Society & Web Warriors",
            subtitle = "Nueva York HQ • Canon Event Guardians",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Interdimensional network of Spider-heroes united across animated and live-action realities",
            loreSummary = "Miguel O'Hara's interdimensional Spider-Society patrolling anomalies across the Spider-Verse while Miles Morales, Gwen Stacy, and 1990s Earth-92131 Spider-Wars paved the original multiverse web.",
            appearanceTmdbIds = listOf("tv:888:s1:e53-65", "movie:324857", "movie:569094", "movie:634649", "tv:138503:s1", "tv:138503:s2"),
            searchKeywords = listOf("spider-society", "miguel o'hara", "gwen stacy", "miles morales")
        ),
        CodexEntry(
            id = "guardians_organization",
            name = "Guardians of the Galaxy",
            subtitle = "Knowhere HQ • Cosmic Outlaws",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Found-family band of interstellar misfits defending the galaxy from Knowhere",
            loreSummary = "Star-Lord, Gamora, Rocket, Groot, Drax, Nebula, Mantis, and Adam Warlock protecting the cosmic frontier across Vol. 1, I Am Groot Ep 1, Vol. 2, Infinity War, Endgame, Holiday Special & Vol. 3.",
            appearanceTmdbIds = listOf("movie:118340", "tv:114471:s1", "movie:283995", "tv:114471:s1:e2-5", "movie:299536", "movie:299534", "special:774752", "movie:447365"),
            searchKeywords = listOf("guardians", "star-lord", "rocket", "groot", "knowhere")
        ),
        CodexEntry(
            id = "hydra_organization",
            name = "HYDRA & Project Insight",
            subtitle = "Red Skull -> Arnim Zola -> Gideon Malick & Hive",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Authoritarian science cult born in WWII that secretly embedded sleepers across global institutions",
            loreSummary = "From Johann Schmidt's WWII Tesseract division and Zola's secret infiltration inside S.H.I.E.L.D. to Project Insight's fall, Baron Strucker's Sokovia experiments, and Ancient Inhuman Hive.",
            appearanceTmdbIds = listOf("movie:1771", "tv:1403:s1:e8-16", "movie:100402", "tv:1403:s1:e17-22", "movie:99861", "tv:1403:s3", "movie:271110", "tv:1403:s4:e16-22", "tv:1403:s7:e5-12"),
            searchKeywords = listOf("hydra", "red skull", "zola", "grant ward", "project insight", "winter soldier")
        ),
        CodexEntry(
            id = "illuminati_838",
            name = "The Illuminati (Earth-838)",
            subtitle = "Professor X, Captain Carter, Black Bolt, Captain Marvel, Reed Richards & Mordo",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Clandestine council of Earth-838's supreme superhuman leaders policing multiversal threats",
            loreSummary = "Earth-838's secret council founded by Stephen Strange to safeguard against multiverse incursions after defeating Thanos on Titan using the Book of Vishanti—before confronting Wanda Maximoff's dreamwalk.",
            appearanceTmdbIds = listOf("tv:91363:s1", "tv:68716:s1", "movie:453395"),
            searchKeywords = listOf("illuminati", "earth-838", "black bolt", "captain carter", "mordo")
        ),
        CodexEntry(
            id = "eternals_celestials",
            name = "The Eternals & Celestials",
            subtitle = "Arishem the Judge • Tiamut Island (Celestial Adamantium)",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Ancient cosmic builders and synthetic guardians stationed on Earth since 5000 BC",
            loreSummary = "Immortal synthetic beings sent to Earth in 5000 BC by Arishem; stopped the Emergence of Tiamut in the Indian Ocean—whose petrified body later yields Earth-616's Adamantium in Brave New World.",
            appearanceTmdbIds = listOf("movie:118340", "movie:524434", "movie:822119"),
            searchKeywords = listOf("eternals", "celestials", "arishem", "tiamut", "sersi", "ikaris", "adamantium")
        ),
        CodexEntry(
            id = "young_avengers_champions",
            name = "Young Avengers / Champions Initiative",
            subtitle = "Kamala Khan, Kate Bishop, Billy Maximoff, Cassie Lang, America Chavez & Riri Williams",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Emerging generation of young Earth-616 heroes stepping up in the wake of the Blip",
            loreSummary = "Next-generation heroes quietly assembling after Kamala Khan recruits Kate Bishop at the end of The Marvels alongside Wiccan, Stature, Ironheart, and America Chavez.",
            appearanceTmdbIds = listOf("tv:85271:s1", "tv:88329:s1", "movie:453395", "tv:92782:s1", "movie:505642", "movie:640146", "movie:609681", "tv:138501:s1", "tv:114461:s1"),
            searchKeywords = listOf("young avengers", "champions", "kamala", "kate bishop", "cassie lang", "billy maximoff", "ironheart")
        ),
        CodexEntry(
            id = "ten_rings_syndicate",
            name = "The Ten Rings Organization",
            subtitle = "Xu Wenwu's Thousand-Year Empire -> Xu Xialing's New Regime",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Clandestine global syndicate operating from the shadows since Iron Man (2008)",
            loreSummary = "Shadow empire wielded by Xu Wenwu for a millennium, impersonated by Aldrich Killian's Mandarin psy-op, and restructured into an elite modern syndicate under Xu Xialing after Ta Lo.",
            appearanceTmdbIds = listOf("movie:1726", "movie:68721", "short:253980", "movie:566525"),
            searchKeywords = listOf("ten rings", "wenwu", "mandarin", "trevor slattery", "xialing")
        ),
        CodexEntry(
            id = "void_resistance",
            name = "The Void Resistance (Pruned Legends)",
            subtitle = "Blade, Elektra, Gambit, X-23 & Human Torch",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Outcast multiverse survivors fighting to survive the wasteland at the End of Time",
            loreSummary = "Forgotten legacy heroes pruned to the End of Time who rally alongside Deadpool and Wolverine to storm Cassandra Nova's Giant-Man compound.",
            appearanceTmdbIds = listOf("movie:36647", "movie:9480", "movie:9947", "movie:9738", "movie:263115", "movie:533535"),
            searchKeywords = listOf("void resistance", "blade", "elektra", "gambit", "x-23", "laura")
        ),
        CodexEntry(
            id = "wakanda_war_dogs",
            name = "Dora Milaje, Hatut Zeraze & War Dogs",
            subtitle = "Okoye, Ayo, Nakia & Ancient Wakandan Artifact Hunters",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Wakanda's elite royal guard and covert global intelligence network",
            loreSummary = "Wakanda's elite protectors spanning centuries in Eyes of Wakanda through the Battle of Wakanda, Talokan's war, and Dora Milaje global operations.",
            appearanceTmdbIds = listOf("tv:241259:s1", "movie:271110", "movie:284054", "movie:299536", "tv:88396:s1", "movie:505642"),
            searchKeywords = listOf("dora milaje", "okoye", "nakia", "eyes of wakanda", "war dogs")
        ),
        CodexEntry(
            id = "damage_control_dodc",
            name = "Department of Damage Control (DODC)",
            subtitle = "Post-2012 Alien Salvage Agency -> Enhanced-Individual Enforcement",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Federal Joint Venture formed with Stark Industries after 2012 New York to clean up Chitauri technology",
            loreSummary = "Originally created to clear Battle of New York wreckage (displacing Adrian Toomes's crew), DODC evolved into an aggressive superhuman enforcement agency investigating Peter Parker, Kamala Khan, She-Hulk, and Simon Williams.",
            appearanceTmdbIds = listOf("movie:315635", "movie:634649", "tv:92782:s1", "tv:92783:s1", "tv:197189:s1"),
            searchKeywords = listOf("damage control", "dodc", "agent cleary", "supermax")
        ),
        CodexEntry(
            id = "the_hand_chaste",
            name = "The Hand & The Chaste",
            subtitle = "Five Banished Fingers of K'un-Lun vs. Stick's Warriors",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Centuries-old shadow war waged beneath Manhattan between immortal mystics and Stick's order",
            loreSummary = "Exiled elders of K'un-Lun (Alexandra, Madame Gao, Bakuto, Murakami, Sowande) harvesting dragon bones beneath Midland Circle for resurrection elixir until Daredevil, Elektra, and The Defenders collapsed their headquarters.",
            appearanceTmdbIds = listOf("movie:9947", "tv:61889:s1", "tv:61889:s2:e5-13", "tv:62127:s1", "tv:62285:s1"),
            searchKeywords = listOf("the hand", "stick", "chaste", "madame gao", "black sky", "midland circle")
        ),
        CodexEntry(
            id = "ravagers_nova_corps",
            name = "The Ravagers & Nova Corps",
            subtitle = "Yondu's Cosmic Buccaneers, Stakar's Clans & Xandar Defense",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Interstellar syndicate clans and Xandar's planetary peacekeeping fleet",
            loreSummary = "Spanning Yondu Udonta and Kraglin's Eclector crew, Stakar Ogord's original Ravager captains, and Nova Prime's Xandar fleet—whose decimation yielded Thanos's Power Stone in 2018.",
            appearanceTmdbIds = listOf("movie:118340", "movie:283995", "movie:299536", "movie:447365"),
            searchKeywords = listOf("ravagers", "yondu", "kraglin", "nova corps", "xandar", "stakar")
        ),
        CodexEntry(
            id = "red_room_widows",
            name = "The Red Room & Black Widow Program",
            subtitle = "Leviathan Origins -> Dreykov's Airborne Fortress -> Freed Widows",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Covert espionage academy traced from post-WWII Dottie Underwood to Natasha and Yelena",
            loreSummary = "Rooted in 1940s Leviathan conditioning seen in Agent Carter, industrialized into chemical mind-control by General Dreykov, and dismantled in 2016 by Natasha Romanoff, Yelena Belova, Melina Vostokoff, and Red Guardian.",
            appearanceTmdbIds = listOf("tv:61550:s1", "movie:99861", "movie:497698", "tv:88329:s1", "movie:986056"),
            searchKeywords = listOf("red room", "dreykov", "taskmaster", "dottie underwood", "melina", "red guardian")
        ),
        CodexEntry(
            id = "weapon_x_essex",
            name = "Weapon X, Alkali Lake & Transigen",
            subtitle = "Stryker's Adamantium Program -> Ajax's Workshop -> X-23 Clones",
            category = CodexCategory.ORGANIZATION_TEAM,
            spoilerSafePremise = "Clandestine Earth-10005 military-industrial programs weaponizing mutant healing and genetics",
            loreSummary = "William Stryker's Alkali Lake Adamantium bonding on Wolverine spawned decades of black-budget mutant experiments culminating in Wade Wilson's Workshop transformation and Transigen's creation of Laura (X-23).",
            appearanceTmdbIds = listOf("movie:36658", "movie:2080", "movie:127585", "movie:246655", "movie:293660", "movie:263115"),
            searchKeywords = listOf("weapon x", "stryker", "alkali lake", "transigen", "x-23")
        ),

        // ==================== 2. HEROES, VILLAINS & VARIANTS (53) ====================
        CodexEntry(
            id = "iron_man_stark",
            name = "Iron Man (Tony Stark)",
            subtitle = "Earth-616 Founding Avenger • Mark I -> Mark LXXXV",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Billionaire engineer whose 2008 armored escape launched Earth-616's modern age of heroes",
            loreSummary = "Genius inventor whose 2008 cave escape launched the modern age of heroes, funded the Avengers, solved time-space GPS for the Time Heist, and snapped Thanos's army out of existence in 2023.",
            appearanceTmdbIds = listOf("movie:1726", "movie:1724", "movie:10138", "movie:24428", "movie:68721", "movie:99861", "movie:271110", "movie:315635", "movie:299536", "movie:299534"),
            searchKeywords = listOf("iron man", "tony stark", "jarvis", "stark"),
            milestones = listOf(
                CodexBioMilestone("movie:1726", "2008 Mark I Awakening", "Escapes the Ten Rings in Afghanistan, shuts down Stark weapons manufacturing, and declares 'I am Iron Man.'"),
                CodexBioMilestone("movie:24428", "Battle of New York", "Guides a nuclear missile through Loki's Chitauri portal, sparking lifelong obsession with planetary defense."),
                CodexBioMilestone("movie:99861", "Ultron & Sokovia", "Attempts to build 'a suit of armor around the world' with Banner, inadvertently birthing Ultron and Vision."),
                CodexBioMilestone("movie:271110", "Accords & Mentor", "Champions the Sokovia Accords, fractures with Steve Rogers over Bucky, and mentors young Peter Parker."),
                CodexBioMilestone("movie:299536", "Titan Duel", "Fights Thanos head-on on Titan with bleeding-edge Mark L nanotech and survives the Snap alongside Nebula."),
                CodexBioMilestone("movie:299534", "Time-Heist & Final Snap", "Raises daughter Morgan, cracks Mobius-strip Quantum GPS, and wields the Nano Gauntlet to save the universe.")
            )
        ),
        CodexEntry(
            id = "steve_rogers",
            name = "Captain America (Steve Rogers)",
            subtitle = "WWII Super-Soldier • Shield Bearer -> Time-Heist Keeper",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Brooklyn volunteer transformed by Dr. Erskine's 1943 serum into the moral compass of the Avengers",
            loreSummary = "Transformed by Dr. Erskine's serum in 1943, thawed after 70 years on ice, exposed HYDRA inside S.H.I.E.L.D., wielded Mjolnir against Thanos, and passed the vibranium shield to Sam Wilson.",
            appearanceTmdbIds = listOf("movie:1771", "movie:24428", "movie:100402", "movie:99861", "movie:271110", "movie:299536", "movie:299534"),
            searchKeywords = listOf("steve rogers", "captain america", "first avenger"),
            milestones = listOf(
                CodexBioMilestone("movie:1771", "1943 SSR & Valkyrie Crash", "Stops Red Skull's Tesseract bomber by ditching in the Arctic before waking in 21st-century Manhattan."),
                CodexBioMilestone("movie:100402", "Fall of S.H.I.E.L.D.", "Uncovers Arnim Zola's HYDRA infiltration alongside Natasha and Sam Wilson while refusing to give up on Bucky."),
                CodexBioMilestone("movie:271110", "Nomad Underground", "Rejects government oversight of the Avengers, goes underground after Siberia, and defends Wakanda in 2018."),
                CodexBioMilestone("movie:299534", "Worthy & Legacy", "Summons Mjolnir against Thanos, returns all six Stones across time, lives out a life with Peggy, and entrusts the shield to Sam.")
            )
        ),
        CodexEntry(
            id = "thor_odinson",
            name = "Thor Odinson",
            subtitle = "God of Thunder • Mjolnir & Stormbreaker",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Crown warrior of Asgard sworn to protect the Nine Realms and Midgard",
            loreSummary = "Asgardian prince humbled on Earth during Fury's Big Week, survived Ragnarok and Thanos's snap, forged Stormbreaker at Nidavellir, and adopted Love after defeating Gorr the God Butcher.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:76338", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:616037"),
            searchKeywords = listOf("thor", "odinson", "mjolnir", "stormbreaker", "asgard"),
            milestones = listOf(
                CodexBioMilestone("movie:10195", "New Mexico Worthiness", "Reclaims Mjolnir through humility in Puente Antiguo and joins Earth's Avengers against Loki."),
                CodexBioMilestone("movie:284053", "Ragnarok Awakening", "Loses Mjolnir and an eye to Hela, unlocks his innate lightning power, and orders Surtur to destroy Asgard to save its people."),
                CodexBioMilestone("movie:299536", "Nidavellir & Stormbreaker", "Endures the full force of a neutron star to forge Stormbreaker after Thanos attacks the Statesman."),
                CodexBioMilestone("movie:616037", "Eternity & Love", "Crowns Valkyrie king of New Asgard, fights beside Mighty Thor Jane Foster, and raises Gorr's resurrected daughter Love.")
            )
        ),
        CodexEntry(
            id = "bruce_banner_hulk",
            name = "Bruce Banner (Smart Hulk)",
            subtitle = "Gamma Physicist • Sakaar Champion -> Time-Heist Snapper",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Brilliant biochemist balancing seven PhDs against an unstoppable gamma-irradiated alter ego",
            loreSummary = "Exposed to gamma radiation replicating the Super-Soldier Serum, fought on Sakaar in Ragnarok, merged brain and brawn into Smart Hulk, undid the Blip, and trained cousin Jennifer Walters.",
            appearanceTmdbIds = listOf("movie:1724", "movie:24428", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:566525", "tv:92783:s1"),
            searchKeywords = listOf("hulk", "bruce banner", "gamma", "skarr")
        ),
        CodexEntry(
            id = "black_widow_natasha",
            name = "Black Widow (Natasha Romanoff)",
            subtitle = "Red Room Defector -> Avengers Anchor",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Master S.H.I.E.L.D. operative and founding Avenger determined to clear the red in her ledger",
            loreSummary = "Recruited by Clint Barton into S.H.I.E.L.D., dismantled General Dreykov's airborne Red Room alongside sister Yelena Belova, held the Avengers together during the Blip, and gave her life on Vormir.",
            appearanceTmdbIds = listOf("movie:10138", "movie:24428", "movie:100402", "movie:99861", "movie:271110", "movie:497698", "movie:299536", "movie:299534"),
            searchKeywords = listOf("black widow", "natasha romanoff", "red room"),
            milestones = listOf(
                CodexBioMilestone("movie:24428", "Founding Avenger", "Outmaneuvers Loki during interrogation and closes the Tesseract portal over Manhattan."),
                CodexBioMilestone("movie:100402", "Dumping HYDRA's Secrets", "Leaks all classified S.H.I.E.L.D. and HYDRA archives onto the public internet to bring down Pierce."),
                CodexBioMilestone("movie:497698", "Shattering the Red Room", "Reunites with Yelena, Alexei, and Melina in 2016 to destroy Dreykov's sky fortress and free Widows worldwide."),
                CodexBioMilestone("movie:299534", "Blip Commander & Vormir", "Leads the Avengers network for five years before sacrificing herself on Vormir so Clint can bring home the Soul Stone.")
            )
        ),
        CodexEntry(
            id = "hawkeye_barton",
            name = "Hawkeye (Clint Barton) & Kate Bishop",
            subtitle = "Avenger Archer & Protégé",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Founding Avengers marksman and his sharpshooting NYC successor Kate Bishop",
            loreSummary = "Founding Avenger who operated as Ronin during the five-year Blip before partnering with young archer Kate Bishop in New York against the Tracksuit Mafia, Maya Lopez, and Wilson Fisk.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:99861", "movie:271110", "movie:299534", "tv:88329:s1", "movie:609681"),
            searchKeywords = listOf("hawkeye", "clint barton", "kate bishop", "ronin")
        ),
        CodexEntry(
            id = "sam_wilson_cap",
            name = "Captain America (Sam Wilson)",
            subtitle = "Falcon -> Earth-616 Captain America",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Former USAF pararescueman and trusted wingman to Steve Rogers",
            loreSummary = "Former pararescueman who stood by Steve Rogers during HYDRA's uprising, claimed the mantle of Captain America, and stopped Samuel Sterns & Red Hulk's Adamantium crisis in Brave New World.",
            appearanceTmdbIds = listOf("movie:100402", "movie:99861", "movie:102899", "movie:271110", "movie:299536", "movie:299534", "tv:88396:s1", "movie:822119", "movie:1003596"),
            searchKeywords = listOf("sam wilson", "falcon", "captain america", "joaquin torres"),
            milestones = listOf(
                CodexBioMilestone("movie:100402", "EXO-7 Falcon Debut", "Answers Steve Rogers's call in Washington, D.C. to bring down Project Insight's Helicarriers."),
                CodexBioMilestone("tv:88396:s1", "Claiming the Shield", "Honors Isaiah Bradley's forgotten history and takes flight in Wakandan vibranium wings as Earth-616's Captain America."),
                CodexBioMilestone("movie:822119", "Celestial Island & New Avengers", "Talks down gamma-transformed President Ross in Washington, D.C. and moves to rebuild the Avengers ahead of Sterns's multiverse warning.")
            )
        ),
        CodexEntry(
            id = "bucky_barnes",
            name = "Winter Soldier (Bucky Barnes)",
            subtitle = "Howling Commando -> Wakandan White Wolf -> Congressman & New Avenger",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Steve Rogers's lifelong Brooklyn friend from the 107th Infantry Regiment",
            loreSummary = "Brainwashed HYDRA assassin freed from his trigger words in Wakanda, fought alongside Sam Wilson, won election to Congress, and rallied the Thunderbolts* / New Avengers against the Void.",
            appearanceTmdbIds = listOf("movie:1771", "movie:100402", "movie:271110", "movie:284054", "movie:299536", "movie:299534", "tv:88396:s1", "movie:822119", "movie:986056", "movie:1003596"),
            searchKeywords = listOf("bucky", "winter soldier", "white wolf"),
            milestones = listOf(
                CodexBioMilestone("movie:100402", "The Asset", "Revealed alive after 70 years of HYDRA cryo-brainwashing before pulling Steve from the Potomac."),
                CodexBioMilestone("movie:284054", "Wakandan Deprogramming", "Shuri erases Arnim Zola's trigger words, earning Bucky the title 'White Wolf.'"),
                CodexBioMilestone("tv:88396:s1", "Making Amends", "Completes his atonement notebook alongside Sam Wilson after stopping the Flag Smashers."),
                CodexBioMilestone("movie:986056", "Watchtower New Avenger", "Unites Yelena, John Walker, Ghost, and Red Guardian to pull Bob Reynolds back from The Void.")
            )
        ),
        CodexEntry(
            id = "yelena_belova",
            name = "Yelena Belova (White Widow)",
            subtitle = "Red Room Liberator -> New Avengers Field Lead",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Elite Black Widow operative and Natasha Romanoff's sharp-witted adoptive younger sister",
            loreSummary = "Freed surviving Black Widows across the globe, confronted Clint Barton over Natasha's death after being blipped for five years, and led the Thunderbolts* into Bob Reynolds's Void mindscape.",
            appearanceTmdbIds = listOf("movie:497698", "tv:88329:s1", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("yelena", "yelena belova", "red guardian", "alexei"),
            milestones = listOf(
                CodexBioMilestone("movie:497698", "Antidote & Red Room Fall", "Broken free from chemical mind-control, helps Natasha bring down Dreykov before setting off to free Widows worldwide."),
                CodexBioMilestone("tv:88329:s1", "NYC Christmas Reckoning", "Vanishes in the 2018 Snap instantly from her perspective, learns of Natasha's death, and ultimately spares Clint Barton."),
                CodexBioMilestone("movie:986056", "New Avengers Leader", "Survives Valentina's O.X.E. incinerator trap, reaches Bob inside The Void, and anchors the Watchtower New Avengers.")
            )
        ),
        CodexEntry(
            id = "sentry_bob_void",
            name = "The Sentry / The Void (Bob Reynolds)",
            subtitle = "Project Sentry Golden Guardian & Shadow Entity",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Mysterious survivor discovered inside Valentina Allegra de Fontaine's O.X.E. vault",
            loreSummary = "Sole survivor of O.X.E. Group's superhuman trials possessing the power of a million exploding suns—balanced precariously against his trauma-manifested shadow entity, The Void.",
            appearanceTmdbIds = listOf("movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("sentry", "bob reynolds", "the void", "valentina")
        ),
        CodexEntry(
            id = "doom",
            name = "Doctor Doom (Victor von Doom)",
            subtitle = "Multiverse Saga Arch-Threat • Earth-828 / Latveria",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Armored sovereign sorcerer-scientist of Latveria standing at the center of the Multiverse climax",
            loreSummary = "Teased in The Fantastic Four: First Steps kneeling beside Franklin Richards in the Baxter Building before sparking the multiverse collision of Avengers: Doomsday and Battleworld in Secret Wars.",
            appearanceTmdbIds = listOf("movie:9738", "movie:1979", "movie:166424", "movie:617126", "movie:986056", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("doom", "victor von doom", "latveria", "battleworld")
        ),
        CodexEntry(
            id = "loki",
            name = "Loki (God of Stories)",
            subtitle = "Earth-616 -> 2012 Branched Variant -> TVA Yggdrasil",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Asgardian God of Mischief torn between resentment of Odin's throne and devotion to his brother Thor",
            loreSummary = "Redeemed himself aboard the Statesman on Earth-616 while his 2012 Time-Heist variant escaped with the Tesseract, mastered time-slipping, and took his lonely throne physically sustaining the Multiverse Yggdrasil tree.",
            appearanceTmdbIds = listOf("movie:10195", "movie:24428", "movie:76338", "movie:284053", "movie:299536", "movie:299534", "tv:84958:s1", "tv:84958:s2", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("loki", "sylvie", "yggdrasil", "tva"),
            milestones = listOf(
                CodexBioMilestone("movie:24428", "Chitauri Invasion", "Leads Thanos's army against New York using the Mind-Stone Scepter before capture by the Avengers."),
                CodexBioMilestone("movie:299536", "Sun Shines Again", "Stands beside Thor during Ragnarok and gives his Earth-616 life defying Thanos aboard the Statesman."),
                CodexBioMilestone("tv:84958:s1", "Variant L1130 & TVA", "2012 Loki steals the Tesseract during the Time Heist, witnesses his Prime future in TVA archives, and confronts He Who Remains with Sylvie."),
                CodexBioMilestone("tv:84958:s2", "Throne of Yggdrasil", "Spends centuries learning temporal physics, destroys the Loom, and weaves infinite dying timelines into a living Multiverse tree.")
            )
        ),
        CodexEntry(
            id = "wolverine",
            name = "Wolverine (Logan & Variants)",
            subtitle = "Earth-10005 Anchor Being & Void Variant",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Centuries-old mutant survivor equipped with a regenerative healing factor and Adamantium claws",
            loreSummary = "James Howlett's 2029 sacrifice in Logan triggered the slow decay of Earth-10005 until Wade Wilson recruited a guilt-ridden variant Wolverine to save the timeline from Cassandra Nova's Time Ripper.",
            appearanceTmdbIds = listOf("movie:36657", "movie:36658", "movie:36668", "movie:2080", "movie:49538", "movie:76170", "movie:127585", "movie:246655", "movie:263115", "tv:4574:s1", "tv:138502:s1", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("wolverine", "logan", "anchor being", "adamantium", "x-23"),
            milestones = listOf(
                CodexBioMilestone("movie:36658", "Alkali Lake Past", "Joins Xavier's X-Men and confronts William Stryker at the dam where Adamantium was bonded to his bones."),
                CodexBioMilestone("movie:127585", "1973 Timeline Reset", "Has his consciousness sent back from 2023 to 1973 to unite young Xavier and Magneto and prevent the Sentinel apocalypse."),
                CodexBioMilestone("movie:263115", "2029 Farewell", "Protects young clone daughter Laura (X-23) across the border in a heroic final stand as Earth-10005's Anchor Being."),
                CodexBioMilestone("movie:533535", "Yellow-Suit Variant", "A haunted variant Logan answers X-23's faith, dons the Wolverine cowl beside Deadpool, and stabilizes Earth-10005.")
            )
        ),
        CodexEntry(
            id = "deadpool",
            name = "Deadpool (Wade Wilson)",
            subtitle = "Earth-10005 Merc with a Mouth • Cable's Time-Slider",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Fourth-wall-breaking regenerative mercenary operating out of Earth-10005",
            loreSummary = "Used Cable's time-travel device across timelines before Mr. Paradox's TVA cell pulled him into the Void alongside Wolverine, Blade, Elektra, Gambit, X-23, and Johnny Storm.",
            appearanceTmdbIds = listOf("movie:2080", "movie:293660", "movie:383498", "movie:533535", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("deadpool", "wade wilson", "x-force", "paradox"),
            milestones = listOf(
                CodexBioMilestone("movie:293660", "Workshop Origin", "Survives Ajax's mutant-triggering torture with an accelerated healing factor and rescues Vanessa."),
                CodexBioMilestone("movie:383498", "X-Force & Time-Slider", "Forms X-Force to save Russell and uses Cable's repaired time-slider to rewrite Vanessa and Peter's fates."),
                CodexBioMilestone("movie:533535", "Marvel Jesus & The Void", "Refuses to let Mr. Paradox prune Earth-10005, teams with a variant Wolverine, and short-circuits Cassandra Nova's Time Ripper.")
            )
        ),
        CodexEntry(
            id = "spidermen",
            name = "Spider-Men Across the Multiverse",
            subtitle = "Earth-616, Earth-96283, Earth-120703, Earth-1610 & Earth-86445",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Totemic web-slingers balancing everyday responsibility against superhuman sacrifice across realities",
            loreSummary = "Three live-action Peter Parkers united at the Statue of Liberty in No Way Home—leaving Earth-616 Peter erased from everyone's memory heading into Brand New Day—while Miles Morales challenges Miguel O'Hara's canon laws.",
            appearanceTmdbIds = listOf("movie:557", "movie:558", "movie:559", "movie:1930", "movie:102382", "movie:271110", "movie:315635", "movie:299536", "movie:299534", "movie:429617", "movie:634649", "movie:324857", "movie:569094", "tv:138503:s1", "tv:138503:s2", "movie:969681", "movie:1003598"),
            searchKeywords = listOf("spider-man", "peter parker", "miles morales", "miguel"),
            milestones = listOf(
                CodexBioMilestone("movie:315635", "Friendly Neighborhood Avenger", "Recruited by Tony Stark in Berlin, defeats Vulture without the Stark suit, and initially turns down an Avengers press debut."),
                CodexBioMilestone("movie:429617", "Mysterio Unmasking", "Defeats Quentin Beck's drone illusions in London, only for J. Jonah Jameson to broadcast Peter's secret identity worldwide."),
                CodexBioMilestone("movie:634649", "Three-Peter Cure & Memory Wipe", "Unites with Earth-96283 and Earth-120703 Peter Parkers to cure five multiverse villains before Strange erases knowledge of Peter Parker.")
            )
        ),
        CodexEntry(
            id = "wanda",
            name = "Scarlet Witch & Vision Family",
            subtitle = "Wanda, Vision, Billy Maximoff & Agatha Harkness",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Sokovian chaos-magic wielder Wanda Maximoff and Mind-Stone synthezoid Vision",
            loreSummary = "From Sokovia and Westview's Hex to Mount Wundagore's destruction of every Darkhold, Billy Maximoff walking the Witches' Road in Agatha All Along, and White Vision's awakening in VisionQuest.",
            appearanceTmdbIds = listOf("movie:100402", "movie:99861", "movie:271110", "movie:299536", "movie:299534", "tv:85271:s1", "movie:453395", "tv:138501:s1", "tv:226637:s1"),
            searchKeywords = listOf("wanda", "scarlet witch", "vision", "agatha", "wiccan", "billy"),
            milestones = listOf(
                CodexBioMilestone("movie:99861", "Sokovia & Vision's Birth", "Breaks from Ultron beside Pietro to join the Avengers as Vision awakens bearing the Mind Stone."),
                CodexBioMilestone("tv:85271:s1", "The Westview Hex", "Grief-stricken Wanda manifests sitcom reality, twins Billy & Tommy, and claims the Scarlet Witch mantle against Agatha while White Vision departs with restored memories."),
                CodexBioMilestone("movie:453395", "Wundagore Destruction", "Corrupted by the Darkhold in pursuit of her sons across Earth-838, Wanda breaks free and destroys Mount Wundagore and every Darkhold across the multiverse."),
                CodexBioMilestone("tv:138501:s1", "Wiccan & The Witches' Road", "Billy Maximoff's reincarnated soul teams with spectral guide Agatha Harkness to search for brother Tommy.")
            )
        ),
        CodexEntry(
            id = "strange",
            name = "Doctor Strange & Clea",
            subtitle = "Master of the Mystic Arts • Incursion Walker",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Brilliant neurosurgeon drawn to Kamar-Taj in Kathmandu after a career-ending crash",
            loreSummary = "Mastered the Time Stone against Dormammu, engineered the single winning Endgame timeline out of 14,000,605 futures, protected America Chavez across Earth-838, and departed into the Dark Dimension with Clea to fix an incursion.",
            appearanceTmdbIds = listOf("movie:284052", "movie:284053", "movie:299536", "movie:299534", "tv:91363:s1", "movie:634649", "movie:453395", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("doctor strange", "stephen strange", "clea", "wong"),
            milestones = listOf(
                CodexBioMilestone("movie:284052", "Dormammu Bargain", "Traps Dormammu in an infinite Time-Stone loop to save the Hong Kong Sanctum and Earth-616."),
                CodexBioMilestone("movie:299536", "14,000,605 Futures", "Surrenders the Time Stone on Titan to spare Tony Stark—knowing it is the sole path to Thanos's ultimate defeat."),
                CodexBioMilestone("movie:453395", "Third Eye & Clea's Rift", "Dreamwalks to save America Chavez, manifests a third eye, and follows Clea through a rift to stop a multiverse incursion.")
            )
        ),
        CodexEntry(
            id = "daredevil_kingpin",
            name = "Daredevil & Mayor Wilson Fisk (Kingpin)",
            subtitle = "Earth-616 Hell's Kitchen -> NYC Martial Law",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Blind Hell's Kitchen defense lawyer Matt Murdock and ruthless crime titan Wilson Fisk",
            loreSummary = "Matt Murdock and Wilson Fisk's decade-long rivalry spanning Netflix's interleaved Defenders episode arcs through No Way Home, Hawkeye, She-Hulk, Echo, and Mayor Fisk's Anti-Vigilante Task Force in Daredevil: Born Again S1–S3.",
            appearanceTmdbIds = listOf("tv:61889:s1", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:62285:s1", "tv:61889:s3", "movie:634649", "tv:88329:s1", "tv:92783:s1", "tv:122226:s1", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3"),
            searchKeywords = listOf("daredevil", "matt murdock", "kingpin", "wilson fisk"),
            milestones = listOf(
                CodexBioMilestone("tv:61889:s1", "Devil of Hell's Kitchen", "Matt Murdock exposes Wilson Fisk's post-Incident real-estate cartel and puts him in Ryker's Island."),
                CodexBioMilestone("tv:61889:s3", "Presidential Hotel Truce", "Surviving Midland Circle, Matt defeats Bullseye and forces Fisk back to prison under threat against Vanessa."),
                CodexBioMilestone("tv:88329:s1", "Post-Blip Resurgence", "Matt clears Peter Parker's charges while Fisk rebuilds his NYC syndicate before facing Maya Lopez."),
                CodexBioMilestone("tv:202555:s1", "Mayor Fisk & Martial Law", "Elected Mayor of New York City, Fisk outlaws masked vigilantes, forcing Matt Murdock to assemble a street-level resistance.")
            )
        ),
        CodexEntry(
            id = "punisher_castle",
            name = "The Punisher (Frank Castle)",
            subtitle = "Marine Force Recon Veteran • One-Man War on Crime",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Decorated Force Recon veteran waging an uncompromising campaign against the syndicates behind his family's murder",
            loreSummary = "Collided with Matt Murdock on Hell's Kitchen rooftops in Daredevil S2, uncovered Operation Cerberus in The Punisher S1–S2, and returns against corrupt cops misusing his skull symbol in Born Again & Brand New Day.",
            appearanceTmdbIds = listOf("movie:8867", "movie:7220", "movie:13056", "tv:61889:s2", "tv:61889:s2:e5-13", "tv:67178:s1", "tv:67178:s2", "tv:202555:s1", "tv:202555:s2", "movie:969681"),
            searchKeywords = listOf("punisher", "frank castle", "jigsaw", "billy russo")
        ),
        CodexEntry(
            id = "jessica_jones_alias",
            name = "Jessica Jones (Alias Investigations)",
            subtitle = "Hell's Kitchen Private Investigator • Defender",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Sardonic super-strong private investigator running Alias Investigations in Manhattan",
            loreSummary = "Hard-boiled powered PI who broke free from Kilgrave's mind control, fought alongside Daredevil, Luke Cage, and Iron Fist against The Hand, and returns to Daredevil's side in Born Again Season 2.",
            appearanceTmdbIds = listOf("tv:38472:s1", "tv:62285:s1", "tv:38472:s2", "tv:38472:s3", "tv:202555:s2"),
            searchKeywords = listOf("jessica jones", "kilgrave", "alias", "trish walker")
        ),
        CodexEntry(
            id = "luke_cage_harlem",
            name = "Luke Cage (Power Man)",
            subtitle = "Hero of Harlem -> Boss of Harlem's Paradise",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Bulletproof protector of Harlem created by an experimental Seagate Prison cellular treatment",
            loreSummary = "Unbreakable hero of Harlem whose interleaved seasons cross directly with Claire Temple, Danny Rand (Heroes for Hire), Cottonmouth, Mariah Stokes, and Bushmaster.",
            appearanceTmdbIds = listOf("tv:38472:s1", "tv:62126:s1", "tv:62126:s1:e7-13", "tv:62285:s1", "tv:62126:s2", "tv:62126:s2:e11-13"),
            searchKeywords = listOf("luke cage", "harlem", "cottonmouth", "claire temple")
        ),
        CodexEntry(
            id = "shang_chi",
            name = "Shang-Chi",
            subtitle = "Master of Ta Lo Martial Arts & Bearer of the Ten Rings",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Heir to Xu Wenwu's training living undercover in San Francisco until the Ten Rings resurface",
            loreSummary = "Confronted his father Xu Wenwu in the mystical realm of Ta Lo, defeated the Dweller-in-Darkness with the Great Protector, claimed the cosmic-signaling Ten Rings, and linked up with Wong, Banner, and Carol Danvers.",
            appearanceTmdbIds = listOf("movie:566525", "tv:91363:s3", "tv:138504:s1", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("shang-chi", "katy", "ta lo", "wenwu")
        ),
        CodexEntry(
            id = "moon_knight_khonshu",
            name = "Moon Knight (Marc Spector / Steven Grant / Jake Lockley)",
            subtitle = "Fist of Khonshu • Midnight Mission",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "London museum gift-shop clerk Steven Grant discovering a shared body with mercenary Marc Spector",
            loreSummary = "Avatar of the Egyptian moon god Khonshu balancing dissociative alters Marc Spector, Steven Grant, and hidden enforcer Jake Lockley while stopping Arthur Harrow from unleashing Ammit.",
            appearanceTmdbIds = listOf("tv:92749:s1", "tv:91363:s3"),
            searchKeywords = listOf("moon knight", "marc spector", "steven grant", "jake lockley", "khonshu")
        ),
        CodexEntry(
            id = "black_panther_wakanda",
            name = "Black Panther (T'Challa & Shuri)",
            subtitle = "Protectors of Wakanda & Heart-Shaped Herb Legacy",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Royal mantle and Bast-blessed guardian lineage defending the sovereign vibranium nation of Wakanda",
            loreSummary = "King T'Challa opened Wakanda's vibranium borders to the world before Princess Shuri synthesized a new Heart-Shaped Herb to defend Wakanda and forge a lasting truce with Namor's Talokan.",
            appearanceTmdbIds = listOf("movie:271110", "movie:284054", "movie:299536", "movie:299534", "movie:505642", "movie:1003596"),
            searchKeywords = listOf("black panther", "t'challa", "shuri", "mbaku"),
            milestones = listOf(
                CodexBioMilestone("movie:271110", "Vengeance Turned Mercy", "Hunts Zemo across Europe for King T'Chaka's death, refuses to let vengeance consume him, and shelters Bucky."),
                CodexBioMilestone("movie:284054", "Opening Wakanda", "Overcomes Erik Killmonger's challenge and reveals Wakanda's true technology to the United Nations."),
                CodexBioMilestone("movie:505642", "Shuri's Mantle & Talokan Peace", "Mourning T'Challa and Queen Ramonda, Shuri recreates the Heart-Shaped Herb, spares Namor, and meets nephew Prince Toussaint.")
            )
        ),
        CodexEntry(
            id = "namor_kukulkan",
            name = "Namor (K'uk'ulkan of Talokan)",
            subtitle = "Mutant Sub-Mariner • Feathered Serpent God",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Winged-ankled ruler of an ancient underwater Mesoamerican civilization enriched by vibranium",
            loreSummary = "Centuries-old vibranium-mutated ruler of Talokan who clashed with—and later forged a strategic alliance alongside—Shuri's Wakanda ahead of global and multiversal conflict.",
            appearanceTmdbIds = listOf("movie:505642", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("namor", "talokan", "mutant", "sub-mariner")
        ),
        CodexEntry(
            id = "captain_marvel_monica_kamala",
            name = "Captain Marvel, Monica Rambeau & Ms. Marvel",
            subtitle = "Carol Danvers, Photon (Stranded in X-Men Reality) & Kamala Khan",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Light-energy trio linking USAF pilot Carol Danvers, S.W.O.R.D. astronaut Monica Rambeau, and Jersey City hero Kamala Khan",
            loreSummary = "Quantum-entangled trio whose battle with Dar-Benn ended with Monica Rambeau sealing a spacetime tear from the other side—awakening in an X-Men medical lab beside Beast and Binary.",
            appearanceTmdbIds = listOf("movie:299537", "movie:299534", "tv:85271:s1", "tv:92782:s1", "movie:609681", "movie:1003596"),
            searchKeywords = listOf("captain marvel", "carol danvers", "monica rambeau", "ms. marvel", "kamala khan", "binary", "beast"),
            milestones = listOf(
                CodexBioMilestone("movie:299537", "1995 Tesseract Ignition", "Carol Danvers breaks free of Yon-Rogg's Kree inhibitors and leaves Nick Fury a cosmic emergency pager."),
                CodexBioMilestone("tv:92782:s1", "Hex Spectrum & Noor Bangle", "Monica gains spectral powers passing through Westview's Hex while Kamala unlocks mutant/Noor light powers in Jersey City."),
                CodexBioMilestone("movie:609681", "X-Men Reality Stranding", "Monica seals Dar-Benn's incursion rift from the far side and wakes beside Hank McCoy (Beast) and Maria Rambeau (Binary).")
            )
        ),
        CodexEntry(
            id = "ant_man_wasp",
            name = "Ant-Man & The Wasp (Scott Lang & Hope van Dyne)",
            subtitle = "Pym Particle Pioneers & Quantum Realm Veterans",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Size-shifting heist duo carrying forward Hank Pym and Janet van Dyne's subatomic research",
            loreSummary = "Mastered Hank Pym's shrinking tech, rescued Janet from the Quantum Realm, unlocked the Endgame Time Heist, and defeated an exiled Kang variant in Quantumania.",
            appearanceTmdbIds = listOf("movie:102899", "movie:271110", "movie:363088", "movie:299534", "movie:640146", "movie:1003596"),
            searchKeywords = listOf("ant-man", "scott lang", "wasp", "hope van dyne", "hank pym")
        ),
        CodexEntry(
            id = "quake_daisy_johnson",
            name = "Quake (Daisy Johnson / Skye)",
            subtitle = "Inhuman S.H.I.E.L.D. Director-in-Space & Destroyer of Worlds Breaker",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Rising Tide hacktivist recruited onto Agent Phil Coulson's airborne Bus team",
            loreSummary = "Rising from Rising Tide hacker Skye to Inhuman vibration powerhouse Quake, breaking the 2091 Broken-Earth time loop against Graviton and commanding Zephyr Three in deep space.",
            appearanceTmdbIds = listOf("tv:1403:s1", "tv:1403:s2", "tv:1403:s3", "tv:1403:s4", "tv:1403:s5", "tv:1403:s5:e19-22", "tv:1403:s6", "tv:1403:s7:e13"),
            searchKeywords = listOf("quake", "daisy johnson", "skye", "inhuman"),
            milestones = listOf(
                CodexBioMilestone("tv:1403:s2", "Terrigenesis in San Juan", "Discovers her birth name Daisy Johnson and awakens seismic Inhuman powers inside the Kree temple."),
                CodexBioMilestone("tv:1403:s4", "Quake & Ghost Rider", "Partners with Robbie Reyes against Darkhold specters before escaping AIDA's HYDRA Framework simulation."),
                CodexBioMilestone("tv:1403:s5:e19-22", "Breaking the 2091 Loop", "Blasts Graviton into orbit during Thanos's attack window, preventing Earth's shattering."),
                CodexBioMilestone("tv:1403:s7:e13", "Zephyr Three Command", "Returns through Fitz's Quantum Tunnel to defeat Nathaniel Malick and leads deep-space S.H.I.E.L.D. beside Sousa and Kora.")
            )
        ),
        CodexEntry(
            id = "she_hulk_walters",
            name = "She-Hulk (Jennifer Walters)",
            subtitle = "GLK&H Superhuman Law Division • Fourth-Wall Breaker",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Los Angeles attorney accidentally infused with cousin Bruce Banner's gamma blood",
            loreSummary = "Defense attorney empowered by Bruce Banner's blood who represented Emil Blonsky, teamed up with Matt Murdock in Los Angeles, and rewrote her own finale via K.E.V.I.N.",
            appearanceTmdbIds = listOf("tv:92783:s1"),
            searchKeywords = listOf("she-hulk", "jennifer walters", "abomination", "blonsky")
        ),
        CodexEntry(
            id = "wonder_man_simon",
            name = "Wonder Man (Simon Williams) & Trevor Slattery",
            subtitle = "Ionic-Powered Hollywood Stuntman & Returning Thespian",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Los Angeles actor Simon Williams crossing paths with notorious former 'Mandarin' performer Trevor Slattery",
            loreSummary = "Ionic-powered actor/stuntman Simon Williams navigates Hollywood's superhuman casting bans and DODC scrutiny alongside veteran thespian Trevor Slattery.",
            appearanceTmdbIds = listOf("movie:68721", "short:253980", "movie:566525", "tv:197189:s1"),
            searchKeywords = listOf("wonder man", "simon williams", "trevor slattery")
        ),
        CodexEntry(
            id = "blade_daywalker",
            name = "Blade (Eric Brooks — The Daywalker)",
            subtitle = "1998 Legacy Vampire Hunter -> Void Resistance & Midnight Sons",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Immortal half-vampire hunter possessing all of vampirekind's strengths and none of their weaknesses save the thirst",
            loreSummary = "Half-vampire Daywalker who launched the modern Marvel cinema era in 1998, warned Dane Whitman off-screen in Eternals, and returned in the Void declaring 'There's only ever gonna be one Blade.'",
            appearanceTmdbIds = listOf("movie:36647", "movie:36586", "movie:36648", "movie:524434", "movie:533535", "tv:138504:s1"),
            searchKeywords = listOf("blade", "daywalker", "eric brooks", "ebony blade")
        ),
        CodexEntry(
            id = "ghost_rider_spirits",
            name = "Ghost Rider (Johnny Blaze & Robbie Reyes)",
            subtitle = "Spirits of Vengeance Across Legacy Film & S.H.I.E.L.D.",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Hellfire-wreathed avatars bound to the demonic Spirit of Vengeance",
            loreSummary = "Stunt motorcyclist Johnny Blaze passed a Spirit of Vengeance in flashbacks to East LA Charger driver Robbie Reyes, who dragged AIDA and the Darkhold through an interdimensional portal in Agents of S.H.I.E.L.D. S4.",
            appearanceTmdbIds = listOf("movie:1250", "movie:71676", "tv:1403:s4", "tv:1403:s4:e16-22"),
            searchKeywords = listOf("ghost rider", "robbie reyes", "johnny blaze", "spirit of vengeance")
        ),
        CodexEntry(
            id = "werewolf_man_thing",
            name = "Werewolf by Night (Jack Russell), Elsa Bloodstone & Man-Thing",
            subtitle = "Supernatural Monster Hunters • Bloodstone Manor",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Hidden society of monster hunters gathering at Bloodstone Manor upon Ulysses Bloodstone's death",
            loreSummary = "Lycanthrope Jack Russell, monster-hunter heiress Elsa Bloodstone, and empathetic swamp guardian Ted (Man-Thing) anchor Earth-616's gothic supernatural corner.",
            appearanceTmdbIds = listOf("special:894205"),
            searchKeywords = listOf("werewolf by night", "jack russell", "elsa bloodstone", "man-thing")
        ),
        CodexEntry(
            id = "thanos_mad_titan",
            name = "Thanos (The Mad Titan)",
            subtitle = "Infinity Saga Arch-Villain • Titan Survivor",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Warlord of Titan obsessed with imposing cosmic population balance across the universe",
            loreSummary = "Orchestrated Loki and Ronan's campaigns from the shadows before gathering all six Infinity Stones in 2018 to erase half of all life—forcing the 2023 Time Heist against his 2014 variant.",
            appearanceTmdbIds = listOf("movie:24428", "movie:118340", "movie:99861", "movie:299536", "movie:299534", "tv:91363:s1"),
            searchKeywords = listOf("thanos", "mad titan", "black order", "snap", "blip")
        ),
        CodexEntry(
            id = "ultron_vision_ai",
            name = "Ultron & White Vision",
            subtitle = "Mind-Stone Rogue AI & Reconstructed Synthezoid",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Artificial intelligences born from Tony Stark, Bruce Banner, J.A.R.V.I.S., and the Mind Stone",
            loreSummary = "Born from Stark and Banner's Mind Stone peacekeeping program in Sokovia, conquered the cosmos in What If...?, and returns in philosophical/synthetic echoes alongside White Vision in VisionQuest.",
            appearanceTmdbIds = listOf("movie:99861", "tv:85271:s1", "tv:91363:s1", "tv:226637:s1"),
            searchKeywords = listOf("ultron", "white vision", "visionquest", "sokovia")
        ),
        CodexEntry(
            id = "galactus_silver_surfer",
            name = "Galactus & Silver Surfer (Shalla-Bal / Norrin Radd)",
            subtitle = "Devourer of Worlds & Cosmic Heralds",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Primordial planet-consuming cosmic entity preceded across star systems by a chrome Herald",
            loreSummary = "Cosmic entity devouring worlds across realities; threatened Earth-828 and sought young Franklin Richards in The Fantastic Four: First Steps heralded by Shalla-Bal, echoing Norrin Radd's 2007 legacy arrival.",
            appearanceTmdbIds = listOf("movie:1979", "movie:617126", "movie:1003598"),
            searchKeywords = listOf("galactus", "silver surfer", "shalla-bal", "norrin radd")
        ),
        CodexEntry(
            id = "kang_he_who_remains",
            name = "He Who Remains, Kang & Victor Timely",
            subtitle = "31st-Century Temporal Variants • Monitored by the Rebuilt TVA",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Temporal scientist whose variants discovered cross-universe travel in the 31st century",
            loreSummary = "Multiversal scientist whose variants waged war across timelines until Scott Lang defeated the exiled Conqueror in the Quantum Realm and Loki's reformed TVA contained remaining temporal anomalies.",
            appearanceTmdbIds = listOf("tv:84958:s1", "movie:640146", "tv:84958:s2"),
            searchKeywords = listOf("kang", "he who remains", "victor timely")
        ),
        CodexEntry(
            id = "magneto_xavier",
            name = "Professor X (Charles Xavier) & Magneto (Erik Lehnsherr)",
            subtitle = "Dueling Architects of Mutantkind • Earth-10005, Earth-838 & Earth-92131",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "World's foremost telepath and Master of Magnetism locked in a lifelong debate over mutantkind's future",
            loreSummary = "Lifelong friends and ideological rivals fighting for mutant survival across 1962 Cuba, 1973 Paris, Genosha's tragedy in X-Men '97, and their return in Avengers: Doomsday.",
            appearanceTmdbIds = listOf("movie:36657", "movie:36658", "movie:36668", "movie:49538", "movie:127585", "movie:246655", "movie:263115", "movie:453395", "tv:4574:s1", "tv:138502:s1", "tv:138502:s2", "movie:1003596"),
            searchKeywords = listOf("magneto", "professor x", "charles xavier", "erik lehnsherr", "genosha")
        ),
        CodexEntry(
            id = "cassandra_nova",
            name = "Cassandra Nova",
            subtitle = "Warlord of the Void • Charles Xavier's Twin",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Ruthless telepathic ruler of the TVA's Void wasteland at the End of Time",
            loreSummary = "Omega-level telepath pruned in utero to the Void who ruled from Giant-Man's skull and nearly unraveled every timeline using Mr. Paradox's Time Ripper.",
            appearanceTmdbIds = listOf("movie:533535"),
            searchKeywords = listOf("cassandra nova", "time ripper", "alioth")
        ),
        CodexEntry(
            id = "venom_symbiotes",
            name = "Venom, Knull & The Symbiote Hive-Mind",
            subtitle = "80 Billion Light-Years of Multiverse Hive Knowledge",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Sentient extraterrestrial symbiote bonded to investigative journalist Eddie Brock",
            loreSummary = "Symbiote hive-mind memory across universes pulled Eddie Brock into Earth-616 during No Way Home, leaving a symbiote trace behind before Knull's awakening in The Last Dance.",
            appearanceTmdbIds = listOf("movie:559", "movie:335983", "movie:580489", "movie:634649", "movie:912649", "tv:138503:s2"),
            searchKeywords = listOf("venom", "symbiote", "eddie brock", "knull", "carnage")
        ),
        CodexEntry(
            id = "norman_osborn_goblin",
            name = "Green Goblin (Norman Osborn)",
            subtitle = "Earth-96283 Oscorp Nemesis & Earth-86445 Mentor Variant",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Brilliant Oscorp industrialist haunted by a fractured dual persona",
            loreSummary = "Earth-96283 Norman Osborn crossed into Earth-616 during No Way Home, shattering Peter Parker's life before being cured, while an alternate Norman mentors Peter in Your Friendly Neighborhood Spider-Man.",
            appearanceTmdbIds = listOf("movie:557", "movie:634649", "tv:138503:s1", "tv:138503:s2"),
            searchKeywords = listOf("green goblin", "norman osborn", "oscorp")
        ),
        CodexEntry(
            id = "doc_ock_octavius",
            name = "Doctor Octopus (Otto Octavius)",
            subtitle = "Earth-96283 Fusion Physicist",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Nuclear physicist fused to four AI-assisted mechanical tentacles during a fusion demonstration",
            loreSummary = "Brilliant mentor corrupted by neural-inhibitor failure in Spider-Man 2; pulled into Earth-616 and cured by Tony Stark's nanotechnology, reuniting warmly with Tobey Maguire's Peter.",
            appearanceTmdbIds = listOf("movie:558", "movie:634649", "tv:138503:s1"),
            searchKeywords = listOf("doc ock", "otto octavius", "tritium")
        ),
        CodexEntry(
            id = "spot_anomaly",
            name = "The Spot (Dr. Jonathan Ohnn)",
            subtitle = "Alchemax Collider Multiverse Hole-Walker",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Former Alchemax researcher mutated by dark-matter energy from Kingpin's Brooklyn collider",
            loreSummary = "Transformed from a 'villain of the week' into an abyssal living portal anomaly threatening Miles Morales's father and the stability of the entire Spider-Verse.",
            appearanceTmdbIds = listOf("movie:324857", "movie:569094"),
            searchKeywords = listOf("the spot", "jonathan ohnn", "alchemax", "collider")
        ),
        CodexEntry(
            id = "zemo_helmut",
            name = "Baron Helmut Zemo",
            subtitle = "Sokovian Intelligence Tactician • Avengers Splitter",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Former Sokovian EKO Scorpion commander driven by the destruction of Novi Grad",
            loreSummary = "Fractured the Avengers from within without superpowers in Civil War, later aiding Sam and Bucky in Madripoor against Super-Soldier serums before moving to the Raft.",
            appearanceTmdbIds = listOf("movie:271110", "tv:88396:s1"),
            searchKeywords = listOf("zemo", "helmut zemo", "sokovia accords")
        ),
        CodexEntry(
            id = "red_hulk_ross",
            name = "Thaddeus 'Thunderbolt' Ross (Red Hulk) & The Leader",
            subtitle = "U.S. President Gamma Transformation • Samuel Sterns's Payoff",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Career U.S. general and Secretary of State obsessed with controlling gamma-powered superhumans",
            loreSummary = "Seventeen years after Samuel Sterns's exposure to Banner's blood in Harlem, Sterns secretly dosed President Thaddeus Ross with gamma heart pills, unleashing Red Hulk in Washington, D.C.",
            appearanceTmdbIds = listOf("movie:1724", "movie:271110", "movie:299536", "movie:497698", "movie:822119"),
            searchKeywords = listOf("red hulk", "thunderbolt ross", "samuel sterns", "the leader")
        ),
        CodexEntry(
            id = "high_evolutionary_adam",
            name = "High Evolutionary & Adam Warlock",
            subtitle = "Counter-Earth Bio-Engineer & Sovereign Golden Champion",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Obsessive OrgoCorp geneticist behind Rocket's cybernetics and Sovereign's golden super-being",
            loreSummary = "Rocket Raccoon's cruel creator defeated by the Guardians on his starship Arête, inspiring Sovereign creation Adam Warlock to join Rocket's new Guardians squad.",
            appearanceTmdbIds = listOf("movie:283995", "movie:447365"),
            searchKeywords = listOf("high evolutionary", "adam warlock", "rocket", "counter-earth")
        ),
        CodexEntry(
            id = "hela_gorr",
            name = "Hela (Goddess of Death) & Gorr the God Butcher",
            subtitle = "Odin's Firstborn & Wielder of the Necrosword",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Asgard's erased imperial conqueror and a grieving mortal corrupted by the All-Black Necrosword",
            loreSummary = "Hela shattered Mjolnir and forced Asgard's destruction by Surtur to save its people, while Gorr marched to Eternity's altar before entrusting his resurrected daughter Love to Thor.",
            appearanceTmdbIds = listOf("movie:284053", "movie:616037", "tv:91363:s2"),
            searchKeywords = listOf("hela", "gorr", "necrosword", "eternity")
        ),
        CodexEntry(
            id = "uatu_the_watcher",
            name = "Uatu The Watcher",
            subtitle = "Fifth-Dimensional Chronicler of the Multiverse",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Omniscient cosmic observer sworn to chronicle infinite branched realities without interfering",
            loreSummary = "Sworn to observe and never interfere across infinite branched realities—until Infinity Ultron and Eminence's tribunal forced him to stand beside Captain Carter and the Guardians of the Multiverse.",
            appearanceTmdbIds = listOf("movie:283995", "tv:91363:s1", "tv:91363:s2", "tv:91363:s3", "tv:138502:s1"),
            searchKeywords = listOf("uatu", "the watcher", "what if")
        ),
        CodexEntry(
            id = "nick_fury_hill",
            name = "Nick Fury, Maria Hill & Talos",
            subtitle = "Architect of the Avengers Initiative & SABER Orbital Defense",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Veteran spymaster whose 1995 encounter with Carol Danvers and Skrull refugees inspired the Avengers Initiative",
            loreSummary = "Guided S.H.I.E.L.D. alongside Maria Hill, partnered quietly with Skrull general Talos for thirty years, weathered the Secret Invasion crisis, and coordinates orbital defense from SABER.",
            appearanceTmdbIds = listOf("movie:1726", "movie:24428", "movie:100402", "movie:99861", "movie:299537", "movie:429617", "tv:114472:s1", "movie:609681"),
            searchKeywords = listOf("nick fury", "maria hill", "talos", "skrulls", "saber")
        ),
        CodexEntry(
            id = "war_machine_ironheart",
            name = "War Machine (James Rhodes) & Ironheart (Riri Williams)",
            subtitle = "Stark Armor Torchbearers • USAF Colonel & MIT Prodigy",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Tony Stark's closest military confidant and MIT engineering prodigy Riri Williams",
            loreSummary = "Colonel James 'Rhodey' Rhodes piloted War Machine through every Avengers crisis, while MIT prodigy Riri Williams built vibranium-detecting armor in Wakanda Forever before confronting The Hood's magic-meets-tech syndicate in Chicago.",
            appearanceTmdbIds = listOf("movie:1726", "movie:10138", "movie:68721", "movie:271110", "movie:299534", "movie:505642", "tv:114472:s1", "tv:114461:s1"),
            searchKeywords = listOf("war machine", "rhodey", "james rhodes", "ironheart", "riri williams", "the hood")
        ),
        CodexEntry(
            id = "phil_coulson_lmd",
            name = "Agent Phil Coulson (Director & Chronicom LMD)",
            subtitle = "Heart of Phase 1 Avengers -> Project T.A.H.I.T.I. -> Chronicom Traveler",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Nick Fury's steadfast field liaison connecting Stark, Thor, and Steve Rogers before leading his own mobile team",
            loreSummary = "Killed by Loki aboard the Helicarrier in 2012, resurrected via Kree GH.325 to rebuild S.H.I.E.L.D. from the shadows, passed peacefully in Tahiti after Season 5, and returned as an advanced Chronicom LMD through 1931–1983.",
            appearanceTmdbIds = listOf("movie:1726", "short:76535", "movie:10195", "movie:24428", "tv:1403:s1", "tv:1403:s4:e16-22", "tv:1403:s5:e19-22", "movie:299537", "tv:1403:s7:e13"),
            searchKeywords = listOf("phil coulson", "coulson", "lola", "tahiti", "son of coul")
        ),
        CodexEntry(
            id = "peggy_carter_captain",
            name = "Peggy Carter & Captain Carter",
            subtitle = "Earth-616 SSR Co-Founder of S.H.I.E.L.D. & Multiverse Super-Soldier",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "WWII British SSR operative who helped forge Captain America and co-founded S.H.I.E.L.D.",
            loreSummary = "Cleared Howard Stark's name against Leviathan in 1946–1947 on Earth-616, while her super-soldier variant Captain Carter led the Guardians of the Multiverse alongside Uatu and sat on Earth-838's Illuminati.",
            appearanceTmdbIds = listOf("movie:1771", "tv:61550:s1", "tv:61550:s2", "short:211387", "movie:299534", "tv:91363:s1", "movie:453395", "tv:91363:s3"),
            searchKeywords = listOf("peggy carter", "captain carter", "edwin jarvis", "ssr")
        ),
        CodexEntry(
            id = "gamora_nebula",
            name = "Gamora (616 & 2014 Variant) & Nebula",
            subtitle = "Daughters of Thanos • Guardians & Ravagers",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Adoptive sisters raised as living weapons by Thanos who broke away to forge their own destinies",
            loreSummary = "Earth-616 Gamora fell on Vormir in 2018 while Nebula evolved into a compassionate Guardian and governor of Knowhere, reuniting with an independent 2014-branched Gamora now riding with the Ravagers.",
            appearanceTmdbIds = listOf("movie:118340", "movie:283995", "movie:299536", "movie:299534", "special:774752", "movie:447365"),
            searchKeywords = listOf("gamora", "nebula", "daughters of thanos", "vormir")
        ),
        CodexEntry(
            id = "rocket_groot",
            name = "Rocket Raccoon (89P13) & Groot",
            subtitle = "Captain of the New Guardians & Flora Colossus",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Cybernetically enhanced tactical genius Rocket and his devoted Flora colossus partner Groot",
            loreSummary = "From bounty hunters on Xandar and Original Groot's sacrifice (reborn as Baby/Teen/Alpha Groot) to facing the High Evolutionary on Counter-Earth and Rocket taking command as Captain of the Guardians.",
            appearanceTmdbIds = listOf("movie:118340", "tv:114471:s1", "movie:283995", "tv:114471:s1:e2-5", "movie:299536", "movie:299534", "movie:447365"),
            searchKeywords = listOf("rocket", "rocket raccoon", "groot", "89p13", "lylla")
        ),
        CodexEntry(
            id = "agatha_wiccan",
            name = "Agatha Harkness & Billy Maximoff (Wiccan)",
            subtitle = "Salem Coven Survivor & Heir to Chaos Magic",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Centuries-old purple-magic witch of Salem and Westview teenager 'Teen'",
            loreSummary = "Stripped of power in Westview until Billy Maximoff—reincarnated in William Kaplan's body—freed Agatha to walk the Witches' Road, culminating in Agatha becoming Billy's ghostly mentor on the search for Tommy.",
            appearanceTmdbIds = listOf("tv:85271:s1", "tv:138501:s1", "tv:226637:s1"),
            searchKeywords = listOf("agatha", "agatha harkness", "billy maximoff", "wiccan", "rio vidal", "tommy")
        ),
        CodexEntry(
            id = "valkyrie_jane_foster",
            name = "King Valkyrie & Mighty Thor (Jane Foster)",
            subtitle = "Sovereign of New Asgard & Reassembled Mjolnir Bearer",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Last surviving Asgardian Valkyrie warrior and astrophysicist Dr. Jane Foster",
            loreSummary = "Brunnhilde escaped Sakaar to rule New Asgard on Earth, fighting alongside Dr. Jane Foster—who answered reassembled Mjolnir's call as the Mighty Thor against Gorr before entering Valhalla.",
            appearanceTmdbIds = listOf("movie:10195", "movie:76338", "movie:284053", "movie:299534", "movie:616037", "movie:609681"),
            searchKeywords = listOf("valkyrie", "jane foster", "mighty thor", "korg", "valhalla")
        ),
        CodexEntry(
            id = "wong_sorcerer_supreme",
            name = "Wong (Sorcerer Supreme) & America Chavez",
            subtitle = "Earth-616 Mystic Anchor & Star-Portal Multiverse Traveler",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Former Kamar-Taj librarian promoted to Sorcerer Supreme during the five-year Blip",
            loreSummary = "Became Earth-616's Sorcerer Supreme while Strange was blipped, recruited Shang-Chi, mentored Emil Blonsky and Madisynn, and trained multiverse star-portal jumper America Chavez at Kamar-Taj.",
            appearanceTmdbIds = listOf("movie:284052", "movie:299536", "movie:299534", "movie:566525", "movie:634649", "movie:453395", "tv:92783:s1"),
            searchKeywords = listOf("wong", "sorcerer supreme", "america chavez", "madisynn")
        ),
        CodexEntry(
            id = "echo_maya_lopez",
            name = "Echo (Maya Lopez)",
            subtitle = "Choctaw Tactician • Former Tracksuit Commander",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Deaf Choctaw martial artist raised in New York under 'Uncle' Wilson Fisk",
            loreSummary = "Turned on Wilson Fisk after uncovering his role in her father William Lopez's murder, reconnected with her Choctaw ancestral powers in Tamaha, Oklahoma, and shook Fisk's psyche ahead of his NYC mayoral run.",
            appearanceTmdbIds = listOf("tv:88329:s1", "tv:122226:s1"),
            searchKeywords = listOf("echo", "maya lopez", "choctaw", "tracksuit mafia")
        ),
        CodexEntry(
            id = "iron_fist_colleen",
            name = "Iron Fist (Danny Rand) & Colleen Wing",
            subtitle = "Immortal Weapons of Shou-Lao & Daughters of the Dragon",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Living weapon of K'un-Lun Danny Rand and Bushido swordmaster Colleen Wing",
            loreSummary = "Defended New York with The Defenders, teamed up with Luke Cage in Harlem, and passed the glowing chi of Shou-Lao to Colleen Wing while Danny tracked Orson Randall across Asia with Ward Meachum.",
            appearanceTmdbIds = listOf("tv:62127:s1", "tv:62285:s1", "tv:62126:s2", "tv:62127:s2"),
            searchKeywords = listOf("iron fist", "danny rand", "colleen wing", "misty knight", "kun-lun")
        ),
        CodexEntry(
            id = "cloak_dagger_runaways",
            name = "Cloak & Dagger (Tyrone & Tandy) & The Runaways",
            subtitle = "New Orleans Darkforce/Lightforce Duo & Los Angeles Teen Heroes",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Roxxon-linked Darkforce/Lightforce partners in New Orleans and six Los Angeles teens opposing PRIDE",
            loreSummary = "Tyrone Johnson and Tandy Bowen mastered Darkforce teleportation and Lightforce daggers in New Orleans before crossing into Los Angeles in Runaways S3 Ep 5–10 to help Nico Minoru banish Morgan le Fay and the Darkhold.",
            appearanceTmdbIds = listOf("tv:66190:s1", "tv:67466:s1", "tv:66190:s2", "tv:67466:s2", "tv:67466:s3:e5-10"),
            searchKeywords = listOf("cloak and dagger", "runaways", "nico minoru", "morgan le fay", "darkforce")
        ),
        CodexEntry(
            id = "cyclops_jean_storm_rogue",
            name = "Cyclops, Jean Grey (Phoenix), Storm & Rogue",
            subtitle = "Core X-Men Field Leaders Across Earth-92131 & Earth-10005",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Foundational X-Men roster anchoring Xavier's Gold and Blue strike teams",
            loreSummary = "Scott Summers, Omega-telepath Jean Grey, weather goddess Ororo Munroe, and Anna Marie lead mutantkind through the Phoenix Saga, Bastion's Prime Sentinels in X-Men '97, and Earth-10005's return in Avengers: Doomsday.",
            appearanceTmdbIds = listOf("tv:4574:s1", "tv:4574:s1:e27-57", "movie:36657", "movie:36658", "movie:127585", "tv:138502:s1", "tv:138502:s2", "movie:1003596"),
            searchKeywords = listOf("cyclops", "scott summers", "jean grey", "phoenix", "storm", "rogue", "gambit", "nightcrawler")
        ),
        CodexEntry(
            id = "bullseye_elektra",
            name = "Bullseye (Benjamin Poindexter) & Elektra Natchios",
            subtitle = "Daredevil's Deadliest Foils Across Hell's Kitchen & The Void",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Lethal marksman FBI agent Dex Poindexter and sai-wielding assassin Elektra Natchios",
            loreSummary = "Elektra fought beside and against Matt Murdock as the Hand's Black Sky (while her 2005 legacy variant fought in the Void), and Cogmium-spined Benjamin Poindexter returned with lethal precision in Daredevil: Born Again.",
            appearanceTmdbIds = listOf("movie:9480", "movie:9947", "tv:61889:s2:e5-13", "tv:62285:s1", "tv:61889:s3", "movie:533535", "tv:202555:s1"),
            searchKeywords = listOf("bullseye", "dex", "poindexter", "elektra")
        ),
        CodexEntry(
            id = "killmonger_vulture_mysterio",
            name = "Erik Killmonger, Vulture (Adrian Toomes) & Mysterio",
            subtitle = "Earth-616 Ideological & Technological Fallout Antagonists",
            category = CodexCategory.CHARACTER_VARIANT,
            spoilerSafePremise = "Adversaries forged directly by Wakandan isolation and Avengers/Stark collateral fallout",
            loreSummary = "N'Jadaka challenged Wakanda's isolationism so profoundly T'Challa changed foreign policy, while Chitauri-salvager Adrian Toomes and ex-Stark holographist Quentin Beck reshaped Peter Parker's street-level destiny.",
            appearanceTmdbIds = listOf("movie:284054", "movie:315635", "movie:429617", "movie:505642"),
            searchKeywords = listOf("killmonger", "vulture", "adrian toomes", "mysterio", "quentin beck")
        ),

        // ==================== 3. RELICS & NEXUS PHYSICS (15) ====================
        CodexEntry(
            id = "darkhold",
            name = "The Darkhold (Book of the Damned)",
            subtitle = "Chthon's Corrupting Grimoire Across Television & Film",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Ancient demonic spellbook transcribed from Mount Wundagore that corrupts every reader",
            loreSummary = "Copied from the walls of Mount Wundagore; surfaced with Robbie Reyes & AIDA in Agents of S.H.I.E.L.D. S4, Morgan le Fay in Runaways S3 Ep 5–10, Agatha Harkness in WandaVision, and destroyed across every universe by Wanda in Multiverse of Madness.",
            appearanceTmdbIds = listOf("tv:1403:s4", "tv:1403:s4:e9-15", "tv:1403:s4:e16-22", "tv:67466:s3:e5-10", "tv:85271:s1", "movie:453395", "tv:138501:s1"),
            searchKeywords = listOf("darkhold", "wundagore", "chthon")
        ),
        CodexEntry(
            id = "infinity_stones",
            name = "The Six Infinity Stones",
            subtitle = "Space, Mind, Reality, Power, Time & Soul",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Six elemental singularities forged at the dawn of creation governing fundamental aspects of existence",
            loreSummary = "Forged at the Big Bang, weaponized by HYDRA, Ultron, Malekith, Ronan, and Thanos, retrieved across time in Endgame, and rendered inert paperweights outside linear time inside the TVA.",
            appearanceTmdbIds = listOf("movie:1771", "movie:24428", "movie:76338", "movie:118340", "movie:99861", "movie:284052", "movie:299536", "movie:299537", "movie:299534", "tv:84958:s1", "tv:91363:s1"),
            searchKeywords = listOf("infinity stones", "tesseract", "aether", "time stone", "mind stone", "orb")
        ),
        CodexEntry(
            id = "ten_rings_bangles",
            name = "The Ten Rings & Quantum Bangles",
            subtitle = "Ancient Cosmic Beacons & Spacetime Tear Relics",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Twin sets of ancient cosmic artifacts older than Kamar-Taj and Kree historical archives",
            loreSummary = "Wenwu's mystical Ten Rings emit an unexplained deep-space beacon upon Shang-Chi's first use, while Kamala Khan's Quantum Bangles opened a spacetime rift directly into an X-Men reality in The Marvels.",
            appearanceTmdbIds = listOf("movie:1726", "movie:68721", "short:253980", "movie:566525", "tv:92782:s1", "movie:609681"),
            searchKeywords = listOf("ten rings", "quantum bangles", "kamala", "shang-chi")
        ),
        CodexEntry(
            id = "incursions_anchor_beings",
            name = "Incursions, Anchor Beings & The Void",
            subtitle = "Core Multiverse Physics Leading Into Doomsday & Secret Wars",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Multiversal laws governing timeline stability, cross-reality footprints, and pruned matter",
            loreSummary = "When boundaries between universes erode—via dreamwalking, spacetime tears, Anchor Being death, or Doctor Doom's machinations—two Earths collide in an Incursion, while pruned remnants gather around Alioth in the Void.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:634649", "movie:453395", "movie:569094", "movie:609681", "movie:533535", "movie:986056", "movie:617126", "movie:1003596", "movie:1003598"),
            searchKeywords = listOf("incursion", "anchor being", "void", "alioth", "tva")
        ),
        CodexEntry(
            id = "vibranium_talokan_wakanda",
            name = "Vibranium (Wakanda & Talokan Meteorites)",
            subtitle = "Sound-Absorbing Cosmic Metal • Cap's Shield, Panther Habit & Vision",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Kinetic-absorbing extraterrestrial metal deposited on Earth in prehistoric meteorite strikes",
            loreSummary = "Extraterrestrial ore enriching both Wakanda's Great Mound and Talokan's ocean floor; forged into Captain America's shield, Black Panther's weave, Vision's body, and Sam Wilson's flight suit.",
            appearanceTmdbIds = listOf("movie:1771", "movie:99861", "movie:271110", "movie:284054", "tv:88396:s1", "movie:505642", "tv:241259:s1", "movie:822119"),
            searchKeywords = listOf("vibranium", "shield", "wakanda", "talokan")
        ),
        CodexEntry(
            id = "adamantium_celestial",
            name = "Adamantium (Weapon X & Celestial Tiamut)",
            subtitle = "Indestructible Alloy Across Earth-10005 & Earth-616",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Virtually unbreakable metallurgical alloy surpassing vibranium in tensile density",
            loreSummary = "Bonded to Wolverine's skeleton in Earth-10005's Weapon X program and newly discovered on Earth-616 inside the petrified Celestial Tiamut in the Indian Ocean in Brave New World.",
            appearanceTmdbIds = listOf("movie:36658", "movie:2080", "movie:263115", "movie:524434", "movie:533535", "movie:822119"),
            searchKeywords = listOf("adamantium", "weapon x", "tiamut", "claws")
        ),
        CodexEntry(
            id = "mjolnir_stormbreaker",
            name = "Mjolnir & Stormbreaker",
            subtitle = "Uru Forged in the Heart of Dying Star Nidavellir",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Legendary Asgardian weapons cast from Uru metal by the dwarven forge of Nidavellir",
            loreSummary = "Enchanted by Odin so only the worthy (Thor, Vision, Steve Rogers, Jane Foster) may wield Mjolnir, while Eitri forged Stormbreaker to channel the Bifrost itself.",
            appearanceTmdbIds = listOf("movie:10195", "movie:99861", "movie:284053", "movie:299536", "movie:299534", "movie:616037"),
            searchKeywords = listOf("mjolnir", "stormbreaker", "uru", "nidavellir", "jane foster")
        ),
        CodexEntry(
            id = "pym_particles_tempads",
            name = "Pym Particles, Quantum GPS & TVA TemPads",
            subtitle = "Subatomic Time-Space Navigation Hardware",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Breakthrough technologies compressing atomic distance and slicing portals across spacetime",
            loreSummary = "Hank Pym's subatomic particles enabled Avengers time travel through the Quantum Realm (and Fitz's 1983 return bridge), while TVA TemPads slice Timedoors directly between branched realities.",
            appearanceTmdbIds = listOf("movie:102899", "movie:363088", "movie:299534", "tv:1403:s7:e13", "tv:84958:s1", "tv:84958:s2", "movie:640146", "movie:533535"),
            searchKeywords = listOf("pym particles", "tempad", "timedoor", "quantum realm")
        ),
        CodexEntry(
            id = "super_soldier_serum",
            name = "Super-Soldier Serum & Extremis / Centipede Lineage",
            subtitle = "Erskine -> Isaiah Bradley -> Nagel -> Sentry",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Dr. Abraham Erskine's 1943 bio-enhancement formula and eight decades of illicit attempts to replicate it",
            loreSummary = "Every attempt to recreate Abraham Erskine's 1943 formula spawned major MCU conflicts: Bruce Banner's gamma accident, Abomination, Centipede, Isaiah Bradley, Flag Smashers, and O.X.E.'s Project Sentry.",
            appearanceTmdbIds = listOf("movie:1771", "movie:1724", "movie:68721", "tv:1403:s1", "movie:271110", "tv:88396:s1", "movie:822119", "movie:986056"),
            searchKeywords = listOf("super soldier serum", "erskine", "isaiah bradley", "extremis")
        ),
        CodexEntry(
            id = "eye_of_agamotto_vishanti",
            name = "Eye of Agamotto, Sling Rings & Book of Vishanti",
            subtitle = "Supreme Relics of Kamar-Taj",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Foundational artifacts wielded by the Masters of the Mystic Arts to traverse dimensions",
            loreSummary = "Mystic tools allowing Masters of the Mystic Arts to bridge space and safeguard reality against Dormammu, broken memory spells, and Darkhold dreamwalking.",
            appearanceTmdbIds = listOf("movie:284052", "movie:299536", "movie:634649", "movie:453395"),
            searchKeywords = listOf("eye of agamotto", "book of vishanti", "sling ring", "cloak of levitation")
        ),
        CodexEntry(
            id = "terrigen_crystals_monoliths",
            name = "Terrigen Crystals, Kree Obelisks & Space-Time Monoliths",
            subtitle = "Ancient Kree Genetic Catalysts & 2091 Time-Loop Stone",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Prehistoric Kree Diviner metals and Creation/Space/Time Monoliths hidden in S.H.I.E.L.D. vaults",
            loreSummary = "Unlocked Inhuman powers in Daisy Johnson and Yo-Yo Rodriguez while the Space and Time Monoliths transported Simmons to Maveth and Coulson's team to the shattered Earth of 2091.",
            appearanceTmdbIds = listOf("tv:1403:s2", "tv:1403:s2:e20-22", "tv:1403:s3", "tv:68716:s1", "tv:1403:s5", "tv:1403:s6"),
            searchKeywords = listOf("terrigen", "monolith", "kree", "inhumans")
        ),
        CodexEntry(
            id = "ebony_blade_bloodstone",
            name = "The Ebony Blade & The Bloodstone Relic",
            subtitle = "Cursed Arthurian Sword & Monster-Slaying Gem",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Supernatural heirlooms tied to the Black Knight lineage and the Bloodstone monster hunters",
            loreSummary = "Dane Whitman's cursed meteoric sword (interrupted by Blade's warning) alongside Ulysses Bloodstone's crimson gem inherited by Elsa Bloodstone.",
            appearanceTmdbIds = listOf("movie:524434", "special:894205"),
            searchKeywords = listOf("ebony blade", "dane whitman", "black knight", "bloodstone")
        ),
        CodexEntry(
            id = "heart_shaped_herb_talokan",
            name = "Heart-Shaped Herb & Talokan Vibranium Flora",
            subtitle = "Vibranium-Mutated Botanical Catalysts of Two Hidden Kingdoms",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Sacred vibranium-infused plants granting superhuman physiology to Wakanda's Panthers and Talokan's founder",
            loreSummary = "Burned by Killmonger in 2016 and synthetically recreated via 3D-printed Talokan bracelet fibers by Shuri in 2025, linking both vibranium nations biologically.",
            appearanceTmdbIds = listOf("movie:284054", "movie:505642"),
            searchKeywords = listOf("heart-shaped herb", "ancestral plane", "bast", "talokan")
        ),
        CodexEntry(
            id = "framework_lmd_chronicoms",
            name = "Life Model Decoys (LMDs), The Framework & Chronicoms",
            subtitle = "Radcliffe's Androids -> AIDA's Virtual World -> Coulson LMD",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Advanced humanoid decoys teased by Tony Stark in 2012 and realized by Dr. Holden Radcliffe",
            loreSummary = "Joke-referenced by Tony Stark in The Avengers (2012), weaponized by Darkhold-corrupted AIDA inside the virtual HYDRA Framework, and perfected with Chronicom hardware to house Phil Coulson's consciousness.",
            appearanceTmdbIds = listOf("movie:24428", "tv:1403:s4:e9-15", "tv:1403:s4:e16-22", "tv:1403:s6", "tv:1403:s7"),
            searchKeywords = listOf("lmd", "life model decoy", "aida", "framework", "chronicom")
        ),
        CodexEntry(
            id = "web_shooters_edith_nanotech",
            name = "Stark Nanotech, E.D.I.T.H. & Multiverse Fabricators",
            subtitle = "Iron Spider, Orbital Drone Glasses & Villain Cure Synthesizers",
            category = CodexCategory.COSMIC_ARTIFACT,
            spoilerSafePremise = "Post-Stark engineering legacy spanning orbital defense glasses, fabricator bays, and Chicago armor tech",
            loreSummary = "From Tony's E.D.I.T.H. glasses hijacked by Mysterio to Happy Hogan's Stark fabricator—used by three Peter Parkers to cure Green Goblin, Doc Ock, Electro, Sandman, and Lizard before Peter sewed a classic fabric suit.",
            appearanceTmdbIds = listOf("movie:299536", "movie:429617", "movie:634649", "tv:114461:s1"),
            searchKeywords = listOf("edith", "iron spider", "nanotech", "fabricator")
        ),

        // ==================== 4. REALMS & NEXUS LOCATIONS (13) ====================
        CodexEntry(
            id = "loc_wakanda",
            name = "Wakanda & Birnin Zana",
            subtitle = "East African Vibranium Kingdom • Earth-616",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Technologically unmatched East African nation concealed for centuries behind holographic canopies",
            loreSummary = "Hidden behind holographic rainforests for millennia atop a massive vibranium mound; site of Bucky's healing, the 2018 Infinity War stand against Thanos's Outriders, and Shuri's defense against Talokan.",
            appearanceTmdbIds = listOf("tv:241259:s1", "movie:271110", "movie:284054", "movie:299536", "movie:505642"),
            searchKeywords = listOf("wakanda", "birnin zana", "vibranium")
        ),
        CodexEntry(
            id = "loc_kamar_taj_sanctums",
            name = "Kamar-Taj & The Three Sanctums",
            subtitle = "Kathmandu, New York (177A Bleecker St), London & Hong Kong",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Mystical training enclave in Nepal linked directly to three planetary shield Sanctums",
            loreSummary = "Mystical shield network founded by Agamotto protecting Earth-616 from dimensional threats like Dormammu, multiverse spell rifts at 177A Bleecker Street, and Scarlet Witch's siege.",
            appearanceTmdbIds = listOf("movie:284052", "movie:284053", "movie:299536", "movie:634649", "movie:453395"),
            searchKeywords = listOf("kamar-taj", "sanctum sanctorum", "bleecker street")
        ),
        CodexEntry(
            id = "loc_knowhere",
            name = "Knowhere (Severed Celestial Skull)",
            subtitle = "Mining Colony -> Collector's Museum -> Guardians Headquarters",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Frontier outpost built inside the colossal severed head of an ancient Celestial",
            loreSummary = "Drifting skull of an ancient decapitated Celestial transformed from Taneleer Tivan's black-market Reality Stone vault into the purchased, rebuilt home city of the Guardians of the Galaxy.",
            appearanceTmdbIds = listOf("movie:76338", "movie:118340", "movie:299536", "special:774752", "movie:447365"),
            searchKeywords = listOf("knowhere", "collector", "celestial head")
        ),
        CodexEntry(
            id = "loc_madripoor",
            name = "Madripoor (Lowtown & Hightown)",
            subtitle = "Lawless Southeast Asian Island • Power Broker's Haven",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Extradition-free island city-state in the Indonesian archipelago ruled from the shadows by the Power Broker",
            loreSummary = "Neon criminal sanctuary where Dr. Wilfred Nagel synthesized new Super-Soldier Serum under Sharon Carter's Power Broker regime—long tied in Marvel lore to mutant underworlds.",
            appearanceTmdbIds = listOf("tv:88396:s1"),
            searchKeywords = listOf("madripoor", "power broker", "sharon carter")
        ),
        CodexEntry(
            id = "loc_hells_kitchen",
            name = "Hell's Kitchen & Harlem (NYC Street-Level)",
            subtitle = "Nelson, Murdock & Page • Josie's Bar • Harlem's Paradise",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Manhattan neighborhoods reshaped after the 2012 Chitauri invasion ('The Incident')",
            loreSummary = "Gritty Manhattan neighborhoods rebuilt after the 2012 Battle of New York, patrolled by Daredevil, Jessica Jones, Luke Cage, and Punisher—and placed under curfew by Mayor Wilson Fisk in Born Again.",
            appearanceTmdbIds = listOf("tv:61889:s1", "tv:38472:s1", "tv:62126:s1", "tv:62285:s1", "tv:61889:s3", "tv:88329:s1", "tv:202555:s1", "tv:202555:s2"),
            searchKeywords = listOf("hell's kitchen", "harlem", "josie's", "new york")
        ),
        CodexEntry(
            id = "loc_westview_witches_road",
            name = "Westview, New Jersey & The Witches' Road",
            subtitle = "Site of the 2023 WandaVision Hex & Agatha's Coven Trial",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Quiet New Jersey town where Wanda and Vision bought a deeded lot for their future home",
            loreSummary = "Suburban town reshaped by Wanda Maximoff's sitcom Hex where Vision and Billy Maximoff were born and Agatha Harkness's coven later conjured the deadly trials of the Witches' Road.",
            appearanceTmdbIds = listOf("tv:85271:s1", "tv:138501:s1", "tv:226637:s1"),
            searchKeywords = listOf("westview", "witches' road", "hex")
        ),
        CodexEntry(
            id = "loc_talokan",
            name = "Talokan",
            subtitle = "Subterranean Atlantic Vibranium Civilization",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Hidden deep-ocean Mesoamerican capital illuminated by an artificial vibranium sun",
            loreSummary = "Vibrant underwater Maya-rooted empire shielded from surface colonizers and ruled by Namor (K'uk'ulkan) since the 16th century.",
            appearanceTmdbIds = listOf("movie:505642"),
            searchKeywords = listOf("talokan", "underwater", "namor")
        ),
        CodexEntry(
            id = "loc_the_void_end_of_time",
            name = "The Void & Citadel at the End of Time",
            subtitle = "TVA Pruning Wasteland Guarded by Alioth",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Temporal wasteland at the literal end of time where all pruned TVA timelines are dumped",
            loreSummary = "Temporal junkyard at the end of time where pruned variants, Fox 20th Century ruins, Thanos-copters, and Cassandra Nova's Giant-Man fortress coexist beneath Alioth's storm—echoing Battleworld.",
            appearanceTmdbIds = listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003598"),
            searchKeywords = listOf("the void", "citadel at the end of time", "alioth", "battleworld")
        ),
        CodexEntry(
            id = "loc_asgard_new_asgard",
            name = "Asgard & New Asgard (Tønsberg, Norway)",
            subtitle = "Realm Eternal -> Coastal Norwegian Kingdom Under King Valkyrie",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Cosmic seat of Odin's Nine Realms and its earthly successor on the Norwegian coast",
            loreSummary = "Destroyed by Surtur during Ragnarok to defeat Hela; its surviving people resettled in Tønsberg, Norway—the exact coastal village where Odin once hid the Tesseract in 965 AD.",
            appearanceTmdbIds = listOf("movie:10195", "movie:1771", "movie:76338", "movie:284053", "movie:299534", "movie:616037"),
            searchKeywords = listOf("asgard", "new asgard", "valkyrie", "tonsberg")
        ),
        CodexEntry(
            id = "loc_watchtower_avengers_tower",
            name = "Stark Tower -> Avengers Tower -> Valentina's Watchtower",
            subtitle = "Midtown Manhattan Skyline Landmark (2012–2027)",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Iconic Midtown Manhattan skyscraper originally powered by Tony Stark's clean Arc Reactor",
            loreSummary = "Site of Loki's 2012 portal and Ultron's 2015 birth; sold by Tony Stark in Homecoming (2016) and unveiled eleven years later in Thunderbolts* as Valentina's Watchtower HQ for the New Avengers.",
            appearanceTmdbIds = listOf("movie:24428", "movie:99861", "movie:315635", "movie:299534", "movie:986056"),
            searchKeywords = listOf("stark tower", "avengers tower", "watchtower")
        ),
        CodexEntry(
            id = "loc_earth_828_baxter",
            name = "Earth-828 Retro-Futuristic New York & Baxter Building",
            subtitle = "Home Reality of Marvel's First Family",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "1960s space-age alternate Manhattan centered around Reed Richards's Baxter Building",
            loreSummary = "Optimistic 1960s retro-futuristic Earth protected by Reed, Sue, Johnny, and Ben before Galactus's arrival, Doctor Doom's Baxter Building visit, and their flight toward Earth-616.",
            appearanceTmdbIds = listOf("movie:617126", "movie:986056", "movie:1003596"),
            searchKeywords = listOf("earth-828", "baxter building", "excelsior")
        ),
        CodexEntry(
            id = "loc_quantum_realm",
            name = "The Quantum Realm & Axia",
            subtitle = "Subatomic Basement of the Multiverse Outside Normal Time",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Microscopic dimension reachable via Pym Particles where conventional laws of space and time break down",
            loreSummary = "Sheltered Janet van Dyne for 30 years, served as the temporal highway for the Avengers' 2023 Time Heist and S.H.I.E.L.D.'s 1983 timeline jump, and hosted an entire hidden civilization in Quantumania.",
            appearanceTmdbIds = listOf("movie:102899", "movie:363088", "movie:299534", "tv:1403:s7:e13", "movie:640146"),
            searchKeywords = listOf("quantum realm", "subatomic", "axia", "janet van dyne")
        ),
        CodexEntry(
            id = "loc_ta_lo_kun_lun",
            name = "Ta Lo & K'un-Lun (Pocket Mystical Realms)",
            subtitle = "Hidden Dimensional Sanctuaries Protected by Dragon Guardians",
            category = CodexCategory.NEXUS_LOCATION,
            spoilerSafePremise = "Extradimensional realms accessible from Earth only through shifting bamboo labyrinths or celestial alignments",
            loreSummary = "Mystical sister dimensions tied to Chinese martial arts and dragon guardians: K'un-Lun empowered the Iron Fist through Shou-Lao while Ta Lo and the Great Protector sealed the soul-consuming Dweller-in-Darkness.",
            appearanceTmdbIds = listOf("tv:62127:s1", "tv:62285:s1", "movie:566525"),
            searchKeywords = listOf("ta lo", "kun-lun", "great protector", "shou-lao")
        )
    )

    // Wave 6 #5: Multiverse Actor & Variant Crossover Directory (24 Actors)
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
            featuredTmdbIds = listOf("movie:9738", "movie:1979", "movie:1771", "movie:299534", "movie:533535"),
            spoilerSafeHook = "Johnny Storm / Human Torch (2005–2007) ↔ Steve Rogers / Captain America (Earth-616)",
            twistGateTmdbId = "movie:533535"
        ),
        ActorVariantEntry(
            id = "actor_hugh_jackman",
            actorName = "Hugh Jackman",
            rolesSummary = "Earth-10005 Logan (2000–2017) ↔ Classic Yellow-Suit Void Wolverine & Variants",
            crossoverInsight = "Played Earth-10005's Anchor Being through his 2029 farewell in Logan, then returned as multiple variants (including Patch, Old Man, Age of Apocalypse, and the yellow-cowl Wolverine) in Deadpool & Wolverine.",
            featuredTmdbIds = listOf("movie:36657", "movie:127585", "movie:263115", "movie:533535")
        ),
        ActorVariantEntry(
            id = "actor_patrick_stewart",
            actorName = "Patrick Stewart",
            rolesSummary = "Professor Charles Xavier (Earth-10005 X-Men ↔ Earth-838 Illuminati)",
            crossoverInsight = "Led the Fox X-Men across two timelines before appearing in his iconic 1990s yellow hover-chair on Earth-838's Illuminati council in Multiverse of Madness and returning for Avengers: Doomsday.",
            featuredTmdbIds = listOf("movie:36657", "movie:127585", "movie:263115", "movie:453395", "movie:1003596"),
            spoilerSafeHook = "Professor Charles Xavier across Earth-10005 X-Men & Multiverse Saga crossovers",
            twistGateTmdbId = "movie:453395"
        ),
        ActorVariantEntry(
            id = "actor_ian_fassbender",
            actorName = "Ian McKellen & Michael Fassbender",
            rolesSummary = "Erik Lehnsherr / Magneto (Original & Reset Earth-10005 Timelines → Avengers: Doomsday)",
            crossoverInsight = "Shared the role of Magneto simultaneously inside X-Men: Days of Future Past across 1973 and 2023 before Ian McKellen's return in Avengers: Doomsday.",
            featuredTmdbIds = listOf("movie:36657", "movie:49538", "movie:127585", "movie:1003596")
        ),
        ActorVariantEntry(
            id = "actor_ryan_reynolds",
            actorName = "Ryan Reynolds",
            rolesSummary = "Hannibal King (Blade: Trinity) ↔ Weapon XI (Origins) ↔ Wade Wilson & Nicepool (Deadpool 1–3)",
            crossoverInsight = "Quipped against vampires as Nightstalker Hannibal King in 2004, played Stryker's mouth-sewn Wade in 2009 (which he personally shot in Deadpool 2's credits), and led Deadpool & Wolverine plus variant Nicepool.",
            featuredTmdbIds = listOf("movie:36648", "movie:2080", "movie:293660", "movie:383498", "movie:533535")
        ),
        ActorVariantEntry(
            id = "actor_kelsey_grammer",
            actorName = "Kelsey Grammer",
            rolesSummary = "Dr. Hank McCoy / Beast (Earth-10005 X-Men ↔ The Marvels X-Mansion Reality ↔ Doomsday)",
            crossoverInsight = "Debuted as Beast in X-Men: The Last Stand and Days of Future Past's restored 2023 ending, then shocked Earth-616 audiences examining stranded Monica Rambeau in The Marvels ahead of Avengers: Doomsday.",
            featuredTmdbIds = listOf("movie:36668", "movie:127585", "movie:609681", "movie:1003596"),
            spoilerSafeHook = "Dr. Hank McCoy / Beast (Earth-10005 X-Men & Multiverse Saga)",
            twistGateTmdbId = "movie:609681"
        ),
        ActorVariantEntry(
            id = "actor_charlie_vincent",
            actorName = "Charlie Cox & Vincent D'Onofrio",
            rolesSummary = "Matt Murdock / Daredevil & Wilson Fisk / Kingpin (Netflix Defenders → MCU Film, Animation & Disney+)",
            crossoverInsight = "Bridged Netflix's 2015–2018 street-level saga seamlessly into Spider-Man: No Way Home, Hawkeye, She-Hulk, Echo, Your Friendly Neighborhood Spider-Man, and Daredevil: Born Again.",
            featuredTmdbIds = listOf("tv:61889:s1", "tv:61889:s3", "movie:634649", "tv:88329:s1", "tv:138503:s1", "tv:202555:s1")
        ),
        ActorVariantEntry(
            id = "actor_jon_bernthal",
            actorName = "Jon Bernthal",
            rolesSummary = "Frank Castle / The Punisher (Daredevil S2 & The Punisher → Born Again → Spider-Man: Brand New Day)",
            crossoverInsight = "Debuted on Hell's Kitchen rooftops in 2016, headlined two standalone Netflix seasons, reunited with Matt Murdock in Daredevil: Born Again, and crosses onto the big screen in Spider-Man: Brand New Day.",
            featuredTmdbIds = listOf("tv:61889:s2", "tv:67178:s1", "tv:202555:s1", "movie:969681")
        ),
        ActorVariantEntry(
            id = "actor_evan_peters",
            actorName = "Evan Peters",
            rolesSummary = "Peter Maximoff / Quicksilver (Earth-10005) ↔ 'Pietro' / Ralph Bohner (Westview, Earth-616)",
            crossoverInsight = "Played Fox's time-stopping speedster Quicksilver in Days of Future Past & Apocalypse before Agatha Harkness weaponized his meta-likeness inside Westview and Billy tracked him down in Agatha All Along.",
            featuredTmdbIds = listOf("movie:127585", "movie:246655", "tv:85271:s1", "tv:138501:s1"),
            spoilerSafeHook = "Peter Maximoff / Quicksilver (Earth-10005) ↔ Mysterious Westview Visitor (WandaVision)",
            twistGateTmdbId = "tv:85271:s1"
        ),
        ActorVariantEntry(
            id = "actor_josh_brolin",
            actorName = "Josh Brolin",
            rolesSummary = "Thanos (Earth-616 & 2014 Variant) ↔ Nathan Summers / Cable (Earth-10005 Deadpool 2)",
            crossoverInsight = "Portrayed both the Mad Titan Thanos and time-traveling cyborg soldier Cable in the exact same theatrical summer of 2018 ( prompting Deadpool's 'Zip it, Thanos!' fourth-wall joke).",
            featuredTmdbIds = listOf("movie:299536", "movie:383498", "movie:299534")
        ),
        ActorVariantEntry(
            id = "actor_mahershala_ali",
            actorName = "Mahershala Ali",
            rolesSummary = "Cornell 'Cottonmouth' Stokes (Luke Cage S1) ↔ Prowler Aaron Davis (Spider-Verse) ↔ Blade (Eternals)",
            crossoverInsight = "Ruled Harlem's Paradise in Luke Cage Season 1 Ep 1–7, voiced Uncle Aaron (The Prowler) in Into the Spider-Verse, and debuted off-camera as Earth-616's Blade warning Dane Whitman in Eternals.",
            featuredTmdbIds = listOf("tv:62126:s1", "movie:324857", "movie:524434")
        ),
        ActorVariantEntry(
            id = "actor_oscar_isaac",
            actorName = "Oscar Isaac",
            rolesSummary = "En Sabah Nur / Apocalypse (Earth-10005) ↔ Marc Spector / Steven Grant / Jake Lockley ↔ Miguel O'Hara",
            crossoverInsight = "Holds a three-studio Marvel trifecta across Fox X-Men, playing three alters in MCU Disney+'s Moon Knight, and leading Sony's animated Spider-Society as Spider-Man 2099.",
            featuredTmdbIds = listOf("movie:246655", "tv:92749:s1", "movie:569094")
        ),
        ActorVariantEntry(
            id = "actor_benedict_cumberbatch",
            actorName = "Benedict Cumberbatch",
            rolesSummary = "Doctor Strange & Dormammu (Earth-616) ↔ Strange Supreme, Defender Strange & Sinister Strange",
            crossoverInsight = "Performed facial capture and voice for Dormammu opposite himself in Doctor Strange (2016) before portraying four distinct multiverse Stephen Strange variants across What If...? and Multiverse of Madness.",
            featuredTmdbIds = listOf("movie:284052", "tv:91363:s1", "movie:634649", "movie:453395")
        ),
        ActorVariantEntry(
            id = "actor_hailee_steinfeld",
            actorName = "Hailee Steinfeld",
            rolesSummary = "Gwen Stacy / Spider-Woman (Earth-65 Spider-Verse) ↔ Kate Bishop / Hawkeye (Earth-616)",
            crossoverInsight = "Simultaneously anchors two flagship next-generation teams: leading the Spider-Band across the animated Spider-Verse and co-founding Earth-616's Young Avengers with Kamala Khan.",
            featuredTmdbIds = listOf("movie:324857", "tv:88329:s1", "movie:569094", "movie:609681")
        ),
        ActorVariantEntry(
            id = "actor_michael_b_jordan",
            actorName = "Michael B. Jordan",
            rolesSummary = "Johnny Storm / Human Torch (2015 Fantastic Four) ↔ Erik 'Killmonger' Stevens (Earth-616 & What If...?)",
            crossoverInsight = "Transitioned from Fox's 2015 Human Torch to one of Earth-616's defining antagonists in Black Panther, returning on the Ancestral Plane in Wakanda Forever and conquering Infinity Ultron's stones in What If...? S1.",
            featuredTmdbIds = listOf("movie:166424", "movie:284054", "tv:91363:s1", "movie:505642")
        ),
        ActorVariantEntry(
            id = "actor_aaron_taylor_johnson",
            actorName = "Aaron Taylor-Johnson",
            rolesSummary = "Pietro Maximoff / Quicksilver (Earth-616 Age of Ultron) ↔ Sergei Kravinoff / Kraven the Hunter",
            crossoverInsight = "Debuted in Winter Soldier's post-credits and sacrificed himself saving Hawkeye in Sokovia before headlining Sony's alternate-universe Kraven the Hunter.",
            featuredTmdbIds = listOf("movie:100402", "movie:99861", "movie:539972")
        ),
        ActorVariantEntry(
            id = "actor_gemma_chan",
            actorName = "Gemma Chan",
            rolesSummary = "Minn-Erva (Kree Starforce Sniper, 1995) ↔ Sersi (Prime Eternal, Earth-616)",
            crossoverInsight = "One of the rare actors cast in two separate live-action Earth-616 Marvel Studios feature roles: blue-skinned Kree sniper Minn-Erva in Captain Marvel and lead matter-transmuting Eternal Sersi.",
            featuredTmdbIds = listOf("movie:299537", "movie:524434")
        ),
        ActorVariantEntry(
            id = "actor_paul_bettany",
            actorName = "Paul Bettany",
            rolesSummary = "J.A.R.V.I.S. (2008–2015) → Vision (2015–2018) → Hex Vision & White Vision (WandaVision & VisionQuest)",
            crossoverInsight = "Longest continuous voice-to-live-action evolution inside Earth-616, evolving from Tony Stark's AI butler into Mind-Stone Avenger Vision, Wanda's memory construct, and S.W.O.R.D.-rebuilt White Vision.",
            featuredTmdbIds = listOf("movie:1726", "movie:99861", "movie:299536", "tv:85271:s1", "tv:226637:s1")
        ),
        ActorVariantEntry(
            id = "actor_michelle_yeoh",
            actorName = "Michelle Yeoh",
            rolesSummary = "Aleta Ogord (Ravager Captain, Guardians Vol. 2) ↔ Ying Nan (Guardian of Ta Lo, Shang-Chi)",
            crossoverInsight = "Appeared among Stakar Ogord's original Ravager captains in deep space before training nephew Shang-Chi in Ta Lo's dragon-style martial arts on Earth-616.",
            featuredTmdbIds = listOf("movie:283995", "movie:566525")
        ),
        ActorVariantEntry(
            id = "actor_enver_gjokaj",
            actorName = "Enver Gjokaj",
            rolesSummary = "NYPD Officer Saunders (The Avengers 2012) ↔ SSR Chief Daniel Sousa (Agent Carter & AoS Season 7)",
            crossoverInsight = "Played the NYPD officer taking tactical orders from Captain America during the 2012 Battle of New York before starring as 1940s–1955 SSR hero Daniel Sousa, who time-traveled forward with Daisy Johnson!",
            featuredTmdbIds = listOf("movie:24428", "tv:61550:s1", "tv:61550:s2", "tv:1403:s7:e3-4", "tv:1403:s7:e13")
        ),
        ActorVariantEntry(
            id = "actor_alfre_woodard",
            actorName = "Alfre Woodard",
            rolesSummary = "Miriam Sharpe (Captain America: Civil War) ↔ Councilwoman Mariah Dillard-Stokes (Luke Cage S1–S2)",
            crossoverInsight = "Delivered the devastating State Department confrontation that convinced Tony Stark to sign the Sokovia Accords in Civil War during the exact same year she ruled Harlem's political machine in Luke Cage.",
            featuredTmdbIds = listOf("movie:271110", "tv:62126:s1", "tv:62126:s2")
        ),
        ActorVariantEntry(
            id = "actor_patton_oswalt",
            actorName = "Patton Oswalt",
            rolesSummary = "Billy, Sam, Thurston & 1931 Ernest Koenig (Agents of S.H.I.E.L.D.) ↔ Pip the Troll (Eternals) ↔ M.O.D.O.K.",
            crossoverInsight = "Portrayed four identical Koenig brothers plus their 1931 prohibition-era grandfather who sheltered S.H.I.E.L.D.'s genesis, voiced Starfox's sidekick Pip in Eternals, and voiced Hulu's M.O.D.O.K.",
            featuredTmdbIds = listOf("tv:1403:s1:e17-22", "tv:1403:s7", "movie:524434", "tv:93289:s1")
        ),
        ActorVariantEntry(
            id = "actor_jk_simmons_spidey_icons",
            actorName = "J.K. Simmons, Willem Dafoe & Alfred Molina",
            rolesSummary = "J. Jonah Jameson, Norman Osborn & Doc Ock Across Earth-96283, Earth-616, Venom & Spider-Verse",
            crossoverInsight = "J.K. Simmons plays separate Daily Bugle variants across Raimi's trilogy, Earth-616, Venom 2, and Across the Spider-Verse, while Dafoe and Molina reprised their exact 2002/2004 Earth-96283 roles in No Way Home.",
            featuredTmdbIds = listOf("movie:557", "movie:558", "movie:429617", "movie:580489", "movie:634649", "movie:569094")
        )
    )

    // Wave 6 #7: Curated Timeline Discrepancy & Retcon Field Notes (12 TVA Continuity Dossiers)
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
            officialResolution = "After breaking the 2091 Broken-Earth loop and riding Leo Fitz's Quantum Realm tunnel back from the branched 1983 Chronicom timeline in S7E13, Coulson's team operates via Endgame's exact branched-timeline Quantum mechanics.",
            relatedTmdbIds = listOf("tv:1403:s5:e19-22", "movie:299536", "tv:1403:s7:e13")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_earth_10005_logan",
            title = "Earth-10005 Timeline Reset & Logan's 2029 Anchor Death",
            eraTag = "1973 -> 2024 -> 2029 (Earth-10005)",
            puzzleSummary = "X-Men: Days of Future Past erased the dark 2023 Sentinel timeline to create a bright 2023 Xavier school, while Logan takes place later in 2029—yet Deadpool & Wolverine (set in Wade's 2024) already treats Logan's 2029 death as decaying Earth-10005.",
            officialResolution = "Because the TVA monitors an entire timeline outside linear time simultaneously, an Anchor Being's fixed 2029 death ripples backward and forward across Earth-10005's temporal thread until a new Logan anchors the reality.",
            relatedTmdbIds = listOf("movie:127585", "movie:263115", "movie:533535")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_iron_man_3_christmas",
            title = "Iron Man 3: Christmas 2012 vs. December 2013",
            eraTag = "Post-Avengers Phase 2",
            puzzleSummary = "Dialogue mentions 'six months since New York' (May 2012) while an on-screen newspaper prop shows December 2013.",
            officialResolution = "Disney+ and Marvel Studios' official chronology place Iron Man 3 in late 2012 / holiday 2013 post-Avengers fallout, immediately followed by Trevor Slattery's Seagate abduction in Marvel One-Shot: All Hail the King.",
            relatedTmdbIds = listOf("movie:24428", "movie:68721", "short:253980")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_thor_eyepatch_week",
            title = "Fury's Big Week Simultaneous Overlap (2010–2011)",
            eraTag = "Phase 1 Simultaneous Week",
            puzzleSummary = "The Incredible Hulk premiered in 2008 before Iron Man 2 (2010) and Thor (2011), making Banner's Culver University battle look years earlier in release order.",
            officialResolution = "Fury's S.H.I.E.L.D. monitor in Iron Man 2 shows Banner's Culver University battle live on news TV during the exact same 7-day window that Coulson drives to New Mexico for Mjolnir.",
            relatedTmdbIds = listOf("movie:10138", "short:76535", "movie:10195", "movie:1724", "short:76122")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_mandarin_ten_rings",
            title = "The Three 'Mandarins': 2008 Cell, Aldrich Killian & Xu Wenwu",
            eraTag = "2008 -> 2013 -> 2024",
            puzzleSummary = "Iron Man (2008) introduced the Ten Rings terrorist cell, Iron Man 3 claimed 'The Mandarin' was an actor hired by Aldrich Killian's AIM, and Shang-Chi revealed immortal warlord Xu Wenwu.",
            officialResolution = "All Hail the King & Shang-Chi harmonize all three: Wenwu led the authentic ancient Ten Rings for 1,000 years (never using the title 'Mandarin'); Killian co-opted Ten Rings iconography with actor Trevor Slattery, prompting Wenwu to break Trevor out of Seagate.",
            relatedTmdbIds = listOf("movie:1726", "movie:68721", "short:253980", "movie:566525")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_winter_soldier_strange_2014",
            title = "Project Insight Targeting Stephen Strange in 2014 Before His 2016 Crash",
            eraTag = "2014 -> 2016 (Earth-616)",
            puzzleSummary = "In Captain America: The Winter Soldier (2014), HYDRA Agent Jasper Sitwell names 'Stephen Strange' on Project Insight's target list two years before Strange's car crash and Kamar-Taj training.",
            officialResolution = "Arnim Zola's 21st-century algorithm predicted *future* ideological threats from public records—flagging world-famous, anti-authoritarian NYC neurosurgeon Dr. Stephen Strange years before he learned magic.",
            relatedTmdbIds = listOf("movie:100402", "movie:284052")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_odin_fake_infinity_gauntlet",
            title = "Two Infinity Gauntlets: Odin's 2011 Asgard Vault vs. Thanos's Gauntlet",
            eraTag = "2011 -> 2015 -> 2017",
            puzzleSummary = "A right-handed jeweled Infinity Gauntlet appears inside Odin's Asgardian trophy vault in Thor (2011), yet Thanos retrieves an empty left-handed Gauntlet from Nidavellir in Age of Ultron (2015).",
            officialResolution = "Hela resolves the prop Easter egg directly on-screen in Thor: Ragnarok (2017), knocking over Odin's right-handed display piece and declaring 'Fake!'—confirming Odin commissioned a replica peace-trophy before Thanos forced Eitri to forge the true Gauntlet.",
            relatedTmdbIds = listOf("movie:10195", "movie:99861", "movie:284053", "movie:299536")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_defenders_sacred_timeline",
            title = "Netflix Defenders Saga Sacred Timeline Placement & Born Again Bridge",
            eraTag = "2014–2018 -> 2024–2028 (Earth-616)",
            puzzleSummary = "Netflix's six Defenders series referenced 'The Incident' (2012) without showing Avengers Tower on the skyline, leading years of debate over whether Daredevil: Born Again was a variant reboot.",
            officialResolution = "Marvel Studios added the complete Defenders Saga to the official Disney+ Earth-616 Sacred Timeline during Echo (2024) and overhauled Born Again to continue directly from Daredevil Season 3 with Foggy, Karen, Bullseye, Punisher, and Jessica Jones.",
            relatedTmdbIds = listOf("tv:61889:s1", "tv:61889:s3", "tv:88329:s1", "tv:122226:s1", "tv:202555:s1", "tv:202555:s2")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_gamora_2014_divergence",
            title = "Why Tony Stark's 2023 Snap Spared 2014 Variant Gamora",
            eraTag = "2014 Branch -> 2023 -> 2026",
            puzzleSummary = "Tony Stark snapped away all of 2014 Thanos's time-displaced forces at Avengers Compound, leading viewers to wonder whether 2014 Gamora was dusted alongside the Black Order.",
            officialResolution = "Because the Mind & Soul Stones carry Tony's exact intent—eliminating only forces loyal to Thanos—2014 Gamora (who had already turned against Thanos alongside Nebula) survived on Earth-616 and joined the Ravagers in Guardians Vol. 3.",
            relatedTmdbIds = listOf("movie:118340", "movie:299536", "movie:299534", "movie:447365")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_tiamut_adamantium",
            title = "Celestial Tiamut's Emergence & The Multi-Year Adamantium Delay",
            eraTag = "2024 -> 2027 (Earth-616)",
            puzzleSummary = "Sersi transmuted the emerging Celestial Tiamut into marble/metal in the Indian Ocean in Eternals, yet several Phase 4–5 projects passed with only a brief background news headline in She-Hulk.",
            officialResolution = "Captain America: Brave New World (2027) pays off Tiamut Island as the center of geopolitics: years of deep-core drilling finally cracked Tiamut's petrified shell to discover refined Adamantium, prompting President Ross's international treaty.",
            relatedTmdbIds = listOf("movie:524434", "tv:92783:s1", "movie:822119")
        ),
        ContinuityDiscrepancyNote(
            id = "retcon_earth_828_excelsior_arrival",
            title = "Thunderbolts* Post-Credits & Earth-828 Fantastic Four Ship Arrival",
            eraTag = "1960s Earth-828 -> 2028 Earth-616",
            puzzleSummary = "The Fantastic Four: First Steps takes place in an alternate 1960s retro-futuristic Manhattan (Earth-828), raising the question of how Reed's family reaches modern 2028 Earth-616 without living through 60 years.",
            officialResolution = "Thunderbolts*'s 14-month-time-jump post-credits scene (filmed on the Avengers: Doomsday set) shows the New Avengers' Watchtower satellite locking onto the Fantastic Four's 4-emblazoned interdimensional ship entering Earth-616 orbit directly after Doom's Baxter Building appearance.",
            relatedTmdbIds = listOf("movie:986056", "movie:617126", "movie:1003596")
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
