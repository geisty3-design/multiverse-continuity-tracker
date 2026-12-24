# Multiverse Continuity Tracker

Native Android application built in **Kotlin** using **Jetpack Compose**, **Material 3 (Dynamic Dark Theme)**, **Retrofit + OkHttp + Kotlinx Serialization**, **WorkManager**, **DataStore**, and a **Split Room Database**.

## Highlights

1. **Split Room Database (`media_catalog` + `user_watch_state`)**:
   - `MediaCatalogEntity` stores curated & auto-discovered TMDB metadata, designated `EarthId`, `inUniverseYearStart`, fractional `chronologicalSortKey` & `narrativeMultiverseSortKey`, `placementSource`, and `placementReasoning`.
   - `UserWatchStateEntity` stores `isWatched`, `watchedDate`, `watchedWithTags`, `personalRating`, `continuityNotes`, and `customSortOverrideKey` in an isolated table with non-destructive upserts so catalog syncs **never** overwrite personal watch logs or `USER_PINNED` positions.

2. **Bundled Seed Data + Self-Updating Sync Pipeline**:
   - Preloaded `app/src/main/assets/multiverse_seed.json` (144 entries, `schemaVersion: 2`) covering all Marvel Television series — **ABC** (*Agent Carter* S1–S2, *Agents of S.H.I.E.L.D.* S1–S7, *Slingshot*, *Inhumans*), **Netflix Defenders Saga** (*Daredevil* S1–S3, *Jessica Jones* S1–S3, *Luke Cage* S1–S2, *Iron Fist* S1–S2, *The Defenders*, *The Punisher* S1–S2), **Hulu & Freeform** (*Runaways* S1–S3, *Cloak & Dagger* S1–S2, *Helstrom*, *M.O.D.O.K.*, *Hit-Monkey* S1–S2), **FX Mutant TV** (*Legion* S1–S3, *The Gifted* S1–S2), **Earth-92131 Animated Classics** (*X-Men: The Animated Series*, *Spider-Man: The Animated Series*), legacy Marvel films (*Blade*, 2003 *Daredevil*/*Elektra*, 2000s *Fantastic Four*, Fox *X-Men*/*Deadpool*, Raimi & Webb *Spider-Man*, *Spider-Verse*), and **MCU Phases 1–6** through *Spider-Man: Brand New Day*, *VisionQuest*, *Avengers: Doomsday* (Dec 2026), 2027 Disney+ seasons (*Your Friendly Neighborhood Spider-Man* S2, *Daredevil: Born Again* S3, *X-Men '97* S3), and *Avengers: Secret Wars* (Dec 2027).
   - Queries TMDB v3 `discover/movie` and `discover/tv` for companies `420` (Marvel Studios), `7505` (Marvel Entertainment), `13252` (Marvel Animation), `38679` (Marvel Television), and keyword `180547` via WorkManager (periodic 12-hour sync + one-tap `"Sync Now"`) and pull-to-refresh.
   - 3-tier `TimelinePlacementResolver`: Optional GitHub raw JSON manifest -> Gemini (`gemini-helium` structured JSON Schema output via `POST /v1/interactions`) -> offline lineage/year/post-Secret Wars heuristic fallback.

3. **Material 3 Dynamic Dark UI & SAF JSON Backup**:
   - 4-mode top segmented switcher: **Narrative Multiverse**, **Strict In-Universe Year**, **Release Order**, and **By Earth**.
   - **"New / Auto-Placed"** card banner displaying placement reasoning with one-tap **Confirm** and long-press **drag-to-reposition** handle (assigns fractional midpoint sort keys like `84.5` and sets `USER_PINNED`).
   - Settings screen for TMDB Read Access Token, optional Gemini API key, remote manifest URL, live sync trigger, and **Storage Access Framework** JSON Export/Import of `UserWatchStateEntity`.
