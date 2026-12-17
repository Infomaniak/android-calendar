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
    fun `the end stays put until the finger nears the next step`() {
        assertEquals(MinuteSpan(480, 645), resize(initialEdge = 645, edgeMinute = 646f, step = 10))
        assertEquals(MinuteSpan(480, 650), resize(initialEdge = 645, edgeMinute = 648f, step = 10))
    }

    @Test
    fun `the end snaps to the steps counted from midnight`() {
        assertEquals(MinuteSpan(480, 645), resize(initialEdge = 540, edgeMinute = 643f, step = 15))
        assertEquals(MinuteSpan(480, 660), resize(initialEdge = 540, edgeMinute = 658f, step = 10))
    }

    @Test
    fun `the end can't come closer to the start than the minimum duration`() {
        assertEquals(MinuteSpan(480, 495), resize(initialEdge = 540, edgeMinute = 482f, step = 10))
    }

    @Test
    fun `the end can't go past midnight`() {
        assertEquals(MinuteSpan(480, 1440), resize(initialEdge = 540, edgeMinute = 1500f, step = 10))
    }

    @Test
    fun `dragged above the start, the span grows upward and ends on the start`() {
        assertEquals(MinuteSpan(440, 480), resize(initialEdge = 540, edgeMinute = 442f, step = 10))
        assertEquals(MinuteSpan(465, 480), resize(initialEdge = 540, edgeMinute = 476f, step = 10))
        assertEquals(MinuteSpan(0, 480), resize(initialEdge = 540, edgeMinute = -30f, step = 10))
    }

    @Test
    fun `a span starting at midnight can't grow upward`() {
        assertEquals(MinuteSpan(0, 15), resizedSpan(anchor = 0, initialEdge = 60, edgeMinute = -20f, minDuration = 15, step = 10))
    }

    @Test
    fun `the outline follows the finger, at least the minimum duration long and within the day`() {
        assertEquals(480f..527.5f, resizedRange(anchor = 480, edgeMinute = 527.5f, minDuration = 15))
        assertEquals(480f..495f, resizedRange(anchor = 480, edgeMinute = 483f, minDuration = 15))
        assertEquals(480f..1440f, resizedRange(anchor = 480, edgeMinute = 1500f, minDuration = 15))
    }

    @Test
    fun `dragged above the start, the outline grows upward and ends on the start`() {
        assertEquals(442.5f..480f, resizedRange(anchor = 480, edgeMinute = 442.5f, minDuration = 15))
        assertEquals(465f..480f, resizedRange(anchor = 480, edgeMinute = 476f, minDuration = 15))
        assertEquals(0f..480f, resizedRange(anchor = 480, edgeMinute = -30f, minDuration = 15))
    }

    private fun newEvent(pressedMinute: Float, duration: Int, step: Int = 15): MinuteSpan {
        return newEventSpan(pressedMinute = pressedMinute, duration = duration, minDuration = 15, step = step)
    }

    private fun resize(initialEdge: Int, edgeMinute: Float, step: Int): MinuteSpan {
        return resizedSpan(anchor = 480, initialEdge = initialEdge, edgeMinute = edgeMinute, minDuration = 15, step = step)
    }
}
