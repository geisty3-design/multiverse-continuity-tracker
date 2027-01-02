package com.multiverse.continuity.data.remote

import android.net.Uri
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.dao.EpisodeDetailDao
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Zero-API-key background photography hydrator using Wikipedia's official public REST v1 summary & media-list APIs.
 * Populates:
 * 1. Official theatrical & TV 2:3 `posterUrl`
 * 2. Official widescreen 16:9 `backdropUrl` (landscape production stills & scene photography)
 * 3. Per-series / per-season 16:9 episode still pools (`resolveBestEpisodeStillUrl`)
 * out-of-the-box before or without an optional TMDB Developer Bearer Token.
 */
object ZeroKeyPosterHydrator {

    private data class ResolvedWikiMediaPack(
        val posterUrl: String?,
        val backdropUrl: String?,
        val landscapeStillsPool: List<String>
    )

    @Volatile
    private var isRunning = false

    // Thread-safe runtime cache of landscape 16:9 stills per normalized series title so inline episode rows
    // display varied widescreen scene photography immediately without extra Room queries during scrolling.
    private val seriesLandscapeStillsPool = ConcurrentHashMap<String, List<String>>()

    fun resolveBestEpisodeStillUrl(
        catalog: MediaCatalogEntity,
        episodeNumber: Int,
        persistedEpisodeStillUrl: String? = null
    ): String? {
        if (!persistedEpisodeStillUrl.isNullOrBlank()) return persistedEpisodeStillUrl
        val baseTitle = normalizeBaseLookupTitle(catalog)
        val pool = seriesLandscapeStillsPool[baseTitle].orEmpty()
        if (pool.isNotEmpty()) {
            val idx = ((episodeNumber - 1).coerceAtLeast(0)) % pool.size
            return pool[idx]
        }
        return catalog.backdropUrl?.takeIf { it.isNotBlank() }
            ?: catalog.posterUrl?.takeIf { it.isNotBlank() }
    }

    suspend fun hydrateMissingPostersInBackground(
        mediaCatalogDao: MediaCatalogDao,
        okHttpClient: OkHttpClient,
        episodeDetailDao: EpisodeDetailDao? = null
    ) = withContext(Dispatchers.IO) {
        if (isRunning) return@withContext
        isRunning = true
        try {
            val allItems = mediaCatalogDao.getAllCatalogItemsSnapshot()
                .sortedBy { it.narrativeMultiverseSortKey }

            val needsHydration = allItems.filter {
                it.posterUrl.isNullOrBlank() || it.backdropUrl.isNullOrBlank()
            }
            if (needsHydration.isEmpty()) return@withContext

            val resolvedCache = HashMap<String, ResolvedWikiMediaPack>()

            for (item in needsHydration) {
                val baseTitle = normalizeBaseLookupTitle(item)
                val cachedPack = resolvedCache[baseTitle]
                if (cachedPack != null) {
                    if (item.posterUrl.isNullOrBlank() && !cachedPack.posterUrl.isNullOrBlank()) {
                        mediaCatalogDao.updatePosterUrlIfMissing(item.tmdbId, cachedPack.posterUrl)
                    }
                    if (item.backdropUrl.isNullOrBlank() && !cachedPack.backdropUrl.isNullOrBlank()) {
                        mediaCatalogDao.updateBackdropUrlIfMissing(item.tmdbId, cachedPack.backdropUrl)
                    }
                    hydratePersistedEpisodesIfPresent(item, cachedPack.landscapeStillsPool, episodeDetailDao)
                    continue
                }

                val candidates = buildWikipediaSlugCandidates(item, baseTitle)
                var posterUrl: String? = null
                var matchedSlug: String? = null
                for (slug in candidates) {
                    val summaryImg = fetchWikipediaSummaryPoster(okHttpClient, slug)
                    if (!summaryImg.isNullOrBlank()) {
                        posterUrl = summaryImg
                        matchedSlug = slug
                        break
                    }
                }

                val mediaSlug = matchedSlug ?: candidates.firstOrNull()
                val landscapeStills = if (mediaSlug != null) {
                    fetchWikipediaLandscapeStills(okHttpClient, mediaSlug)
                } else {
                    emptyList()
                }

                val backdropUrl = landscapeStills.firstOrNull()
                    ?: posterUrl?.replace(Regex("""/\d+px-"""), "/960px-")

                if (landscapeStills.isNotEmpty()) {
                    seriesLandscapeStillsPool[baseTitle] = landscapeStills
                } else if (!backdropUrl.isNullOrBlank()) {
                    seriesLandscapeStillsPool[baseTitle] = listOf(backdropUrl)
                }

                val pack = ResolvedWikiMediaPack(
                    posterUrl = posterUrl,
                    backdropUrl = backdropUrl,
                    landscapeStillsPool = seriesLandscapeStillsPool[baseTitle].orEmpty()
                )
                resolvedCache[baseTitle] = pack

                if (item.posterUrl.isNullOrBlank() && !posterUrl.isNullOrBlank()) {
                    mediaCatalogDao.updatePosterUrlIfMissing(item.tmdbId, posterUrl)
                }
                if (item.backdropUrl.isNullOrBlank() && !backdropUrl.isNullOrBlank()) {
                    mediaCatalogDao.updateBackdropUrlIfMissing(item.tmdbId, backdropUrl)
                }
                hydratePersistedEpisodesIfPresent(item, pack.landscapeStillsPool, episodeDetailDao)

                delay(80L)
            }
        } catch (_: Throwable) {
            // Silent best-effort background enrichment when offline
        } finally {
            isRunning = false
        }
    }

