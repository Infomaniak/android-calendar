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

import com.infomaniak.calendar.widget.textHeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/**
 * How the event card fills the height its texts have below the event's title and timing, always shown. Its quick
 * actions first, on a row of their own, or sharing the location's line when no row is left and it leaves enough width
 * to read it, never the timing's. The location makes room for them otherwise, and without room left, they're left out
 * (the event detail has them). The title, up to [TitleMaxLines], and the location then get the lines left in turn, as
 * long as they still need some, then the remaining ones in case the launcher's font lays them out longer: they're only
 * ellipsized when they don't fit.
 */
data class NextEventCardLayout(
    val titleMaxLines: Int,
    val locationMaxLines: Int,
    val actionsPlacement: NextEventActionsPlacement,
) {

    val showLocation: Boolean get() = locationMaxLines > 0

    companion object {

        /** The narrowest a location is still worth reading beside the actions: about 8 characters. */
        internal val MinLocationWidth = 48.dp

        /** The most lines the title takes, leaving the rest of the card to the location and the actions. */
        internal const val TitleMaxLines = 2

        /**
         * Lays the card's texts out in [textWidth] by [textHeight], with [actionsWidth] by [actionsHeight] of actions
         * (none at zero), all measured like [NextEventCard] lays them out, its font sizes scaled to dp, the lines its
         * title and location need counted by [lineCounter]. When [isLocationInActions], an action opening it, the
         * location is left out to give its room to the actions and the title, unless it still fits above the actions
         * without costing the title a line.
         */
        fun of(
            title: String,
            location: String?,
            timingLines: Int,
            textWidth: Dp,
            textHeight: Dp,
            titleFontSize: Dp,
            detailFontSize: Dp,
            actionsWidth: Dp,
            actionsHeight: Dp,
            lineCounter: NextEventLineCounter,
            isLocationInActions: Boolean = false,
        ): NextEventCardLayout {
            if (isLocationInActions && location != null) {
                val withoutLocation = of(
                    title, null, timingLines, textWidth, textHeight, titleFontSize, detailFontSize,
                    actionsWidth, actionsHeight, lineCounter,
                )
                val withLocation = of(
                    title, location, timingLines, textWidth, textHeight, titleFontSize, detailFontSize,
                    actionsWidth, actionsHeight, lineCounter,
                )
                return chooseLayoutWithLocationAction(withLocation, withoutLocation)
            }

            val fitsAvailableHeight: (NextEventCardLayout) -> Boolean = { layout ->
                layout.requiredHeight(titleFontSize, detailFontSize, timingLines, actionsHeight) <= textHeight
            }
            val besideLocationWidth = textWidth - actionsWidth
            val initialLayout = chooseInitialActionsPlacement(
                hasLocation = location != null,
                hasActions = actionsWidth > 0.dp,
                besideLocationWidth = besideLocationWidth,
                fitsAvailableHeight = fitsAvailableHeight,
            )
            val locationWidth = if (initialLayout.actionsPlacement == NextEventActionsPlacement.BesideLocation) {
                besideLocationWidth
            } else {
                textWidth
            }
            val titleNeed = lineCounter.lines(title, titleFontSize, textWidth, isBold = true)
            val locationNeed = location?.let { lineCounter.lines(it, detailFontSize, locationWidth, isBold = false) } ?: 0

            return initialLayout
                .growTextLines(titleNeed.coerceAtMost(TitleMaxLines), locationNeed, fitsAvailableHeight)
                .growTextLines(TitleMaxLines, Int.MAX_VALUE, fitsAvailableHeight)
        }

        private fun chooseLayoutWithLocationAction(
            withLocation: NextEventCardLayout,
            withoutLocation: NextEventCardLayout,
        ): NextEventCardLayout {
            val isRoomForLocation = withLocation.showLocation &&
                withLocation.actionsPlacement == NextEventActionsPlacement.OwnRow &&
                withLocation.titleMaxLines >= withoutLocation.titleMaxLines
            return when {
                isRoomForLocation -> withLocation
                withoutLocation.actionsPlacement != NextEventActionsPlacement.None -> withoutLocation
                else -> withLocation
            }
        }

        private fun NextEventCardLayout.requiredHeight(
            titleFontSize: Dp,
            detailFontSize: Dp,
            timingLines: Int,
            actionsHeight: Dp,
        ): Dp {
            val locationHeight = textHeight(detailFontSize, locationMaxLines)
            val locationAndActionsHeight = when (actionsPlacement) {
                NextEventActionsPlacement.None -> locationHeight
                NextEventActionsPlacement.OwnRow -> locationHeight + actionsHeight
                NextEventActionsPlacement.BesideLocation -> max(locationHeight, actionsHeight)
            }
            return textHeight(titleFontSize, titleMaxLines) + textHeight(detailFontSize, timingLines) + locationAndActionsHeight
        }

        private fun chooseInitialActionsPlacement(
            hasLocation: Boolean,
            hasActions: Boolean,
            besideLocationWidth: Dp,
            fitsAvailableHeight: (NextEventCardLayout) -> Boolean,
        ): NextEventCardLayout {
            val placements = when {
                !hasActions -> listOf(1 to NextEventActionsPlacement.None)
                else -> listOf(
                    1 to NextEventActionsPlacement.OwnRow,
                    1 to NextEventActionsPlacement.BesideLocation,
                    0 to NextEventActionsPlacement.OwnRow,
                    1 to NextEventActionsPlacement.None,
                )
            }
            return placements.firstNotNullOfOrNull { (locationLines, placement) ->
                val isLocationReadable = placement != NextEventActionsPlacement.BesideLocation ||
                    besideLocationWidth >= MinLocationWidth
                val layout = NextEventCardLayout(1, locationLines, placement)
                layout.takeIf { (locationLines == 0 || hasLocation && isLocationReadable) && fitsAvailableHeight(it) }
            } ?: NextEventCardLayout(1, 0, NextEventActionsPlacement.None)
        }

        private fun NextEventCardLayout.growTextLines(
            titleLineLimit: Int,
            locationLineLimit: Int,
            fitsAvailableHeight: (NextEventCardLayout) -> Boolean,
        ): NextEventCardLayout {
            var layout = this
            do {
                val previousLayout = layout
                if (layout.titleMaxLines < titleLineLimit) {
                    val tallerTitle = layout.copy(titleMaxLines = layout.titleMaxLines + 1)
                    if (fitsAvailableHeight(tallerTitle)) layout = tallerTitle
                }
                if (layout.locationMaxLines in 1 until locationLineLimit) {
                    val tallerLocation = layout.copy(locationMaxLines = layout.locationMaxLines + 1)
                    if (fitsAvailableHeight(tallerLocation)) layout = tallerLocation
                }
            } while (layout != previousLayout)
            return layout
        }
    }
}
