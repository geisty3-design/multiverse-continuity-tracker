package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class MultiverseBranchLayer(
    val title: String,
    val shortBadge: String,
    val description: String
) {
    CORE_MCU(
        title = "Core MCU (Marvel Studios)",
        shortBadge = "Core MCU",
        description = "Sacred Timeline Earth-616 films, Disney+ series, Specials, Earth-828 First Steps & One-Shots."
    ),
    MARVEL_TV_LIVE(
        title = "Marvel Television (ABC / Netflix / Hulu)",
        shortBadge = "Marvel TV",
        description = "Agents of S.H.I.E.L.D., Agent Carter, Defenders Saga, Runaways, Cloak & Dagger, Helstrom & Inhumans."
    ),
    LEGACY_2000S_CINEMA(
        title = "Legacy Cinema & Fox Mutant Vault",
        shortBadge = "Legacy & Fox",
        description = "Fox X-Men/Deadpool/Legion/Gifted, Raimi & Webb Spider-Man, Blade, 2000s Fantastic Four, Daredevil & Punisher."
    ),
    SONY_SSU_SPIDERVERSE(
        title = "Sony SSU & Animated Spider-Verse",
        shortBadge = "Spider-Verse & SSU",
        description = "Into/Across/Beyond the Spider-Verse (Earth-1610B) plus Venom, Morbius, Madame Web & Kraven."
    ),
    ANIMATED_90S_MAU(
        title = "1990s Marvel Animated Universe",
        shortBadge = "90s MAU",
        description = "X-Men: TAS, X-Men '97, Spider-Man: TAS, 90s Fantastic Four, Iron Man, Hulk, Silver Surfer & Unlimited."
    ),
    ANIMATED_2000S_YOST(
        title = "2000s Animated (Yost-Verse & Spectacular)",
        shortBadge = "2000s Animated",
        description = "Avengers: Earth's Mightiest Heroes, The Spectacular Spider-Man, Wolverine and the X-Men, Hulk Vs. & Tales of Asgard."
    )
}

@Serializable
data class AlternateCutOption(
    val cutId: String,
    val label: String,
    val runtimeMinutes: Int,
    val deltaMinutes: Int,
    val ratingBadge: String,
    val highlights: String,
    val isTheatricalDefault: Boolean = false
)

data class AlternateCutCatalogEntry(
    val tmdbId: String,
    val theatricalRuntimeMinutes: Int,
    val options: List<AlternateCutOption>
)

/**
 * Wave 16 (`v8.1.0`):
 * 1. Theatrical vs. Extended / Director's Cut Selector with exact runtime deltas.
 * 2. Granular 6-Branch Multiverse Toggle Matrix.
 */
object AlternateCutAndBranchEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val CUT_CATALOG: Map<String, AlternateCutCatalogEntry> = listOf(
        AlternateCutCatalogEntry(
            tmdbId = "movie:127585", // X-Men: Days of Future Past
            theatricalRuntimeMinutes = 132,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 132,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "2014 theatrical release with Kitty Pryde holding Wolverine's consciousness through 1973.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "rogue_cut",
                    label = "The Rogue Cut",
                    runtimeMinutes = 149,
                    deltaMinutes = +17,
                    ratingBadge = "PG-13",
                    highlights = "+17 min extended cut restoring Iceman & Magneto's X-Mansion rescue of Rogue, Beast & Mystique's 1973 scene, and Magneto's Pentagon raid."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:9480", // Daredevil (2003)
            theatricalRuntimeMinutes = 103,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 103,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "2003 theatrical studio cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "directors_cut",
                    label = "Director's Cut (2004)",
                    runtimeMinutes = 133,
                    deltaMinutes = +30,
                    ratingBadge = "R",
                    highlights = "+30 min Mark Steven Johnson R-rated Director's Cut restoring Matt & Foggy's Dante Jackson murder defense subplot and gritty Hell's Kitchen detective arc."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:558", // Spider-Man 2
            theatricalRuntimeMinutes = 127,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 127,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "Academy Award-winning 2004 theatrical cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "spider_man_2_1",
                    label = "Spider-Man 2.1 Extended Cut",
                    runtimeMinutes = 135,
                    deltaMinutes = +8,
                    ratingBadge = "PG-13",
                    highlights = "+8 min Sam Raimi extended edition featuring J. Jonah Jameson leaping around his office in the Spider-Man suit and extended Doc Ock clocktower combat."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:559", // Spider-Man 3
            theatricalRuntimeMinutes = 139,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 139,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "2007 theatrical release.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "editors_cut",
                    label = "Editor's Cut (2017)",
                    runtimeMinutes = 137,
                    deltaMinutes = -2,
                    ratingBadge = "PG-13",
                    highlights = "Bob Murawski 2017 assembly restructuring Peter's black-suit obsession, adding Sandman's sandcastle scene with Penny, and restoring Christopher Young score cues."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:634649", // Spider-Man: No Way Home
            theatricalRuntimeMinutes = 148,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 148,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "December 2021 theatrical multiverse event cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "more_fun_stuff",
                    label = "The More Fun Stuff Version",
                    runtimeMinutes = 159,
                    deltaMinutes = +11,
                    ratingBadge = "PG-13",
                    highlights = "+11 min theatrical re-issue adding Matt Murdock defending Happy Hogan, Betty Brant's Midtown News segments, elevator villain awkwardness, and extra Spider-Bros banter."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:383498", // Deadpool 2
            theatricalRuntimeMinutes = 119,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 119,
                    deltaMinutes = 0,
                    ratingBadge = "R",
                    highlights = "2018 theatrical R-rated cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "super_duper_cut",
                    label = "Super Duper $@%!#& Cut",
                    runtimeMinutes = 134,
                    deltaMinutes = +15,
                    ratingBadge = "Unrated",
                    highlights = "+15 min David Leitch extended cut with expanded X-Mansion dynamics, alternate jokes, and extra time-travel stingers."
                ),
                AlternateCutOption(
                    cutId = "once_upon_a_deadpool",
                    label = "Once Upon a Deadpool",
                    runtimeMinutes = 117,
                    deltaMinutes = -2,
                    ratingBadge = "PG-13",
                    highlights = "Holiday fairy-tale PG-13 cut featuring 20+ minutes of new Fred Savage Princess Bride bedroom framing scenes."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:76170", // The Wolverine (2013)
            theatricalRuntimeMinutes = 126,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 126,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "2013 theatrical cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "unleashed_extended",
                    label = "Unleashed Extended Edition",
                    runtimeMinutes = 138,
                    deltaMinutes = +12,
                    ratingBadge = "Unrated",
                    highlights = "+12 min James Mangold unrated cut restoring the full snow-village Ninja clan battle and extended Yukio & Logan character beats."
                )
            )
        ),
        AlternateCutCatalogEntry(
            tmdbId = "movie:9738", // Fantastic Four (2005)
            theatricalRuntimeMinutes = 106,
            options = listOf(
                AlternateCutOption(
                    cutId = "theatrical",
                    label = "Theatrical Cut",
                    runtimeMinutes = 106,
                    deltaMinutes = 0,
                    ratingBadge = "PG-13",
                    highlights = "2005 theatrical cut.",
                    isTheatricalDefault = true
                ),
                AlternateCutOption(
                    cutId = "extended_2007",
                    label = "Extended Cut (125m)",
                    runtimeMinutes = 125,
                    deltaMinutes = +19,
                    ratingBadge = "PG-13",
                    highlights = "+19 min extended cut restoring Alicia Masters' art-studio arc, Reed's Hugh Jackman Wolverine face-morph, and expanded Victor Von Doom scenes."
                )
            )
        )
    ).associateBy { it.tmdbId }

    fun alternateCutsFor(tmdbId: String): AlternateCutCatalogEntry? = CUT_CATALOG[tmdbId]

    fun allSupportedAlternateCutEntries(): Collection<AlternateCutCatalogEntry> = CUT_CATALOG.values

    fun parseSelectedCutsMap(rawJson: String): Map<String, String> {
        if (rawJson.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(rawJson)
        }.getOrDefault(emptyMap())
    }

    fun selectedCutFor(
        rawJson: String,
        profileId: String,
        tmdbId: String
    ): AlternateCutOption? {
        val catalogEntry = CUT_CATALOG[tmdbId] ?: return null
        val map = parseSelectedCutsMap(rawJson)
        val key = "${profileId.ifBlank { "default" }}|$tmdbId"
        val chosenId = map[key] ?: map[tmdbId]
        return catalogEntry.options.firstOrNull { it.cutId == chosenId }
            ?: catalogEntry.options.firstOrNull { it.isTheatricalDefault }
            ?: catalogEntry.options.firstOrNull()
    }

    fun encodeUpdatedSelectedCut(
        existingJson: String,
        profileId: String,
        tmdbId: String,
        cutId: String
    ): String {
        val mutable = parseSelectedCutsMap(existingJson).toMutableMap()
        val key = "${profileId.ifBlank { "default" }}|$tmdbId"
        if (cutId == "theatrical" || cutId.isBlank()) {
            mutable.remove(key)
        } else {
            mutable[key] = cutId
        }
        return json.encodeToString(mutable.toMap())
    }

    fun effectiveRuntimeMinutes(
        catalog: MediaCatalogEntity,
        selectedCutsJson: String,
        profileId: String = "default"
    ): Int {
        val selected = selectedCutFor(selectedCutsJson, profileId, catalog.tmdbId)
        return selected?.runtimeMinutes ?: catalog.runtimeMinutes
    }

    fun formatDeltaBadge(deltaMinutes: Int): String = when {
        deltaMinutes > 0 -> "+${deltaMinutes}m"
        deltaMinutes < 0 -> "${deltaMinutes}m"
        else -> "Theatrical"
    }

    // =========================================================================
    // 2. Granular 6-Branch Multiverse Toggle Matrix
    // =========================================================================

    fun parseDisabledBranches(disabledCsv: String): Set<MultiverseBranchLayer> {
        if (disabledCsv.isBlank()) return emptySet()
        return disabledCsv
            .split(",")
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null
                else runCatching { MultiverseBranchLayer.valueOf(trimmed) }.getOrNull()
            }
            .toSet()
    }

    fun encodeDisabledBranches(disabled: Set<MultiverseBranchLayer>): String =
        disabled.map { it.name }.sorted().joinToString(",")

    fun toggleBranchInCsv(existingCsv: String, branch: MultiverseBranchLayer, enabled: Boolean): String {
        val current = parseDisabledBranches(existingCsv).toMutableSet()
        if (enabled) current.remove(branch) else current.add(branch)
        return encodeDisabledBranches(current)
    }

    fun classifyBranch(catalog: MediaCatalogEntity): MultiverseBranchLayer {
        val id = catalog.tmdbId
        // 1. 1990s Marvel Animated Universe & X-Men '97
        if (catalog.earthId == EarthId.EARTH_92131 ||
            id.startsWith("tv:4574:") ||
            id.startsWith("tv:138502:") ||
            id.startsWith("tv:888:") ||
            id.startsWith("tv:4604:") ||
            id.startsWith("tv:2912:") ||
            id.startsWith("tv:3486:") ||
            id.startsWith("tv:3702:") ||
            id.startsWith("tv:1668:")
        ) {
            return MultiverseBranchLayer.ANIMATED_90S_MAU
        }

        // 2. 2000s Animated (Yost-Verse Earth-8096 & Spectacular Spider-Man Earth-26496)
        if (catalog.earthId == EarthId.EARTH_8096 ||
            catalog.earthId == EarthId.EARTH_26496 ||
            id.startsWith("tv:33623:") ||
            id.startsWith("tv:3854:") ||
            id.startsWith("tv:15447:") ||
            id == "movie:14611" ||
            id == "movie:15257"
        ) {
            return MultiverseBranchLayer.ANIMATED_2000S_YOST
        }

        // 3. Sony SSU & Animated Spider-Verse
        val org = MarvelOrganization.fromCatalog(catalog)
        if (catalog.earthId == EarthId.EARTH_1610B ||
            catalog.earthId == EarthId.SPIDER_VERSE ||
            id in setOf(
                "movie:324857", "movie:569094", // Into / Across Spider-Verse
                "movie:335983", "movie:580489", "movie:912649", // Venom trilogy
                "movie:526896", "movie:634492", "movie:539972"  // Morbius, Madame Web, Kraven
            )
        ) {
            return MultiverseBranchLayer.SONY_SSU_SPIDERVERSE
        }

        // 4. Marvel Television (ABC / Netflix / Hulu / Freeform)
        if (org in setOf(
                MarvelOrganization.ABC_MARVEL_TV,
                MarvelOrganization.NETFLIX_DEFENDERS,
                MarvelOrganization.HULU_FREEFORM_TV
            )
        ) {
            return MultiverseBranchLayer.MARVEL_TV_LIVE
        }

        // 5. Legacy 2000s Cinema & Fox Mutant Vault
        if (org in setOf(
                MarvelOrganization.FOX_MUTANTS_FF,
                MarvelOrganization.SONY_SPIDER_VERSE,
                MarvelOrganization.LEGACY_PARTNERS
            ) || catalog.earthId in setOf(EarthId.EARTH_10005, EarthId.EARTH_96283, EarthId.EARTH_120703)
        ) {
            return MultiverseBranchLayer.LEGACY_2000S_CINEMA
        }

        // 6. Core MCU (Marvel Studios Earth-616, Earth-828, TVA/Void, What If...?, One-Shots)
        return MultiverseBranchLayer.CORE_MCU
    }

    fun isEntryEnabledByBranchMatrix(
        catalog: MediaCatalogEntity,
        includeExpandedLegacyLayer: Boolean,
        disabledBranchesCsv: String
    ): Boolean {
        if (!includeExpandedLegacyLayer && catalog.isExpandedLegacyLayer) {
            return false
        }
        val disabled = parseDisabledBranches(disabledBranchesCsv)
        if (disabled.isEmpty()) return true
        return classifyBranch(catalog) !in disabled
    }
}
