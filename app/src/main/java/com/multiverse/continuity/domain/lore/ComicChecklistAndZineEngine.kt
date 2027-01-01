package com.multiverse.continuity.domain.lore

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.multiverse.continuity.core.model.ComicSourcePointer
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.TicketStubMemory
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

data class TrackableComicIssue(
    val issueKey: String,
    val displayLabel: String
)

data class AdaptationDiffDossier(
    val fidelityPercent: Int,
    val verdictBadge: String,
    val faithfulElements: List<String>,
    val screenDivergences: List<String>,
    val containsLateArcSpoilers: Boolean = true
)

@Serializable
data class ReviewJournalEntry(
    val entryId: String,
    val profileId: String,
    val tmdbId: String,
    val titleSnapshot: String,
    val loggedDateIso: String,
    val markdownBody: String,
    val starRatingSnapshot: Float? = null,
    val extractedThemes: List<String> = emptyList(),
    val createdAtEpochMs: Long = 0L
)

data class JournalTextSegment(
    val text: String,
    val isSpoiler: Boolean
)

@Serializable
data class BookmarkedSceneMoment(
    val momentId: String,
    val profileId: String,
    val tmdbId: String,
    val titleSnapshot: String,
    val timestampLabel: String,
    val quoteOrSceneNote: String,
    val createdAtEpochMs: Long = 0L
)

data class AudioCommentaryTrack(
    val tmdbId: String,
    val speakers: String,
    val releaseEdition: String,
    val keyTopics: String
)

/**
 * Wave 19 (`v8.4.0`):
 * 1. Trackable Comic Issue Checklists parsed from `ComicSourcePointer`
 * 2. "Page to Screen" Adaptation Fidelity & Divergence Dossiers
 * 3. Rich Markdown Review Journal with `>!Spoiler!<` Spans & `#Theme` Filtering
 * 4. Favorite Scene Timestamp & Quote Bookmarker (Hall of Moments)
 * 5. Official Director's Audio Commentary Directory & Collector Toggle
 * 6. Printable Personal Continuity Zine / Typeset PDF Book Exporter (`PdfDocument`)
 */
object ComicChecklistAndZineEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // =========================================================================
    // 1. Trackable Comic Issue Checklists
    // =========================================================================

    private val RANGE_REGEX = Regex("""([A-Za-z0-9':.\-\s()]+?)\s*#(\d+)(?:[–\-](\d+))?""")

    fun parseTrackableComicIssues(
        tmdbId: String,
        pointer: ComicSourcePointer
    ): List<TrackableComicIssue> {
        val raw = pointer.keyIssues
        val matches = RANGE_REGEX.findAll(raw).toList()
        val results = mutableListOf<TrackableComicIssue>()

        for (m in matches) {
            val seriesRaw = m.groupValues[1]
                .trim()
                .removePrefix("&")
                .removePrefix(",")
                .trim()
                .ifBlank { pointer.storylineTitle }
            val startNum = m.groupValues[2].toIntOrNull() ?: continue
            val endNum = m.groupValues[3].toIntOrNull() ?: startNum
            val span = (endNum - startNum).coerceAtLeast(0)
            if (span == 0) {
                val label = "$seriesRaw #$startNum"
                results += TrackableComicIssue(issueKey = "$tmdbId|$label", displayLabel = label)
            } else if (span <= 11) {
                for (n in startNum..endNum) {
                    val label = "$seriesRaw #$n"
                    results += TrackableComicIssue(issueKey = "$tmdbId|$label", displayLabel = label)
                }
            } else {
                // Chunk long 20-50 issue runs into 4-6 readable arc segments so checklist stays crisp
                val step = ((span + 1) / 5).coerceAtLeast(4)
                var cur = startNum
                while (cur <= endNum) {
                    val chunkEnd = (cur + step - 1).coerceAtMost(endNum)
                    val label = if (cur == chunkEnd) "$seriesRaw #$cur" else "$seriesRaw #$cur–$chunkEnd"
                    results += TrackableComicIssue(issueKey = "$tmdbId|$label", displayLabel = label)
                    cur = chunkEnd + 1
                }
            }
            if (results.size >= 16) break
        }

        if (results.isEmpty()) {
            val fallbackLabel = "${pointer.storylineTitle} (${pointer.keyIssues})"
            results += TrackableComicIssue(
                issueKey = "$tmdbId|$fallbackLabel",
                displayLabel = fallbackLabel
            )
        }
        return results.take(16)
    }

    fun parseReadIssuesMap(rawJson: String): Map<String, List<String>> {
        if (rawJson.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<String>>>(rawJson)
        }.getOrDefault(emptyMap())
    }

    fun readIssuesForProfile(rawJson: String, profileId: String): Set<String> =
        parseReadIssuesMap(rawJson)[profileId.ifBlank { "default" }].orEmpty().toSet()

    fun encodeToggledComicIssue(
        existingJson: String,
        profileId: String,
        issueKey: String
    ): String {
        val cleanProfile = profileId.ifBlank { "default" }
        val map = parseReadIssuesMap(existingJson).toMutableMap()
        val set = map[cleanProfile].orEmpty().toMutableSet()
        if (issueKey in set) set.remove(issueKey) else set.add(issueKey)
        map[cleanProfile] = set.sorted()
        return json.encodeToString(map.toMap())
    }

    // =========================================================================
    // 2. "Page to Screen" Adaptation Fidelity & Divergence Dossiers
    // =========================================================================

    private val CURATED_DOSSIERS: Map<String, AdaptationDiffDossier> = mapOf(
        "movie:1726" to AdaptationDiffDossier(
            fidelityPercent = 84,
            verdictBadge = "Iconic Modernized Origin",
            faithfulElements = listOf(
                "Cave captivity chest-shrapnel origin with Ho Yinsen sacrificing himself so Mk I can escape.",
                "Adi Granov's 'Extremis' hot-rod red & gold Mk III armor silhouette and repulsor flight physics.",
                "Obadiah Stane betraying Tony and piloting the oversized Iron Monger exo-suit."
            ),
            screenDivergences = listOf(
                "Updates the 1963 Vietnam setting (and 1990s Gulf War retcon) to Afghanistan.",
                "Tony publicly declares 'I am Iron Man' at the press conference, discarding decades of comic bodyguard secret-identity tropes."
            )
        ),
        "movie:100402" to AdaptationDiffDossier(
            fidelityPercent = 88,
            verdictBadge = "Benchmark Brubaker Adaptation",
            faithfulElements = listOf(
                "Ed Brubaker & Steve Epting's brainwashed Bucky Barnes cybernetic-arm assassin reveal ('Who the hell is Bucky?').",
                "Arnim Zola's consciousness preserved inside analog/digital computer banks beneath Camp Lehigh.",
                "70s espionage thriller tone with Nick Fury faking his death to expose corruption."
            ),
            screenDivergences = listOf(
                "Replaces Aleksander Lukin and the Cosmic Cube memory restoration with HYDRA's Project Insight algorithm inside S.H.I.E.L.D.",
                "Introduces Sam Wilson via VA trauma support counseling rather than his comic Harlem/Red Skull island origin."
            )
        ),
        "movie:271110" to AdaptationDiffDossier(
            fidelityPercent = 74,
            verdictBadge = "Character-Driven Reimagining",
            faithfulElements = listOf(
                "Ideological fracture between Tony Stark (oversight) and Steve Rogers (autonomy) culminating in the iconic shield-vs-repulsor clash.",
                "Black Panther's debut hunting Bucky before rising above vengeance.",
                "Airport tarmac spectacle echoing Millar & McNiven's double-page hero collision."
            ),
            screenDivergences = listOf(
                "Sokovia Accords govern enhanced individuals without requiring public unmasking (since most MCU heroes lacked secret identities).",
                "Helmut Zemo is a grieving Sokovian strategist manipulating footage of Howard & Maria Stark's murder rather than a costumed Baron leading Thunderbolts."
            )
        ),
        "movie:299536" to AdaptationDiffDossier(
            fidelityPercent = 79,
            verdictBadge = "Jim Starlin Cosmic Epic",
            faithfulElements = listOf(
                "Silver Surfer's 'Thanos is coming!' crash through Doctor Strange's Sanctum Sanctorum roof adapted with Bruce Banner.",
                "Thanos collecting all six Infinity Stones and executing the universal half-life Snap at the climax.",
                "The Black Order (Ebony Maw, Cull Obsidian, Proxima Midnight, Corvus Glaive) straight from Jonathan Hickman's 'Infinity'."
            ),
            screenDivergences = listOf(
                "Thanos's motivation shifts from courting the literal cosmic entity Lady Death to Malthusian resource balance.",
                "Adam Warlock and Mephisto are omitted from the Gauntlet quest, centering Tony, Thor, and Gamora as Thanos's emotional foils."
            )
        ),
        "movie:634649" to AdaptationDiffDossier(
            fidelityPercent = 72,
            verdictBadge = "Multiverse Redemption Synthesis",
            faithfulElements = listOf(
                "Doctor Strange casting a world-wide memory-wipe spell ('One More Day' / 'One Moment in Time') to restore Peter's secret identity.",
                "F.E.A.S.T. shelter Aunt May philanthropy and Green Goblin delivering Peter's most devastating personal loss.",
                "Spider-Verse live-action convergence uniting Earth-96283, Earth-120703, and Earth-616 Spider-Men."
            ),
            screenDivergences = listOf(
                "Replaces Mephisto erasing Peter & MJ's marriage with a sacrificial multiverse containment spell that erases Peter Parker himself from everyone's memory.",
                "Aunt May delivers the 'With great power, there must also come great responsibility' ethos prior to her death."
            )
        ),
        "movie:127585" to AdaptationDiffDossier(
            fidelityPercent = 81,
            verdictBadge = "Claremont/Byrne Classic Elevated",
            faithfulElements = listOf(
                "Dystopian Sentinel concentration-camp future sending a consciousness back in time to stop Mystique's political assassination.",
                "Bolivar Trask's Sentinel program weaponizing mutant persecution in Washington, D.C.",
                "Simultaneous dual-timeline crosscutting as future X-Men hold the line while history is rewritten."
            ),
            screenDivergences = listOf(
                "Sends Wolverine's consciousness back to 1973 (via Kitty Pryde) instead of adult Kate Pryde projecting back into her younger 1980 body.",
                "Targets Bolivar Trask at the Paris Peace Accords rather than Senator Robert Kelly."
            )
        ),
        "movie:533535" to AdaptationDiffDossier(
            fidelityPercent = 83,
            verdictBadge = "Meta-Multiverse Love Letter",
            faithfulElements = listOf(
                "Classic yellow-and-blue masked John Byrne / Jim Lee Wolverine suit, cowl fins, and berserker stance finally realized in live action.",
                "Cassandra Nova (Grant Morrison's 'E Is for Extinction') psychic finger-phasing and ruthless Void dominance.",
                "Patch, Old Man Logan, Age of Apocalypse, Brown-and-Tan vs. Hulk #181, and crucified Uncanny #251 comic cover recreations."
            ),
            screenDivergences = listOf(
                "Anchors the plot around TVA 'Anchor Beings' and the Time Ripper inside Alioth's Void rather than Genosha's Sentinel genocide."
            )
        ),
        "movie:617126" to AdaptationDiffDossier(
            fidelityPercent = 89,
            verdictBadge = "Pure Kirby Retro-Futurism",
            faithfulElements = listOf(
                "Towering purple-armored cosmic Galactus and herald Silver Surfer demanding Earth-828's surrender from Lee & Kirby's FF #48–50.",
                "1960s Space-Age Manhattan aesthetic, Fantasti-Car, H.E.R.B.I.E., and First Family scientific optimism.",
                "Franklin Richards' reality-shaping cosmic significance drawing eyes across the Multiverse."
            ),
            screenDivergences = listOf(
                "Set on retro-futuristic Earth-828 where the Fantastic Four are already celebrated public icons before crossing toward Earth-616.",
                "Features Shalla-Bal as herald Silver Surfer ahead of the Doomsday incursion."
            )
        ),
        "movie:1003596" to AdaptationDiffDossier(
            fidelityPercent = 85,
            verdictBadge = "Hickman Time Runs Out Collision",
            faithfulElements = listOf(
                "Cascading Multiverse Incursions colliding parallel Earths under red skies from Hickman's New Avengers & Time Runs Out.",
                "Victor Von Doom seizing cosmic initiative where conventional heroes fracture over impossible survival ethics.",
                "Cross-reality convergence of Avengers, Fantastic Four (Earth-828), Thunderbolts, Wakanda, and Earth-10005 X-Men."
            ),
            screenDivergences = listOf(
                "Fuses the Black Priests / Beyonders endgame directly into Doctor Doom's Multiverse Saga ascension following Kang's TVA collapse."
            )
        ),
        "movie:1003598" to AdaptationDiffDossier(
            fidelityPercent = 87,
            verdictBadge = "Ultimate Battleworld Synthesis",
            faithfulElements = listOf(
                "Jonathan Hickman & Esad Ribić's 2015 Secret Wars patchwork Battleworld forged from surviving fragments of collapsed realities.",
                "Lifeboat survivors from Earth-616 and legacy Marvel universes rallying to overthrow God Emperor rule.",
                "Emotional reckoning between Reed Richards, Victor Von Doom, Spider-Man, and legacy multiverse icons."
            ),
            screenDivergences = listOf(
                "Unites three decades of theatrical Marvel cinema realities (616, 828, 10005, 96283, 120703) alongside MCU Disney+ heroes."
            )
        )
    )

    fun adaptationDossierFor(
        catalog: MediaCatalogEntity,
        pointer: ComicSourcePointer = ContentAdvisoryCatalog.comicSourcePointerFor(catalog)
    ): AdaptationDiffDossier {
        CURATED_DOSSIERS[catalog.tmdbId]?.let { return it }
        return AdaptationDiffDossier(
            fidelityPercent = 78,
            verdictBadge = "Screen Continuity Synthesis",
            faithfulElements = listOf(
                "Adapts core character dynamics, iconography, and thematic arcs from ${pointer.storylineTitle} (${pointer.keyIssues}).",
                "Honors ${pointer.creators}'s comic visual motifs while slotting into ${catalog.earthId.canonicalName} continuity."
            ),
            screenDivergences = listOf(
                "Streamlines multi-year comic crossover subplots to fit ${catalog.productionStudio}'s ${catalog.sagaName} timeline around Year ${catalog.inUniverseYearStart}.",
                "Connects supporting characters and relics directly to surrounding screen prerequisites rather than standalone comic tie-ins."
            ),
            containsLateArcSpoilers = false
        )
    }

    // =========================================================================
    // 3. Rich Markdown Review Journal (`>!Spoiler!<` & `#Theme` Filtering)
    // =========================================================================

    private val HASHTAG_REGEX = Regex("""#([A-Za-z0-9_]{2,28})""")
    private val SPOILER_SPAN_REGEX = Regex(""">!(.+?)!<""", setOf(RegexOption.DOT_MATCHES_ALL))

    fun extractThemeHashtags(markdown: String): List<String> =
        HASHTAG_REGEX.findAll(markdown)
            .map { "#${it.groupValues[1]}" }
            .distinctBy { it.lowercase(Locale.US) }
            .toList()

    fun parseSpoilerSegments(markdown: String): List<JournalTextSegment> {
        if (!markdown.contains(">!")) return listOf(JournalTextSegment(markdown, isSpoiler = false))
        val segments = mutableListOf<JournalTextSegment>()
        var cursor = 0
        for (match in SPOILER_SPAN_REGEX.findAll(markdown)) {
            if (match.range.first > cursor) {
                segments += JournalTextSegment(markdown.substring(cursor, match.range.first), isSpoiler = false)
            }
            segments += JournalTextSegment(match.groupValues[1], isSpoiler = true)
            cursor = match.range.last + 1
        }
        if (cursor < markdown.length) {
            segments += JournalTextSegment(markdown.substring(cursor), isSpoiler = false)
        }
        return segments.filter { it.text.isNotEmpty() }
    }

    fun parseJournalEntries(rawJson: String): List<ReviewJournalEntry> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ReviewJournalEntry>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun journalEntriesForProfile(
        rawJson: String,
        profileId: String,
        tmdbIdFilter: String? = null,
        themeFilter: String? = null
    ): List<ReviewJournalEntry> {
        val cleanProfile = profileId.ifBlank { "default" }
        return parseJournalEntries(rawJson)
            .filter { it.profileId == cleanProfile }
            .filter { tmdbIdFilter == null || it.tmdbId == tmdbIdFilter }
            .filter { entry ->
                themeFilter.isNullOrBlank() ||
                    entry.extractedThemes.any { it.equals(themeFilter, ignoreCase = true) }
            }
            .sortedByDescending { it.createdAtEpochMs }
    }

    fun allThemesForProfile(rawJson: String, profileId: String): List<String> =
        journalEntriesForProfile(rawJson, profileId)
            .flatMap { it.extractedThemes }
            .distinctBy { it.lowercase(Locale.US) }
            .sorted()

    fun encodeAddedJournalEntry(
        existingJson: String,
        profileId: String,
        tmdbId: String,
        titleSnapshot: String,
        markdownBody: String,
        starRatingSnapshot: Float?,
        loggedDateIso: String = LocalDate.now().toString()
    ): String {
        val cleanBody = markdownBody.trim()
        if (cleanBody.isEmpty()) return existingJson
        val current = parseJournalEntries(existingJson).toMutableList()
        current.add(
            0,
            ReviewJournalEntry(
                entryId = UUID.randomUUID().toString(),
                profileId = profileId.ifBlank { "default" },
                tmdbId = tmdbId,
                titleSnapshot = titleSnapshot,
                loggedDateIso = loggedDateIso,
                markdownBody = cleanBody,
                starRatingSnapshot = starRatingSnapshot,
                extractedThemes = extractThemeHashtags(cleanBody),
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        return json.encodeToString(current)
    }

    fun encodeDeletedJournalEntry(existingJson: String, entryId: String): String {
        val remaining = parseJournalEntries(existingJson).filterNot { it.entryId == entryId }
        return json.encodeToString(remaining)
    }

    // =========================================================================
    // 4. Favorite Scene Timestamp & Quote Bookmarker (Hall of Moments)
    // =========================================================================

    fun normalizeTimestamp(raw: String): String {
        val parts = raw.trim().split(":").mapNotNull { it.trim().toIntOrNull() }
        return when (parts.size) {
            3 -> String.format(Locale.US, "%02d:%02d:%02d", parts[0], parts[1].coerceIn(0, 59), parts[2].coerceIn(0, 59))
            2 -> String.format(Locale.US, "%02d:%02d", parts[0], parts[1].coerceIn(0, 59))
            1 -> String.format(Locale.US, "%02d:00", parts[0])
            else -> raw.trim().ifBlank { "00:00" }
        }
    }

    fun parseBookmarkedMoments(rawJson: String): List<BookmarkedSceneMoment> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<BookmarkedSceneMoment>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun momentsForProfile(
        rawJson: String,
        profileId: String,
        tmdbIdFilter: String? = null,
        searchQuery: String = ""
    ): List<BookmarkedSceneMoment> {
        val cleanProfile = profileId.ifBlank { "default" }
        val q = searchQuery.trim()
        return parseBookmarkedMoments(rawJson)
            .filter { it.profileId == cleanProfile }
            .filter { tmdbIdFilter == null || it.tmdbId == tmdbIdFilter }
            .filter { m ->
                q.isEmpty() ||
                    m.quoteOrSceneNote.contains(q, ignoreCase = true) ||
                    m.titleSnapshot.contains(q, ignoreCase = true) ||
                    m.timestampLabel.contains(q, ignoreCase = true)
            }
            .sortedByDescending { it.createdAtEpochMs }
    }

    fun encodeAddedSceneMoment(
        existingJson: String,
        profileId: String,
        tmdbId: String,
        titleSnapshot: String,
        rawTimestamp: String,
        quoteOrSceneNote: String
    ): String {
        val cleanNote = quoteOrSceneNote.trim()
        if (cleanNote.isEmpty()) return existingJson
        val current = parseBookmarkedMoments(existingJson).toMutableList()
        current.add(
            0,
            BookmarkedSceneMoment(
                momentId = UUID.randomUUID().toString(),
                profileId = profileId.ifBlank { "default" },
                tmdbId = tmdbId,
                titleSnapshot = titleSnapshot,
                timestampLabel = normalizeTimestamp(rawTimestamp),
                quoteOrSceneNote = cleanNote,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        return json.encodeToString(current)
    }

    fun encodeDeletedSceneMoment(existingJson: String, momentId: String): String {
        val remaining = parseBookmarkedMoments(existingJson).filterNot { it.momentId == momentId }
        return json.encodeToString(remaining)
    }

    // =========================================================================
    // 5. Director's Audio Commentary & Official Companion Track Directory
    // =========================================================================

    private val COMMENTARY_DIRECTORY: Map<String, AudioCommentaryTrack> = listOf(
        AudioCommentaryTrack("movie:1771", "Director Joe Johnston, DP Shelly Johnson & Editor Jeffrey Ford", "4K UHD / Blu-ray / Disney+ Extras", "1940s practical HYDRA sets, skinny-Steve digital compositing & Tesseract prop lore."),
        AudioCommentaryTrack("movie:299537", "Directors Anna Boden & Ryan Fleck", "4K UHD / Blu-ray / Disney+ Extras", "90s Blockbuster production design, de-aging Nick Fury & Goose the Flerken practical takes."),
        AudioCommentaryTrack("movie:1726", "Director Jon Favreau ( Paramount / 4K Collector's Track )", "Ultimate 2-Disc Edition / 4K Bonus", "Improvised script rehearsals with Robert Downey Jr., Stan Winston practical Mk I-III suits & S.H.I.E.L.D. stinger birth."),
        AudioCommentaryTrack("movie:10138", "Director Jon Favreau", "Blu-ray / 4K UHD / Disney+ Extras", "Monaco Grand Prix suitcase armor engineering, War Machine Mk I & Howard Stark Stark Expo World's Fair film."),
        AudioCommentaryTrack("movie:10195", "Director Kenneth Branagh", "Blu-ray / 4K UHD / Disney+ Extras", "Shakespearean Asgardian throne-room blocking, Kirby rainbow-bridge palettes & Hawkeye's crane-basket debut."),
        AudioCommentaryTrack("movie:24428", "Director Joss Whedon", "Blu-ray / 4K UHD / Disney+ Extras", "360-degree Battle of New York long-take hero handoff, Hulkbuster seeds & Thanos mid-credits grin."),
        AudioCommentaryTrack("movie:68721", "Director/Co-Writer Shane Black & Co-Writer Drew Pearce", "Blu-ray / 4K UHD / Disney+ Extras", "Tony's PTSD mechanic tinkerer arc, Trevor Slattery twist & House Party Protocol choreography."),
        AudioCommentaryTrack("movie:100402", "Directors Anthony & Joe Russo + Writers Christopher Markus & Stephen McFeely", "Blu-ray / 4K UHD / Disney+ Extras", "Elevator fight practical stunt breakdown, 70s Three Days of the Condor influences & dismantling S.H.I.E.L.D."),
        AudioCommentaryTrack("movie:118340", "Director James Gunn", "Blu-ray / 4K UHD / Disney+ Extras", "Awesome Mix Vol. 1 temp-track integration, Sean Gunn on-set Rocket performance & Knowhere Celestial lore."),
        AudioCommentaryTrack("movie:99861", "Director Joss Whedon", "Blu-ray / 4K UHD / Disney+ Extras", "Avengers Tower Mjolnir party scene dynamics, Vision's birth & Hulkbuster Johannesburg sequence."),
        AudioCommentaryTrack("movie:102899", "Director Peyton Reed & Star/Co-Writer Paul Rudd", "Blu-ray / 4K UHD / Disney+ Extras", "Macro-photography bathtub/Thomas the Tank Engine scale physics & Quantum Realm Wasp silhouette Easter egg."),
        AudioCommentaryTrack("movie:271110", "Directors Anthony & Joe Russo + Writers Christopher Markus & Stephen McFeely", "Blu-ray / 4K UHD / Disney+ Extras", "Introducing Tom Holland's Spider-Man & Chadwick Boseman's Black Panther in the Leipzig airport sequence."),
        AudioCommentaryTrack("movie:284052", "Director Scott Derrickson", "Blu-ray / 4K UHD / Disney+ Extras", "Steve Ditko acid-trip Dormammu Dark Dimension visuals & Hong Kong reverse-time destruction math."),
        AudioCommentaryTrack("movie:283995", "Director James Gunn", "Blu-ray / 4K UHD / Disney+ Extras", "Yondu's Ravager funeral emotional core, Ego's Kurt Russell de-aging & Stan Lee Watcher informant cameo."),
        AudioCommentaryTrack("movie:284053", "Director Taika Waititi", "Blu-ray / 4K UHD / Disney+ Extras", "80s Jack Kirby Sakaar color explosion, Mark Mothersbaugh synth score & Korg improvisation."),
        AudioCommentaryTrack("movie:284054", "Director Ryan Coogler & Production Designer Hannah Beachler", "Blu-ray / 4K UHD / Disney+ Extras", "Afrofuturist Wakandan districts, Ancestral Plane sunset cinematography & Killmonger's museum heist cues."),
        AudioCommentaryTrack("movie:299536", "Directors Anthony & Joe Russo + Writers Christopher Markus & Stephen McFeely", "Blu-ray / 4K UHD / Disney+ Extras", "Balancing 30+ heroes into intersecting Titan/Wakanda/Nidavellir pods & crafting the silent Snap ending."),
        AudioCommentaryTrack("movie:299534", "Directors Anthony & Joe Russo + Writers Christopher Markus & Stephen McFeely", "Blu-ray / 4K UHD / Disney+ Extras", "Time Heist rules, Cap wielding Mjolnir crowd timing, Portals assembly & 'I am Iron Man' final reshoot day."),
        AudioCommentaryTrack("movie:566525", "Director Destin Daniel Cretton & Co-Writer Dave Callaham", "Blu-ray / 4K UHD / Disney+ Extras", "Jackie Chan Stunt Team bus fight choreography, Wenwu's bamboo forest wuxia duel & Ten Rings beacon stinger."),
        AudioCommentaryTrack("movie:453395", "Director Sam Raimi, Writer Michael Waldron & Producer Richie Palmer", "Blu-ray / 4K UHD / Disney+ Extras", "Evil Dead horror transitions, Earth-838 Illuminati casting secrets & zombie-Strange cloak of damned souls."),
        AudioCommentaryTrack("movie:616037", "Director Taika Waititi", "Blu-ray / 4K UHD / Disney+ Extras", "Monochrome Shadow Realm lighting physics & Jane Foster Mighty Thor Mjolnir fracture mechanics."),
        AudioCommentaryTrack("movie:505642", "Director Ryan Coogler, DP Autumn Durald Arkapaw & Co-Writer Joe Robert Cole", "Blu-ray / 4K UHD / Disney+ Extras", "Honoring Chadwick Boseman's legacy, underwater Talokan lighting & Namor's Mesoamerican design."),
        AudioCommentaryTrack("movie:447365", "Director James Gunn", "Blu-ray / 4K UHD / Disney+ Extras", "Rocket's origin emotional spine, No Sleep Till Brooklyn hallway oner & High Evolutionary practical prosthetics."),
        AudioCommentaryTrack("movie:533535", "Director Shawn Levy & Star/Co-Writer/Producer Ryan Reynolds", "4K UHD Steelbook / Digital Bonus", "Hugh Jackman's yellow suit test day, Void legacy Marvel cameos (Blade, Elektra, Gambit, X-23) & Madonna needle-drop clearance."),
        AudioCommentaryTrack("movie:617126", "Director Matt Shakman & Production Designer Kasra Farahani", "4K UHD / Disney+ Extras", "Building retro-futuristic 1960s Earth-828 Manhattan miniatures, practical H.E.R.B.I.E. puppetry & Galactus scale framing."),
        AudioCommentaryTrack("movie:36647", "Star Wesley Snipes, Director Stephen Norrington, Writer David S. Goyer & Producer Peter Frankfurt", "4K UHD / New Line Platinum Blu-ray", "Blood-rave opening club sequence, Daywalker sword choreography & launching modern Marvel cinema in 1998."),
        AudioCommentaryTrack("movie:36586", "Director Guillermo del Toro & Producer Peter Frankfurt (+ Writer David S. Goyer Track)", "4K UHD / Blu-ray", "Reaper jaw prosthetics, Prague sewer lighting & comic-book panel framing."),
        AudioCommentaryTrack("movie:557", "Director Sam Raimi, Producer Laura Ziskin, Kirstin Dunst & VFX Supervisor John Dykstra", "4K UHD / Blu-ray", "Upside-down rain kiss, practical Goblin mask vs. Dafoe performance & organic web-swinging camera rigs."),
        AudioCommentaryTrack("movie:558", "Director Sam Raimi, Tobey Maguire, Producer Avi Arad & Co-Producer Grant Curtis", "4K UHD / Spider-Man 2.1 Blu-ray", "Operating-room horror homage for Doc Ock's tentacles & elevated train rescue practical stunts."),
        AudioCommentaryTrack("movie:36658", "Director Bryan Singer, DP Newton Thomas Sigel & Co-Writers Michael Dougherty / Dan Harris", "4K UHD / X2 Blu-ray", "Nightcrawler White House oval-office teleportation rig & Wolverine's X-Mansion kitchen raid."),
        AudioCommentaryTrack("movie:127585", "Director Bryan Singer & Composer/Editor John Ottman (Rogue Cut Track)", "The Rogue Cut 4K / Blu-ray", "Quicksilver Pentagon kitchen 3,000-fps phantom camera shoot & restoring Anna Paquin's Cerebro rescue."),
        AudioCommentaryTrack("movie:263115", "Director/Co-Writer James Mangold", "4K UHD / Logan Noir Edition", "Shane western influences, R-rated practical claw impacts & Dafne Keen's fierce X-23 audition."),
        AudioCommentaryTrack("movie:324857", "Directors Bob Persichetti, Peter Ramsey & Rodney Rothman + Producers Phil Lord & Chris Miller", "4K UHD / Blu-ray", "Animating on twos with Ben-Day dots, Kirby crackle & Miles Morales' 'What's Up Danger' leap of faith."),
        AudioCommentaryTrack("movie:569094", "Directors Joaquim Dos Santos, Kemp Powers & Justin K. Thompson + Writers/Producers Lord & Miller", "4K UHD / Blu-ray", "Gwen's Earth-65 mood-ring watercolor drips, Spider-Punk 3-frame collage cutouts & Nueva York Spider-Society.")
    ).associateBy { it.tmdbId }

    fun commentaryTrackFor(catalog: MediaCatalogEntity): AudioCommentaryTrack? =
        COMMENTARY_DIRECTORY[catalog.tmdbId]

    fun parseWatchedCommentaries(csv: String): Set<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun isCommentaryWatched(csv: String, profileId: String, tmdbId: String): Boolean {
        val key = "${profileId.ifBlank { "default" }}|$tmdbId"
        return key in parseWatchedCommentaries(csv)
    }

    fun toggleCommentaryWatchedCsv(existingCsv: String, profileId: String, tmdbId: String): String {
        val key = "${profileId.ifBlank { "default" }}|$tmdbId"
        val set = parseWatchedCommentaries(existingCsv).toMutableSet()
        if (key in set) set.remove(key) else set.add(key)
        return set.sorted().joinToString(",")
    }

    fun watchedCommentaryCountForProfile(csv: String, profileId: String): Int {
        val prefix = "${profileId.ifBlank { "default" }}|"
        return parseWatchedCommentaries(csv).count { it.startsWith(prefix) }
    }

    // =========================================================================
    // 6. Printable Personal Continuity Zine / Typeset PDF Book Exporter
    // =========================================================================

    fun exportPersonalContinuityZinePdf(
        outputFile: File,
        profileName: String,
        activeEntries: List<TimelineEntryRelation>,
        journalEntries: List<ReviewJournalEntry>,
        moments: List<BookmarkedSceneMoment>,
        readComicIssuesCount: Int,
        watchedCommentaryCount: Int,
        ticketStubs: List<TicketStubMemory>
    ): Int {
        val doc = PdfDocument()
        val pageWidth = 612  // 8.5 in * 72 pt
        val pageHeight = 792 // 11.0 in * 72 pt
        var pageNum = 0

        val bgPaint = Paint().apply { color = 0xFF0A0F1D.toInt() }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF131C31.toInt() }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFBBF24.toInt()
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 18f
        }
        val h1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 26f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 9.5f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF34D399.toInt()
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10.5f
        }

        fun startNewPage(sectionHeader: String): Pair<PdfDocument.Page, Canvas> {
            pageNum += 1
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(info)
            val c = page.canvas
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
            c.drawText("MULTIVERSE CONTINUITY ZINE  •  ${profileName.uppercase(Locale.US)}", 42f, 36f, mutedPaint)
            c.drawText("Page $pageNum", pageWidth - 88f, 36f, mutedPaint)
            c.drawText(sectionHeader, 42f, 64f, goldPaint)
            return page to c
        }

        val watched = activeEntries.filter { it.isWatched }
            .sortedBy { it.effectiveNarrativeSortKey }
        val totalHours = watched.sumOf { it.catalog.runtimeMinutes } / 60
        val ratedList = watched.mapNotNull { it.watchState?.personalRating }
        val avgRating = ratedList.takeIf { it.isNotEmpty() }?.average() ?: 0.0

        // PAGE 1: Cover & Executive Multiverse Dossier
        run {
            val (page, c) = startNewPage("EDITION I • PERSONAL SACRED TIMELINE COMPENDIUM")
            c.drawRoundRect(RectF(42f, 92f, pageWidth - 42f, 290f), 16f, 16f, cardPaint)
            c.drawText("THE WATCHER'S CHRONICLE", 64f, 140f, h1Paint)
            c.drawText("Curated Continuity Ledger for $profileName", 64f, 170f, goldPaint)
            c.drawText("Generated ${LocalDate.now()} • Offline Archival Typeset Zine", 64f, 196f, mutedPaint)
            c.drawText(
                "${watched.size} / ${activeEntries.size} Chapters Watched  •  ${totalHours}h Logged  •  ${String.format(Locale.US, "%.2f ★", avgRating)} Avg Rating",
                64f,
                234f,
                accentPaint
            )
            c.drawText(
                "$readComicIssuesCount Comic Issues Checked  •  $watchedCommentaryCount Audio Commentaries  •  ${ticketStubs.size} Ticket Stubs",
                64f,
                258f,
                bodyPaint
            )

            // Earth Reality Breakdown on Cover
            c.drawText("REALITY COMPLETION MATRIX", 42f, 332f, goldPaint)
            var ey = 358f
            activeEntries.groupBy { it.catalog.earthId }
                .entries
                .sortedBy { it.key.sortRank }
                .forEach { (earth, items) ->
                    val wCount = items.count { it.isWatched }
                    val pct = if (items.isEmpty()) 0 else (wCount * 100 / items.size)
                    c.drawText(
                        "• ${earth.canonicalName} (${earth.subtitle.take(40)}):  $wCount / ${items.size} ($pct%)",
                        50f,
                        ey,
                        bodyPaint
                    )
                    ey += 22f
                }

            // Hall of Moments Preview on Page 1 if space permits
            if (moments.isNotEmpty() && ey < 660f) {
                ey += 18f
                c.drawText("HALL OF BOOKMARKED SCENE MOMENTS (${moments.size})", 42f, ey, goldPaint)
                ey += 22f
                moments.take(6).forEach { m ->
                    val line = "[${m.timestampLabel}] ${m.titleSnapshot} — \"${m.quoteOrSceneNote.take(64)}\""
                    c.drawText(line, 50f, ey, bodyPaint)
                    ey += 18f
                }
            }
            doc.finishPage(page)
        }

        // PAGE 2+: Watched & Rated Continuity Ledger (32 entries per page)
        val watchedChunks = watched.ifEmpty { activeEntries.take(25) }.chunked(32)
        watchedChunks.forEachIndexed { chunkIdx, chunk ->
            val (page, c) = startNewPage("WATCHED CONTINUITY LEDGER (PART ${chunkIdx + 1}/${watchedChunks.size})")
            var y = 94f
            chunk.forEachIndexed { idx, entry ->
                val globalNum = chunkIdx * 32 + idx + 1
                val stars = entry.watchState?.personalRating?.let { String.format(Locale.US, " • %.1f★", it) }.orEmpty()
                val dateStr = entry.watchState?.watchedDate?.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
                val titleClip = entry.catalog.title.let { if (it.length > 46) it.take(45) + "…" else it }
                c.drawText(
                    "$globalNum. $titleClip (${entry.catalog.earthId.canonicalName} • Yr ${entry.catalog.inUniverseYearStart})$stars$dateStr",
                    46f,
                    y,
                    bodyPaint
                )
                y += 20.5f
            }
            doc.finishPage(page)
        }

        // OPTIONAL FINAL PAGE: Review Journal & Ticket Stub Vault
        if (journalEntries.isNotEmpty() || ticketStubs.isNotEmpty()) {
            val (page, c) = startNewPage("CRITICAL REVIEW JOURNAL & TICKET STUB ARCHIVE")
            var y = 96f
            if (journalEntries.isNotEmpty()) {
                journalEntries.take(8).forEach { j ->
                    if (y > 680f) return@forEach
                    val starLabel = j.starRatingSnapshot?.let { String.format(Locale.US, " (%.1f★)", it) }.orEmpty()
                    c.drawText("${j.titleSnapshot}$starLabel • ${j.loggedDateIso} ${j.extractedThemes.joinToString(" ")}", 46f, y, accentPaint)
                    y += 16f
                    // Strip >! !< spoiler markers cleanly in printed personal zine
                    val cleanText = j.markdownBody.replace(">!", "").replace("!<", "").replace("\n", " ")
                    c.drawText(cleanText.take(96), 54f, y, bodyPaint)
                    y += 24f
                }
            }
            if (ticketStubs.isNotEmpty() && y < 680f) {
                y += 12f
                c.drawText("THEATRICAL TICKET STUBS (${ticketStubs.size})", 46f, y, goldPaint)
                y += 20f
                ticketStubs.take(8).forEach { stub ->
                    if (y > 740f) return@forEach
                    c.drawText(
                        "🎟️ ${stub.titleSnapshot} — ${stub.screeningDateIso} @ ${stub.venueOrTheater.ifBlank { "Theater" }} (${stub.formatName})",
                        50f,
                        y,
                        bodyPaint
                    )
                    y += 18f
                }
            }
            doc.finishPage(page)
        }

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return pageNum
    }
}
