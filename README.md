# Multiverse Continuity Tracker (v3.0.0)

Native Android + Wear OS companion suite built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, **Google Wearable Data Layer**, **Watch-Face Complications**, **Quick Settings Tile**, **Home-Screen AppWidget**, and a **Split Room Database (v3)**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state` + `custom_watchlists`, Room v3 Non-Destructive Migrations)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `sagaName`, `inUniverseYearStart`, `runtimeMinutes`, `totalEpisodes`, `postCreditsCount`, spoiler-guarded `postCreditsHint`, `prerequisiteTmdbIds` graph edges, `isExpandedLegacyLayer`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` and `CustomWatchlistEntity` store personal watch logs, episode progress, post-credits stinger completion, ratings, continuity notes, custom sort overrides, and user-created watchlists in isolated tables so catalog syncs and in-app APK upgrades **never** overwrite personal logs or `USER_PINNED` positions.

2. **163-Title Bundled Seed Catalog + Toggleable Complete Legacy & Sony Universe Layer**:
   - **144 Core Multiverse Entries**: All MCU Phases 1–6 through *Spider-Man: Brand New Day*, *VisionQuest*, *Avengers: Doomsday* (Dec 2026), 2027 Disney+ seasons (*Your Friendly Neighborhood Spider-Man* S2, *Daredevil: Born Again* S3, *X-Men '97* S3), and *Avengers: Secret Wars* (Dec 2027), plus **ABC** (*Agent Carter* S1–S2, *Agents of S.H.I.E.L.D.* S1–S7, *Slingshot*, *Inhumans*), **Netflix Defenders Saga** (all 13 seasons), **Hulu & Freeform** (*Runaways*, *Cloak & Dagger*, *Helstrom*, *M.O.D.O.K.*, *Hit-Monkey*), **FX Mutant TV** (*Legion*, *The Gifted*), **Earth-92131 Animated Classics**, and legacy *Blade*, *Daredevil* (2003), *Fantastic Four*, Fox *X-Men*/*Deadpool*, Raimi/Webb *Spider-Man*, and *Spider-Verse*.
   - **19 Toggleable Legacy & Sony Universe Entries**: *Venom* trilogy, *Morbius*, *Madame Web*, *Kraven the Hunter*, *Ghost Rider* 1–2, *Hulk* (2003), *The Punisher* (1989/2004/*War Zone*), *Howard the Duck*, *Nick Fury* (1998), *The Spectacular Spider-Man* S1–S2, *Wolverine and the X-Men*, and *The Avengers: Earth's Mightiest Heroes* S1–S2.

3. **v3.0 Watcher AI, Lore Hub, Pixel Watch 4 Companion & System Integrations**:
   - **"Ask The Watcher" Spoiler-Safe AI Continuity Assistant**: Powered by `gemini-helium` (`POST /v1/interactions`) strictly grounded in your watched vs. unwatched Room items so unwatched twists are shielded, with an instant deterministic offline archive recap fallback.
   - **Pixel Watch 4 / Wear OS Companion App (`:wear`)**: Round dark Material 3 watch UI with outer radial completion ring, 1-tap `Mark Watched` / `+1 Ep` synced two-way via Wearable Data Layer, Upcoming Premieres countdown, `SHORT_TEXT` / `LONG_TEXT` / `RANGED_VALUE` Watch-Face Complication, phone-side Watch APK beamer, and direct Watch Wi-Fi GitHub OTA self-updater.
   - **Character, Variant & Cosmic Artifact Codex**: Cross-Earth appearance arcs & completion progress for 16 nexus characters, variants, and cosmic artifacts.
   - **Curated Thematic Rewatch Tracks & Custom User Watchlists**: 6 thematic arcs (*Road to Doomsday*, *Mutant Incursion*, *Street-Level NYC*, *Mystic & Supernatural*, *Cosmic & Infinity*, *S.H.I.E.L.D. Espionage*) plus user-created custom Room watchlists included in SAF JSON backups.
   - **Upcoming Premieres Countdown Hub, Calendar `.ics` Export & WorkManager Alerts**: Live countdown cards, 1-tap Google Calendar / `.ics` file export, and daily WorkManager release alerts (`7 days out` & `Premiere Day`).
   - **Where-to-Watch Streaming Lookup, Pixel Quick Settings Tile, App Shortcuts & Shareable Poster**: Live TMDB `/watch/providers` badges inside every title sheet, pull-down Android Quick Settings Tile, 4 long-press launcher shortcuts, Continuity Rank + 6 unlockable Achievement badges, and a `1080×1350` Marvel Progress Poster PNG generator.
