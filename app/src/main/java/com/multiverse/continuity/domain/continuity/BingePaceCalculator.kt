package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

data class BingeDeadlinePace(
    val deadlineDate: LocalDate,
    val daysUntilDeadline: Long,
    val weeksUntilDeadline: Float,
    val remainingMinutes: Int,
    val remainingBlocksCount: Int,
    val remainingEpisodesEquivalent: Int,
    val requiredMinutesPerDay: Int,
    val requiredHoursPerWeek: Float,
    val weeklyMarvelNightsNeeded: Int,
    val usingPremiereReleaseDate: Boolean
)

data class ScheduledMarvelNight(
    val nightNumber: Int,
    val date: LocalDate,
    val titlesSummary: String,
    val totalMinutes: Int,
    val primaryTmdbId: String? = null
)

data class StartTodayPaceSummary(
    val isPremiereReady: Boolean,
    val daysUntilPremiere: Long?,
    val remainingFilmCount: Int,
    val remainingTvEpisodeCount: Int,
    val remainingTotalBlocks: Int,
    val requiredHoursPerWeek: Float,
    val recommendedMoviesPerWeek: Int,
    val recommendedEpisodesPerWeek: Int,
    val badgeHeadline: String
)

object BingePaceCalculator {

    private val ICS_LOCAL_DT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy")

    fun computeDeadlinePace(
        remainingMinutes: Int,
        unwatchedChecklist: List<TimelineEntryRelation>,
        targetReleaseDateIso: String?,
        fallbackHorizonDays: Long = 60L,
        sessionMinutes: Int = 150,
        today: LocalDate = LocalDate.now()
    ): BingeDeadlinePace {
        val parsedRelease = targetReleaseDateIso
            ?.trim()
            ?.takeIf { it.length >= 10 }
            ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }

        // Aim to finish 1 day before a future premiere, or use the user's chosen horizon
        val premiereEve = parsedRelease?.minusDays(1)
        val usePremiere = premiereEve != null && premiereEve.isAfter(today)
        val effectiveDeadline = if (usePremiere) {
            premiereEve!!
        } else {
            today.plusDays(fallbackHorizonDays.coerceAtLeast(7L))
        }

        val daysLeft = ChronoUnit.DAYS.between(today, effectiveDeadline).coerceAtLeast(1L)
        val weeksLeft = (daysLeft.toFloat() / 7f).coerceAtLeast(1f / 7f)
        val cleanRemMinutes = remainingMinutes.coerceAtLeast(0)

        val reqMinPerDay = if (cleanRemMinutes == 0) {
            0
        } else {
            ceil(cleanRemMinutes.toDouble() / daysLeft.toDouble()).toInt()
        }
        val reqHoursPerWeek = if (cleanRemMinutes == 0) {
            0f
        } else {
            (cleanRemMinutes.toFloat() / 60f) / weeksLeft
        }
        val nightsNeeded = if (cleanRemMinutes == 0) {
            0
        } else {
            ceil(cleanRemMinutes.toDouble() / sessionMinutes.coerceAtLeast(45).toDouble()).toInt()
        }

        val epEquiv = unwatchedChecklist.sumOf { item ->
            if (item.isTvMultiEpisode) {
                (item.totalEpisodes - item.effectiveWatchedEpisodes).coerceAtLeast(1)
            } else {
                ceil(item.remainingRuntimeMinutes.coerceAtLeast(30) / 45.0).toInt()
            }
        }

