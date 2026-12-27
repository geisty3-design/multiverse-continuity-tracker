package com.multiverse.continuity.watch

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import kotlin.math.roundToInt

/**
 * Pixel Watch 4 Watch-Face Complication provider displaying Multiverse continuity %, Up Next title,
 * and dynamic In-Theater Stinger Count + Finish Clock when a theater session is active.
 */
class MultiverseWatchComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildComplication(
            type = type,
            shortText = "68%",
            title = "Earth-616",
            longText = "Next: Avengers: Doomsday · 68%",
            progressPct = 68f,
            tapIntent = null
        )
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        WatchStateStore.ensureLoaded(applicationContext)
        val snap = WatchStateStore.snapshot.value
        val pct = snap.progressPercent
        val inTheater = snap.hasActiveTheaterSession

        val shortText = when {
            inTheater -> "${snap.theaterStingers} Stng"
            snap.hasSyncedOnce -> "${pct.roundToInt()}%"
            else -> "Sync"
        }
        val title = when {
            inTheater -> "~${snap.theaterFinishClock}"
            snap.hasSyncedOnce -> snap.upNextEarth.replace("Earth-", "E-")
            else -> "MCU"
        }
        val longText = when {
            inTheater -> "${snap.theaterTitle} • ${snap.theaterStingerGuidance}"
            snap.hasSyncedOnce -> {
                if (snap.upNextId.isNotBlank()) {
                    val epSuffix = if (snap.upNextIsTv && snap.upNextTotalEps > 1) {
                        " (Ep ${snap.upNextWatchedEps + 1}/${snap.upNextTotalEps})"
                    } else {
                        ""
                    }
                    "${snap.upNextTitle}$epSuffix · ${pct.roundToInt()}%"
                } else {
                    "Multiverse Complete (${snap.watchedCount}/${snap.totalCount})"
                }
            }
            else -> "Tap to sync Multiverse Tracker"
        }

        val openIntent = Intent(applicationContext, WatchMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPi = PendingIntent.getActivity(
            applicationContext,
            6160,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return buildComplication(
            type = request.complicationType,
            shortText = shortText,
            title = title,
            longText = longText,
            progressPct = pct,
            longHeader = if (inTheater) "In-Theater Stingers" else "Multiverse Up Next",
            tapIntent = tapPi
        )
    }

    private fun buildComplication(
        type: ComplicationType,
        shortText: String,
        title: String,
        longText: String,
        progressPct: Float,
        longHeader: String = "Multiverse Up Next",
        tapIntent: PendingIntent?
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder(longText).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortText).build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder(title).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longText).build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder(longHeader).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = progressPct.coerceIn(0f, 100f),
                min = 0f,
                max = 100f,
                contentDescription = desc
            )
                .setText(PlainComplicationText.Builder(shortText).build())
                .setTitle(PlainComplicationText.Builder(title).build())
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }
}
