package com.multiverse.continuity.watch

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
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

/**
 * Wave 5 #2: 2nd Dedicated Pixel Watch 4 Tile — Upcoming Marvel Premieres Countdown & Prep Readiness Tile.
 */
class MultiversePremiereTileService : TileService() {

    private val resourcesVersion = "multiverse_premiere_tile_v640"

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<Tile> {
        WatchStateStore.ensureLoaded(applicationContext)
        val snap = WatchStateStore.snapshot.value
        val root = buildPremiereTileLayout(snap)

        val tile = Tile.Builder()
            .setResourcesVersion(resourcesVersion)
            .setFreshnessIntervalMillis(900_000L)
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

    private fun openWatchAppClickable(id: String, quickAction: String = ""): Clickable {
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
            .setOnClick(ActionBuilders.LaunchAction.Builder().setAndroidActivity(actBuilder.build()).build())
            .build()
    }

    private fun buildPremiereTileLayout(snap: WatchMultiverseSnapshot): LayoutElement {
        val gold = 0xFFFFB951.toInt()
        val cyan = 0xFF7AD0FF.toInt()
        val mint = 0xFF5EEAD4.toInt()
        val heroCard = 0xFF281F36.toInt()
        val surfaceCard = 0xFF1A1922.toInt()
        val pillSlate = 0xFF2B2834.toInt()
        val white = 0xFFF5F2F7.toInt()

        val headerLabel = if (snap.streakDays > 0) {
            "PREMIERES • 🔥${snap.streakDays}D"
        } else {
            "PREMIERE RADAR"
        }

        val colBuilder = Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(
                Box.Builder()
                    .setModifiers(
                        Modifiers.Builder()
                            .setClickable(openWatchAppClickable("prem_header"))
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
                            .setText(headerLabel)
                            .setMaxLines(1)
                            .setFontStyle(
                                FontStyle.Builder()
                                    .setSize(sp(9f))
                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                    .setColor(argb(gold))
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .addContent(Spacer.Builder().setHeight(dp(5f)).build())

        val topPremieres = snap.premieres.take(3)
        if (topPremieres.isEmpty()) {
            colBuilder.addContent(
                Box.Builder()
                    .setModifiers(
                        Modifiers.Builder()
                            .setClickable(openWatchAppClickable("prem_sync", "sync"))
                            .setBackground(
                                Background.Builder()
                                    .setColor(argb(surfaceCard))
                                    .setCorner(Corner.Builder().setRadius(dp(14f)).build())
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
                        Text.Builder()
                            .setText("Tap to Sync Premieres")
                            .setFontStyle(FontStyle.Builder().setSize(sp(11f)).setColor(argb(white)).build())
                            .build()
                    )
                    .build()
            )
        } else {
            val hero = topPremieres.first()
            val heroCountdown = if (hero.daysRemaining == 0L) "PREMIERING TODAY!" else "T-${hero.daysRemaining}d • ${hero.date}"
            val heroAction = if (hero.tmdbId.isNotBlank()) "open_prep:${hero.tmdbId}" else ""
            colBuilder.addContent(
                Box.Builder()
                    .setModifiers(
                        Modifiers.Builder()
                            .setClickable(openWatchAppClickable("prem_hero", heroAction))
                            .setBackground(
                                Background.Builder()
                                    .setColor(argb(heroCard))
                                    .setCorner(Corner.Builder().setRadius(dp(16f)).build())
                                    .build()
                            )
                            .setPadding(
                                Padding.Builder()
                                    .setStart(dp(11f))
                                    .setEnd(dp(11f))
                                    .setTop(dp(6f))
                                    .setBottom(dp(6f))
                                    .build()
                            )
                            .build()
                    )
                    .addContent(
                        Column.Builder()
                            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                            .addContent(
                                Text.Builder()
                                    .setText(heroCountdown)
                                    .setMaxLines(1)
                                    .setFontStyle(
                                        FontStyle.Builder()
                                            .setSize(sp(10f))
                                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                            .setColor(argb(mint))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Text.Builder()
                                    .setText(hero.title)
                                    .setMaxLines(1)
                                    .setFontStyle(
                                        FontStyle.Builder()
                                            .setSize(sp(12f))
                                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                            .setColor(argb(white))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Text.Builder()
                                    .setText("${hero.earth.replace("Earth-", "E-")} • Prep ${hero.prereqReadyPct}% Ready")
                                    .setMaxLines(1)
                                    .setFontStyle(
                                        FontStyle.Builder()
                                            .setSize(sp(9f))
                                            .setColor(argb(gold))
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )

            topPremieres.drop(1).forEachIndexed { idx, prem ->
                colBuilder.addContent(Spacer.Builder().setHeight(dp(4f)).build())
                val daysText = if (prem.daysRemaining == 0L) "TODAY" else "T-${prem.daysRemaining}d"
                val subAction = if (prem.tmdbId.isNotBlank()) "open_prep:${prem.tmdbId}" else ""
                colBuilder.addContent(
                    Box.Builder()
                        .setModifiers(
                            Modifiers.Builder()
                                .setClickable(openWatchAppClickable("prem_sub_$idx", subAction))
                                .setBackground(
                                    Background.Builder()
                                        .setColor(argb(surfaceCard))
                                        .setCorner(Corner.Builder().setRadius(dp(12f)).build())
                                        .build()
                                )
                                .setPadding(
                                    Padding.Builder()
                                        .setStart(dp(10f))
                                        .setEnd(dp(10f))
                                        .setTop(dp(4f))
                                        .setBottom(dp(4f))
                                        .build()
                                )
                                .build()
                        )
                        .addContent(
                            Text.Builder()
                                .setText("$daysText • ${prem.title} (${prem.prereqReadyPct}%)")
                                .setMaxLines(1)
                                .setFontStyle(
                                    FontStyle.Builder()
                                        .setSize(sp(9.5f))
                                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                        .setColor(argb(cyan))
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
            }
        }

        return Box.Builder()
            .setModifiers(
                Modifiers.Builder()
                    .setBackground(Background.Builder().setColor(argb(0xFF000000.toInt())).build())
                    .setPadding(
                        Padding.Builder()
                            .setStart(dp(14f))
                            .setEnd(dp(14f))
                            .setTop(dp(14f))
                            .setBottom(dp(14f))
                            .build()
                    )
                    .build()
            )
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(colBuilder.build())
            .build()
    }
}
