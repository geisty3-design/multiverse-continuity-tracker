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
    val totalMinutes: Int
)

object BingePaceCalculator {

    private val ICS_LOCAL_DT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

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

    fun planWeeklyMarvelNights(
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDayOfWeek: DayOfWeek,
        sessionMinutes: Int = 150,
        maxSessions: Int = 24,
        today: LocalDate = LocalDate.now()
    ): List<ScheduledMarvelNight> {
        val pending = unwatchedChecklist.filter { !it.isWatched }
        if (pending.isEmpty()) return emptyList()

        val firstDate = today.with(TemporalAdjusters.nextOrSame(preferredDayOfWeek))
        val nights = mutableListOf<ScheduledMarvelNight>()
        var idx = 0
        var nightCounter = 1
        val targetCap = sessionMinutes.coerceAtLeast(60)

        while (idx < pending.size && nightCounter <= maxSessions) {
            val bucketTitles = mutableListOf<String>()
            var bucketMins = 0
            while (idx < pending.size) {
                val entry = pending[idx]
                val itemMins = entry.remainingRuntimeMinutes.coerceAtLeast(30)
                if (bucketTitles.isNotEmpty() && (bucketMins + itemMins) > (targetCap + 35)) {
                    break
                }
                val epLabel = entry.catalog.episodeRangeLabel
                    .takeIf { it.isNotBlank() }
                    ?.let { " ($it)" }
                    .orEmpty()
                bucketTitles += "${entry.catalog.title}$epLabel"
                bucketMins += itemMins
                idx++
                if (bucketMins >= targetCap) break
            }

            nights += ScheduledMarvelNight(
                nightNumber = nightCounter,
                date = firstDate.plusWeeks((nightCounter - 1).toLong()),
                titlesSummary = bucketTitles.joinToString(" + "),
                totalMinutes = bucketMins.coerceIn(45, 300)
            )
            nightCounter++
        }
        return nights
    }

    fun buildWeeklyMarvelNightIcs(
        targetTitle: String,
        unwatchedChecklist: List<TimelineEntryRelation>,
        preferredDayOfWeek: DayOfWeek,
        sessionMinutes: Int = 150,
        today: LocalDate = LocalDate.now()
    ): String {
        val nights = planWeeklyMarvelNights(
            unwatchedChecklist = unwatchedChecklist,
            preferredDayOfWeek = preferredDayOfWeek,
            sessionMinutes = sessionMinutes,
            today = today
        )
        val dtStamp = LocalDateTime.of(today.year, today.month, today.dayOfMonth, 12, 0)
            .format(ICS_LOCAL_DT) + "Z"

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Multiverse Continuity Tracker//Marvel Night Scheduler//EN")
            appendLine("CALSCALE:GREGORIAN")
            for (night in nights) {
                val startDt = LocalDateTime.of(night.date.year, night.date.month, night.date.dayOfMonth, 19, 30)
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
}
