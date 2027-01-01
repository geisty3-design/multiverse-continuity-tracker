package com.multiverse.continuity.domain.continuity

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.MultiverseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ProductionStage(
    val badgeLabel: String,
    val detailNote: String,
    val sortRank: Int
) {
    NOW_PLAYING_OR_STREAMING(
        badgeLabel = "Now Playing / Streaming",
        detailNote = "Premiered — available in theaters, Disney+, or VOD",
        sortRank = 1
    ),
    POST_PRODUCTION(
        badgeLabel = "Post-Production & VFX",
        detailNote = "Principal photography wrapped — score, editing & VFX lock",
        sortRank = 2
    ),
    FILMING(
        badgeLabel = "Filming / Principal Photography",
        detailNote = "Cameras rolling on soundstages & location shoots",
        sortRank = 3
    ),
    PRE_PRODUCTION(
        badgeLabel = "Pre-Production & Casting",
        detailNote = "Scripts, sets & stunt pre-vis underway",
        sortRank = 4
    ),
    ANNOUNCED_SLATE(
        badgeLabel = "Announced Phase 6 Slate",
        detailNote = "Officially announced Marvel Studios / Animation event",
        sortRank = 5
    )
}

data class EpisodeAirDropSlot(
    val episodeNumber: Int,
    val airDate: LocalDate,
    val isAired: Boolean,
    val isWatched: Boolean
)

data class WeeklySeriesDropSchedule(
    val tmdbId: String,
    val seriesTitle: String,
    val totalEpisodes: Int,
    val airedEpisodesCount: Int,
    val watchedEpisodesCount: Int,
    val unseenAiredEpisodesCount: Int,
    val nextDropEpisodeNumber: Int?,
    val nextDropDate: LocalDate?,
    val daysUntilNextDrop: Long?,
    val isBingeDropRelease: Boolean,
    val isCurrentlyAiringWindow: Boolean,
    val statusBadgeLabel: String,
    val slots: List<EpisodeAirDropSlot>
)

enum class TicketFormatCrest(val label: String, val shortStamp: String) {
    IMAX_70MM("IMAX 70mm", "IMAX 70MM"),
    IMAX_LASER("IMAX Laser", "IMAX"),
    DOLBY_CINEMA("Dolby Cinema", "DOLBY"),
    OPENING_NIGHT("Opening Night Fan Event", "OPENING NIGHT"),
    REALD_3D("RealD 3D", "REALD 3D"),
    FOUR_DX("4DX / ScreenX", "4DX"),
    DRIVE_IN("Drive-In Double Feature", "DRIVE-IN"),
    HOME_OLED("Home 4K OLED Premiere", "4K OLED")
}

enum class TicketVisualTheme(
    val displayName: String,
    val bgStartHex: Int,
    val bgEndHex: Int,
    val accentHex: Int
) {
    COSMIC_GOLD("Cosmic Gold & Obsidian", 0xFF1C1917.toInt(), 0xFF292524.toInt(), 0xFFFBBF24.toInt()),
    EARTH_616_CRIMSON("Earth-616 Premiere Crimson", 0xFF2A0A10.toInt(), 0xFF18090D.toInt(), 0xFFF87171.toInt()),
    TVA_RETRO_AMBER("TVA Vintage Amber Stub", 0xFF23160A.toInt(), 0xFF140D06.toInt(), 0xFFFB923C.toInt()),
    IMAX_MIDNIGHT_CYAN("Midnight IMAX Cyan", 0xFF081B29.toInt(), 0xFF0A1120.toInt(), 0xFF38BDF8.toInt())
}

