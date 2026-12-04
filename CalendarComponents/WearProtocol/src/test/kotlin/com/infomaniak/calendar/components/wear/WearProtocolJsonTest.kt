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
package com.infomaniak.calendar.components.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WearProtocolJsonTest {

    private val colors = WearEventColors(
        calendarSourceColor = 0xFF112233.toInt(),
        sourceColor = 0xFF445566.toInt(),
        containerColor = 0xFF778899.toInt(),
        onContainerLightColor = 0xFF000000.toInt(),
        onContainerDarkColor = 0xFFFFFFFF.toInt(),
        containerVariantColor = 0xFFAABBCC.toInt(),
        onContainerVariantLightColor = 0xFF111111.toInt(),
        onContainerVariantDarkColor = 0xFFEEEEEE.toInt(),
    )

    private val planningData = WearPlanningData(
        generatedAtEpochMs = 1_764_000_000_000,
        weeks = listOf(
            WearWeek(
                firstDay = "2026-11-30",
                lastDay = "2026-12-06",
                weekNumber = 49,
                days = listOf(
                    WearDay(
                        date = "2026-12-03",
                        events = listOf(
                            WearEvent(
                                occurrenceId = """{"type":"Master","masterId":{"url":"https://example.com/event-1"}}""",
                                dayOccurrenceId = "https://example.com/event-1@2026-12-03",
                                title = "Stand-up",
                                status = WearEventStatus.CONFIRMED,
                                startEpochMs = 1_764_729_600_000,
                                endEpochMs = 1_764_733_200_000,
                                isAllDay = false,
                                colors = colors,
                            ),
                        ),
                    ),
                    WearDay(date = "2026-12-04", events = emptyList()),
                ),
            ),
        ),
    )

    @Test
    fun `planning data survives a JSON round-trip`() {
        val raw = WearProtocolJson.encodePlanning(planningData)
        val decoded = WearProtocolJson.decodePlanning(raw)

        assertEquals(planningData, decoded)
    }

    @Test
    fun `event detail survives a JSON round-trip`() {
        val detail = WearEventDetail(
            occurrenceId = """{"type":"Master","masterId":{"url":"https://example.com/event-1"}}""",
            title = "Stand-up",
            status = WearEventStatus.CONFIRMED,
            startEpochMs = 1_764_729_600_000,
            endEpochMs = 1_764_733_200_000,
            isAllDay = false,
            sourceColor = colors.sourceColor,
            calendarColor = colors.calendarSourceColor,
            calendarName = "Pro",
            location = "Meeting room 2",
            description = "Daily sync",
            attendees = listOf(
                WearAttendee(email = "me@example.com", displayName = "Me", status = WearParticipationStatus.ACCEPTED, isMe = true),
                WearAttendee(email = "other@example.com", displayName = null, status = WearParticipationStatus.NEEDS_ACTION),
            ),
            isOccupied = true,
        )

        val decoded = WearProtocolJson.decodeDetail(WearProtocolJson.encodeDetail(detail))

        assertEquals(detail, decoded)
    }

    @Test
    fun `decoding tolerates unknown fields for forward compatibility`() {
        val raw = WearProtocolJson.encodePlanning(planningData)
        val withUnknownField = raw.replaceFirst("{", """{"futureField":42,""")

        val decoded = WearProtocolJson.decodePlanning(withUnknownField)

        assertEquals(planningData, decoded)
    }

    @Test
    fun `message paths are stable identifiers`() {
        assertTrue(WearSyncProtocol.DATA_ITEM_PATH.startsWith("/calendar/"))
        assertTrue(WearSyncProtocol.MESSAGE_REQUEST_SYNC.startsWith("/calendar/"))
        assertTrue(WearSyncProtocol.MESSAGE_GET_EVENT_DETAIL.startsWith("/calendar/"))
        assertTrue(WearSyncProtocol.MESSAGE_EVENT_DETAIL.startsWith("/calendar/"))
        assertTrue(WearSyncProtocol.MESSAGE_EVENT_DETAIL_UNAVAILABLE.startsWith("/calendar/"))
    }

    @Test
    fun `planning survives a gzipped byte round-trip`() {
        val data = WearPlanningData(
            generatedAtEpochMs = 1_764_729_600_000,
            weeks = listOf(
                WearWeek(
                    firstDay = "2026-12-01",
                    lastDay = "2026-12-07",
                    weekNumber = 49,
                    days = listOf(WearDay(date = "2026-12-02", events = emptyList())),
                ),
            ),
        )
        val gzipped = WearProtocolJson.gzip(WearProtocolJson.encodePlanning(data).encodeToByteArray())

        assertEquals(data, WearProtocolJson.decodePlanningBytes(gzipped))
    }

    @Test
    fun `planning decodes the plain JSON persisted by older phone builds`() {
        val data = WearPlanningData(generatedAtEpochMs = 42, weeks = emptyList())
        val plain = WearProtocolJson.encodePlanning(data).encodeToByteArray()

        assertEquals(data, WearProtocolJson.decodePlanningBytes(plain))
    }
}
