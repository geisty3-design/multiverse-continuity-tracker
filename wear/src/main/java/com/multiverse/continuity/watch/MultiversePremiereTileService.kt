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
 * Wave 5 #2: 2nd Dedicated Pixel Watch 4 Tile — Upcoming Marvel Premieres Countdown Tile.
 */
class MultiversePremiereTileService : TileService() {

    private val resourcesVersion = "multiverse_premiere_tile_v600"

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

    private fun openWatchAppClickable(id: String): Clickable {
        val act = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(packageName)
            .setClassName(WatchMainActivity::class.java.name)
            .build()
        return Clickable.Builder()
            .setId(id)
            .setOnClick(ActionBuilders.LaunchAction.Builder().setAndroidActivity(act).build())
            .build()
    }

    private fun buildPremiereTileLayout(snap: WatchMultiverseSnapshot): LayoutElement {
        val gold = 0xFFFFB951.toInt()
        val cyan = 0xFF7AD0FF.toInt()
        val surfaceCard = 0xFF1E1C24.toInt()
        val pillSlate = 0xFF2B2834.toInt()
        val white = 0xFFF5F2F7.toInt()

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
                            .setText("PREMIERE RADAR")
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
            .addContent(Spacer.Builder().setHeight(dp(6f)).build())

        val topPremieres = snap.premieres.take(3)
        if (topPremieres.isEmpty()) {
            colBuilder.addContent(
                Text.Builder()
                    .setText("Open Watch App to Sync")
                    .setFontStyle(FontStyle.Builder().setSize(sp(11f)).setColor(argb(white)).build())
                    .build()
            )
        } else {
            topPremieres.forEachIndexed { idx, prem ->
                if (idx > 0) {
                    colBuilder.addContent(Spacer.Builder().setHeight(dp(4f)).build())
                }
                val daysText = if (prem.daysRemaining == 0L) "TODAY!" else "${prem.daysRemaining}d • ${prem.date}"
                colBuilder.addContent(
                    Box.Builder()
                        .setModifiers(
                            Modifiers.Builder()
                                .setClickable(openWatchAppClickable("prem_$idx"))
                                .setBackground(
                                    Background.Builder()
                                        .setColor(argb(surfaceCard))
                                        .setCorner(Corner.Builder().setRadius(dp(14f)).build())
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
                            Column.Builder()
                                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                                .addContent(
                                    Text.Builder()
                                        .setText(prem.title)
                                        .setMaxLines(1)
                                        .setFontStyle(
                                            FontStyle.Builder()
                                                .setSize(sp(11f))
                                                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                .setColor(argb(white))
                                                .build()
                                        )
                                        .build()
                                )
                                .addContent(
                                    Text.Builder()
                                        .setText(daysText)
                                        .setMaxLines(1)
                                        .setFontStyle(
                                            FontStyle.Builder()
                                                .setSize(sp(9f))
                                                .setColor(argb(cyan))
                                                .build()
                                        )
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
