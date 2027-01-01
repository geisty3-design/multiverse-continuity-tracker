package com.multiverse.continuity.ui.stats

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.roundToInt

enum class MultiverseTier(
    val code: String,
    val subtitle: String,
    val representativeRating: Float,
    val minRatingInclusive: Float,
    val badgeRgb: Int
) {
    S("S", "Multiverse Masterpiece (4.5–5.0★)", 5.0f, 4.5f, 0xFFFBBF24.toInt()),
    A("A", "Sacred Timeline Essential (4.0–4.4★)", 4.0f, 4.0f, 0xFFEF4444.toInt()),
    B("B", "Solid Continuity Chapter (3.5–3.9★)", 3.5f, 3.5f, 0xFF38BDF8.toInt()),
    C("C", "Variant Detour (2.5–3.4★)", 3.0f, 2.5f, 0xFFF59E0B.toInt()),
    D("D", "Pruned to the Void (<2.5★)", 2.0f, 0.0f, 0xFFA855F7.toInt())
}

/**
 * Renders shareable PNG visuals:
 * 1) 1080x1350 Progress Summary Poster
 * 2) 1080x1350 S–D Multiverse Tier List Poster
 * 3) 1080x1920 Annual "Marvel Wrapped" Vertical Story Poster (Wave 8 #6)
 * 4) 1080x640 Group-Chat "Spoiler-Boundary Status Card" (Wave 8 #7)
 */
object ProgressPosterGenerator {

    fun tierForRating(rating: Float): MultiverseTier {
        val normalizedFiveStar = if (rating > 5.0f) (rating / 2.0f) else rating
        return MultiverseTier.entries.firstOrNull { normalizedFiveStar >= it.minRatingInclusive }
            ?: MultiverseTier.D
    }

    fun computeContinuityRank(completionPct: Int): String = when {
        completionPct >= 95 -> "God of Stories • Chosen of Uatu"
        completionPct >= 75 -> "Multiverse Anchor Being"
        completionPct >= 50 -> "Sorcerer Supreme of Continuity"
        completionPct >= 30 -> "Veteran Agent of S.H.I.E.L.D."
        completionPct >= 10 -> "Hell's Kitchen Vigilante"
        else -> "Sacred Timeline Initiate"
    }