    private suspend fun hydratePersistedEpisodesIfPresent(
        item: MediaCatalogEntity,
        stillsPool: List<String>,
        episodeDetailDao: EpisodeDetailDao?
    ) {
        if (episodeDetailDao == null || item.mediaType != MediaType.TV || stillsPool.isEmpty()) return
        val seriesId = item.parentSeriesTmdbId
            ?: item.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
            ?: return
        val seasonNum = item.seasonNumber
            ?: item.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
            ?: 1
        val existingEps = episodeDetailDao.getSeasonEpisodes(seriesId, seasonNum)
        for (ep in existingEps) {
            if (ep.stillUrl.isNullOrBlank()) {
                val chosen = stillsPool[((ep.episodeNumber - 1).coerceAtLeast(0)) % stillsPool.size]
                episodeDetailDao.updateEpisodeStillIfMissing(ep.episodeKey, chosen)
            }
        }
    }

    internal fun normalizeBaseLookupTitle(item: MediaCatalogEntity): String {
        return item.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .substringBefore(" — Season")
            .substringBefore(" - Season")
            .replace(Regex("""\s*\(Season\s+\d+.*?\)\s*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+Season\s+\d+.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    internal fun buildWikipediaSlugCandidates(
        item: MediaCatalogEntity,
        baseTitle: String
    ): List<String> {
        val releaseYear = item.releaseDate?.take(4)?.takeIf { it.length == 4 }
        val withoutParenYear = baseTitle.replace(Regex("""\s*\(\d{4}\)\s*$"""), "").trim()
        return buildList {
            if (item.mediaType == MediaType.TV) {
                if (item.seasonNumber != null && item.seasonNumber > 0) {
                    add("${withoutParenYear}_season_${item.seasonNumber}")
                }
                add("${withoutParenYear}_(TV_series)")
                add(withoutParenYear)
            } else {
                if (releaseYear != null) {
                    add("${withoutParenYear}_(${releaseYear}_film)")
                }
                add("${withoutParenYear}_(film)")
                add(baseTitle)
                add(withoutParenYear)
            }
        }.distinct()
    }

    private fun fetchWikipediaSummaryPoster(
        client: OkHttpClient,
        rawTitleSlug: String
    ): String? {
        return runCatching {
            val encoded = Uri.encode(rawTitleSlug.replace(' ', '_'))
            val req = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", "MultiverseContinuityTracker/10.1 (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                val json = JSONObject(body)
                if (json.optString("type") == "disambiguation") return@runCatching null
                val thumbUrl = json.optJSONObject("thumbnail")?.optString("source").orEmpty()
                val origUrl = json.optJSONObject("originalimage")?.optString("source").orEmpty()
                when {
                    thumbUrl.isNotBlank() -> thumbUrl.replace(Regex("""/\d+px-"""), "/500px-")
                    origUrl.isNotBlank() -> origUrl
                    else -> null
                }
            }
        }.getOrNull()
    }

    /**
     * Queries Wikipedia REST v1 `page/media-list/{slug}` for genuine landscape (`width > height`)
     * non-SVG photographs (production scenes, episode stills, cast/set stills) scaled to crisp 960px.
     */
    private fun fetchWikipediaLandscapeStills(
        client: OkHttpClient,
        rawTitleSlug: String
    ): List<String> {
        return runCatching {
            val encoded = Uri.encode(rawTitleSlug.replace(' ', '_'))
            val req = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/media-list/$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", "MultiverseContinuityTracker/10.1 (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching emptyList()
                val root = JSONObject(body)
                val items = root.optJSONArray("items") ?: return@runCatching emptyList()

                val stills = ArrayList<String>()
                for (i in 0 until items.length()) {
                    val mediaObj = items.optJSONObject(i) ?: continue
                    if (mediaObj.optString("type") != "image") continue
                    val titleLower = mediaObj.optString("title").lowercase()
                    if (titleLower.endsWith(".svg") ||
                        titleLower.contains("logo") ||
                        titleLower.contains("icon") ||
                        titleLower.contains("commons-logo") ||
                        titleLower.contains("question_book") ||
                        titleLower.contains("ambox")
                    ) {
                        continue
                    }

                    val srcset = mediaObj.optJSONArray("srcset")
                    val firstSrc = srcset?.optJSONObject(0)?.optString("src").orEmpty()
                    val normalizedUrl = when {
                        firstSrc.startsWith("//") -> "https:$firstSrc"
                        firstSrc.startsWith("https://") -> firstSrc
                        else -> ""
                    }
                    if (normalizedUrl.isBlank()) continue
                    if (normalizedUrl.lowercase().contains(".svg")) continue

                    // Prefer landscape-oriented photos when original dimensions are reported, or accept clean JPEG/PNG media stills
                    val orig = mediaObj.optJSONObject("original")
                    val w = orig?.optInt("width", 0) ?: 0
                    val h = orig?.optInt("height", 0) ?: 0
                    val isLandscapeOrUnknown = (w == 0 && h == 0) || (w > h && w >= 360)
                    if (!isLandscapeOrUnknown) continue

                    val crisp960 = normalizedUrl.replace(Regex("""/\d+px-"""), "/960px-")
                    if (crisp960 !in stills) {
                        stills.add(crisp960)
                    }
                    if (stills.size >= 8) break
                }
                stills
            }
        }.getOrDefault(emptyList())
    }
}
