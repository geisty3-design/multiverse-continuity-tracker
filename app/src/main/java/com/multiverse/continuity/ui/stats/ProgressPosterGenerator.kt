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
import kotlin.math.roundToInt

/**
 * Renders a 1080x1350 Marvel-crimson & cosmic-gold PNG summary poster of the user's
 * Multiverse Continuity stats, rank, saga progress, and top-rated entries, and opens
 * Android's native Share Sheet.
 */
object ProgressPosterGenerator {

    fun computeContinuityRank(completionPct: Int): String = when {
        completionPct >= 95 -> "God of Stories • Chosen of Uatu"
        completionPct >= 75 -> "Multiverse Anchor Being"
        completionPct >= 50 -> "Sorcerer Supreme of Continuity"
        completionPct >= 30 -> "Veteran Agent of S.H.I.E.L.D."
        completionPct >= 10 -> "Hell's Kitchen Vigilante"
        else -> "Sacred Timeline Initiate"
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

        // 1. Cosmic Obsidian-Crimson Background Gradient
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

        // 2. Marvel-Red Header Plaque
        val plaquePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 54, 54)
        }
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

        // 3. Radial Ring & Key Metrics Card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(23, 30, 49)
        }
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

        // 4. Saga Breakdown Bars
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

        // 5. Top-Rated Favorites or Up Next Footer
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

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val posterFile = File(dir, "multiverse_continuity_poster.png")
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
            putExtra(Intent.EXTRA_TEXT, "My Marvel Multiverse Continuity Rank: $rankTitle ($watched/${activeEntries.size} watched)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent.createChooser(shareIntent, "Share Multiverse Progress Poster")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
