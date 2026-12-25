package com.multiverse.continuity.core.model

import com.multiverse.continuity.data.local.entity.MediaCatalogEntity

/**
 * Real-world Marvel production organizations / studio & network divisions used to separate
 * the catalog into clean, collapsible sections so 160+ titles never feel cluttered.
 */
enum class MarvelOrganization(
    val displayName: String,
    val shortBadge: String,
    val subtitle: String,
    val sortRank: Int
) {
    MARVEL_STUDIOS(
        displayName = "Marvel Studios",
        shortBadge = "Marvel Studios",
        subtitle = "MCU Phases 1–6 Theatrical Films, Disney+ Series & Special Presentations",
        sortRank = 1
    ),
    MARVEL_ANIMATION(
        displayName = "Marvel Animation",
        shortBadge = "Marvel Animation",
        subtitle = "What If...?, X-Men '97, Friendly Neighborhood Spider-Man & Classic Animated Series",
        sortRank = 2
    ),
    ABC_MARVEL_TV(
        displayName = "ABC • Marvel Television",
        shortBadge = "ABC TV",
        subtitle = "Agent Carter, Agents of S.H.I.E.L.D., Slingshot & Inhumans",
        sortRank = 3
    ),
    NETFLIX_DEFENDERS(
        displayName = "Netflix • Defenders Television",
        shortBadge = "Netflix",
        subtitle = "Daredevil, Jessica Jones, Luke Cage, Iron Fist, The Defenders & The Punisher",
        sortRank = 4
    ),
    HULU_FREEFORM_TV(
        displayName = "Hulu & Freeform • Marvel Television",
        shortBadge = "Hulu / Freeform",
        subtitle = "Runaways, Cloak & Dagger, Helstrom, M.O.D.O.K. & Hit-Monkey",
        sortRank = 5
    ),
    FOX_MUTANTS_FF(
        displayName = "20th Century Fox & FX",
        shortBadge = "20th Century Fox",
        subtitle = "X-Men, Deadpool, Logan, 2000s Fantastic Four, Daredevil (2003), Legion & The Gifted",
        sortRank = 6
    ),
    SONY_SPIDER_VERSE(
        displayName = "Sony / Columbia Pictures",
        shortBadge = "Sony / Columbia",
        subtitle = "Raimi & Webb Spider-Man, Animated Spider-Verse, Venom, Ghost Rider & SSU",
        sortRank = 7
    ),
    LEGACY_PARTNERS(
        displayName = "Legacy Cinema Partners",
        shortBadge = "Legacy Cinema",
        subtitle = "New Line Blade Trilogy, Lionsgate Punisher, Universal Hulk & Early Marvel Cinema",
        sortRank = 8
    );

    companion object {
        fun fromCatalog(catalog: MediaCatalogEntity): MarvelOrganization {
            val studio = catalog.productionStudio.trim()
            return when {
                studio.equals("Marvel Studios", ignoreCase = true) ||
                    studio.equals("Marvel Studios / Columbia Pictures", ignoreCase = true) ->
                    MARVEL_STUDIOS

                (studio.contains("Animation", ignoreCase = true) &&
                    !studio.contains("Sony", ignoreCase = true) &&
                    !studio.contains("20th", ignoreCase = true)) ||
                    studio.contains("Saban", ignoreCase = true) ->
                    MARVEL_ANIMATION

                studio.startsWith("ABC", ignoreCase = true) ->
                    ABC_MARVEL_TV

                studio.startsWith("Netflix", ignoreCase = true) ->
                    NETFLIX_DEFENDERS

                studio.startsWith("Hulu", ignoreCase = true) ||
                    studio.startsWith("Freeform", ignoreCase = true) ->
                    HULU_FREEFORM_TV

                studio.contains("20th Century Fox", ignoreCase = true) ||
                    studio.startsWith("FX ", ignoreCase = true) ||
                    studio.startsWith("Fox ", ignoreCase = true) ->
                    FOX_MUTANTS_FF

                studio.contains("Columbia", ignoreCase = true) ||
                    studio.contains("Sony", ignoreCase = true) ->
                    SONY_SPIDER_VERSE

                studio.contains("Marvel Studios", ignoreCase = true) ->
                    MARVEL_STUDIOS

                studio.contains("Marvel Television", ignoreCase = true) ->
                    ABC_MARVEL_TV

                else ->
                    LEGACY_PARTNERS
            }
        }
    }
}
