package com.multiverse.continuity.domain.continuity

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Base64
import java.util.Locale
import java.util.Random
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BingoToneArchetype(val displayLabel: String) {
    COSMIC_MULTIVERSE("Cosmic & Multiverse Incursion"),
    STREET_LEVEL_NOIR("Street-Level & Vigilante Noir"),
    SPY_TECH_AVENGERS("Avengers, Espionage & Tech"),
    MYSTIC_SUPERNATURAL("Mystic Arts & Supernatural"),
    MUTANT_LEGACY("Mutant & Legacy Cinema")
}

@Serializable
data class WatchPartyParticipant(
    val participantId: String,
    val displayName: String,
    val lockedBlindRating: Float? = null,
    val watchedCountSnapshot: Int = 0,
    val sampleWatchedIds: List<String> = emptyList(),
    val triviaScore: Int = 0
)

@Serializable
data class WatchPartyRoomSession(
    val roomCode: String,
    val hostName: String,
    val featuredTmdbId: String,
    val featuredTitle: String,
    val secondFeatureTmdbId: String? = null,
    val secondFeatureTitle: String? = null,
    val sessionDateIso: String = "2027-01-01",
    val participants: List<WatchPartyParticipant> = emptyList(),
    val ratingsRevealed: Boolean = false,
    val bingoSeed: Int = 616,
    val markedBingoIndices: List<Int> = listOf(12),
    val bingoWinnerName: String? = null,
    val intermissionDurationMinutes: Int = 10,
    val intermissionEndEpochMs: Long? = null
)

data class GroupRatingConsensus(
    val totalVoters: Int,
    val averageStars: Float,
    val spreadStars: Float,
    val highestVoterName: String?,
    val lowestVoterName: String?,
    val consensusAwardTitle: String
)

data class BingoSquare(
    val index: Int,
    val text: String,
    val isFreeCenter: Boolean = false,
    val isMarked: Boolean = false
)

data class BingoBoardState(
    val archetype: BingoToneArchetype,
    val squares: List<BingoSquare>,
    val winningLines: List<List<Int>>
) {
    val hasBingo: Boolean get() = winningLines.isNotEmpty()
}

