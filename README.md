# Multiverse Continuity Tracker (v5.0.0)

Native Android + Pixel Watch 4 (Wear OS) companion suite built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, **Google Wearable Data Layer**, **Wear OS Protolayout Tiles & Watch-Face Complications**, **Quick Settings Tile**, **Interactive Home-Screen AppWidget**, and a **Split Room Database (v5)**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state` + `custom_watchlists` + `episode_details`, Room v5 Non-Destructive Migrations)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `sagaName`, `inUniverseYearStart`, `runtimeMinutes`, `totalEpisodes`, `episodeRangeLabel`, `crossoverHandoffNote`, `postCreditsCount`, spoiler-guarded `postCreditsHint`, `prerequisiteTmdbIds` graph edges, `isExpandedLegacyLayer`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` and `CustomWatchlistEntity` store personal watch logs, per-episode checklists (`checkedEpisodeNumbers`), rewatch counts & dated rewatch history (`rewatchCount`, `rewatchHistoryDates`), post-credits stinger completion, ratings, continuity notes, custom sort overrides, and user-created watchlists in isolated tables so catalog syncs and in-app OTA APK upgrades **never** overwrite personal logs or `USER_PINNED` positions.
   - `EpisodeDetailEntity` caches live TMDB `/tv/{id}/season/{n}` episode titles, air dates, and runtimes per continuity block with 35+ curated offline landmark crossover titles.

2. **184-Block Interleaved Continuity Seed Catalog + Toggleable Legacy & Sony Universe Layer**:
   - **Interleaved Episode-Block Continuity**: Multi-episode TV series that weave around theatrical movies or sister shows (*Agents of S.H.I.E.L.D.* S1–S5 & S7 around *The Dark World*, *The Winter Soldier*, *Age of Ultron*, *Civil War*, *Slingshot*, *Ant-Man and the Wasp*, and *Agent Carter*; *Daredevil* S2 ↔ *Luke Cage* S1–S2 ↔ *Iron Fist* S2; *Cloak & Dagger* S2 ↔ *Runaways* S3; *I Am Groot* S1 Ep 1 before *Guardians Vol. 2*; *X-Men: TAS* ↔ *Spider-Man: TAS*) are split into exact episode blocks with pause/switch crossover handoff notes.
   - **Spacious Organization Bento Sections & 7 Historical Era Jump Filters**: Separate collapsible sections for all 8 Marvel studio/network divisions plus a 1-tap Historical Era jump bar (`Origins & WWII` through `2025–2029 Doomsday Horizon`).

3. **v5.0 Marathon Scheduling, S–D Tier Lists, Letterboxd CSV Import, Spoiler-Safe Quiz & Widget Upgrades**:
   - **Premiere Deadline Binge Pace Calculator & Weekly Marvel Night Scheduler**: Calculates exact hours/week, minutes/day, and 2.5-hour sessions needed to finish prerequisites before any upcoming Marvel premiere, with 1-tap recurring Google Calendar & multi-night `.ics` export.
   - **S–D Multiverse Tier List Board & Shareable Tier List PNG Poster**: 3-tab `Analytics` ↔ `Rankings` ↔ `Diary` dashboard with color-coded S / A / B / C / D tiers, 1-tap Quick-Tier chips for unrated watched titles, and a `1080×1350` Tier List PNG poster alongside the Progress Poster.
   - **Letterboxd / Trakt / IMDb CSV Importer & CSV/Markdown Exporter**: Non-destructive CSV watch-history import (scaling 0.5–5★ Letterboxd scores to 10★ and logging duplicate diary rows as rewatches) plus 1-tap CSV spreadsheet & Markdown continuity report sharing.
   - **"Trial of The Watcher" Spoiler-Safe Continuity Quiz**: Watched-gated continuity trivia (plus infinite Gemini AI watched-only questions) that strictly blocks unwatched plot points.
   - **Interactive Dual-Action Home-Screen Widget + Pixel Watch 4 Companion**: Home-screen `+1 Ep` & `✓ Block` / `✓ Watched` + `Watcher` buttons with live premiere countdown and instant two-way Pixel Watch 4 Tile & Complication sync.
