package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@Serializable
data class ChronologyCutPack(
    val schemaVersion: Int = 1,
    val packId: String,
    val title: String,
    val author: String = "Multiverse Workshop",
    val badgeEmoji: String = "🎞️",
    val description: String,
    val strictSubsetOnly: Boolean = false,
    val orderedTmdbIds: List<String> = emptyList(),
    val sortOverrides: Map<String, Double> = emptyMap(),
    val editorialNotesByTmdbId: Map<String, String> = emptyMap(),
    val isBuiltIn: Boolean = false,
    val createdAtEpochMs: Long = 1798848000000L
)

/**
 * Major Wave 20 (`v9.0.0`) #1:
 * Custom Chronology & Fan-Order Workshop (`.mctpack` Overlays).
 * Lets users author, switch between, export/import (`.mctpack` file or `MCTPACK1:` compact token),
 * and apply complete alternate viewing orders non-destructively without mutating Room or `USER_PINNED` logs.
 */
object ChronologyCutWorkshopEngine {

    const val SHARE_PREFIX = "MCTPACK1:"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val BUILT_IN_PACKS: List<ChronologyCutPack> = listOf(
        ChronologyCutPack(
            packId = "ultra_strict_scene_order",
            title = "Ultra-Strict Scene & Era Order",
            author = "The Watcher's Archivists",
            badgeEmoji = "⚡",
            description = "Opens at the dawn of history (Eyes of Wakanda, Eternals, 1940s WWII, 1960s Earth-828 First Steps, 1970s/80s Mutant eras, 1995 Captain Marvel) and slots Black Widow & Ant-Man and the Wasp into exact mid-crisis gaps.",
            strictSubsetOnly = false,
            orderedTmdbIds = listOf(
                "tv:241259:s1",  // Eyes of Wakanda
                "movie:15257",   // Thor: Tales of Asgard
                "movie:524434",  // Eternals (ancient framing)
                "movie:1771",    // Captain America: The First Avenger (1942)
                "tv:61550:s1",   // Agent Carter S1 (1946)
                "tv:61550:s2",   // Agent Carter S2 (1947)
                "short:211387",  // Agent Carter One-Shot
                "movie:49538",   // X-Men: First Class (1962)
                "movie:617126",  // The Fantastic Four: First Steps (1960s Earth-828)
                "movie:127585",  // X-Men: Days of Future Past (1973 pivot)
                "movie:2080",    // X-Men Origins: Wolverine (1979)
                "movie:246655",  // X-Men: Apocalypse (1983)
                "movie:299537",  // Captain Marvel (1995)
                "movie:1726",    // Iron Man
                "movie:10138",   // Iron Man 2
                "movie:1724",    // The Incredible Hulk
                "short:76535",   // Funny Thing Happened...
                "movie:10195",   // Thor
                "short:76122",   // The Consultant
                "movie:24428",   // The Avengers
                "short:119569",  // Item 47
                "movie:68721",   // Iron Man 3
                "short:253980",  // All Hail the King
                "movie:76338",   // Thor: The Dark World
                "movie:100402",  // Captain America: The Winter Soldier
                "movie:118340",  // Guardians of the Galaxy
                "movie:283995",  // Guardians of the Galaxy Vol. 2 (2014)
                "movie:99861",   // Avengers: Age of Ultron
                "movie:102899",  // Ant-Man
                "movie:271110",  // Captain America: Civil War
                "movie:497698",  // Black Widow (immediately post-Airport Escape)
                "movie:284054",  // Black Panther (one week post-Vienna)
                "movie:315635",  // Spider-Man: Homecoming
                "movie:284052",  // Doctor Strange
                "movie:284053",  // Thor: Ragnarok
                "movie:363088",  // Ant-Man and the Wasp (concurrent w/ Snap!)
                "movie:299536",  // Avengers: Infinity War
                "movie:299534"   // Avengers: Endgame
            ),
            editorialNotesByTmdbId = mapOf(
                "movie:617126" to "Ultra-Strict Cut: Placed in its 1960s retro-futuristic Earth-828 era before Earth-616's modern age.",
                "movie:497698" to "Ultra-Strict Cut: Watched right after Civil War (skipping the 2023 post-credits grave stinger until after Endgame!).",
                "movie:363088" to "Ultra-Strict Cut: Placed immediately before Infinity War so the Quantum Realm Snap cliffhanger lands in real time."
            ),
            isBuiltIn = true
        ),
        ChronologyCutPack(
            packId = "newcomer_40_essential_cut",
            title = "40-Chapter Essential Newcomer Cut",
            author = "Multiverse Workshop",
            badgeEmoji = "🌟",
            description = "A lean, zero-filler 40-project theater & Disney+ spine from Iron Man (2008) straight into Avengers: Doomsday & Secret Wars—every keystone setup with ~65% less runtime.",
            strictSubsetOnly = true,
            orderedTmdbIds = listOf(
                "movie:1726",    // 1. Iron Man
                "movie:1771",    // 2. Captain America: The First Avenger
                "movie:10195",   // 3. Thor
                "movie:24428",   // 4. The Avengers
                "movie:100402",  // 5. Captain America: The Winter Soldier
                "movie:118340",  // 6. Guardians of the Galaxy
                "movie:99861",   // 7. Avengers: Age of Ultron
                "movie:102899",  // 8. Ant-Man
                "movie:271110",  // 9. Captain America: Civil War
                "movie:284052",  // 10. Doctor Strange
                "movie:283995",  // 11. Guardians of the Galaxy Vol. 2
                "movie:315635",  // 12. Spider-Man: Homecoming
                "movie:284053",  // 13. Thor: Ragnarok
                "movie:284054",  // 14. Black Panther
                "movie:299536",  // 15. Avengers: Infinity War
                "movie:363088",  // 16. Ant-Man and the Wasp
                "movie:299537",  // 17. Captain Marvel
                "movie:299534",  // 18. Avengers: Endgame
                "tv:84958:s1",   // 19. Loki S1
                "tv:85271:s1",   // 20. WandaVision
                "tv:88396:s1",   // 21. The Falcon and the Winter Soldier
                "movie:497698",  // 22. Black Widow
                "movie:566525",  // 23. Shang-Chi and the Legend of the Ten Rings
                "movie:429617",  // 24. Spider-Man: Far From Home
                "movie:557",     // 25. Spider-Man (2002 - Raimi Anchor)
                "movie:558",     // 26. Spider-Man 2 (2004 - Doc Ock Anchor)
                "movie:634649",  // 27. Spider-Man: No Way Home
                "movie:453395",  // 28. Doctor Strange in the Multiverse of Madness
                "movie:505642",  // 29. Black Panther: Wakanda Forever
                "movie:447365",  // 30. Guardians of the Galaxy Vol. 3
                "tv:84958:s2",   // 31. Loki S2
                "movie:36658",   // 32. X2: X-Men United (Fox Mutant Anchor)
                "movie:127585",  // 33. X-Men: Days of Future Past
                "movie:263115",  // 34. Logan
                "movie:533535",  // 35. Deadpool & Wolverine
                "movie:822119",  // 36. Captain America: Brave New World
                "movie:986056",  // 37. Thunderbolts*
                "movie:617126",  // 38. The Fantastic Four: First Steps
                "movie:969681",  // 39. Spider-Man: Brand New Day
                "movie:1003596", // 40. Avengers: Doomsday (leads straight into Secret Wars!)
                "movie:1003598"  // + Culmination: Avengers: Secret Wars
            ),
            editorialNotesByTmdbId = mapOf(
                "movie:1726" to "Essential Cut #1: Launches the Sacred Timeline.",
                "tv:84958:s1" to "Essential Cut: Cracks open the Sacred Timeline after Endgame's 2012 Time Heist.",
                "movie:533535" to "Essential Cut: Bridges Earth-10005 and the TVA Void into Phase 6."
            ),
            isBuiltIn = true
        ),
        ChronologyCutPack(
            packId = "mutant_first_incursion_cut",
            title = "Mutant-First Multiverse Order",
            author = "Earth-10005 & 92131 Archivists",
            badgeEmoji = "🧬",
            description = "Front-loads the complete Fox Earth-10005 X-Men/Deadpool saga and 90s X-Men '97 reality before entering Earth-616—so mutant incursions hit with full emotional weight.",
            strictSubsetOnly = false,
            orderedTmdbIds = listOf(
                "movie:49538",   // X-Men: First Class
                "movie:36657",   // X-Men (2000)
                "movie:36658",   // X2
                "movie:36668",   // X-Men: The Last Stand
                "movie:2080",    // Origins: Wolverine
                "movie:76170",   // The Wolverine
                "movie:127585",  // Days of Future Past
                "movie:246655",  // Apocalypse
                "movie:320288",  // Dark Phoenix
                "movie:293660",  // Deadpool
                "movie:383498",  // Deadpool 2
                "movie:263115",  // Logan
                "tv:4574:s1",    // X-Men: TAS S1-2
                "tv:4574:s1:e27-57",
                "tv:4574:s1:e58-76",
                "tv:138502:s1",  // X-Men '97 S1
                "movie:1726"     // Then transitions into Earth-616 Iron Man -> Doomsday!
            ),
            isBuiltIn = true
        ),
        ChronologyCutPack(
            packId = "tva_incursion_fast_track",
            title = "TVA Incursion & Battleworld Fast-Track",
            author = "Time Variance Authority",
            badgeEmoji = "⏳",
            description = "24-chapter Multiverse Saga sprint isolating every Nexus event, cross-Earth incursion, Kang/TVA thread, Spider-Verse anomaly, and Doom/Galactus setup.",
            strictSubsetOnly = true,
            orderedTmdbIds = listOf(
                "movie:299536",  // Infinity War
                "movie:299534",  // Endgame
                "tv:84958:s1",   // Loki S1
                "tv:91363:s1",   // What If...? S1
                "tv:85271:s1",   // WandaVision
                "movie:324857",  // Into the Spider-Verse
                "movie:634649",  // Spider-Man: No Way Home
                "movie:453395",  // Multiverse of Madness
                "movie:569094",  // Across the Spider-Verse
                "movie:640146",  // Ant-Man and the Wasp: Quantumania
                "tv:84958:s2",   // Loki S2
                "movie:609681",  // The Marvels (Earth-10005 Binary/Beast stinger!)
                "tv:138502:s1",  // X-Men '97 S1
                "movie:533535",  // Deadpool & Wolverine
                "tv:138501:s1",  // Agatha All Along
                "movie:986056",  // Thunderbolts* (F4 spaceship stinger!)
                "movie:617126",  // The Fantastic Four: First Steps
                "tv:226637:s1",  // VisionQuest
                "movie:969681",  // Spider-Man: Brand New Day
                "movie:1003596", // Avengers: Doomsday
                "tv:138502:s2",  // X-Men '97 S2
                "tv:138502:s3",  // X-Men '97 S3
                "movie:1003598"  // Avengers: Secret Wars
            ),
            isBuiltIn = true
        ),
        ChronologyCutPack(
            packId = "street_level_noir_cut",
            title = "NYC Street-Level Vigilante Noir Cut",
            author = "Hell's Kitchen Bulletin",
            badgeEmoji = "⚖️",
            description = "Focused ground-level crime & vigilante chronology tracing Daredevil, Punisher, Jessica Jones, Kingpin, Spider-Man, Hawkeye, and Echo through Daredevil: Born Again & Brand New Day.",
            strictSubsetOnly = true,
            orderedTmdbIds = listOf(
                "tv:61889:s1",     // Daredevil S1
                "tv:38472:s1",     // Jessica Jones S1
                "tv:61889:s2",     // Daredevil S2 (Punisher Trial)
                "tv:62126:s1",     // Luke Cage S1 Pt 1
                "tv:61889:s2:e5-13", // Daredevil S2 Pt 2
                "tv:62285:s1",     // The Defenders
                "tv:67178:s1",     // The Punisher S1
                "tv:61889:s3",     // Daredevil S3
                "tv:67178:s2",     // The Punisher S2
                "movie:315635",    // Spider-Man: Homecoming
                "movie:634649",    // Spider-Man: No Way Home (Matt Murdock cameo + reset to street-level)
                "tv:88329:s1",     // Hawkeye (Kingpin return)
                "tv:122226:s1",    // Echo
                "tv:202555:s1",    // Daredevil: Born Again S1
                "tv:202555:s2",    // Daredevil: Born Again S2
                "movie:969681",    // Spider-Man: Brand New Day
                "tv:202555:s3"     // Daredevil: Born Again S3
            ),
            isBuiltIn = true
        )
    )

