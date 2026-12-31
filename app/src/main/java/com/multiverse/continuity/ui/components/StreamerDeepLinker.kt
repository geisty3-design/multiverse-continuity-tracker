package com.multiverse.continuity.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import java.net.URLEncoder

/**
 * Wave 2 #7: 1-Tap Streamer App Deep-Link Launcher supporting native installed Android streaming
 * packages (Disney+, Netflix, Hulu, Prime Video) with instant web-search fallback.
 */
object StreamerDeepLinker {

    data class StreamerTarget(
        val label: String,
        val packageName: String?,
        val webSearchUrl: String
    )

    fun resolvePrimaryTarget(
        catalog: MediaCatalogEntity,
        streamingProviders: List<String> = emptyList()
    ): StreamerTarget {
        val cleanTitle = catalog.title
            .substringBefore(" — Ep")
            .substringBefore(" (Season")
            .trim()
        val encoded = URLEncoder.encode(cleanTitle, "UTF-8")
        val primary = streamingProviders.firstOrNull()?.lowercase().orEmpty()
        val studio = catalog.productionStudio.lowercase()

        return when {
            primary.contains("disney") ||
                studio.contains("marvel studios") ||
                studio.contains("abc") ||
                studio.contains("20th century") ||
                studio.contains("netflix / marvel") -> StreamerTarget(
                label = "Disney+",
                packageName = "com.disney.disneyplus",
                webSearchUrl = "https://www.disneyplus.com/search?q=$encoded"
            )

            primary.contains("netflix") -> StreamerTarget(
                label = "Netflix",
                packageName = "com.netflix.mediaclient",
                webSearchUrl = "https://www.netflix.com/search?q=$encoded"
            )

            primary.contains("hulu") || studio.contains("hulu") -> StreamerTarget(
                label = "Hulu",
                packageName = "com.hulu.plus",
                webSearchUrl = "https://www.hulu.com/search?q=$encoded"
            )

            primary.contains("prime") || primary.contains("amazon") -> StreamerTarget(
                label = "Prime Video",
                packageName = "com.amazon.avod.thirdpartyclient",
                webSearchUrl = "https://www.amazon.com/s?k=$encoded&i=instant-video"
            )

            else -> StreamerTarget(
                label = "JustWatch / Streamer",
                packageName = null,
                webSearchUrl = "https://www.justwatch.com/us/search?q=$encoded"
            )
        }
    }

    fun launchForCatalog(
        context: Context,
        catalog: MediaCatalogEntity,
        streamingProviders: List<String> = emptyList()
    ) {
        val target = resolvePrimaryTarget(catalog, streamingProviders)
        val uri = Uri.parse(target.webSearchUrl)

        // 1. Attempt targeted deep-link into the installed native Android streamer app first
        if (target.packageName != null) {
            val nativeDeepLink = runCatching {
                Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(target.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()

            if (nativeDeepLink != null && runCatching { context.startActivity(nativeDeepLink) }.isSuccess) {
                return
            }

            // 2. If the app is installed under a custom launcher intent without web URI handler, launch its main Activity
            val launchAppIntent = runCatching {
                context.packageManager.getLaunchIntentForPackage(target.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()

            if (launchAppIntent != null && runCatching { context.startActivity(launchAppIntent) }.isSuccess) {
                return
            }
        }

        // 3. Universal browser / App-Links fallback
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    /**
     * Wave 10 #4: Launches official YouTube Trailer or Featurette URL directly in the native
     * Android YouTube app (`com.google.android.youtube`) when installed, falling back to browser.
     */
    fun launchYouTubeOrWeb(context: Context, url: String) {
        val uri = Uri.parse(url)
        if (url.contains("youtube.com", ignoreCase = true) || url.contains("youtu.be", ignoreCase = true)) {
            val ytIntent = runCatching {
                Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.google.android.youtube")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()
            if (ytIntent != null && runCatching { context.startActivity(ytIntent) }.isSuccess) {
                return
            }
        }
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
