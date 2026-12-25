# Multiverse Continuity Tracker (v4.0.0)

Native Android + Pixel Watch 4 (Wear OS) companion suite built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, **Google Wearable Data Layer**, **Wear OS Protolayout Tiles & Watch-Face Complications**, **Quick Settings Tile**, **Home-Screen AppWidget**, and a **Split Room Database (v5)**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state` + `custom_watchlists` + `episode_details`, Room v5 Non-Destructive Migrations)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `sagaName`, `inUniverseYearStart`, `runtimeMinutes`, `totalEpisodes`, `episodeRangeLabel`, `crossoverHandoffNote`, `postCreditsCount`, spoiler-guarded `postCreditsHint`, `prerequisiteTmdbIds` graph edges, `isExpandedLegacyLayer`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` and `CustomWatchlistEntity` store personal watch logs, per-episode checklists (`checkedEpisodeNumbers`), rewatch counts & dated rewatch history (`rewatchCount`, `rewatchHistoryDates`), post-credits stinger completion, ratings, continuity notes, custom sort overrides, and user-created watchlists in isolated tables so catalog syncs and in-app OTA APK upgrades **never** overwrite personal logs or `USER_PINNED` positions.
   - `EpisodeDetailEntity` caches live TMDB `/tv/{id}/season/{n}` episode titles, air dates, and runtimes per continuity block with 35+ curated offline landmark crossover titles.

2. **184-Block Interleaved Continuity Seed Catalog + Toggleable Legacy & Sony Universe Layer**:
   - **Interleaved Episode-Block Continuity**: Multi-episode TV series that weave around theatrical movies or sister shows (*Agents of S.H.I.E.L.D.* S1–S5 & S7 around *The Dark World*, *The Winter Soldier*, *Age of Ultron*, *Civil War*, *Slingshot*, *Ant-Man and the Wasp*, and *Agent Carter*; *Daredevil* S2 ↔ *Luke Cage* S1–S2 ↔ *Iron Fist* S2; *Cloak & Dagger* S2 ↔ *Runaways* S3; *I Am Groot* S1 Ep 1 before *Guardians Vol. 2*; *X-Men: TAS* ↔ *Spider-Man: TAS*) are split into exact episode blocks with pause/switch crossover handoff notes.
   - **Spacious Organization Bento Sections & 7 Historical Era Jump Filters**: Separate collapsible sections for all 8 Marvel studio/network divisions (*Marvel Studios*, *Marvel Animation*, *ABC*, *Netflix Defenders*, *Hulu/Freeform*, *Fox Mutants & FF*, *Sony Spider-Verse*, *Legacy Partners*) plus a 1-tap Historical Era jump bar (`Origins & WWII` through `2025–2029 Doomsday Horizon`).

3. **v4.0 Companion, Co-Watch, Micro-Chronology & Diary Upgrades**:
   - **Interactive Per-Episode Checklists**: Tap individual episodes inside any TV block to check off exact episode titles & air dates while keeping block completion and `watchedEpisodesCount` in sync.
   - **Pixel Watch 4 Swipeable Carousel Tile & Synced In-Theater Stinger Mode**: Protolayout Wear OS `TileService` showing Multiverse %, Up Next episode block, and 1-tap `+1 Ep` / `✓ Watched`, plus a phone-to-watch **In-Theater Stinger Timer** showing exact finish clock and spoiler-free mid/post-credits seat guidance on your wrist.
   - **1-Tap Cloud Vault & Family / Watch-Party Co-Watch Matcher**: Share timestamped JSON backups directly to *Save to Google Drive*, and compare a partner/kid/friend's JSON watch log in read-only mode to view overlap %, *Up Next Together*, and joint *Avengers: Doomsday* catch-up prerequisites.
   - **Simultaneous Micro-Chronology Intercut Guides**: Scene-by-scene timestamp switching guides in the Watcher & Lore Hub (*Fury's Big Week*, *Fall of S.H.I.E.L.D.*, *2012 Stark Tower Time Heist*, *The Snap Simultaneous Cut*, *NYC Christmas 2024*, and *The Excelsior Arrival*).
   - **Rewatch Counter & Chronological Watch Diary**: `+1 Rewatch Today` logging on every title and a segmented `Analytics` ↔ `Watch Diary` dashboard grouping dated first-watches and rewatches month-by-month.
