package com.multiverse.continuity.watch

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.roundToInt

class MultiverseWatchTileService : TileService() {

    private val resourcesVersion = "multiverse_tile_v640"

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<Tile> {
        WatchStateStore.ensureLoaded(applicationContext)
        val snap = WatchStateStore.snapshot.value
        val root = buildTileLayout(snap)

        val tile = Tile.Builder()
            .setResourcesVersion(resourcesVersion)
            .setFreshnessIntervalMillis(60_000L)
            .setTileTimeline(
                Timeline.Builder()
                    .addTimelineEntry(
                        TimelineEntry.Builder()
                            .setLayout(Layout.Builder().setRoot(root).build())
                            .build()
                    )
                    .build()
            )
            .build()

        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> {
        return Futures.immediateFuture(
            ResourceBuilders.Resources.Builder()
                .setVersion(resourcesVersion)
                .build()
        )
    }

    private fun launchAppClickable(id: String, quickAction: String = ""): Clickable {
        val actBuilder = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(packageName)
            .setClassName(WatchMainActivity::class.java.name)
        if (quickAction.isNotBlank()) {
            actBuilder.addKeyToExtraMapping(
                "quickTileAction",
                ActionBuilders.AndroidStringExtra.Builder().setValue(quickAction).build()
            )
        }
        return Clickable.Builder()
            .setId(id)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(actBuilder.build())
                    .build()
            )
            .build()
    }

    private fun buildTileLayout(snap: WatchMultiverseSnapshot): LayoutElement {
        val crimson = 0xFFE23636.toInt()
        val gold = 0xFFFFB951.toInt()
        val cyan = 0xFF7AD0FF.toInt()
        val darkInk = 0xFF281800.toInt()
        val surfaceCard = 0xFF1E1C24.toInt()
        val theaterCard = 0xFF3A1A08.toInt()
        val pillSlate = 0xFF2B2834.toInt()
        val white = 0xFFF5F2F7.toInt()

        val pct = snap.progressPercent.roundToInt().coerceIn(0, 100)
        val inTheater = snap.hasActiveTheaterSession

        val topPillText = when {
            inTheater -> {
                val remMin = (((snap.theaterEndMs - System.currentTimeMillis()).coerceAtLeast(0L)) / 60_000L).toInt()
                if (remMin > 0) "IN-THEATER • ${remMin}m LEFT" else "CREDITS • ${snap.theaterFinishClock}"
            }
            snap.streakDays > 0 -> "[${snap.profileBadge}] $pct% • 🔥${snap.streakDays}d"
            else -> "[${snap.profileBadge}] MULTIVERSE • $pct%"
        }

        val centerHeadline = if (inTheater) {
            snap.theaterTitle
        } else {
            snap.upNextTitle
        }

        val centerSubline = when {
            inTheater -> snap.theaterStingerGuidance
            snap.upNextEpRange.isNotBlank() && snap.upNextIsTv ->
                "${snap.upNextEpRange} • Ep ${snap.upNextWatchedEps}/${snap.upNextTotalEps}"
            snap.upNextIsTv && snap.upNextTotalEps > 1 ->
                "Ep ${snap.upNextWatchedEps}/${snap.upNextTotalEps} • ${snap.upNextEarth}"
            snap.upNextStingers > 0 ->
                "${snap.upNextEarth} • ${snap.upNextStingers} stinger${if (snap.upNextStingers == 1) "" else "s"}"
            else -> snap.upNextEarth
        }

        val primaryBtnText = when {
            inTheater -> "+5m"
            snap.canAdvanceEpisode -> "+1 Ep"
            snap.upNextId.isNotBlank() -> "✓ Watched"
            else -> "Sync"
        }

        val primaryAction = when {
            inTheater -> "theater_extend"
            snap.upNextId.isNotBlank() -> "advance"
            else -> "sync"
        }

        val secondaryBtnText = if (inTheater) "✓ Done" else "App"
        val secondaryAction = if (inTheater) "theater_complete" else ""

        return Box.Builder()
            .setModifiers(
                Modifiers.Builder()
                    .setBackground(Background.Builder().setColor(argb(0xFF000000.toInt())).build())
                    .setPadding(
                        Padding.Builder()
                            .setStart(dp(16f))
                            .setEnd(dp(16f))
                            .setTop(dp(18f))
                            .setBottom(dp(18f))
                            .build()
                    )
                    .build()
            )
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(
                Column.Builder()
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(
                        Box.Builder()
                            .setModifiers(
                                Modifiers.Builder()
                                    .setClickable(launchAppClickable("tile_header"))
                                    .setBackground(
                                        Background.Builder()
                                            .setColor(argb(pillSlate))
                                            .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                            .build()
                                    )
                                    .setPadding(
                                        Padding.Builder()
                                            .setStart(dp(10f))
                                            .setEnd(dp(10f))
                                            .setTop(dp(3f))
                                            .setBottom(dp(3f))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Text.Builder()
                                    .setText(topPillText)
                                    .setMaxLines(1)
                                    .setFontStyle(
                                        FontStyle.Builder()
                                            .setSize(sp(10f))
                                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                            .setColor(argb(gold))
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(7f)).build())
                    .addContent(
                        Box.Builder()
                            .setModifiers(
                                Modifiers.Builder()
                                    .setClickable(launchAppClickable("tile_card"))
                                    .setBackground(
                                        Background.Builder()
                                            .setColor(argb(if (inTheater) theaterCard else surfaceCard))
                                            .setCorner(Corner.Builder().setRadius(dp(18f)).build())
                                            .build()
                                    )
                                    .setPadding(
                                        Padding.Builder()
                                            .setStart(dp(12f))
                                            .setEnd(dp(12f))
                                            .setTop(dp(8f))
                                            .setBottom(dp(8f))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Column.Builder()
                                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                                    .addContent(
                                        Text.Builder()
                                            .setText(centerHeadline)
                                            .setMaxLines(1)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(13f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(white))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(Spacer.Builder().setHeight(dp(2f)).build())
                                    .addContent(
                                        Text.Builder()
                                            .setText(centerSubline)
                                            .setMaxLines(1)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(10f))
                                                    .setColor(argb(if (inTheater) gold else cyan))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(7f)).build())
                    .addContent(
                        Row.Builder()
                            .setWidth(wrap())
                            .addContent(
                                Box.Builder()
                                    .setModifiers(
                                        Modifiers.Builder()
                                            .setClickable(
                                                launchAppClickable("tile_advance", primaryAction)
                                            )
                                            .setBackground(
                                                Background.Builder()
                                                    .setColor(argb(crimson))
                                                    .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                                    .build()
                                            )
                                            .setPadding(
                                                Padding.Builder()
                                                    .setStart(dp(11f))
                                                    .setEnd(dp(11f))
                                                    .setTop(dp(5f))
                                                    .setBottom(dp(5f))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(
                                        Text.Builder()
                                            .setText(primaryBtnText)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(11f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(white))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(Spacer.Builder().setWidth(dp(6f)).build())
                            .addContent(
                                Box.Builder()
                                    .setModifiers(
                                        Modifiers.Builder()
                                            .setClickable(launchAppClickable("tile_open", secondaryAction))
                                            .setBackground(
                                                Background.Builder()
                                                    .setColor(argb(gold))
                                                    .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                                    .build()
                                            )
                                            .setPadding(
                                                Padding.Builder()
                                                    .setStart(dp(10f))
                                                    .setEnd(dp(10f))
                                                    .setTop(dp(5f))
                                                    .setBottom(dp(5f))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(
                                        Text.Builder()
                                            .setText(secondaryBtnText)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(11f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(darkInk))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }
}