data class CouchTriviaQuestion(
    val questionId: String,
    val sourceTmdbId: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class CoWatcherTasteMatch(
    val partnerLabel: String,
    val sharedTitlesCount: Int,
    val averageJointRating: Float?,
    val tasteMatchPercent: Int,
    val topSharedFavoriteTitle: String?
)

/**
 * Wave 18 (`v8.3.0`):
 * 1. Zero-Account Local QR / `MWP1:` Watch-Party Room Codec
 * 2. Blind Vote & Simultaneous Reveal Group Rating Ritual
 * 3. Era-Aware `5×5` Marvel Trope & Easter-Egg Bingo
 * 4. Double-Feature Intermission Countdown Formatter
 * 5. Spoiler-Safe Common-Watched Couch Trivia Duel
 * 6. `1080×1920` Post-Session "Movie Night Recap" Story Poster Renderer
 * 7. Linked Co-Watcher Profiles & Taste-Match `%` Analytics
 */
object WatchPartyAndBingoEngine {

    const val INVITE_PREFIX = "MWP1:"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // =========================================================================
    // 1. Room Creation & Zero-Account MWP1 QR / Share Code
    // =========================================================================

    fun createNewRoom(
        hostName: String,
        featured: MediaCatalogEntity,
        hostWatchedIds: Collection<String>,
        secondFeature: MediaCatalogEntity? = null
    ): WatchPartyRoomSession {
        val seed = abs((featured.tmdbId + hostName + System.currentTimeMillis()).hashCode()) % 900_000 + 100_000
        val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = Random(seed.toLong())
        val shortCode = buildString {
            append("616-")
            repeat(3) { append(codeChars[rng.nextInt(codeChars.length)]) }
        }
        val cleanHost = hostName.trim().ifBlank { "Host" }
        val hostParticipant = WatchPartyParticipant(
            participantId = "host",
            displayName = cleanHost,
            lockedBlindRating = null,
            watchedCountSnapshot = hostWatchedIds.size,
            sampleWatchedIds = hostWatchedIds.take(120)
        )
        return WatchPartyRoomSession(
            roomCode = shortCode,
            hostName = cleanHost,
            featuredTmdbId = featured.tmdbId,
            featuredTitle = featured.title,
            secondFeatureTmdbId = secondFeature?.tmdbId,
            secondFeatureTitle = secondFeature?.title,
            sessionDateIso = LocalDate.now().toString(),
            participants = listOf(hostParticipant),
            ratingsRevealed = false,
            bingoSeed = seed,
            markedBingoIndices = listOf(12)
        )
    }

    fun encodeSessionJson(session: WatchPartyRoomSession): String =
        json.encodeToString(session)

    fun decodeSessionJson(rawJson: String): WatchPartyRoomSession? {
        if (rawJson.isBlank()) return null
        return runCatching {
            json.decodeFromString<WatchPartyRoomSession>(rawJson)
        }.getOrNull()
    }

    fun encodeWatchPartyInviteCode(session: WatchPartyRoomSession): String {
        // Trim large watched lists inside QR invite so QR matrix stays compact & instant-scan!
        val compactParticipants = session.participants.map { p ->
            p.copy(sampleWatchedIds = p.sampleWatchedIds.take(40))
        }
        val payloadBytes = json.encodeToString(session.copy(participants = compactParticipants))
            .toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(payloadBytes) }
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(bos.toByteArray())
        return "$INVITE_PREFIX$b64"
    }

    fun decodeWatchPartyInviteCode(rawInput: String): WatchPartyRoomSession? {
        val trimmed = rawInput.trim()
        val token = when {
            trimmed.startsWith(INVITE_PREFIX, ignoreCase = true) ->
                trimmed.substring(INVITE_PREFIX.length).trim()
            trimmed.contains("code=MWP1:", ignoreCase = true) ->
                trimmed.substringAfter("MWP1:").substringBefore("&").trim()
            else -> return null
        }
        return runCatching {
            val compressed = Base64.getUrlDecoder().decode(token)
            val text = GZIPInputStream(ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).readText()
            json.decodeFromString<WatchPartyRoomSession>(text)
        }.getOrNull()
    }

    // =========================================================================
    // 2. Blind Vote & Simultaneous Reveal Ritual
    // =========================================================================

    fun lockParticipantBlindVote(
        session: WatchPartyRoomSession,
        participantId: String,
        stars: Float
    ): WatchPartyRoomSession {
        val clamped = ((stars.coerceIn(0.5f, 5.0f) * 2f).roundToInt()) / 2f
        val updated = session.participants.map { p ->
            if (p.participantId == participantId) p.copy(lockedBlindRating = clamped) else p
        }
        return session.copy(participants = updated)
    }

    fun addGuestParticipant(
        session: WatchPartyRoomSession,
        guestName: String,
        guestWatchedIds: Collection<String> = emptyList()
    ): WatchPartyRoomSession {
        val clean = guestName.trim()
        if (clean.isEmpty()) return session
        if (session.participants.any { it.displayName.equals(clean, ignoreCase = true) }) return session
        val guest = WatchPartyParticipant(
            participantId = "guest_${session.participants.size + 1}_${abs(clean.hashCode()) % 999}",
            displayName = clean,
            watchedCountSnapshot = guestWatchedIds.size,
            sampleWatchedIds = guestWatchedIds.take(80)
        )
        return session.copy(participants = session.participants + guest)
    }

    fun computeGroupRatingConsensus(session: WatchPartyRoomSession): GroupRatingConsensus {
        val voted = session.participants.filter { it.lockedBlindRating != null }
        if (voted.isEmpty()) {
            return GroupRatingConsensus(
                totalVoters = 0,
                averageStars = 0f,
                spreadStars = 0f,
                highestVoterName = null,
                lowestVoterName = null,
                consensusAwardTitle = "Awaiting Blind Votes"
            )
        }
        val scores = voted.mapNotNull { it.lockedBlindRating }
        val avg = scores.average().toFloat()
        val maxVoter = voted.maxByOrNull { it.lockedBlindRating ?: 0f }
        val minVoter = voted.minByOrNull { it.lockedBlindRating ?: 5f }
        val spread = (scores.maxOrNull() ?: 0f) - (scores.minOrNull() ?: 0f)
        val award = when {
            voted.size >= 2 && spread <= 0.5f && avg >= 4.25f -> "⚡ Unanimously Worthy of Mjolnir"
            spread >= 2.0f -> "🛡️⚔️ Civil War Split Decision"
            avg >= 4.0f -> "✨ Sacred Timeline Certified"
            avg >= 3.0f -> "🍿 Solid Multiverse Popcorn Night"
            else -> "⏳ TVA Prune Candidate"
        }
        return GroupRatingConsensus(
            totalVoters = voted.size,
            averageStars = (avg * 100f).roundToInt() / 100f,
            spreadStars = (spread * 10f).roundToInt() / 10f,
            highestVoterName = maxVoter?.displayName,
            lowestVoterName = minVoter?.displayName,
            consensusAwardTitle = award
        )
    }

    // =========================================================================
    // 3. Era-Aware Marvel Trope & Easter-Egg 5x5 Bingo
    // =========================================================================

    private val COMMON_MARVEL_TROPES = listOf(
        "Marvel Studios Flipbook Intro",
        "Superhero 3-Point Landing",
        "Mid-Credits Setup Stinger",
        "Post-Credits Gag or Title Card",
        " '...Will Return' Text",
        "suit-Up / Nano-Helmet Reveal",
        "616 / Comic Issue Number Easter Egg",
        "Roxxon, Stark or Oscorp Signage",
        "Heroic Slow-Mo Team Walk",
        "Quip Right After Huge Explosion",
        "Classic Comic Costume Tease",
        "Sky Beam or Dimensional Portal"
    )

    private val TONE_SPECIFIC_TROPES: Map<BingoToneArchetype, List<String>> = mapOf(
        BingoToneArchetype.COSMIC_MULTIVERSE to listOf(
            "Variant Cameo Surprise",
            "Incursion / Timeline Branch Alert",
            "TVA TemPad or Time Door",
            "Cosmic Entity or Watcher Sighting",
            "Classic Needle-Drop Needle Cue",
            "Earth Designation Spoken Aloud",
            "Infinity Relic / Quantum Tech",
            "Spaceship Jump-Point Hexagon",
            "Alternate Universe Suit Colorway",
            "Multiverse Rules Whiteboard Explain",
            "Battleworld / Void Wreckage Easter Egg",
            "Timeline Anchor Callback Quote",
            "Cross-Franchise Musical Motif"
        ),
        BingoToneArchetype.STREET_LEVEL_NOIR to listOf(
            "Single-Take Hallway Fight",
            "Rooftop Rain Conversation",
            "Hell's Kitchen / NYC Skyline Shot",
            "Police Radio / Crime Board Montage",
            "Bruised Knuckles Bandaging Scene",
            "Moral 'No-Kill Rule' Debate",
            "Daily Bugle or NY Bulletin Headline",
            "Kingpin / Crime Boss Monologue",
            "Courtroom or Interrogation Scene",
            "Neon Diner or Bodega Meetup",
            "Grappling Hook / Parkour Traverse",
            "Secret Identity Close Call",
            "Nelson & Murdock / Rand Easter Egg"
        ),
        BingoToneArchetype.SPY_TECH_AVENGERS to listOf(
            "Baseball Cap + Sunglasses Disguise",
            "Holographic Swipe Table",
            "S.H.I.E.L.D. / SWORD / Damage Control",
            "Classified Dossier Redacted Stamp",
            "Quinjet or Helicarrier Briefing",
            "Ear-Comms 'On Your Left' Banter",
            "Vibranium or Stark Tech Upgrade",
            "Car Chase With Bulletproof SUV",
            "Double-Agent Betrayal Reveal",
            "UN / Senate Hearing Broadcast",
            "Countdown Timer Stops Under 5s",
            "Safe-House Off the Grid",
            "Avengers Tower / Compound Cameo"
        ),
        BingoToneArchetype.MYSTIC_SUPERNATURAL to listOf(
            "Eldritch Mandala / Rune Casting",
            "Sanctum Sanctorum / Relic Case",
            "Ancient Tome or Darkhold Page",
            "Astral Projection / Dreamwalk",
            "Creepy Practical Creature Effect",
            "Latin / Sokovian / Witches' Chant",
            "Mirror Dimension Geometry Shift",
            "Haunted Vision of Past Trauma",
            "Cursed Artifact Warning Ignored",
            "Candlelit Ritual Circle",
            "Cloak / Mystical Weapon Sentience",
            "Mephisto / Chthon Lore Hint",
            "Moonlit Transformation Sequence"
        ),
        BingoToneArchetype.MUTANT_LEGACY to listOf(
            "X-Mansion / Cerebro Door Opens",
            "Adamantium Claws 'SNIKT!'",
            "Mutant Rights News Broadcast",
            "Danger Room or Jet Hangar",
            "Sentinel / Trask / Weapon X Nod",
            "4th-Wall Meta Studio Joke",
            "Yellow & Blue Suit Callback",
            "Telepathic Freeze-Frame Crowd",
            "2000s Rock / Pop Needle Drop",
            "Chess Game or Philosophical Debate",
            "Omega-Level Power Surge",
            "School Hallway Mutant Cameo",
            "Xavier / Magneto Ideological Clash"
        )
    )

    fun classifyBingoArchetype(catalog: MediaCatalogEntity?): BingoToneArchetype {
        if (catalog == null) return BingoToneArchetype.COSMIC_MULTIVERSE
        val org = MarvelOrganization.fromCatalog(catalog)
        val hay = "${catalog.title} ${catalog.overview} ${catalog.sagaName}".lowercase()
        return when {
            org == MarvelOrganization.FOX_MUTANTS_FF ||
                catalog.earthId in setOf(EarthId.EARTH_10005, EarthId.EARTH_92131) ||
                hay.contains("x-men") || hay.contains("wolverine") || hay.contains("deadpool") || hay.contains("mutant") ->
                BingoToneArchetype.MUTANT_LEGACY
            org == MarvelOrganization.NETFLIX_DEFENDERS ||
                hay.contains("daredevil") || hay.contains("punisher") || hay.contains("kingpin") ||
                hay.contains("echo") || hay.contains("hawkeye") || hay.contains("friendly neighborhood") ->
                BingoToneArchetype.STREET_LEVEL_NOIR
            hay.contains("strange") || hay.contains("agatha") || hay.contains("wandavision") ||
                hay.contains("werewolf") || hay.contains("blade") || hay.contains("moon knight") ||
                hay.contains("ghost rider") || hay.contains("helstrom") ->
                BingoToneArchetype.MYSTIC_SUPERNATURAL
            catalog.earthId in setOf(EarthId.TVA_VOID, EarthId.EARTH_828, EarthId.EARTH_1610B, EarthId.SPIDER_VERSE) ||
                hay.contains("multiverse") || hay.contains("loki") || hay.contains("secret wars") ||
                hay.contains("doomsday") || hay.contains("guardians") || hay.contains("quantumania") ||
                hay.contains("spider-verse") || hay.contains("no way home") ->
                BingoToneArchetype.COSMIC_MULTIVERSE
            else -> BingoToneArchetype.SPY_TECH_AVENGERS
        }
    }

    private val BINGO_WIN_LINES: List<List<Int>> = buildList {
        // 5 rows
        for (r in 0..4) add((0..4).map { c -> r * 5 + c })
        // 5 cols
        for (c in 0..4) add((0..4).map { r -> r * 5 + c })
        // 2 diagonals
        add(listOf(0, 6, 12, 18, 24))
        add(listOf(4, 8, 12, 16, 20))
    }

    fun detectBingoWinningLines(markedIndices: Set<Int>): List<List<Int>> =
        BINGO_WIN_LINES.filter { line -> line.all { it in markedIndices } }

    fun buildBingoBoard(
        catalog: MediaCatalogEntity?,
        seed: Int,
        markedIndices: Collection<Int>,
        playerIndexOffset: Int = 0
    ): BingoBoardState {
        val archetype = classifyBingoArchetype(catalog)
        val pool = (TONE_SPECIFIC_TROPES[archetype].orEmpty() + COMMON_MARVEL_TROPES).distinct().toMutableList()
        val rng = Random((seed + playerIndexOffset * 7919).toLong())
        // Deterministic Fisher-Yates shuffle
        for (i in pool.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = pool[i]
            pool[i] = pool[j]
            pool[j] = tmp
        }
        val selected24 = pool.take(24)
        val markedSet = (markedIndices.toSet() + 12)
        val squares = (0 until 25).map { idx ->
            if (idx == 12) {
                BingoSquare(
                    index = 12,
                    text = "★ FREE: CREATOR / CAMEO NOD",
                    isFreeCenter = true,
                    isMarked = true
                )
            } else {
                val poolIdx = if (idx < 12) idx else idx - 1
                BingoSquare(
                    index = idx,
                    text = selected24.getOrElse(poolIdx) { "Marvel Easter Egg #${idx + 1}" },
                    isFreeCenter = false,
                    isMarked = idx in markedSet
                )
            }
        }
        return BingoBoardState(
            archetype = archetype,
            squares = squares,
            winningLines = detectBingoWinningLines(markedSet)
        )
    }

    fun toggleBingoSquare(
        session: WatchPartyRoomSession,
        squareIndex: Int
    ): WatchPartyRoomSession {
        if (squareIndex == 12 || squareIndex !in 0..24) return session
        val current = session.markedBingoIndices.toMutableSet().apply { add(12) }
        if (squareIndex in current) current.remove(squareIndex) else current.add(squareIndex)
        val hasWin = detectBingoWinningLines(current).isNotEmpty()
        val winner = when {
            hasWin && session.bingoWinnerName.isNullOrBlank() -> session.hostName
            !hasWin -> null
            else -> session.bingoWinnerName
        }
        return session.copy(
            markedBingoIndices = current.sorted(),
            bingoWinnerName = winner
        )
    }

    // =========================================================================
    // 4. Double-Feature Intermission Timer Formatter
    // =========================================================================

    fun formatIntermissionCountdown(remainingSeconds: Long): String {
        val clamped = remainingSeconds.coerceAtLeast(0L)
        val mins = clamped / 60L
        val secs = clamped % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    // =========================================================================
    // 5. Multiplayer Couch "Trial of The Watcher" Trivia Duel (Common-Watched Only!)
    // =========================================================================

    fun computeCommonWatchedIntersection(
        session: WatchPartyRoomSession,
        hostEntries: List<TimelineEntryRelation>
    ): Set<String> {
        val hostWatched = hostEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
        val guestSets = session.participants
            .filter { it.participantId != "host" && it.sampleWatchedIds.isNotEmpty() }
            .map { it.sampleWatchedIds.toSet() }
        if (guestSets.isEmpty()) return hostWatched
        return guestSets.fold(hostWatched) { acc, next -> acc.intersect(next) }
    }

    fun generateSpoilerSafeRoomTrivia(
        allEntries: List<TimelineEntryRelation>,
        commonWatchedIds: Set<String>,
        roomSeed: Int,
        questionCount: Int = 10
    ): List<CouchTriviaQuestion> {
        val poolEntries = allEntries
            .filter { it.catalog.tmdbId in commonWatchedIds }
            .ifEmpty { allEntries.filter { it.isWatched } }
            .ifEmpty { allEntries.take(15) }
            .sortedBy { it.catalog.tmdbId }

        if (poolEntries.isEmpty()) return emptyList()
        val rng = Random(roomSeed.toLong())
        val shuffled = poolEntries.toMutableList()
        for (i in shuffled.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = shuffled[i]
            shuffled[i] = shuffled[j]
            shuffled[j] = tmp
        }

        val allEarths = listOf("Earth-616", "Earth-10005", "Earth-96283", "Earth-120703", "Earth-828", "Earth-92131", "TVA/Void")
        val questions = mutableListOf<CouchTriviaQuestion>()

        var idx = 0
        while (questions.size < questionCount && idx < shuffled.size * 2) {
            val entry = shuffled[idx % shuffled.size]
            val cat = entry.catalog
            val mode = idx % 3
            idx++
            when (mode) {
                0 -> {
                    // In-Universe Year question
                    val correctYear = cat.inUniverseYearStart.toString()
                    val distractors = listOf(
                        (cat.inUniverseYearStart - 3).toString(),
                        (cat.inUniverseYearStart + 2).toString(),
                        (cat.inUniverseYearStart + 5).toString()
                    ).distinct().filter { it != correctYear }.take(3)
                    if (distractors.size == 3) {
                        val opts = (distractors + correctYear).shuffled(rng)
                        questions += CouchTriviaQuestion(
                            questionId = "q_${questions.size + 1}_${cat.tmdbId}_yr",
                            sourceTmdbId = cat.tmdbId,
                            prompt = "In what primary in-universe year do the events of \"${cat.title}\" begin?",
                            options = opts,
                            correctIndex = opts.indexOf(correctYear),
                            explanation = "${cat.title} is anchored in Year ${cat.inUniverseYearStart} on ${cat.earthId.canonicalName}."
                        )
                    }
                }
                1 -> {
                    // Reality / Earth Designation question
                    val correctEarth = cat.earthId.canonicalName
                    val distractors = allEarths.filter { it != correctEarth }.shuffled(rng).take(3)
                    val opts = (distractors + correctEarth).shuffled(rng)
                    questions += CouchTriviaQuestion(
                        questionId = "q_${questions.size + 1}_${cat.tmdbId}_earth",
                        sourceTmdbId = cat.tmdbId,
                        prompt = "Which multiverse reality is \"${cat.title}\" primarily set in?",
                        options = opts,
                        correctIndex = opts.indexOf(correctEarth),
                        explanation = "${cat.title} takes place on ${cat.earthId.canonicalName} (${cat.earthId.subtitle})."
                    )
                }
                else -> {
                    // Prerequisite / Continuity Lead-In question
                    val prereqEntry = cat.prerequisiteTmdbIds
                        .mapNotNull { pid -> allEntries.firstOrNull { it.catalog.tmdbId == pid } }
                        .firstOrNull()
                    if (prereqEntry != null) {
                        val correctTitle = prereqEntry.catalog.title
                        val distractors = allEntries
                            .map { it.catalog.title }
                            .filter { it != correctTitle && it != cat.title }
                            .distinct()
                            .shuffled(rng)
                            .take(3)
                        if (distractors.size == 3) {
                            val opts = (distractors + correctTitle).shuffled(rng)
                            questions += CouchTriviaQuestion(
                                questionId = "q_${questions.size + 1}_${cat.tmdbId}_pre",
                                sourceTmdbId = cat.tmdbId,
                                prompt = "Which project is a direct continuity prerequisite leading into \"${cat.title}\"?",
                                options = opts,
                                correctIndex = opts.indexOf(correctTitle),
                                explanation = "$correctTitle directly sets up ${cat.title}."
                            )
                        }
                    }
                }
            }
        }
        return questions.take(questionCount)
    }

    // =========================================================================
    // 6. Linked Co-Watcher Profiles & Taste-Match % Analytics
    // =========================================================================

    private val NON_PERSON_TAGS = setOf("Opening Night", "IMAX", "Disney+", "Solo", "Rewatch", "4K UHD", "Blu-ray")

    fun computeCoWatcherTasteMatchAnalytics(
        entries: List<TimelineEntryRelation>,
        activeRoom: WatchPartyRoomSession? = null
    ): List<CoWatcherTasteMatch> {
        val byTag = HashMap<String, MutableList<TimelineEntryRelation>>()
        for (entry in entries) {
            if (!entry.isWatched) continue
            for (rawTag in entry.watchState?.watchedWithTags.orEmpty()) {
                val clean = rawTag.trim()
                if (clean.isEmpty() || clean in NON_PERSON_TAGS) continue
                byTag.getOrPut(clean) { mutableListOf() }.add(entry)
            }
        }

        val myGlobalRatedAvg = entries.mapNotNull { it.watchState?.personalRating }
            .takeIf { it.isNotEmpty() }
            ?.average()?.toFloat() ?: 4.0f

        val tagResults = byTag.map { (partner, list) ->
            val rated = list.mapNotNull { it.watchState?.personalRating }
            val partnerAvg = rated.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            val topFav = list.maxByOrNull { it.watchState?.personalRating ?: 0f }?.catalog?.title
            // Compare co-watched rating consistency vs global baseline + active room blind vote if matched
            val roomGuestVote = activeRoom?.participants
                ?.firstOrNull { it.displayName.equals(partner, ignoreCase = true) }
                ?.lockedBlindRating
            val hostRoomVote = activeRoom?.participants
                ?.firstOrNull { it.participantId == "host" }
                ?.lockedBlindRating
            val diff = when {
                roomGuestVote != null && hostRoomVote != null -> abs(roomGuestVote - hostRoomVote)
                partnerAvg != null -> abs(partnerAvg - myGlobalRatedAvg) * 0.85f
                else -> 0.45f
            }
            val matchPct = (100f - (diff / 4.5f) * 100f).roundToInt().coerceIn(45, 99)
            CoWatcherTasteMatch(
                partnerLabel = partner,
                sharedTitlesCount = list.size,
                averageJointRating = partnerAvg?.let { (it * 100f).roundToInt() / 100f },
                tasteMatchPercent = matchPct,
                topSharedFavoriteTitle = topFav
            )
        }

        // Also include any active Watch-Party guests not yet in watchedWithTags
        val existingNames = tagResults.map { it.partnerLabel.lowercase() }.toSet()
        val hostVote = activeRoom?.participants?.firstOrNull { it.participantId == "host" }?.lockedBlindRating
        val guestExtras = activeRoom?.participants
            ?.filter { it.participantId != "host" && it.displayName.lowercase() !in existingNames }
            ?.map { guest ->
                val diff = if (guest.lockedBlindRating != null && hostVote != null) {
                    abs(guest.lockedBlindRating - hostVote)
                } else {
                    0.5f
                }
                val matchPct = (100f - (diff / 4.5f) * 100f).roundToInt().coerceIn(50, 100)
                CoWatcherTasteMatch(
                    partnerLabel = guest.displayName,
                    sharedTitlesCount = guest.watchedCountSnapshot.coerceAtLeast(1),
                    averageJointRating = guest.lockedBlindRating,
                    tasteMatchPercent = matchPct,
                    topSharedFavoriteTitle = activeRoom.featuredTitle
                )
            }.orEmpty()

        return (tagResults + guestExtras)
            .sortedWith(compareByDescending<CoWatcherTasteMatch> { it.sharedTitlesCount }.thenByDescending { it.tasteMatchPercent })
    }

    // =========================================================================
    // 7. Post-Session 1080x1920 "Movie Night Recap" Story Poster Renderer
    // =========================================================================

    fun renderMovieNightRecapPosterBitmap(
        session: WatchPartyRoomSession,
        consensus: GroupRatingConsensus,
        bingoBoard: BingoBoardState
    ): Bitmap {
        val width = 1080
        val height = 1920
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF070B16.toInt(), 0xFF17102E.toInt(), 0xFF091D26.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFBBF24.toInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = 32f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC111827.toInt()
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FBBF24
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        canvas.drawText("MARVEL MULTIVERSE WATCH PARTY RECAP", 72f, 128f, goldPaint)
        canvas.drawText("Room ${session.roomCode}  •  ${session.sessionDateIso}", 72f, 178f, bodyPaint)

        // Featured Title Card
        val featureRect = RectF(64f, 224f, width - 64f, 470f)
        canvas.drawRoundRect(featureRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(featureRect, 32f, 32f, borderPaint)
        canvas.drawText("🍿 TONIGHT'S FEATURE", 104f, 290f, goldPaint)
        val clippedTitle = session.featuredTitle.let { if (it.length > 26) it.take(25) + "…" else it }
        canvas.drawText(clippedTitle, 104f, 368f, titlePaint)
        if (!session.secondFeatureTitle.isNullOrBlank()) {
            val secondClipped = session.secondFeatureTitle.let { if (it.length > 34) it.take(33) + "…" else it }
            canvas.drawText("+ Double Feature: $secondClipped", 104f, 426f, bodyPaint)
        }

        // Group Rating Consensus Card
        val ratingRect = RectF(64f, 510f, width - 64f, 1040f)
        canvas.drawRoundRect(ratingRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(ratingRect, 32f, 32f, borderPaint)
        canvas.drawText("★ GROUP RATING REVEAL", 104f, 578f, goldPaint)
        val avgText = if (consensus.totalVoters > 0) {
            String.format(Locale.US, "%.2f ★ Group Average (%d Voters)", consensus.averageStars, consensus.totalVoters)
        } else {
            "Ratings Pending Reveal"
        }
        canvas.drawText(avgText, 104f, 650f, titlePaint.apply { textSize = 46f })
        canvas.drawText(consensus.consensusAwardTitle, 104f, 706f, bodyPaint)

        var rowY = 780f
        session.participants.take(5).forEach { p ->
            val voteText = when {
                !session.ratingsRevealed && p.lockedBlindRating != null -> "🔒 Locked"
                p.lockedBlindRating != null -> String.format(Locale.US, "%.1f ★", p.lockedBlindRating)
                else -> "—"
            }
            val triviaSuffix = if (p.triviaScore > 0) "  •  Trivia ${p.triviaScore} pts" else ""
            canvas.drawText("• ${p.displayName}:  $voteText$triviaSuffix", 108f, rowY, bodyPaint)
            rowY += 52f
        }

        // Trope Bingo Summary Card
        val bingoRect = RectF(64f, 1080f, width - 64f, 1680f)
        canvas.drawRoundRect(bingoRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(bingoRect, 32f, 32f, borderPaint)
        canvas.drawText("🎯 5×5 TROPE BINGO • ${bingoBoard.archetype.displayLabel.uppercase()}", 104f, 1148f, goldPaint.apply { textSize = 30f })
        val markedCount = bingoBoard.squares.count { it.isMarked }
        val bingoHeadline = if (bingoBoard.hasBingo) {
            "🏆 BINGO! (${bingoBoard.winningLines.size} line${if (bingoBoard.winningLines.size == 1) "" else "s"} • Winner: ${session.bingoWinnerName ?: session.hostName})"
        } else {
            "$markedCount / 25 Squares Spotted Tonight"
        }
        canvas.drawText(bingoHeadline, 104f, 1208f, bodyPaint)

        // Mini 5x5 visual grid
        val gridLeft = 180f
        val gridTop = 1248f
        val cellSize = 72f
        val gap = 10f
        val cellMarkedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF34D399.toInt() }
        val cellEmptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E293B.toInt() }
        for (r in 0..4) {
            for (c in 0..4) {
                val sq = bingoBoard.squares[r * 5 + c]
                val left = gridLeft + c * (cellSize + gap)
                val top = gridTop + r * (cellSize + gap)
                canvas.drawRoundRect(
                    RectF(left, top, left + cellSize, top + cellSize),
                    14f,
                    14f,
                    if (sq.isMarked) cellMarkedPaint else cellEmptyPaint
                )
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 26f
        }
        canvas.drawText("Multiverse Continuity Tracker • Sacred Timeline Movie Night", 72f, height - 76f, footerPaint)
        return bmp
    }
}