        return BingeDeadlinePace(
            deadlineDate = effectiveDeadline,
            daysUntilDeadline = daysLeft,
            weeksUntilDeadline = weeksLeft,
            remainingMinutes = cleanRemMinutes,
            remainingBlocksCount = unwatchedChecklist.size,
            remainingEpisodesEquivalent = epEquiv,
            requiredMinutesPerDay = reqMinPerDay,
            requiredHoursPerWeek = reqHoursPerWeek,
            weeklyMarvelNightsNeeded = nightsNeeded,
            usingPremiereReleaseDate = usePremiere
        )
    }

    /**
     * Series II Wave 3 #5: Live "Start Today Pace" commitment badge for upcoming tentpole films & series.
     * Translates transitive unwatched prerequisites into concrete weekly movie + episode commitments.
     */
    fun computeStartTodayPace(
        unwatchedPrerequisites: List<TimelineEntryRelation>,
        targetReleaseDateIso: String?,
        fallbackHorizonDays: Long = 60L,
        today: LocalDate = LocalDate.now()
    ): StartTodayPaceSummary {
        val pending = unwatchedPrerequisites.filter { !it.isWatched }
        val parsedRelease = targetReleaseDateIso
            ?.trim()
            ?.takeIf { it.length >= 10 }
            ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        val daysToPremiere = parsedRelease?.let { ChronoUnit.DAYS.between(today, it) }

        if (pending.isEmpty()) {
            return StartTodayPaceSummary(
                isPremiereReady = true,
                daysUntilPremiere = daysToPremiere,
                remainingFilmCount = 0,
                remainingTvEpisodeCount = 0,
                remainingTotalBlocks = 0,
                requiredHoursPerWeek = 0f,
                recommendedMoviesPerWeek = 0,
                recommendedEpisodesPerWeek = 0,
                badgeHeadline = "✓ 100% Premiere-Ready — All prerequisites watched"
            )
        }

        val filmCount = pending.count { !it.isTvMultiEpisode }
        val tvEpCount = pending.filter { it.isTvMultiEpisode }.sumOf {
            (it.totalEpisodes - it.effectiveWatchedEpisodes).coerceAtLeast(1)
        }
        val totalRemMins = pending.sumOf { it.remainingRuntimeMinutes.coerceAtLeast(30) }

        val pace = computeDeadlinePace(
            remainingMinutes = totalRemMins,
            unwatchedChecklist = pending,
            targetReleaseDateIso = targetReleaseDateIso,
            fallbackHorizonDays = fallbackHorizonDays,
            today = today
        )

        val effectiveWeeks = pace.weeksUntilDeadline.coerceAtLeast(1f)
        val moviesPerWk = if (filmCount == 0) 0 else ceil(filmCount / effectiveWeeks.toDouble()).toInt().coerceAtLeast(1)
        val epsPerWk = if (tvEpCount == 0) 0 else ceil(tvEpCount / effectiveWeeks.toDouble()).toInt().coerceAtLeast(1)

        val commitmentParts = buildList {
            if (filmCount > 0) {
                if (filmCount <= effectiveWeeks.toInt() && moviesPerWk == 1 && filmCount >= 2) {
                    add("~1 movie/wk")
                } else {
                    add("$moviesPerWk movie${if (moviesPerWk == 1) "" else "s"}/wk")
                }
            }
            if (tvEpCount > 0) {
                add("$epsPerWk ep${if (epsPerWk == 1) "" else "s"}/wk")
            }
        }.joinToString(" + ")

        val targetDateLabel = if (pace.usingPremiereReleaseDate && parsedRelease != null) {
            "before ${parsedRelease.format(SHORT_DATE_FMT)}"
        } else {
            "over ${fallbackHorizonDays}d target"
        }

        val headline = "Start Today Pace: $commitmentParts (${"%.1f".format(pace.requiredHoursPerWeek)}h/wk) to finish ${pending.size} prereq${if (pending.size == 1) "" else "s"} $targetDateLabel"

        return StartTodayPaceSummary(
            isPremiereReady = false,
            daysUntilPremiere = daysToPremiere,
            remainingFilmCount = filmCount,
            remainingTvEpisodeCount = tvEpCount,
            remainingTotalBlocks = pending.size,
            requiredHoursPerWeek = pace.requiredHoursPerWeek,
            recommendedMoviesPerWeek = moviesPerWk,
            recommendedEpisodesPerWeek = epsPerWk,
            badgeHeadline = headline
        )
    }

    private data class AtomicWatchSegment(
        val tmdbId: String,
        val label: String,
        val durationMinutes: Int
    )

    /**
     * Series II Wave 3 #1: Multi-Day, Episode-Aware Marathon Schedule Planner.
     * Splits long multi-episode TV seasons across evening time budgets (`sessionMinutes`) and distributes
     * sessions across 1–7 chosen days of the week (`preferredDaysOfWeek`).
     */
    fun planMultiDayMarathonSchedule(
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDaysOfWeek: Set<DayOfWeek>,
        sessionMinutes: Int = 150,
        maxSessions: Int = 40,
        today: LocalDate = LocalDate.now()
    ): List<ScheduledMarvelNight> {
        val pending = unwatchedChecklist.filter { !it.isWatched }
        if (pending.isEmpty()) return emptyList()

        val activeDays = preferredDaysOfWeek.ifEmpty { setOf(DayOfWeek.FRIDAY) }
        val targetCap = sessionMinutes.coerceAtLeast(60)

        // Break large TV seasons into episode-sized chunks when a block exceeds targetCap + 35m
        val segments = mutableListOf<AtomicWatchSegment>()
        for (entry in pending) {
            val remMins = entry.remainingRuntimeMinutes.coerceAtLeast(30)
            val remEps = (entry.totalEpisodes - entry.effectiveWatchedEpisodes).coerceAtLeast(1)
            if (entry.isTvMultiEpisode && remEps > 1 && remMins > (targetCap + 35)) {
                val perEpMins = (remMins.toDouble() / remEps.toDouble()).coerceAtLeast(22.0)
                val epsPerChunk = (targetCap / perEpMins).toInt().coerceIn(1, remEps)
                var currentEp = entry.effectiveWatchedEpisodes + 1
                val lastEp = entry.effectiveWatchedEpisodes + remEps
                while (currentEp <= lastEp) {
                    val endEp = (currentEp + epsPerChunk - 1).coerceAtMost(lastEp)
                    val chunkCount = (endEp - currentEp + 1)
                    val chunkMins = (chunkCount * perEpMins).toInt().coerceAtLeast(30)
                    val epLabel = if (currentEp == endEp) "Ep $currentEp" else "Ep $currentEp–$endEp"
                    segments += AtomicWatchSegment(
                        tmdbId = entry.catalog.tmdbId,
                        label = "${entry.catalog.title} ($epLabel)",
                        durationMinutes = chunkMins
                    )
                    currentEp = endEp + 1
                }
            } else {
                val epLabel = entry.catalog.episodeRangeLabel
                    .takeIf { it.isNotBlank() && !entry.catalog.title.contains(it) }
                    ?.let { " ($it)" }
                    .orEmpty()
                segments += AtomicWatchSegment(
                    tmdbId = entry.catalog.tmdbId,
                    label = "${entry.catalog.title}$epLabel",
                    durationMinutes = remMins
                )
            }
        }

        // Advance day-by-day finding matching days of the week
        val nights = mutableListOf<ScheduledMarvelNight>()
        var segIdx = 0
        var nightCounter = 1
        var cursorDate = today
        var safetyDays = 0

        while (segIdx < segments.size && nightCounter <= maxSessions && safetyDays < 730) {
            while (cursorDate.dayOfWeek !in activeDays && safetyDays < 730) {
                cursorDate = cursorDate.plusDays(1)
                safetyDays++
            }
            val bucketLabels = mutableListOf<String>()
            var firstId: String? = null
            var bucketMins = 0

            while (segIdx < segments.size) {
                val seg = segments[segIdx]
                if (bucketLabels.isNotEmpty() && (bucketMins + seg.durationMinutes) > (targetCap + 35)) {
                    break
                }
                if (firstId == null) firstId = seg.tmdbId
                bucketLabels += seg.label
                bucketMins += seg.durationMinutes
                segIdx++
                if (bucketMins >= targetCap) break
            }

            if (bucketLabels.isNotEmpty()) {
                nights += ScheduledMarvelNight(
                    nightNumber = nightCounter,
                    date = cursorDate,
                    titlesSummary = bucketLabels.joinToString(" + "),
                    totalMinutes = bucketMins.coerceIn(30, 320),
                    primaryTmdbId = firstId
                )
                nightCounter++
            }
            cursorDate = cursorDate.plusDays(1)
            safetyDays++
        }

        return nights
    }

    fun planWeeklyMarvelNights(
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDayOfWeek: DayOfWeek,
        sessionMinutes: Int = 150,
        maxSessions: Int = 24,
        today: LocalDate = LocalDate.now()
    ): List<ScheduledMarvelNight> = planMultiDayMarathonSchedule(
        unwatchedChecklist = unwatchedChecklist,
        preferredDaysOfWeek = setOf(preferredDayOfWeek),
        sessionMinutes = sessionMinutes,
        maxSessions = maxSessions,
        today = today
    )

    fun buildMultiDayMarathonIcs(
        targetTitle: String,
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDaysOfWeek: Set<DayOfWeek>,
        startHour24: Int = 19,
        startMinute: Int = 30,
        sessionMinutes: Int = 150,
        maxSessions: Int = 40,
        today: LocalDate = LocalDate.now()
    ): String {
        val nights = planMultiDayMarathonSchedule(
            unwatchedChecklist = unwatchedChecklist,
            preferredDaysOfWeek = preferredDaysOfWeek,
            sessionMinutes = sessionMinutes,
            maxSessions = maxSessions,
            today = today
        )
        val dtStamp = LocalDateTime.of(today.year, today.month, today.dayOfMonth, 12, 0)
            .format(ICS_LOCAL_DT) + "Z"
        val cleanHour = startHour24.coerceIn(0, 23)
        val cleanMin = startMinute.coerceIn(0, 59)

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Multiverse Continuity Tracker//Marvel Night Scheduler 2.0//EN")
            appendLine("CALSCALE:GREGORIAN")
            for (night in nights) {
                val startDt = LocalDateTime.of(
                    night.date.year,
                    night.date.month,
                    night.date.dayOfMonth,
                    cleanHour,
                    cleanMin
                )
                val endDt = startDt.plusMinutes(night.totalMinutes.toLong())
                val safeSummary = "Marvel Continuity Night #${night.nightNumber}: ${night.titlesSummary}"
                    .replace(",", "\\,")
                    .replace(";", "\\;")
                val safeDesc = "Road to $targetTitle — Watch: ${night.titlesSummary} (~${night.totalMinutes} mins)."
                    .replace(",", "\\,")
                    .replace(";", "\\;")
                appendLine("BEGIN:VEVENT")
                appendLine("UID:marvel-night-${night.nightNumber}-${night.date}@multiversecontinuity.local")
                appendLine("DTSTAMP:$dtStamp")
                appendLine("DTSTART:${startDt.format(ICS_LOCAL_DT)}")
                appendLine("DTEND:${endDt.format(ICS_LOCAL_DT)}")
                appendLine("SUMMARY:$safeSummary")
                appendLine("DESCRIPTION:$safeDesc")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
    }

    fun buildWeeklyMarvelNightIcs(
        targetTitle: String,
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDayOfWeek: DayOfWeek,
        sessionMinutes: Int = 150,
        today: LocalDate = LocalDate.now()
    ): String = buildMultiDayMarathonIcs(
        targetTitle = targetTitle,
        unwatchedChecklist = unwatchedChecklist,
        preferredDaysOfWeek = setOf(preferredDayOfWeek),
        sessionMinutes = sessionMinutes,
        maxSessions = 24,
        today = today
    )
}
