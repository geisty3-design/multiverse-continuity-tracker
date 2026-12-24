# Multiverse Continuity Tracker

Native Android application built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, and a **Split Room Database**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state`)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `inUniverseYearStart`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` stores `isWatched`, `watchedDate`, `watchedWithTags`, `personalRating`, `continuityNotes`, and `customSortOverrideKey` in an isolated table with non-destructive upserts so catalog syncs **never** overwrite personal watch logs or `USER_PINNED` positions.

2. **Bundled Seed Data + Self-Updating Sync Pipeline**:
   - Preloaded `app/src/main/assets/multiverse_seed.json` (106 entries) covering legacy Marvel films (*Blade*, 2003 *Daredevil*/*Elektra*, 2000s *Fantastic Four*, Fox *X-Men*/*Deadpool*, Raimi & Webb *Spider-Man*, *Spider-Verse*) and MCU Phases 1–6 through *Spider-Man: Brand New Day*, *VisionQuest*, *Avengers: Doomsday* (Dec 2026), 2027 Disney+ seasons (*Your Friendly Neighborhood Spider-Man* S2, *Daredevil: Born Again* S3, *X-Men '97* S3), and *Avengers: Secret Wars* (Dec 2027).
   - Queries TMDB v3 `discover/movie` and `discover/tv` for companies `420`, `7505`, `13252` and keyword `180547` via WorkManager (periodic 12-hour sync + one-tap `"Sync Now"`) and pull-to-refresh.
   - 3-tier `TimelinePlacementResolver`: Optional GitHub raw JSON manifest -> Gemini (`gemini-helium` structured JSON Schema output via `POST /v1/interactions`) -> offline lineage/year/post-Secret Wars heuristic fallback.

3. **Material 3 Dynamic Dark UI & SAF JSON Backup**:
   - 4-mode top segmented switcher: **Narrative Multiverse**, **Strict In-Universe Year**, **Release Order**, and **By Earth**.
   - **"New / Auto-Placed"** card banner displaying placement reasoning with one-tap **Confirm** and long-press **drag-to-reposition** handle (assigns fractional midpoint sort keys like `84.5` and sets `USER_PINNED`).
   - Settings screen for TMDB Read Access Token, optional Gemini API key, remote manifest URL, live sync trigger, and **Storage Access Framework** JSON Export/Import of `UserWatchStateEntity`.
