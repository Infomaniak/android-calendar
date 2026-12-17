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
package com.infomaniak.calendar.widget.date

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.widget.textHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateWidgetTextSizesTest {

    @Test
    fun `the texts fit whatever the widget size and font scale`() {
        for (width in WidgetSizes) for (height in WidgetSizes) for (headerFontSize in HeaderFontSizes) for (headerWidth in HeaderWidths) {
            val case = "$width × $height, header $headerFontSize × $headerWidth"
            val sizes = sizes(width, height, headerFontSize, headerWidth)
            val innerWidth = width - Padding * 2
            val innerHeight = height - Padding * 2
            val headerHeight = textHeight(sizes.headerFontSize, lines = 1)

            assertTrue(case, sizes.headerFontSize >= 0.dp && sizes.dayFontSize >= 0.dp)
            assertAtMost(case, sizes.headerFontSize, headerFontSize)
            assertAtMost(case, headerHeight, innerHeight * DateWidgetHeaderMaxHeightFraction)
            assertAtMost(case, headerHeight + textHeight(sizes.dayFontSize, lines = 1), innerHeight)
            assertAtMost(case, sizes.headerFontSize * headerWidth + sizes.headerGap, innerWidth)
            assertAtMost(case, sizes.dayFontSize * DayWidth, innerWidth)
            assertAtMost(case, sizes.dayFontSize, DateWidgetDayMaxFontSize)
        }
    }

    @Test
    fun `with room to spare, the header keeps its size and the day number fills the height left`() {
        val sizes = sizes(width = 200.dp, height = 200.dp, headerFontSize = 32.dp, headerWidth = 3f)
        val innerSize = 200.dp - Padding * 2

        assertDp(32.dp, sizes.headerFontSize)
        assertDp(innerSize, textHeight(sizes.headerFontSize, lines = 1) + textHeight(sizes.dayFontSize, lines = 1))
        assertTrue(sizes.dayFontSize * DayWidth < innerSize)
    }

    @Test
    fun `a large font scale shrinks the header to its share of the height`() {
        val sizes = sizes(width = 110.dp, height = 110.dp, headerFontSize = 64.dp, headerWidth = 3f)
        val innerHeight = 110.dp - Padding * 2

        assertTrue(sizes.headerFontSize < 64.dp)
        assertDp(innerHeight * DateWidgetHeaderMaxHeightFraction, textHeight(sizes.headerFontSize, lines = 1))
        assertDp(innerHeight, textHeight(sizes.headerFontSize, lines = 1) + textHeight(sizes.dayFontSize, lines = 1))
    }

    @Test
    fun `a narrow widget fits the day number to its width, leaving height free`() {
        val sizes = sizes(width = 70.dp, height = 150.dp, headerFontSize = 32.dp, headerWidth = 4f)
        val innerWidth = 70.dp - Padding * 2
        val innerHeight = 150.dp - Padding * 2

        assertTrue(sizes.dayFontSize * DayWidth >= innerWidth - WidthSlack)
        assertTrue(textHeight(sizes.headerFontSize, lines = 1) + textHeight(sizes.dayFontSize, lines = 1) < innerHeight - 1.dp)
    }

    @Test
    fun `the day number stops growing in a big widget`() {
        val sizes = sizes(width = 300.dp, height = 300.dp, headerFontSize = 32.dp, headerWidth = 3f)

        assertDp(DateWidgetDayMaxFontSize, sizes.dayFontSize)
    }

    @Test
    fun `a widget smaller than its padding gets no negative size`() {
        val sizes = sizes(width = 10.dp, height = 10.dp, headerFontSize = 32.dp, headerWidth = 3f)

        assertDp(0.dp, sizes.headerFontSize)
        assertDp(0.dp, sizes.dayFontSize)
    }

    private fun sizes(width: Dp, height: Dp, headerFontSize: Dp, headerWidth: Float) = dateWidgetTextSizes(
        width = width,
        height = height,
        padding = Padding,
        headerFontSize = headerFontSize,
        headerWidthPerFontSize = headerWidth,
        dayWidthPerFontSize = DayWidth,
    )

    private fun assertAtMost(case: String, actual: Dp, limit: Dp) {
        assertTrue("$case: $actual > $limit", actual.value <= limit.value + Tolerance)
    }

    private fun assertDp(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, Tolerance)

    private companion object {
        val Padding = 12.dp
        // The day number "21" is about 1.1 em wide, the weekday and month 2.5 to 4 em together.
        const val DayWidth = 1.1f
        val HeaderWidths = listOf(2.5f, 4f)
        // headline/large-emphasized's 32 sp at the font scales 1, 1.4 and 2, and a smaller preferred size.
        val HeaderFontSizes = listOf(18.dp, 32.dp, 44.8.dp, 64.dp)
        val WidgetSizes = listOf(40.dp, 70.dp, 110.dp, 150.dp, 250.dp, 400.dp)
        // The margin dateWidgetTextSizes may keep beside the texts.
        val WidthSlack = 4.dp
        const val Tolerance = 0.01f
    }
}
