/*
 * Infomaniak Calendar - Android
 * Copyright (C) 2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.calendar.widget.nextEvent

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/**
 * How the event card fills the height its texts have below the event's title and timing, always shown. Its quick
 * actions first, as large as they fit, on a row of their own, or sharing the location's line when no row is left and it
 * leaves enough width to read it, never the timing's. The location makes room for them otherwise, and without room
 * left, they're left out (the event detail has them). The title, up to [TitleMaxLines], and the location then get the
 * lines left in turn, as long as they still need some, then the remaining ones in case the launcher's font lays them out
 * longer: they're only ellipsized when they don't fit.
 */
data class NextEventCardLayout(
    val titleMaxLines: Int,
    val locationMaxLines: Int,
    val actionsPlacement: NextEventActionsPlacement,
    val actionSize: NextEventActionSize = NextEventActionSize.Regular,
) {

    val showLocation: Boolean get() = locationMaxLines > 0

    companion object {

        /** The narrowest a location is still worth reading beside the actions: about 8 characters. */
        internal val MinLocationWidth = 48.dp

        /** The most lines the title takes, leaving the rest of the card to the location and the actions. */
        internal const val TitleMaxLines = 2

        /**
         * Lays the card's texts out in [textWidth] by [textHeight], with its actions drawn in the first of their
         * [actionSizes] (largest first, each with the width and height the actions take, none when empty) the card has
         * room for, else the last one. All are measured like [NextEventCard] lays them out, its font sizes scaled to
         * dp, the lines its title and location need counted by [lineCounter]. When [isLocationInActions], an action
         * opening it, the location is left out to give the actions and the title its room, unless they still don't fit.
         */
        fun of(
            title: String,
            location: String?,
            timingLines: Int,
            textWidth: Dp,
            textHeight: Dp,
            titleFontSize: Dp,
            detailFontSize: Dp,
            actionSizes: Map<NextEventActionSize, DpSize>,
            lineCounter: NextEventLineCounter,
            isLocationInActions: Boolean = false,
        ): NextEventCardLayout {
            fun layOutWith(location: String?): NextEventCardLayout {
                val measures = actionSizes.toList().ifEmpty { listOf(NextEventActionSize.Regular to DpSize.Zero) }
                val layouts = measures.asSequence().map { (size, measure) ->
                    layOut(
                        title, location, timingLines, textWidth, textHeight, titleFontSize, detailFontSize,
                        actionSize = size,
                        actionsMeasure = measure,
                        lineCounter = lineCounter,
                    )
                }
                return layouts.firstOrNull { it.hasActions } ?: layouts.last()
            }

            if (isLocationInActions && location != null) layOutWith(location = null).let { if (it.hasActions) return it }
            return layOutWith(location)
        }

        private val NextEventCardLayout.hasActions get() = actionsPlacement != NextEventActionsPlacement.None

        private fun layOut(
            title: String,
            location: String?,
            timingLines: Int,
            textWidth: Dp,
            textHeight: Dp,
            titleFontSize: Dp,
            detailFontSize: Dp,
            actionSize: NextEventActionSize,
            actionsMeasure: DpSize,
            lineCounter: NextEventLineCounter,
        ): NextEventCardLayout {
            val actionsWidth = actionsMeasure.width
            val actionsHeight = actionsMeasure.height
            fun height(titleLines: Int, locationLines: Int, placement: NextEventActionsPlacement): Dp {
                val locationHeight = textHeight(detailFontSize, locationLines)
                return textHeight(titleFontSize, titleLines) + textHeight(detailFontSize, timingLines) + when (placement) {
                    NextEventActionsPlacement.None -> locationHeight
                    NextEventActionsPlacement.OwnRow -> locationHeight + actionsHeight
                    NextEventActionsPlacement.BesideLocation -> max(locationHeight, actionsHeight)
                }
            }

            val hasLocation = location != null
            val besideLocationWidth = textWidth - actionsWidth
            val placements = when {
                actionsWidth <= 0.dp -> listOf(1 to NextEventActionsPlacement.None)
                else -> listOf(
                    1 to NextEventActionsPlacement.OwnRow,
                    1 to NextEventActionsPlacement.BesideLocation,
                    0 to NextEventActionsPlacement.OwnRow,
                    1 to NextEventActionsPlacement.None,
                )
            }
            val (locationLines, placement) = placements.firstOrNull { (locationLines, placement) ->
                val isLocationReadable = placement != NextEventActionsPlacement.BesideLocation ||
                    besideLocationWidth >= MinLocationWidth
                (locationLines == 0 || hasLocation && isLocationReadable) &&
                    height(1, locationLines, placement) <= textHeight
            } ?: (0 to NextEventActionsPlacement.None)

            val locationWidth = if (placement == NextEventActionsPlacement.BesideLocation) besideLocationWidth else textWidth
            val titleNeed = lineCounter.lines(title, titleFontSize, textWidth, isBold = true)
            val locationNeed = location?.let { lineCounter.lines(it, detailFontSize, locationWidth, isBold = false) } ?: 0

            var titleMaxLines = 1
            var locationMaxLines = locationLines
            fun grow(titleNeed: Int, locationNeed: Int) {
                do {
                    var hasGrown = false
                    if (titleMaxLines < titleNeed && height(titleMaxLines + 1, locationMaxLines, placement) <= textHeight) {
                        titleMaxLines++
                        hasGrown = true
                    }
                    val isLocationGrowing = locationMaxLines in 1 until locationNeed
                    if (isLocationGrowing && height(titleMaxLines, locationMaxLines + 1, placement) <= textHeight) {
                        locationMaxLines++
                        hasGrown = true
                    }
                } while (hasGrown)
            }
            grow(titleNeed.coerceAtMost(TitleMaxLines), locationNeed)
            grow(TitleMaxLines, Int.MAX_VALUE)

            return NextEventCardLayout(titleMaxLines, locationMaxLines, placement, actionSize)
        }
    }
}
