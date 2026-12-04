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
            layout(textWidth = NarrowRegularText, textHeight = 80.dp, actionsWidth = RegularActions, actionsHeight = 24.dp),
        )
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.OwnRow),
            layout(location = null, textHeight = CompactText),
        )
    }

    @Test
    fun `the actions share the location's line when none is left and it stays wide enough`() {
        assertEquals(
            NextEventCardLayout(1, 1, NextEventActionsPlacement.BesideLocation),
            layout(textHeight = CompactText),
        )
    }

    @Test
    fun `a location too narrow beside the actions makes room for their own row`() {
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.OwnRow),
            layout(textWidth = 78.dp, textHeight = CompactText),
        )
    }

    @Test
    fun `the actions never share the timing's line, left out when it fills the card`() {
        assertEquals(
            NextEventCardLayout(1, 0, NextEventActionsPlacement.None),
            layout(timingLines = 2, textHeight = CompactText),
        )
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
    fun `long texts share the free height, ellipsized only beyond it`() {
        val layout = layout(
            title = "Quarterly planning with the whole product team",
            location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
            textWidth = 86.dp,
            textHeight = TallText,
            actionsWidth = RegularActions,
            actionsHeight = 24.dp,
        )

        assertEquals(NextEventCardLayout(3, 2, NextEventActionsPlacement.OwnRow), layout)
    }

    @Test
    fun `short texts keep the free height in case the launcher lays them out longer, without overflowing`() {
        val layout = layout(textWidth = 86.dp, textHeight = TallText, actionsWidth = 0.dp, actionsHeight = 0.dp)

        assertEquals(NextEventCardLayout(4, 3, NextEventActionsPlacement.None), layout)
        val height = textHeight(TitleFontSize, layout.titleMaxLines) + textHeight(DetailFontSize, 1) +
            textHeight(DetailFontSize, layout.locationMaxLines)
        assertTrue(height <= TallText)
    }

    @Test
    fun `explicit line breaks count, and a location needing fewer lines leaves them to the title`() {
        val layout = layout(title = "A\nB\nC\nD\nE", textWidth = 86.dp, textHeight = TallText, actionsWidth = 0.dp, actionsHeight = 0.dp)

        assertEquals(NextEventCardLayout(6, 1, NextEventActionsPlacement.None), layout)
    }

    @Test
    fun `the lines a location is measured to need are the only ones it keeps from the title`() {
        val title = "A\nB\nC\nD\nE\nF"
        val location = "Office in Illinois"
        fun layout(locationLines: Int) = layout(
            title = title,
            location = location,
            textWidth = 86.dp,
            textHeight = 137.dp,
            actionsWidth = 0.dp,
            actionsHeight = 0.dp,
            lineCounter = { text, fontSize, width, isBold ->
                if (text == location) locationLines else FakeLineCounter.lines(text, fontSize, width, isBold)
            },
        )

        assertEquals(NextEventCardLayout(6, 1, NextEventActionsPlacement.None), layout(locationLines = 1))
        assertEquals(NextEventCardLayout(5, 2, NextEventActionsPlacement.None), layout(locationLines = 2))
    }

    @Test
    fun `a wrapping timing keeps its height while the title grows`() {
        val layout = layout(
            title = "Quarterly planning with the whole product team and its partners from every office",
            location = null,
            timingLines = 2,
            textWidth = NarrowRegularText,
            textHeight = TallText,
            actionsWidth = 0.dp,
            actionsHeight = 0.dp,
        )

        assertEquals(NextEventCardLayout(6, 0, NextEventActionsPlacement.None), layout)
        assertTrue(textHeight(TitleFontSize, layout.titleMaxLines) + textHeight(DetailFontSize, 2) <= TallText)
    }

    private fun layout(
        title: String = "Lunch",
        location: String? = "Home",
        timingLines: Int = 1,
        textWidth: Dp = WideCompactText,
        textHeight: Dp,
        actionsWidth: Dp = CompactActions,
        actionsHeight: Dp = 16.dp,
        lineCounter: NextEventLineCounter = FakeLineCounter,
    ) = NextEventCardLayout.of(
        title = title,
        location = location,
        timingLines = timingLines,
        textWidth = textWidth,
        textHeight = textHeight,
        titleFontSize = TitleFontSize,
        detailFontSize = DetailFontSize,
        actionsWidth = actionsWidth,
        actionsHeight = actionsHeight,
        lineCounter = lineCounter,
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
        // The texts' height in the smallest compact widget, under a day, and in a taller regular one.
        val CompactText = 52.dp
        val TallText = 134.dp
        // Both actions' width, compact and regular.
        val CompactActions = 56.dp
        val RegularActions = 72.dp
    }
}