@Serializable
data class TicketStubMemory(
    val profileId: String = "default",
    val tmdbId: String,
    val titleSnapshot: String,
    val earthCanonicalName: String = "Earth-616",
    val formatName: String = TicketFormatCrest.IMAX_LASER.name,
    val themeName: String = TicketVisualTheme.COSMIC_GOLD.name,
    val venueOrTheater: String = "",
    val auditoriumOrSeat: String = "",
    val screeningDateIso: String = "",
    val companionsLabel: String = "",
    val memoryQuoteOrNote: String = "",
    val starRatingSnapshot: Float? = null,
    val updatedAtEpochMs: Long = 0L
) {
    val resolvedFormat: TicketFormatCrest
        get() = runCatching { TicketFormatCrest.valueOf(formatName) }
            .getOrDefault(TicketFormatCrest.IMAX_LASER)

    val resolvedTheme: TicketVisualTheme
        get() = runCatching { TicketVisualTheme.valueOf(themeName) }
            .getOrDefault(TicketVisualTheme.COSMIC_GOLD)

    val stubSerialCode: String
        get() {
            val hash = abs((tmdbId + screeningDateIso + venueOrTheater).hashCode()) % 9000 + 1000
            val earthDigits = earthCanonicalName.filter { it.isDigit() }.ifBlank { "616" }
            return "#$earthDigits-$hash"
        }
}

data class ReleaseRadarItem(
    val entry: TimelineEntryRelation,
    val releaseDate: LocalDate?,
    val daysUntilRelease: Long?,
    val productionStage: ProductionStage,
    val readinessPercent: Int,
    val completedPrereqCount: Int,
    val totalPrereqCount: Int,
    val startTodayPace: StartTodayPaceSummary,
    val weeklyDropSchedule: WeeklySeriesDropSchedule?
)

/**
 * Series II • Wave 3 (`v7.3.0` • Overall Wave 13):
 * 1. Dedicated Release Radar & Phase 6 Premiere Hub with Production-Stage Badges & Prerequisite Readiness %
 * 2. Weekly Episode Drop Tracker for Currently Airing / Upcoming Disney+ Series (+ `.ics` drop export)
 * 3. Live "Start Today Pace" Tentpole Commitment Badges
 * 4. Collectible Theatrical Ticket Stub & Venue Memory Vault + `1080x560` Perforated Ticket Stub PNG Exporter
 */
object ReleaseRadarAndStubEngine {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val SHORT_DAY_DATE = DateTimeFormatter.ofPattern("EEE MMM d")

    // Series known to release all episodes on Premiere Day (binge drop)
    private val BINGE_DROP_SERIES_IDS = setOf(
        "tv:122226:s1", // Echo
        "tv:241259:s1", // Eyes of Wakanda
        "tv:138504:s1", // Marvel Zombies
        "tv:197189:s1"  // Wonder Man
    )

    // Series with 2-episode premiere night followed by weekly single drops
    private val TWO_EPISODE_PREMIERE_IDS = setOf(
        "tv:85271:s1",  // WandaVision
        "tv:88329:s1",  // Hawkeye
        "tv:138502:s1", // X-Men '97 S1
        "tv:138501:s1", // Agatha All Along
        "tv:138503:s1", // Your Friendly Neighborhood Spider-Man S1
        "tv:202555:s1", // Daredevil: Born Again S1
        "tv:202555:s2", // Daredevil: Born Again S2
        "tv:202555:s3", // Daredevil: Born Again S3
        "tv:138502:s2", // X-Men '97 S2
        "tv:138502:s3", // X-Men '97 S3
        "tv:138503:s2"  // Your Friendly Neighborhood Spider-Man S2
    )

    fun resolveProductionStage(
        catalog: MediaCatalogEntity,
        today: LocalDate = LocalDate.now()
    ): ProductionStage {
        val releaseDate = catalog.releaseDate
            ?.takeIf { it.length >= 10 }
            ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }

