# Multiverse Continuity Tracker (v2.0.0)

Native Android application built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, **Home-Screen AppWidget**, and a **Split Room Database**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state`, Room v2 Non-Destructive Migration)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `sagaName`, `inUniverseYearStart`, `runtimeMinutes`, `totalEpisodes`, `postCreditsCount`, spoiler-guarded `postCreditsHint`, `prerequisiteTmdbIds` graph edges, `isExpandedLegacyLayer`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` stores `isWatched`, `watchedEpisodesCount`, `midCreditsWatched`, `postCreditsWatched`, `watchedDate`, `watchedWithTags`, `personalRating`, `continuityNotes`, and `customSortOverrideKey` in an isolated table so catalog syncs and in-app APK upgrades **never** overwrite personal watch logs or `USER_PINNED` positions.

2. **163-Title Bundled Seed Catalog + Toggleable Complete Legacy & Sony Universe Layer**:
   - **144 Core Multiverse Entries**: All MCU Phases 1–6 through *Spider-Man: Brand New Day*, *VisionQuest*, *Avengers: Doomsday* (Dec 2026), 2027 Disney+ seasons (*Your Friendly Neighborhood Spider-Man* S2, *Daredevil: Born Again* S3, *X-Men '97* S3), and *Avengers: Secret Wars* (Dec 2027), plus **ABC** (*Agent Carter* S1–S2, *Agents of S.H.I.E.L.D.* S1–S7, *Slingshot*, *Inhumans*), **Netflix Defenders Saga** (all 13 seasons), **Hulu & Freeform** (*Runaways*, *Cloak & Dagger*, *Helstrom*, *M.O.D.O.K.*, *Hit-Monkey*), **FX Mutant TV** (*Legion*, *The Gifted*), **Earth-92131 Animated Classics**, and legacy *Blade*, *Daredevil* (2003), *Fantastic Four*, Fox *X-Men*/*Deadpool*, Raimi/Webb *Spider-Man*, and *Spider-Verse*.
   - **19 Toggleable Legacy & Sony Universe Entries**: *Venom* trilogy, *Morbius*, *Madame Web*, *Kraven the Hunter*, *Ghost Rider* 1–2, *Hulk* (2003), *The Punisher* (1989/2004/*War Zone*), *Howard the Duck*, *Nick Fury* (1998), *The Spectacular Spider-Man* S1–S2, *Wolverine and the X-Men*, and *The Avengers: Earth's Mightiest Heroes* S1–S2.

3. **v2.0 Continuity Intelligence & Home-Screen Experience**:
   - **Prep Watchlist & Marathon Planner**: Pick any crossover milestone (*Avengers: Doomsday*, *Secret Wars*, *Deadpool & Wolverine*, *No Way Home*, *Born Again*) to view direct or full transitive prerequisites, remaining runtime (factoring in partially watched TV seasons), and daily marathon completion dates.
   - **Interactive Multiverse Incursion Graph**: Pinch-to-zoom & drag-to-pan 2D Compose `Canvas` displaying Earth swimlanes, cross-reality incursion Bezier arcs, and a node continuity inspector.
   - **Episode-Level Progress & Spoiler-Guarded Post-Credits Checklists**: Track individual episodes (`+1 Ep` quick stepper) and mid/post-credits stingers with a tap-to-reveal spoiler shield.
   - **Saga & Earth Analytics Dashboard**: Radial completion ring and hours/episodes/ratings breakdowns by Saga, Multiverse Earth, and Media Format.
   - **Material You Home-Screen "Up Next" Widget**: 4x2 resizable home-screen widget displaying Multiverse completion % and your next unwatched title with 1-tap `✓ Watched` / `+1 Ep`.
   - **GitHub Releases In-App Auto-Updater**: Checks `releases/latest` and downloads/installs new `MultiverseContinuityTracker.apk` releases directly in-app.