    private suspend fun shareBitmapPng(
        context: Context,
        bmp: Bitmap,
        fileName: String,
        shareText: String,
        chooserTitle: String
    ) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val posterFile = File(dir, fileName)
        FileOutputStream(posterFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            posterFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent.createChooser(shareIntent, chooserTitle)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /**
     * Wave 8 #6: Annual or All-Time "Marvel Wrapped" 1080x1920 Vertical Story Poster 2.0.
     * Pass `yearFilter = null` for an All-Time Multiverse Wrapped Story, or a 4-digit year (e.g. 2026).
     */
    suspend fun renderAndShareMarvelWrappedStory(
        context: Context,
        activeEntries: List<TimelineEntryRelation>,
        yearFilter: Int? = LocalDate.now().year,
        profileName: String = "Primary Canon",
        profileBadge: String = "616"
    ) = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1920
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.rgb(45, 10, 28),
                    Color.rgb(16, 20, 42),
                    Color.rgb(6, 9, 18)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val periodHeadline = if (yearFilter != null) "$yearFilter YEAR IN CONTINUITY" else "ALL-TIME MULTIVERSE WRAPPED"
        val periodShort = yearFilter?.toString() ?: "All-Time"
        val scopedEntries = if (yearFilter != null) {
            val yearPrefix = yearFilter.toString()
            activeEntries.filter { e ->
                e.watchState?.watchedDate?.startsWith(yearPrefix) == true ||
                    e.watchState?.rewatchHistoryDates?.any { it.startsWith(yearPrefix) } == true
            }.ifEmpty { activeEntries.filter { it.isWatched } }
        } else {
            activeEntries.filter { it.isWatched }
        }

        val totalHours = scopedEntries.sumOf { it.watchedRuntimeMinutes } / 60
        val tvEpisodesLogged = scopedEntries.sumOf { if (it.isTvMultiEpisode) it.effectiveWatchedEpisodes else 0 }
        val stingersVerified = scopedEntries.count {
            it.watchState?.midCreditsWatched == true || it.watchState?.postCreditsWatched == true
        }
        val rewatches = scopedEntries.sumOf { it.watchState?.rewatchCount ?: 0 }
        val topEarth = scopedEntries.groupBy { it.catalog.earthId }
            .maxByOrNull { it.value.size }?.key?.canonicalName ?: "Earth-616"
        val topPick = scopedEntries
            .filter { it.watchState?.personalRating != null }
            .maxByOrNull { it.watchState?.personalRating ?: 0f }
        val topCreator = MultiverseAnalyticsCalculator.computeCreatorAffinity(scopedEntries.ifEmpty { activeEntries })
            .firstOrNull { it.watchedCount > 0 }
        val topCoWatchTag = MultiverseAnalyticsCalculator.computeWatchTagLeaderboards(scopedEntries)
            .firstOrNull()

        val busiestMonth = scopedEntries
            .mapNotNull { it.watchState?.watchedDate?.take(7) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }?.key ?: periodShort

        val plaquePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(190, 24, 45) }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(251, 191, 36)
        }
        canvas.drawRoundRect(RectF(68f, 76f, 1012f, 308f), 32f, 32f, plaquePaint)
        canvas.drawRoundRect(RectF(68f, 76f, 1012f, 308f), 32f, 32f, goldStroke)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val goldSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val profilePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 224, 71)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MARVEL MULTIVERSE WRAPPED", 104f, 154f, titlePaint)
        canvas.drawText(periodHeadline, 104f, 212f, goldSubPaint)
        canvas.drawText("VIEWER PROFILE: [$profileBadge] ${profileName.take(28).uppercase()}", 104f, 268f, profilePillPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 27, 46) }
        val bigValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(94, 234, 212)
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 35f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Big Hero Stat Tiles (Hours + Projects + Episodes/Stingers sublines)
        canvas.drawRoundRect(RectF(68f, 340f, 520f, 594f), 28f, 28f, cardPaint)
        canvas.drawText("HOURS LOGGED", 104f, 398f, labelPaint)
        canvas.drawText("${totalHours}h", 104f, 494f, bigValuePaint)
        canvas.drawText("$tvEpisodesLogged TV Eps Logged", 104f, 554f, labelPaint)

        canvas.drawRoundRect(RectF(560f, 340f, 1012f, 594f), 28f, 28f, cardPaint)
        canvas.drawText("BLOCKS WATCHED", 596f, 398f, labelPaint)
        canvas.drawText("${scopedEntries.size}", 596f, 494f, bigValuePaint)
        canvas.drawText("$stingersVerified Stingers Verified", 596f, 554f, labelPaint)

        // Top Earth, Peak Month & Top Co-Watcher Tag
        canvas.drawRoundRect(RectF(68f, 626f, 1012f, 886f), 28f, 28f, cardPaint)
        canvas.drawText("HOME REALITY & CO-WATCH CONTEXT", 104f, 684f, labelPaint)
        canvas.drawText("Top Reality: $topEarth  •  Peak: $busiestMonth", 104f, 748f, bodyPaint)
        val tagSummary = if (topCoWatchTag != null) {
            "Top Tag: ${topCoWatchTag.tag} (${topCoWatchTag.sessionCount} titles, ${topCoWatchTag.hoursShared}h)  •  ↻ $rewatches Rewatches"
        } else {
            "↻ $rewatches Rewatches Logged Across the Multiverse"
        }
        canvas.drawText(tagSummary.take(54), 104f, 818f, goldSubPaint)

        // #1 Crowned Project
        canvas.drawRoundRect(RectF(68f, 918f, 1012f, 1156f), 28f, 28f, cardPaint)
        canvas.drawText("#1 RATED MULTIVERSE CHAPTER", 104f, 978f, labelPaint)
        if (topPick != null) {
            canvas.drawText(topPick.catalog.title.take(36), 104f, 1046f, bodyPaint)
            canvas.drawText(
                "${"%.1f".format(topPick.watchState?.personalRating ?: 5.0f)} / 5.0 ★  •  ${topPick.catalog.earthId.canonicalName}",
                104f,
                1108f,
                goldSubPaint
            )
        } else {
            canvas.drawText("Rate titles to crown your #1 pick!", 104f, 1052f, bodyPaint)
        }

        // Top Director / Showrunner Affinity
        canvas.drawRoundRect(RectF(68f, 1188f, 1012f, 1426f), 28f, 28f, cardPaint)
        canvas.drawText("TOP CREATOR AFFINITY", 104f, 1248f, labelPaint)
        if (topCreator != null) {
            canvas.drawText(topCreator.creatorName, 104f, 1316f, bodyPaint)
            val ratingTag = topCreator.averageRating?.let { "${"%.2f".format(it)}★ avg • " }.orEmpty()
            canvas.drawText("${ratingTag}${topCreator.watchedCount}/${topCreator.totalCount} chapters watched", 104f, 1378f, goldSubPaint)
        } else {
            canvas.drawText("Marvel Studios & Multiverse Architects", 104f, 1320f, bodyPaint)
        }

        // Overall Multiverse Rank Footer
        val allWatched = activeEntries.count { it.isWatched }
        val allPct = ((allWatched * 100f) / activeEntries.size.coerceAtLeast(1)).roundToInt()
        val rank = computeContinuityRank(allPct)
        canvas.drawRoundRect(RectF(68f, 1460f, 1012f, 1824f), 28f, 28f, cardPaint)
        canvas.drawText("OVERALL MULTIVERSE CONTINUITY RANK", 104f, 1528f, labelPaint)
        canvas.drawText(rank, 104f, 1602f, bodyPaint)
        canvas.drawText("$allPct% Complete ($allWatched / ${activeEntries.size} Continuity Blocks)", 104f, 1668f, goldSubPaint)
        canvas.drawText("MULTIVERSE CONTINUITY TRACKER • ANDROID & PIXEL WATCH 4", 104f, 1756f, labelPaint)

        shareBitmapPng(
            context = context,
            bmp = bmp,
            fileName = "multiverse_wrapped_${periodShort.lowercase()}.png",
            shareText = "[$profileBadge] $profileName's $periodShort Marvel Multiverse Wrapped: ${scopedEntries.size} chapters (${totalHours}h) • Rank: $rank",
            chooserTitle = "Share Marvel Multiverse Wrapped Story"
        )
    }

    /**
     * Wave 8 #7: Compact 1080x720 Group-Chat "Spoiler-Boundary Status Card" 2.0
     * with Viewer Profile Crest, Visual Progress Bar, Mid-Season Episode Progress, and Spoiler Cutoff.
     */
    suspend fun renderAndShareSpoilerBoundaryCard(
        context: Context,
        activeEntries: List<TimelineEntryRelation>,
        profileName: String = "Primary Canon",
        profileBadge: String = "616"
    ) = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 720
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val sorted = activeEntries.sortedBy { it.effectiveNarrativeSortKey }
        val watched = sorted.filter { it.isWatched }
        val latestWatched = watched.lastOrNull()
        val inProgressTv = sorted.firstOrNull {
            it.isTvMultiEpisode && !it.isWatched && it.effectiveWatchedEpisodes > 0
        }
        val upNext = sorted.firstOrNull { !it.isWatched }
        val frac = (watched.size.toFloat() / sorted.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val pct = (frac * 100f).roundToInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(18, 24, 42), Color.rgb(9, 12, 22)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.rgb(251, 191, 36)
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 28f, 28f, border)

        val header = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(251, 191, 36)
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val safePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(74, 222, 128)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val livePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(96, 165, 250)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 113, 113)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 23f
        }

        canvas.drawText(
            "🛡️ [$profileBadge] ${profileName.take(18).uppercase()} • SPOILER BOUNDARY • $pct% (${watched.size}/${sorted.size})",
            68f,
            92f,
            header
        )

        // Visual Continuity Progress Bar
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(38, 48, 74) }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
        canvas.drawRoundRect(RectF(68f, 114f, width - 68f, 134f), 10f, 10f, trackPaint)
        if (frac > 0f) {
            canvas.drawRoundRect(
                RectF(68f, 114f, 68f + ((width - 136f) * frac), 134f),
                10f,
                10f,
                fillPaint
            )
        }

        canvas.drawText("✓ SAFE TO DISCUSS THROUGH:", 68f, 196f, safePaint)
        canvas.drawText(
            latestWatched?.let { "${it.catalog.title.take(36)} (${it.catalog.earthId.canonicalName})" }
                ?: "Starting Fresh — No Spoilers Please!",
            68f,
            246f,
            title
        )

        var nextSectionY = 320f
        if (inProgressTv != null) {
            canvas.drawText("▶ CURRENTLY MID-SEASON (NO LATER EPISODE SPOILERS):", 68f, nextSectionY, livePaint)
            canvas.drawText(
                "${inProgressTv.catalog.title.take(32)} — Ep ${inProgressTv.effectiveWatchedEpisodes}/${inProgressTv.totalEpisodes}",
                68f,
                nextSectionY + 48f,
                title
            )
            nextSectionY += 120f
        } else {
            nextSectionY += 22f
        }

        canvas.drawText("🚫 PLEASE NO SPOILERS STARTING AT:", 68f, nextSectionY, warnPaint)
        canvas.drawText(
            upNext?.let { "${it.catalog.title.take(36)} (${it.catalog.earthId.canonicalName})" }
                ?: "100% Caught Up — Open Spoiler Zone!",
            68f,
            nextSectionY + 50f,
            title
        )

        val recentTail = watched.takeLast(3).joinToString("  •  ") { it.catalog.title.take(24) }
        if (recentTail.isNotBlank()) {
            canvas.drawText("Recently Watched: $recentTail", 68f, 654f, sub)
        }

        shareBitmapPng(
            context = context,
            bmp = bmp,
            fileName = "multiverse_spoiler_boundary.png",
            shareText = "[$profileBadge] $profileName's Marvel Spoiler Boundary ($pct%): Please no spoilers past ${upNext?.catalog?.title ?: "Secret Wars"}!",
            chooserTitle = "Share Group-Chat Spoiler Boundary Card"
        )
    }

    suspend fun renderAndShareTierListPoster(
        context: Context,
        activeEntries: List<TimelineEntryRelation>,
        tierBucketsOverride: Map<MultiverseTier, List<TimelineEntryRelation>>? = null,
        scopeSubtitle: String? = null
    ) = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1420
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val ratedEntries = if (tierBucketsOverride != null) {
            MultiverseTier.entries.flatMap { tierBucketsOverride[it].orEmpty() }
        } else {
            activeEntries
                .filter { it.watchState?.personalRating != null }
                .sortedWith(
                    compareByDescending<TimelineEntryRelation> { it.watchState?.personalRating ?: 0f }
                        .thenBy { it.effectiveNarrativeSortKey }
                )
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.rgb(28, 10, 22),
                    Color.rgb(14, 18, 34),
                    Color.rgb(8, 10, 18)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val plaquePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(185, 28, 28) }
        canvas.drawRoundRect(RectF(64f, 52f, 1016f, 220f), 26f, 26f, plaquePaint)
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(253, 224, 71)
        }
        canvas.drawRoundRect(RectF(64f, 52f, 1016f, 220f), 26f, 26f, goldBorder)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 45f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MARVEL MULTIVERSE TIER STUDIO", 98f, 124f, headerPaint)

        val avgText = if (ratedEntries.isEmpty()) {
            "Rate watched titles or run Marvel Face-Off to populate S–D tiers"
        } else {
            val ratings = ratedEntries.mapNotNull { it.watchState?.personalRating }
            val avgPart = if (ratings.isNotEmpty()) " • AVG ${"%.2f".format(ratings.average())} ★" else ""
            val scopePart = scopeSubtitle?.takeIf { it.isNotBlank() }?.let { "${it.uppercase()} • " }.orEmpty()
            "$scopePart${ratedEntries.size} RANKED PROJECTS$avgPart"
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(avgText, 98f, 180f, subHeaderPaint)

        val rowCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 29, 47) }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            textSize = 22f
        }

        var topY = 248f
        val rowHeight = 182f
        for (tier in MultiverseTier.entries) {
            val tierItems = tierBucketsOverride?.get(tier) ?: ratedEntries.filter {
                tierForRating(it.watchState?.personalRating ?: 0f) == tier
            }
            canvas.drawRoundRect(RectF(64f, topY, 1016f, topY + rowHeight), 24f, 24f, rowCardPaint)

            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tier.badgeRgb }
            canvas.drawRoundRect(RectF(80f, topY + 16f, 200f, topY + rowHeight - 16f), 18f, 18f, tilePaint)
            canvas.drawText(tier.code, 140f, topY + 110f, badgeTextPaint)

            canvas.drawText("${tier.subtitle} (${tierItems.size})", 226f, topY + 42f, rowTitlePaint)
            if (tierItems.isEmpty()) {
                canvas.drawText("— None assigned yet —", 226f, topY + 96f, rowBodyPaint)
            } else {
                fun fmtItem(e: TimelineEntryRelation): String {
                    val r = e.watchState?.personalRating
                    val starTag = if (r != null) " (${"%.1f".format(r)}★)" else ""
                    return "${e.catalog.title.take(25)}$starTag"
                }
                val line1 = tierItems.take(2).joinToString("  •  ") { fmtItem(it) }
                canvas.drawText(line1, 226f, topY + 86f, rowBodyPaint)
                if (tierItems.size > 2) {
                    val line2 = tierItems.drop(2).take(2).joinToString("  •  ") { fmtItem(it) }
                    canvas.drawText(line2, 226f, topY + 122f, rowBodyPaint)
                }
                if (tierItems.size > 4) {
                    val extra = if (tierItems.size > 6) " +${tierItems.size - 6} more" else ""
                    val line3 = tierItems.drop(4).take(2).joinToString("  •  ") { fmtItem(it) } + extra
                    canvas.drawText(line3, 226f, topY + 158f, rowBodyPaint)
                }
            }
            topY += rowHeight + 16f
        }

        canvas.drawRoundRect(RectF(64f, 1246f, 1016f, 1366f), 24f, 24f, rowCardPaint)
        val crown = ratedEntries.firstOrNull()
        val crownRating = crown?.watchState?.personalRating?.let { " (${"%.1f".format(it)}★)" }.orEmpty()
        canvas.drawText(
            if (crown != null) {
                "#1 MULTIVERSE PICK: ${crown.catalog.title.take(34)}$crownRating"
            } else {
                "MULTIVERSE CONTINUITY TRACKER • S–D TIER STUDIO"
            },
            96f,
            1316f,
            subHeaderPaint
        )

        shareBitmapPng(
            context = context,
            bmp = bmp,
            fileName = "multiverse_tier_list_poster.png",
            shareText = "My Marvel Multiverse S–D Tier List (${ratedEntries.size} projects ranked)",
            chooserTitle = "Share Multiverse Tier List Poster"
        )
    }

    suspend fun renderAndSharePoster(
        context: Context,
        activeEntries: List<TimelineEntryRelation>
    ) = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val total = activeEntries.size.coerceAtLeast(1)
        val watched = activeEntries.count { it.isWatched }
        val pct = ((watched * 100f) / total).roundToInt().coerceIn(0, 100)
        val hoursWatched = activeEntries.sumOf { it.watchedRuntimeMinutes } / 60
        val episodesWatched = activeEntries.sumOf {
            if (it.isTvMultiEpisode) it.effectiveWatchedEpisodes else 0
        }
        val rankTitle = computeContinuityRank(pct)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.rgb(36, 10, 18),
                    Color.rgb(13, 18, 32),
                    Color.rgb(8, 11, 20)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val plaquePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 54, 54) }
        canvas.drawRoundRect(RectF(64f, 64f, 1016f, 235f), 28f, 28f, plaquePaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(253, 230, 138)
        }
        canvas.drawRoundRect(RectF(64f, 64f, 1016f, 235f), 28f, 28f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MULTIVERSE CONTINUITY", 104f, 140f, titlePaint)

        val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("RANK: ${rankTitle.uppercase()}", 104f, 195f, rankPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(23, 30, 49) }
        canvas.drawRoundRect(RectF(64f, 275f, 1016f, 560f), 28f, 28f, cardPaint)

        val ringTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 26f
            color = Color.rgb(42, 53, 82)
        }
        val ringArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 26f
            strokeCap = Paint.Cap.ROUND
            color = Color.rgb(94, 234, 212)
        }
        val ringRect = RectF(110f, 322f, 298f, 510f)
        canvas.drawArc(ringRect, -90f, 360f, false, ringTrack)
        canvas.drawArc(ringRect, -90f, 360f * (pct / 100f), false, ringArc)

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$pct%", 204f, 434f, pctPaint)

        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subStatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 28f
        }
        canvas.drawText("$watched / ${activeEntries.size} Projects Watched", 356f, 365f, statPaint)
        canvas.drawText("$hoursWatched Hours Across the Multiverse", 356f, 425f, subStatPaint)
        canvas.drawText("$episodesWatched TV Episodes Logged", 356f, 480f, subStatPaint)

        canvas.drawRoundRect(RectF(64f, 595f, 1016f, 1045f), 28f, 28f, cardPaint)
        canvas.drawText("SAGA COMPLETION", 104f, 655f, statPaint)

        val sagas = listOf(
            "Infinity Saga",
            "Multiverse Saga",
            "Defenders Saga",
            "Marvel Television (ABC/Hulu)",
            "Fox Mutant Saga",
            "Spider-Man & Sony Multiverse"
        )
        var barY = 705f
        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(38, 48, 74) }
        val barFgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(251, 191, 36) }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            textSize = 25f
        }

        for (saga in sagas) {
            val items = activeEntries.filter { it.catalog.sagaName == saga }
            if (items.isEmpty()) continue
            val sWatched = items.count { it.isWatched }
            val frac = (sWatched.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
            canvas.drawText("$saga ($sWatched/${items.size})", 104f, barY, labelPaint)
            canvas.drawRoundRect(RectF(104f, barY + 10f, 976f, barY + 26f), 8f, 8f, barBgPaint)
            if (frac > 0f) {
                canvas.drawRoundRect(
                    RectF(104f, barY + 10f, 104f + (872f * frac), barY + 26f),
                    8f, 8f, barFgPaint
                )
            }
            barY += 56f
        }

        canvas.drawRoundRect(RectF(64f, 1080f, 1016f, 1286f), 28f, 28f, cardPaint)
        val topRated = activeEntries
            .filter { it.watchState?.personalRating != null }
            .sortedByDescending { it.watchState?.personalRating ?: 0f }
            .take(3)

        if (topRated.isNotEmpty()) {
            canvas.drawText("TOP RATED MULTIVERSE PICKS", 104f, 1136f, statPaint)
            topRated.forEachIndexed { i, item ->
                val r = item.watchState?.personalRating ?: 0f
                canvas.drawText(
                    "★ ${"%.1f".format(r)} — ${item.catalog.title} (${item.catalog.earthId.canonicalName})",
                    104f,
                    1182f + (i * 38f),
                    labelPaint
                )
            }
        } else {
            val upNext = activeEntries.sortedBy { it.effectiveNarrativeSortKey }.firstOrNull { !it.isWatched }
            canvas.drawText("UP NEXT IN NARRATIVE MULTIVERSE", 104f, 1142f, statPaint)
            canvas.drawText(
                upNext?.let { "${it.catalog.title} (${it.catalog.earthId.canonicalName})" }
                    ?: "100% Caught Up Through Secret Wars!",
                104f,
                1204f,
                rankPaint
            )
        }

        shareBitmapPng(
            context = context,
            bmp = bmp,
            fileName = "multiverse_continuity_poster.png",
            shareText = "My Marvel Multiverse Continuity Rank: $rankTitle ($watched/${activeEntries.size} watched)",
            chooserTitle = "Share Multiverse Progress Poster"
        )
    }
}