        if (releaseDate != null) {
            val days = ChronoUnit.DAYS.between(today, releaseDate)
            return when {
                days <= 0L -> ProductionStage.NOW_PLAYING_OR_STREAMING
                days <= 150L -> ProductionStage.POST_PRODUCTION
                days <= 320L -> ProductionStage.FILMING
                days <= 540L -> ProductionStage.PRE_PRODUCTION
                else -> ProductionStage.ANNOUNCED_SLATE
            }
        }
        return ProductionStage.ANNOUNCED_SLATE
    }

    /**
     * Computes episode-by-episode Disney+ drop dates for TV seasons so viewers can distinguish
     * "Aired & Ready (Ep 1–4)" from "Next Drop: Ep 5 on Tue/Wed (in 4d)".
     */
    fun computeWeeklyEpisodeDrops(
        entry: TimelineEntryRelation,
        today: LocalDate = LocalDate.now()
    ): WeeklySeriesDropSchedule? {
        if (entry.catalog.mediaType != MediaType.TV || entry.totalEpisodes <= 1) return null
        val rawDate = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return null
        val premiereDate = runCatching { LocalDate.parse(rawDate.take(10)) }.getOrNull() ?: return null

        val bounds = MultiverseRepository.parseEpisodeBounds(entry.catalog).toList()
        val totalEps = bounds.size.coerceAtLeast(1)
        val checkedSet = entry.watchState?.checkedEpisodeNumbers?.toSet().orEmpty()
        val watchedCount = entry.effectiveWatchedEpisodes

        val isBinge = entry.catalog.tmdbId in BINGE_DROP_SERIES_IDS ||
            entry.catalog.productionStudio.contains("Netflix", ignoreCase = true) ||
            entry.catalog.productionStudio.contains("Hulu", ignoreCase = true)
        val premiereDropCount = when {
            isBinge -> totalEps
            entry.catalog.tmdbId in TWO_EPISODE_PREMIERE_IDS -> 2.coerceAtMost(totalEps)
            else -> 1
        }

        val slots = bounds.mapIndexed { idx, epNum ->
            val weekOffset = if (idx < premiereDropCount) 0L else (idx - premiereDropCount + 1).toLong()
            val airDate = premiereDate.plusWeeks(weekOffset)
            val aired = !airDate.isAfter(today)
            val epWatched = entry.isWatched || epNum in checkedSet || idx < watchedCount
            EpisodeAirDropSlot(
                episodeNumber = epNum,
                airDate = airDate,
                isAired = aired,
                isWatched = epWatched
            )
        }

        val airedCount = slots.count { it.isAired }
        val watchedSlotsCount = slots.count { it.isWatched }
        val unseenAired = slots.count { it.isAired && !it.isWatched }
        val nextUpcoming = slots.firstOrNull { !it.isAired }
        val daysToNext = nextUpcoming?.let { ChronoUnit.DAYS.between(today, it.airDate) }
        val finaleDate = slots.lastOrNull()?.airDate ?: premiereDate
        val isAiringWindow = !premiereDate.isAfter(today) &&
            (nextUpcoming != null || ChronoUnit.DAYS.between(finaleDate, today) <= 21L)

        val badge = when {
            entry.isWatched -> "✓ Season Complete ($totalEps/$totalEps Eps)"
            airedCount == 0 && nextUpcoming != null ->
                "Premieres ${premiereDate.format(SHORT_DAY_DATE)} (in ${daysToNext ?: 0}d)"
            nextUpcoming != null && unseenAired > 0 ->
                "Aired & Ready ($unseenAired unseen • Ep 1–$airedCount out) • Ep ${nextUpcoming.episodeNumber} drops ${nextUpcoming.airDate.format(SHORT_DAY_DATE)}"
            nextUpcoming != null ->
                "Caught Up Through Ep $airedCount! Next: Ep ${nextUpcoming.episodeNumber} on ${nextUpcoming.airDate.format(SHORT_DAY_DATE)} (${daysToNext}d)"
            unseenAired > 0 ->
                "All $totalEps Eps Aired & Ready ($unseenAired left to watch)"
            else ->
                "All $totalEps Eps Aired"
        }

        return WeeklySeriesDropSchedule(
            tmdbId = entry.catalog.tmdbId,
            seriesTitle = entry.catalog.title,
            totalEpisodes = totalEps,
            airedEpisodesCount = airedCount,
            watchedEpisodesCount = watchedSlotsCount,
            unseenAiredEpisodesCount = unseenAired,
            nextDropEpisodeNumber = nextUpcoming?.episodeNumber,
            nextDropDate = nextUpcoming?.airDate,
            daysUntilNextDrop = daysToNext,
            isBingeDropRelease = isBinge,
            isCurrentlyAiringWindow = isAiringWindow,
            statusBadgeLabel = badge,
            slots = slots
        )
    }

    fun buildSeriesEpisodeDropsIcs(schedule: WeeklySeriesDropSchedule): String {
        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Multiverse Continuity Tracker//Weekly Episode Drops//EN")
            appendLine("CALSCALE:GREGORIAN")
            for (slot in schedule.slots) {
                val startStr = "%04d%02d%02d".format(slot.airDate.year, slot.airDate.monthValue, slot.airDate.dayOfMonth)
                val nextD = slot.airDate.plusDays(1)
                val endStr = "%04d%02d%02d".format(nextD.year, nextD.monthValue, nextD.dayOfMonth)
                val safeSummary = "${schedule.seriesTitle} — Episode ${slot.episodeNumber} Premiere"
                    .replace(",", "\\,")
                    .replace(";", "\\;")
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${schedule.tmdbId}-ep-${slot.episodeNumber}@multiverse.continuity")
                appendLine("DTSTART;VALUE=DATE:$startStr")
                appendLine("DTEND;VALUE=DATE:$endStr")
                appendLine("SUMMARY:$safeSummary")
                appendLine("DESCRIPTION:Weekly Marvel series episode drop (${schedule.seriesTitle} Ep ${slot.episodeNumber} of ${schedule.totalEpisodes}).")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
    }

    /**
     * Builds the enriched Release Radar & Phase 6 Premiere Hub roster (upcoming releases + recent 90-day window
     * + any currently airing weekly series), complete with Production-Stage badges, full-chain readiness %,
     * Live "Start Today Pace" commitment banners, and Weekly Episode Drop schedules.
     */
    fun buildReleaseRadar(
        activeEntries: List<TimelineEntryRelation>,
        recentWindowDays: Long = 90L,
        today: LocalDate = LocalDate.now()
    ): List<ReleaseRadarItem> {
        return activeEntries.mapNotNull { entry ->
            val raw = entry.catalog.releaseDate
            val parsedDate = raw?.takeIf { it.length >= 10 }
                ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
            val daysDelta = parsedDate?.let { ChronoUnit.DAYS.between(today, it) }
            val dropSchedule = computeWeeklyEpisodeDrops(entry, today)

            val includeOnRadar = when {
                parsedDate == null -> true
                daysDelta != null && daysDelta >= -recentWindowDays -> true
                dropSchedule?.isCurrentlyAiringWindow == true -> true
                else -> false
            }
            if (!includeOnRadar) return@mapNotNull null

            val prepPlan = ContinuityGraphAnalyzer.computePrepPlan(
                targetTmdbId = entry.catalog.tmdbId,
                allActiveEntries = activeEntries,
                includeTransitiveChain = true,
                unwatchedOnly = false,
                dailyHoursBudget = 2.0f,
                today = today
            )
            val totalPrereqs = prepPlan?.totalPrerequisiteCount ?: 0
            val completedPrereqs = prepPlan?.completedPrerequisiteCount ?: 0
            val readinessPct = if (totalPrereqs <= 0) {
                100
            } else {
                ((completedPrereqs * 100f) / totalPrereqs.toFloat()).roundToInt().coerceIn(0, 100)
            }
            val unwatchedPrereqs = prepPlan?.orderedPrerequisites?.filter { !it.isWatched }.orEmpty()
            val startTodayPace = BingePaceCalculator.computeStartTodayPace(
                unwatchedPrerequisites = unwatchedPrereqs,
                targetReleaseDateIso = entry.catalog.releaseDate,
                today = today
            )

            ReleaseRadarItem(
                entry = entry,
                releaseDate = parsedDate,
                daysUntilRelease = daysDelta,
                productionStage = resolveProductionStage(entry.catalog, today),
                readinessPercent = readinessPct,
                completedPrereqCount = completedPrereqs,
                totalPrereqCount = totalPrereqs,
                startTodayPace = startTodayPace,
                weeklyDropSchedule = dropSchedule
            )
        }.sortedWith(
            compareBy<ReleaseRadarItem> { it.releaseDate == null }
                .thenBy { it.releaseDate ?: LocalDate.of(2099, 12, 31) }
                .thenBy { it.entry.effectiveNarrativeSortKey }
        )
    }

    // -----------------------------------------------------------------------------------------
    // COLLECTIBLE THEATRICAL TICKET STUB & VENUE MEMORY VAULT + 1080P PNG EXPORTER
    // -----------------------------------------------------------------------------------------

    fun decodeAllTicketStubs(rawJson: String): List<TicketStubMemory> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            jsonCodec.decodeFromString<List<TicketStubMemory>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun ticketStubsForProfile(rawJson: String, profileId: String): List<TicketStubMemory> =
        decodeAllTicketStubs(rawJson)
            .filter { it.profileId == profileId }
            .sortedByDescending { it.screeningDateIso.ifBlank { "0000-00-00" } }

    fun findTicketStub(rawJson: String, profileId: String, tmdbId: String): TicketStubMemory? =
        decodeAllTicketStubs(rawJson).firstOrNull { it.profileId == profileId && it.tmdbId == tmdbId }

    fun upsertTicketStub(rawJson: String, updated: TicketStubMemory): String {
        val current = decodeAllTicketStubs(rawJson).toMutableList()
        val idx = current.indexOfFirst { it.profileId == updated.profileId && it.tmdbId == updated.tmdbId }
        if (idx >= 0) {
            current[idx] = updated
        } else {
            current += updated
        }
        return runCatching { jsonCodec.encodeToString(current) }.getOrDefault(rawJson)
    }

    fun deleteTicketStub(rawJson: String, profileId: String, tmdbId: String): String {
        val filtered = decodeAllTicketStubs(rawJson).filterNot {
            it.profileId == profileId && it.tmdbId == tmdbId
        }
        if (filtered.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(filtered) }.getOrDefault(rawJson)
    }

    /**
     * Renders a crisp `1080x560` perforated Collectible Marvel Theatrical Ticket Stub PNG
     * and launches the native Android Share Sheet.
     */
    suspend fun renderAndShareTicketStubPng(
        context: Context,
        stub: TicketStubMemory
    ) = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 560
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val theme = stub.resolvedTheme
        val format = stub.resolvedFormat

        // Outer backdrop
        canvas.drawColor(Color.parseColor("#090A0F"))

        val cardRect = RectF(36f, 36f, width - 36f, height - 36f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left,
                cardRect.top,
                cardRect.right,
                cardRect.bottom,
                theme.bgStartHex,
                theme.bgEndHex,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = theme.accentHex
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        // Side punch-out ticket notches + vertical perforation line at x = 800
        val perfX = 800f
        val punchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#090A0F")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cardRect.left, height / 2f, 28f, punchPaint)
        canvas.drawCircle(cardRect.right, height / 2f, 28f, punchPaint)
        canvas.drawCircle(perfX, cardRect.top, 22f, punchPaint)
        canvas.drawCircle(perfX, cardRect.bottom, 22f, punchPaint)

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = theme.accentHex
            alpha = 180
            pathEffect = DashPathEffect(floatArrayOf(14f, 12f), 0f)
        }
        val dashPath = Path().apply {
            moveTo(perfX, cardRect.top + 32f)
            lineTo(perfX, cardRect.bottom - 32f)
        }
        canvas.drawPath(dashPath, dashPaint)

        // Left Main Ticket Body
        val accentTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        canvas.drawText(
            "MULTIVERSE CONTINUITY ADMIT ONE  •  ${stub.earthCanonicalName.uppercase()}",
            84f,
            104f,
            accentTextPaint
        )

        // Format Pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex
            style = Paint.Style.FILL
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#090A0F")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillLabel = " ${format.shortStamp} "
        val pillWidth = pillTextPaint.measureText(pillLabel) + 32f
        canvas.drawRoundRect(RectF(84f, 126f, 84f + pillWidth, 168f), 12f, 12f, pillPaint)
        canvas.drawText(pillLabel, 100f, 155f, pillTextPaint)

        stub.starRatingSnapshot?.let { stars ->
            val starStr = "★ ${"%.1f".format(stars)} / 5.0"
            canvas.drawText(starStr, 84f + pillWidth + 24f, 155f, accentTextPaint)
        }

        // Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (stub.titleSnapshot.length > 28) 42f else 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cleanTitle = if (stub.titleSnapshot.length > 36) {
            stub.titleSnapshot.take(34) + "…"
        } else {
            stub.titleSnapshot
        }
        canvas.drawText(cleanTitle, 84f, 236f, titlePaint)

        // Venue / Seat / Date Metadata Grid
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        canvas.drawText("DATE", 84f, 294f, labelPaint)
        canvas.drawText(stub.screeningDateIso.ifBlank { LocalDate.now().toString() }, 84f, 326f, valuePaint)

        canvas.drawText("THEATER / VENUE", 300f, 294f, labelPaint)
        canvas.drawText(
            stub.venueOrTheater.ifBlank { format.label }.take(24),
            300f,
            326f,
            valuePaint
        )

        canvas.drawText("AUDITORIUM / SEAT", 84f, 378f, labelPaint)
        canvas.drawText(
            stub.auditoriumOrSeat.ifBlank { "General Multiverse Seating" }.take(26),
            84f,
            410f,
            valuePaint
        )

        if (stub.companionsLabel.isNotBlank()) {
            canvas.drawText("WITH", 460f, 378f, labelPaint)
            canvas.drawText(stub.companionsLabel.take(20), 460f, 410f, valuePaint)
        }

        if (stub.memoryQuoteOrNote.isNotBlank()) {
            val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accentHex
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            canvas.drawText(
                "“${stub.memoryQuoteOrNote.take(54)}”",
                84f,
                474f,
                quotePaint
            )
        }

        // Right Tear-Off Stub Section (x = 824..1020)
        val stubHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val stubCenterX = (perfX + cardRect.right) / 2f
        canvas.drawText("MARVEL STUB", stubCenterX, 130f, stubHeaderPaint)
        canvas.drawText(stub.stubSerialCode, stubCenterX, 172f, valuePaint.apply { textAlign = Paint.Align.CENTER })

        // Decorative barcode stripes on tear-off stub
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 215
        }
        var barY = 215f
        val weights = listOf(6f, 3f, 9f, 4f, 7f, 3f, 10f, 4f, 6f, 3f, 8f, 5f, 4f, 9f)
        for (w in weights) {
            canvas.drawRect(stubCenterX - 68f, barY, stubCenterX + 68f, barY + w, barPaint)
            barY += w + 7f
        }
        canvas.drawText(format.shortStamp, stubCenterX, 476f, stubHeaderPaint)

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "multiverse_ticket_stub_${stub.tmdbId.replace(":", "_")}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "🎟 ${stub.titleSnapshot} (${format.label}${stub.venueOrTheater.takeIf { it.isNotBlank() }?.let { " @ $it" }.orEmpty()}) • ${stub.stubSerialCode}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent.createChooser(shareIntent, "Share Marvel Ticket Stub")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
