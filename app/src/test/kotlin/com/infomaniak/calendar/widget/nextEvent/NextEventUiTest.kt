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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextEventUiTest {

    @Test
    fun `an event ending at midnight ends on the day before`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 10, 0), end = LocalDateTime(2026, 11, 4, 0, 0))

        assertEquals(LocalDate(2026, 11, 3), event.lastDay)
    }

    @Test
    fun `a short event crossing midnight keeps its times on a line, even in a narrow widget`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 23, 30), end = LocalDateTime(2026, 11, 2, 0, 30))

        assertEquals(LocalDate(2026, 11, 2), event.lastDay)
        assertFalse(event.lastsADayOrMore)
        assertEquals(NextEventTimingFormat.Times, event.widgetTimingFormat(isNarrow = true))
        assertFalse(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowCompactText))
        assertEquals(NextEventTimingFormat.DatesAndTimes, event.widgetTimingFormat(isNarrow = false))
        assertTrue(event.isWidgetTimingWrapping(isNarrow = false, is24Hour = true, WideCompactText))
    }

    @Test
    fun `times wrap in the narrow regular card, narrower than the compact one, and in 12-hour format when narrow`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 8, 0), end = LocalDateTime(2026, 11, 1, 9, 0))

        assertFalse(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowCompactText))
        assertTrue(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowRegularText))
        assertTrue(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = false, NarrowCompactText))
        assertFalse(event.isWidgetTimingWrapping(isNarrow = false, is24Hour = false, WideRegularText))
    }

    @Test
    fun `an event from midnight to midnight gets its single date when narrow and times when wide`() {
        val event = event(start = LocalDateTime(2026, 11, 19, 0, 0), end = LocalDateTime(2026, 11, 20, 0, 0))

        assertEquals(NextEventTimingFormat.Dates, event.widgetTimingFormat(isNarrow = true))
        assertEquals(event.start.date, event.lastDay)
        assertFalse(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowCompactText))
        assertEquals(NextEventTimingFormat.Times, event.widgetTimingFormat(isNarrow = false))
        assertFalse(event.isWidgetTimingWrapping(isNarrow = false, is24Hour = true, WideCompactText))
    }

    @Test
    fun `an event of 24 hours on the clock gets its dates in a narrow widget when DST makes it 23 hours long`() {
        val zone = TimeZone.of("Europe/Zurich")
        val event = event(start = LocalDateTime(2026, 3, 28, 10, 0), end = LocalDateTime(2026, 3, 29, 10, 0), zone)

        assertFalse(event.lastsADayOrMore)
        assertEquals(NextEventTimingFormat.Dates, event.widgetTimingFormat(isNarrow = true))
        assertTrue(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowCompactText))
    }

    @Test
    fun `an event lasting 24 hours or more gets its dates`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 10, 0), end = LocalDateTime(2026, 11, 2, 10, 0))

        assertTrue(event.lastsADayOrMore)
        assertEquals(NextEventTimingFormat.Dates, event.widgetTimingFormat(isNarrow = true))
        assertTrue(event.isWidgetTimingWrapping(isNarrow = true, is24Hour = true, NarrowCompactText))
    }

    @Test
    fun `an event offers to join its meeting first, then to find its place`() {
        val event = NextEventPreviewData.event(meetUrl = "https://kmeet.infomaniak.com/123", mapsQuery = "Room Léman\nGeneva")

        assertEquals(
            listOf(NextEventAction.JoinMeet("https://kmeet.infomaniak.com/123"), NextEventAction.OpenMap("Room Léman\nGeneva")),
            event.actions,
        )
    }

    @Test
    fun `an event without meeting nor place has no action`() {
        assertEquals(emptyList<NextEventAction>(), NextEventPreviewData.event(meetUrl = null, mapsQuery = " ").actions)
    }

    @Test
    fun `a meeting is only joined through an https link`() {
        val event = NextEventPreviewData.event(meetUrl = null, mapsQuery = null)

        listOf(
            "intent://kmeet#Intent;scheme=https;end",
            "http://kmeet.infomaniak.com/123",
            "javascript:alert(1)//https://kmeet.infomaniak.com",
            "https:kmeet.infomaniak.com/123",
            "https://kmeet.infomaniak.com/a b",
        ).forEach { url -> assertEquals(url, emptyList<NextEventAction>(), event.copy(meetUrl = url).actions) }
        assertEquals(
            listOf(NextEventAction.JoinMeet("HTTPS://kmeet.infomaniak.com/123")),
            event.copy(meetUrl = "HTTPS://kmeet.infomaniak.com/123").actions,
        )
    }

    @Test
    fun `a meeting link is joined without the spaces around it`() {
        val event = NextEventPreviewData.event(meetUrl = " https://kmeet.infomaniak.com/123\r\n", mapsQuery = null)

        assertEquals(listOf(NextEventAction.JoinMeet("https://kmeet.infomaniak.com/123")), event.actions)
    }

    private fun event(start: LocalDateTime, end: LocalDateTime, timeZone: TimeZone = TimeZone.UTC): NextEventUi {
        val duration = end.toInstant(timeZone) - start.toInstant(timeZone)
        return NextEventPreviewData.event().copy(start = start, end = end, duration = duration)
    }

    private companion object {
        // The card's text width in the widget's sizes, from NextEventCard's measures.
        val NarrowRegularText = 66.dp
        val NarrowCompactText = 78.dp
        val WideRegularText = 136.dp
        val WideCompactText = 148.dp
    }
}
