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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

class NextEventCardLayoutTest {

    @Test
    fun `the actions get their own row when a line is left`() {
        assertEquals(
            NextEventCardLayout(1, 1, NextEventActionsPlacement.OwnRow),
            layout(textHeight = 90.dp, actionsWidth = RegularActions, actionsHeight = RegularButton),
        )
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.OwnRow),
            layout(location = null, textHeight = CompactTodayText),
        )
    }

    @Test
    fun `the actions share the location's line when none is left and it stays wide enough`() {
        assertEquals(
            NextEventCardLayout(1, 2, NextEventActionsPlacement.BesideLocation),
            layout(textHeight = CompactTodayText),
        )
    }

    @Test
    fun `a location too narrow beside the actions makes room for their own row`() {
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.OwnRow),
            layout(textWidth = 78.dp, textHeight = CompactTodayText),
        )
    }

    @Test
    fun `the actions never share the timing's line, left out when there's no room for them`() {
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.None),
            layout(timingLines = 2, textHeight = CompactText),
        )
        assertEquals(NextEventCardLayout(1, 1, NextEventActionsPlacement.None), layout(textHeight = CompactText))
    }

    @Test
    fun `without actions, only the location depends on the room left`() {
        assertEquals(
            NextEventCardLayout(1, 1, NextEventActionsPlacement.None),
            layout(textHeight = CompactText, actionsWidth = 0.dp, actionsHeight = 0.dp),
        )
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.None),
            layout(timingLines = 2, textHeight = CompactText, actionsWidth = 0.dp, actionsHeight = 0.dp),
        )
    }

    @Test
    fun `long texts share the free height, the title in two lines at most`() {
        val layout = layout(
            title = "Quarterly planning with the whole product team",
            location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
            textHeight = TallText,
            actionsWidth = RegularActions,
            actionsHeight = RegularButton,
        )

        assertEquals(NextEventCardLayout(2, 3, NextEventActionsPlacement.OwnRow), layout)
    }

    @Test
    fun `short texts keep the free height in case the launcher lays them out longer, without overflowing`() {
        val layout = layout(textWidth = 86.dp, textHeight = TallText, actionsWidth = 0.dp, actionsHeight = 0.dp)

        assertEquals(NextEventCardLayout(2, 5, NextEventActionsPlacement.None), layout)
        val height = textHeight(TitleFontSize, layout.titleMaxLines) + textHeight(DetailFontSize, 1) +
            textHeight(DetailFontSize, layout.locationMaxLines)
        assertTrue(height <= TallText)
    }

    @Test
    fun `the lines a title is measured to need are the only ones it keeps from the location`() {
        val title = "Office in Illinois"
        fun layout(titleLines: Int) = layout(
            title = title,
            location = "A\nB\nC\nD\nE\nF",
            textWidth = 86.dp,
            textHeight = TallText,
            actionsWidth = 0.dp,
            actionsHeight = 0.dp,
            lineCounter = { text, fontSize, width, isBold ->
                if (text == title) titleLines else FakeLineCounter.lines(text, fontSize, width, isBold)
            },
        )

        assertEquals(NextEventCardLayout(1, 6, NextEventActionsPlacement.None), layout(titleLines = 1))
        assertEquals(NextEventCardLayout(2, 5, NextEventActionsPlacement.None), layout(titleLines = 2))
    }

    @Test
    fun `a wrapping timing keeps its height while the title grows`() {
        val textHeight = 60.dp
        val layout = layout(
            title = "Quarterly planning with the whole product team",
            location = null,
            timingLines = 2,
            textWidth = NarrowRegularText,
            textHeight = textHeight,
            actionsWidth = 0.dp,
            actionsHeight = 0.dp,
        )

        assertEquals(NextEventCardLayout(1, 0, NextEventActionsPlacement.None), layout)
        assertTrue(textHeight(TitleFontSize, layout.titleMaxLines) + textHeight(DetailFontSize, 2) <= textHeight)
    }

    @Test
    fun `the actions take the largest size the card has room for, else the smallest`() {
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.OwnRow, NextEventActionSize.Compact),
            layout(location = null, textHeight = CompactTodayText, actionSizes = AllActionSizes),
        )
        assertEquals(
            NextEventCardLayout(1, 1, NextEventActionsPlacement.None, NextEventActionSize.Small),
            layout(textHeight = CompactText, actionSizes = AllActionSizes),
        )
    }

    @Test
    fun `an action opening the location takes its lines, unless the actions still don't fit`() {
        fun layout(textHeight: Dp, isLocationInActions: Boolean) = layout(
            textWidth = NarrowRegularText,
            textHeight = textHeight,
            actionSizes = mapOf(NextEventActionSize.Regular to DpSize(RegularActions, RegularButton)),
            isLocationInActions = isLocationInActions,
        )

        assertEquals(
            NextEventCardLayout(2, 0, NextEventActionsPlacement.OwnRow),
            layout(textHeight = TallText, isLocationInActions = true),
        )
        assertEquals(
            NextEventCardLayout(2, 3, NextEventActionsPlacement.OwnRow),
            layout(textHeight = TallText, isLocationInActions = false),
        )
        assertEquals(
            NextEventCardLayout(1, 1, NextEventActionsPlacement.None),
            layout(textHeight = CompactText, isLocationInActions = true),
        )
    }

    private fun layout(
        title: String = "Lunch",
        location: String? = "Home",
        timingLines: Int = 1,
        textWidth: Dp = WideCompactText,
        textHeight: Dp,
        actionsWidth: Dp = CompactActions,
        actionsHeight: Dp = CompactButton,
        actionSizes: Map<NextEventActionSize, DpSize> = when {
            actionsWidth <= 0.dp -> emptyMap()
            else -> mapOf(NextEventActionSize.Regular to DpSize(actionsWidth, actionsHeight))
        },
        lineCounter: NextEventLineCounter = FakeLineCounter,
        isLocationInActions: Boolean = false,
    ) = NextEventCardLayout.of(
        title = title,
        location = location,
        timingLines = timingLines,
        textWidth = textWidth,
        textHeight = textHeight,
        titleFontSize = TitleFontSize,
        detailFontSize = DetailFontSize,
        actionSizes = actionSizes,
        lineCounter = lineCounter,
        isLocationInActions = isLocationInActions,
    )

    private companion object {
        // Each line break starts a line, and each character takes 0.6 em, 0.66 em in bold, like most of Roboto's.
        val FakeLineCounter = NextEventLineCounter { text, fontSize, width, isBold ->
            val charWidth = fontSize * if (isBold) 0.66f else 0.6f
            text.lines().sumOf { line -> ceil(line.length * charWidth.value / width.value).toInt().coerceAtLeast(1) }
        }

        val TitleFontSize = 14.dp
        val DetailFontSize = 12.dp
        // The texts' width in the widget's narrowest regular and widest compact sizes, from NextEventCard's measures.
        val NarrowRegularText = 66.dp
        val WideCompactText = 148.dp
        // The texts' height in the smallest compact widget, under a day and today, and in a taller regular one.
        val CompactText = 52.dp
        val CompactTodayText = 67.dp
        val TallText = 134.dp
        // A button's size and both actions' width, small, compact and regular, from NextEventCard's measures.
        val CompactButton = 20.dp
        val RegularButton = 36.dp
        val CompactActions = 56.dp
        val RegularActions = 88.dp
        val AllActionSizes = mapOf(
            NextEventActionSize.Regular to DpSize(RegularActions, RegularButton),
            NextEventActionSize.Compact to DpSize(80.dp, 32.dp),
            NextEventActionSize.Small to DpSize(CompactActions, CompactButton),
        )
    }
}
