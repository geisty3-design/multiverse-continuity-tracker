package com.multiverse.continuity.data.remote

import android.net.Uri
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Zero-API-key background poster artwork hydrator using Wikipedia's official public REST v1 summary API.
 * Populates official theatrical & TV poster thumbnails into `media_catalog.posterUrl` out-of-the-box
 * even before a user configures an optional TMDB Developer Bearer Token.
 */
object ZeroKeyPosterHydrator {

    @Volatile
    private var isRunning = false

    suspend fun hydrateMissingPostersInBackground(
        mediaCatalogDao: MediaCatalogDao,
        okHttpClient: OkHttpClient
    ) = withContext(Dispatchers.IO) {
        if (isRunning) return@withContext
        isRunning = true
        try {
            val missing = mediaCatalogDao.getAllCatalogItemsSnapshot()
                .filter { it.posterUrl.isNullOrBlank() }
                .sortedBy { it.narrativeMultiverseSortKey }

            if (missing.isEmpty()) return@withContext

            // Cache resolved series-level posters so split TV blocks (e.g., Agents of S.H.I.E.L.D. blocks) share 1 lookup
            val seriesCache = HashMap<String, String>()

            for (item in missing) {
                val baseTitle = normalizeBaseLookupTitle(item)
                val cached = seriesCache[baseTitle]
                if (cached != null) {
                    mediaCatalogDao.updatePosterUrlIfMissing(item.tmdbId, cached)
                    continue
                }

                val candidates = buildWikipediaSlugCandidates(item, baseTitle)
                var resolvedUrl: String? = null
                for (slug in candidates) {
                    resolvedUrl = fetchWikipediaThumbnail(okHttpClient, slug)
                    if (!resolvedUrl.isNullOrBlank()) break
                }

                if (!resolvedUrl.isNullOrBlank()) {
                    seriesCache[baseTitle] = resolvedUrl
                    mediaCatalogDao.updatePosterUrlIfMissing(item.tmdbId, resolvedUrl)
                }
                delay(75L)
            }
        } catch (_: Throwable) {
            // Silent best-effort background enrichment when offline
        } finally {
            isRunning = false
        }
    }

    private fun normalizeBaseLookupTitle(item: MediaCatalogEntity): String {
        return item.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .substringBefore(" — Season")
            .substringBefore(" - Season")
            .replace(Regex("""\s+Season\s+\d+.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun buildWikipediaSlugCandidates(
        item: MediaCatalogEntity,
        baseTitle: String
    ): List<String> {
        val releaseYear = item.releaseDate?.take(4)?.takeIf { it.length == 4 }
        val withoutParenYear = baseTitle.replace(Regex("""\s*\(\d{4}\)\s*$"""), "").trim()
        return buildList {
            if (item.mediaType == MediaType.TV) {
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

    private fun fetchWikipediaThumbnail(
        client: OkHttpClient,
        rawTitleSlug: String
    ): String? {
        return runCatching {
            val encoded = Uri.encode(rawTitleSlug.replace(' ', '_'))
            val req = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", "MultiverseContinuityTracker/10.0 (Android)")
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
                    thumbUrl.isNotBlank() -> {
                        // Request crisp 500px poster resolution from Wikimedia thumb scaler
                        thumbUrl.replace(Regex("""/\d+px-"""), "/500px-")
                    }
                    origUrl.isNotBlank() -> origUrl
                    else -> null
                }
            }
        }.getOrNull()
    }
}
