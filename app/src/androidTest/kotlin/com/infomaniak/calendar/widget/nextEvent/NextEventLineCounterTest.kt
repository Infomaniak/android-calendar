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

import android.content.res.Configuration
import android.os.Build
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NextEventLineCounterTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val counter = measuringLineCounter(context)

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

    @Test
    fun theBoldTextSettingMakesEveryTextBold() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        fun counterWith(fontWeightAdjustment: Int) = measuringLineCounter(
            context.createConfigurationContext(
                Configuration(context.resources.configuration).apply { this.fontWeightAdjustment = fontWeightAdjustment },
            ),
        )
        // Explicitly without the setting, in case the device has it on.
        val regularCounter = counterWith(fontWeightAdjustment = 0)
        val boldTextCounter = counterWith(fontWeightAdjustment = 300)
        val text = "May 19 - May 20, 10:30"
        val widths = (60..140).map { it.dp }

        fun regularLines(width: Dp, isBold: Boolean) = regularCounter.lines(text, 12.dp, width, isBold)

        assertTrue(widths.any { regularLines(it, isBold = false) != regularLines(it, isBold = true) })
        widths.forEach { width ->
            assertEquals(
                "$width",
                regularLines(width, isBold = true),
                boldTextCounter.lines(text, 12.dp, width, isBold = false),
            )
        }
    }
}