    fun parseCustomPacks(rawJson: String): List<ChronologyCutPack> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            compactJson.decodeFromString<List<ChronologyCutPack>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun allAvailablePacks(customPacksJson: String): List<ChronologyCutPack> =
        BUILT_IN_PACKS + parseCustomPacks(customPacksJson)

    fun findPackById(packId: String, customPacksJson: String): ChronologyCutPack? {
        if (packId.isBlank()) return null
        return allAvailablePacks(customPacksJson).firstOrNull { it.packId == packId }
    }

    fun createCustomPack(
        title: String,
        author: String,
        description: String,
        strictSubsetOnly: Boolean,
        orderedTmdbIds: List<String>,
        badgeEmoji: String = "🎬"
    ): ChronologyCutPack {
        val cleanIds = orderedTmdbIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return ChronologyCutPack(
            packId = "custom_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "Custom Chronology Cut" },
            author = author.trim().ifBlank { "Fan Editor" },
            badgeEmoji = badgeEmoji,
            description = description.trim().ifBlank { "Custom .mctpack viewing order (${cleanIds.size} chapters)." },
            strictSubsetOnly = strictSubsetOnly,
            orderedTmdbIds = cleanIds,
            isBuiltIn = false,
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    fun encodeUpsertedCustomPack(existingJson: String, newPack: ChronologyCutPack): String {
        val sanitized = newPack.copy(isBuiltIn = false)
        val current = parseCustomPacks(existingJson)
            .filterNot { it.packId == sanitized.packId }
            .toMutableList()
        current.add(0, sanitized)
        return compactJson.encodeToString(current)
    }

    fun encodeDeletedCustomPack(existingJson: String, packId: String): String {
        val remaining = parseCustomPacks(existingJson).filterNot { it.packId == packId }
        return compactJson.encodeToString(remaining)
    }

    fun exportMctPackFileJson(pack: ChronologyCutPack): String =
        json.encodeToString(pack)

    fun encodeMctPackShareToken(pack: ChronologyCutPack): String {
        val bytes = compactJson.encodeToString(pack).toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(bytes) }
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(bos.toByteArray())
        return "$SHARE_PREFIX$b64"
    }

    fun decodeMctPack(rawInput: String): ChronologyCutPack? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        // 1. Check raw .mctpack JSON file content
        if (trimmed.startsWith("{")) {
            return runCatching {
                val parsed = compactJson.decodeFromString<ChronologyCutPack>(trimmed)
                parsed.copy(
                    packId = if (BUILT_IN_PACKS.any { it.packId == parsed.packId }) {
                        "imported_${parsed.packId}_${UUID.randomUUID().toString().take(4)}"
                    } else {
                        parsed.packId
                    },
                    isBuiltIn = false
                )
            }.getOrNull()
        }

        // 2. Check MCTPACK1: token or multiverse://mctpack?code=MCTPACK1:... deep-link
        val b64Token = when {
            trimmed.startsWith(SHARE_PREFIX, ignoreCase = true) ->
                trimmed.substring(SHARE_PREFIX.length).trim().substringBefore(" ").substringBefore("\n")
            trimmed.contains("MCTPACK1:", ignoreCase = true) ->
                Regex("""MCTPACK1:([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
                    .find(trimmed)?.groupValues?.getOrNull(1).orEmpty()
            else -> return null
        }

        return runCatching {
            val compressed = Base64.getUrlDecoder().decode(b64Token)
            val decodedJson = GZIPInputStream(ByteArrayInputStream(compressed))
                .bufferedReader(Charsets.UTF_8)
                .readText()
            val parsed = compactJson.decodeFromString<ChronologyCutPack>(decodedJson)
            parsed.copy(
                packId = if (BUILT_IN_PACKS.any { it.packId == parsed.packId }) {
                    "imported_${parsed.packId}_${UUID.randomUUID().toString().take(4)}"
                } else {
                    parsed.packId
                },
                isBuiltIn = false
            )
        }.getOrNull()
    }

    /**
     * Non-destructively applies a `.mctpack` overlay to a list of timeline entries:
     * - If `pack.strictSubsetOnly` is true, filters strictly to `pack.orderedTmdbIds` (+ `sortOverrides.keys`).
     * - Respects `entry.isUserPinned` (`customSortOverrideKey != null`) if the user manually dragged an item!
     * - Orders matching items in exact `.mctpack` sequence while slotting non-listed items (when `strictSubsetOnly == false`)
     *   by their natural continuity sort key after/around the pack sequence.
     */
    fun applyPackOverlay(
        entries: List<TimelineEntryRelation>,
        pack: ChronologyCutPack?
    ): List<TimelineEntryRelation> {
        if (pack == null) return entries
        val rankMap = pack.orderedTmdbIds.withIndex().associate { (idx, id) -> id to idx }
        val allowedSet = if (pack.strictSubsetOnly) {
            (pack.orderedTmdbIds + pack.sortOverrides.keys).toSet()
        } else {
            null
        }

        val filtered = if (allowedSet != null) {
            entries.filter { it.catalog.tmdbId in allowedSet }
        } else {
            entries
        }

        return filtered.sortedWith { a, b ->
            val aId = a.catalog.tmdbId
            val bId = b.catalog.tmdbId
            val aKey = when {
                a.watchState?.customSortOverrideKey != null -> a.watchState.customSortOverrideKey
                pack.sortOverrides[aId] != null -> pack.sortOverrides.getValue(aId)
                rankMap[aId] != null -> (rankMap.getValue(aId) + 1) * 0.01 // front-loaded exact order!
                else -> 1000.0 + a.effectiveNarrativeSortKey
            }
            val bKey = when {
                b.watchState?.customSortOverrideKey != null -> b.watchState.customSortOverrideKey
                pack.sortOverrides[bId] != null -> pack.sortOverrides.getValue(bId)
                rankMap[bId] != null -> (rankMap.getValue(bId) + 1) * 0.01
                else -> 1000.0 + b.effectiveNarrativeSortKey
            }
            val cmp = aKey.compareTo(bKey)
            if (cmp != 0) cmp else (a.catalog.releaseDate ?: "9999-12-31").compareTo(b.catalog.releaseDate ?: "9999-12-31")
        }
    }
}
