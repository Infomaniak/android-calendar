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
package com.infomaniak.calendar.components.days.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MinuteSpanTest {

    @Test
    fun `a long press starts the span on the nearest step`() {
        assertEquals(MinuteSpan(11 * 60 + 45, 12 * 60 + 45), newEvent(pressedMinute = 11 * 60 + 44f, duration = 60))
        assertEquals(MinuteSpan(11 * 60 + 45, 12 * 60 + 45), newEvent(pressedMinute = 11 * 60 + 52f, duration = 60))
        assertEquals(MinuteSpan(8 * 60 + 30, 9 * 60 + 30), newEvent(pressedMinute = 8 * 60 + 34f, duration = 60, step = 10))
    }

    @Test
    fun `a long press near midnight keeps the span within the day`() {
        assertEquals(MinuteSpan(23 * 60 + 45, 24 * 60), newEvent(pressedMinute = 23 * 60 + 50f, duration = 120))
    }

    @Test
    fun `a span is never shorter than the minimum duration`() {
        assertEquals(MinuteSpan(8 * 60, 8 * 60 + 15), newEvent(pressedMinute = 8 * 60f, duration = 5))
    }

    @Test
    fun `the span keeps its first bounds while the finger stays within them`() {
        assertEquals(MinuteSpan(480, 540), MinuteSpan(480, 540).stretchedTo(fingerMinute = 475f, step = 15))
        assertEquals(MinuteSpan(480, 540), MinuteSpan(480, 540).stretchedTo(fingerMinute = 510f, step = 15))
        assertEquals(MinuteSpan(480, 540), MinuteSpan(480, 540).stretchedTo(fingerMinute = 545f, step = 15))
    }

    @Test
    fun `the end follows the finger below the span, snapped to the steps counted from midnight`() {
        assertEquals(MinuteSpan(480, 645), MinuteSpan(480, 540).stretchedTo(fingerMinute = 643f, step = 15))
        assertEquals(MinuteSpan(480, 660), MinuteSpan(480, 540).stretchedTo(fingerMinute = 658f, step = 10))
    }

    @Test
    fun `the start follows the finger above the span`() {
        assertEquals(MinuteSpan(450, 540), MinuteSpan(480, 540).stretchedTo(fingerMinute = 454f, step = 15))
    }

    @Test
    fun `the span stays within the day`() {
        assertEquals(MinuteSpan(0, 540), MinuteSpan(480, 540).stretchedTo(fingerMinute = -30f, step = 15))
        assertEquals(MinuteSpan(480, 1440), MinuteSpan(480, 540).stretchedTo(fingerMinute = 1500f, step = 15))
    }

    @Test
    fun `the outline follows the finger unsnapped, keeping its first bounds and within the day`() {
        assertEquals(480f..540f, MinuteSpan(480, 540).stretchedRange(fingerMinute = 500f))
        assertEquals(480f..567.5f, MinuteSpan(480, 540).stretchedRange(fingerMinute = 567.5f))
        assertEquals(442.5f..540f, MinuteSpan(480, 540).stretchedRange(fingerMinute = 442.5f))
        assertEquals(0f..540f, MinuteSpan(480, 540).stretchedRange(fingerMinute = -30f))
        assertEquals(480f..1440f, MinuteSpan(480, 540).stretchedRange(fingerMinute = 1500f))
    }

    private fun newEvent(pressedMinute: Float, duration: Int, step: Int = 15): MinuteSpan {
        return newEventSpan(pressedMinute = pressedMinute, duration = duration, minDuration = 15, step = step)
    }
}
