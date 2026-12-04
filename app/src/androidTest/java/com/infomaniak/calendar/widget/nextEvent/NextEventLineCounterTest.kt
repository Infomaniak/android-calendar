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

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NextEventLineCounterTest {

    private val counter = measuringLineCounter(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun aTimingWiderThanItsTextWraps() {
        // Measured a dp narrower, as the widget measures its timings.
        assertEquals(2, counter.lines("1 mag - 10 mag", 12.dp, 78.dp - 1.dp, isBold = false))
        assertEquals(2, counter.lines("May 19 - May 20", 12.dp, 87.dp - 1.dp, isBold = false))
        assertEquals(2, counter.lines("Toute la journée", 12.dp, 66.dp - 1.dp, isBold = false))
        assertEquals(1, counter.lines("08:00 - 09:00", 12.dp, 148.dp - 1.dp, isBold = false))
    }

    @Test
    fun aTextFittingItsWidthTakesALine() {
        assertEquals(1, counter.lines("Office in Illinois", 12.dp, 86.dp, isBold = false))
        assertEquals(1, counter.lines("All day", 12.dp, 66.dp, isBold = false))
    }

    @Test
    fun lineBreaksAndBoldCount() {
        assertEquals(6, counter.lines("A\nB\nC\nD\nE\nF", 14.dp, 86.dp, isBold = true))
        assertEquals(1, counter.lines("All day", 24.dp, 148.dp, isBold = true))
        assertEquals(2, counter.lines("All day", 24.dp, 66.dp, isBold = true))
    }
}
