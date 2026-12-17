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
package com.infomaniak.calendar.notification

import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ZonedWallClock
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.AlarmAction
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.AlarmTrigger
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.EventAlarm
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.TriggerRelation
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.UpcomingAlarm
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.UpcomingAlarmId
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Instant

class AlarmSchedulerTest {

    @Test
    fun `max scheduled alarms constant leaves safety margin below Android system limit`() {
        // Android AlarmManagerService enforces MAX_ALARMS_PER_UID = 500.
        // We ensure our cap leaves a comfortable margin for system safety.
        assertEquals(400, AlarmScheduler.MAX_SCHEDULED_ALARMS)
        assertTrue(AlarmScheduler.MAX_SCHEDULED_ALARMS < 500)
    }

    @Test
    fun `alarms in the past are excluded from scheduling`() {
        val nowMs = 1_000_000L
        val pastAlarm = testAlarm(id = "past", firesAtMs = nowMs - 1000)
        val futureAlarm = testAlarm(id = "future", firesAtMs = nowMs + 1000)

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(pastAlarm, futureAlarm),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        assertEquals(1, plan.toSchedule.size)
        assertEquals("future", plan.toSchedule.single().alarmId)
        assertEquals(setOf("future"), plan.wantedIds())
    }

    @Test
    fun `when upcoming alarms exceed 400, only the first 400 are scheduled`() {
        val nowMs = 1_000_000L
        val totalAlarms = 401
        val alarms = (1..totalAlarms).map { index ->
            testAlarm(id = "alarm-$index", firesAtMs = nowMs + index * 1000)
        }

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = alarms,
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        val wantedIds = plan.wantedIds()
        assertEquals(400, plan.toSchedule.size)
        assertEquals(400, wantedIds.size)
        assertTrue(wantedIds.contains("alarm-1"))
        assertTrue(wantedIds.contains("alarm-400"))
        assertFalse(wantedIds.contains("alarm-401"))
    }

    @Test
    fun `when first alarm fires and is removed, 401st alarm enters the schedule`() {
        val nowMs = 1_000_000L
        val totalAlarms = 401
        val allAlarms = (1..totalAlarms).map { index ->
            testAlarm(id = "alarm-$index", firesAtMs = nowMs + index * 1000)
        }

        // Initial sync: alarms 1..400 scheduled
        val initialPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = allAlarms,
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )
        assertEquals(400, initialPlan.wantedIds().size)
        assertFalse(initialPlan.wantedIds().contains("alarm-401"))

        // Time passes: alarm-1 fired, nowMs advanced past alarm-1
        val advancedNowMs = nowMs + 1500
        val remainingAlarms = allAlarms.subList(1, totalAlarms) // alarms 2..401

        val updatedPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = remainingAlarms,
            previouslyScheduledIds = initialPlan.wantedIds(),
            registeredAlarms = initialPlan.registered(),
            nowMs = advancedNowMs,
        )

        // alarm-1 must be cancelled
        assertEquals(setOf("alarm-1"), updatedPlan.toCancel)
        // alarm-401 is now included, and is the only one to register
        assertEquals(listOf("alarm-401"), updatedPlan.toSchedule.map { it.alarmId })
        assertEquals(400, updatedPlan.wantedIds().size)
    }

    @Test
    fun `diffing properly cancels removed alarms and retains unchanged ones`() {
        val nowMs = 1_000_000L
        val alarm1 = testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000)
        val alarm2 = testAlarm(id = "alarm-2", firesAtMs = nowMs + 2000)
        val alarm3 = testAlarm(id = "alarm-3", firesAtMs = nowMs + 3000)
        val initialPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(alarm1, alarm2),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(alarm2, alarm3),
            previouslyScheduledIds = initialPlan.wantedIds(),
            registeredAlarms = initialPlan.registered(),
            nowMs = nowMs,
        )

        assertEquals(setOf("alarm-1"), plan.toCancel)
        assertEquals(listOf("alarm-2"), plan.unchanged.map { it.alarmId })
        assertEquals(listOf("alarm-3"), plan.toSchedule.map { it.alarmId })
    }

    @Test
    fun `alarms persisted by an earlier process are all registered again`() {
        val nowMs = 1_000_000L
        val alarm1 = testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000)
        val alarm2 = testAlarm(id = "alarm-2", firesAtMs = nowMs + 2000)

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(alarm1, alarm2),
            previouslyScheduledIds = setOf("alarm-1", "alarm-2"),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        assertTrue(plan.toCancel.isEmpty())
        assertTrue(plan.unchanged.isEmpty())
        assertEquals(listOf("alarm-1", "alarm-2"), plan.toSchedule.map { it.alarmId })
    }

    @Test
    fun `an alarm whose notification content changed is registered again`() {
        val nowMs = 1_000_000L
        val initialPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000, title = "Before")),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000, title = "After")),
            previouslyScheduledIds = initialPlan.wantedIds(),
            registeredAlarms = initialPlan.registered(),
            nowMs = nowMs,
        )

        assertTrue(plan.toCancel.isEmpty())
        assertTrue(plan.unchanged.isEmpty())
        assertEquals("After", plan.toSchedule.single().title)
    }

    @Test
    fun `an alarm is registered again once its event gets a meet room`() {
        val nowMs = 1_000_000L
        val initialPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000)),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000, hasMeetRoom = true)),
            previouslyScheduledIds = initialPlan.wantedIds(),
            registeredAlarms = initialPlan.registered(),
            nowMs = nowMs,
        )

        assertTrue(plan.unchanged.isEmpty())
        assertTrue(plan.toSchedule.single().hasMeetRoom)
    }

    @Test
    fun `only a place gets searched in maps, by its address when it has one`() {
        val nowMs = 1_000_000L
        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(
                testAlarm(id = "address", firesAtMs = nowMs + 1000, location = "Office\nRue Eugène-Marziano 25", hasPlace = true),
                testAlarm(id = "name", firesAtMs = nowMs + 2000, location = "Office", hasPlace = true),
                testAlarm(id = "room", firesAtMs = nowMs + 3000, location = "Meeting room", hasPlace = false),
            ),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        assertEquals(listOf("Rue Eugène-Marziano 25", "Office", null), plan.toSchedule.map { it.mapsQuery })
    }

    @Test
    fun `every alarm is registered again once exact alarm access is granted`() {
        val nowMs = 1_000_000L
        val alarms = listOf(
            testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000),
            testAlarm(id = "alarm-2", firesAtMs = nowMs + 2000),
        )
        val inexactPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = alarms,
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
            isExact = false,
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = alarms,
            previouslyScheduledIds = inexactPlan.wantedIds(),
            registeredAlarms = inexactPlan.registered(),
            nowMs = nowMs,
            isExact = true,
        )

        assertTrue(plan.toCancel.isEmpty())
        assertTrue(plan.unchanged.isEmpty())
        assertEquals(listOf("alarm-1", "alarm-2"), plan.toSchedule.map { it.alarmId })
        assertTrue(plan.toSchedule.all { it.isExact })
    }

    @Test
    fun `an alarm registered by this process is cancelled once unwanted, even without its persisted id`() {
        val nowMs = 1_000_000L
        val initialPlan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(testAlarm(id = "alarm-1", firesAtMs = nowMs + 1000)),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = nowMs,
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = emptyList(),
            previouslyScheduledIds = emptySet(), // As cleared by BootReceiver
            registeredAlarms = initialPlan.registered(),
            nowMs = nowMs,
        )

        assertEquals(setOf("alarm-1"), plan.toCancel)
    }

    private fun AlarmScheduler.AlarmSyncPlan.wantedIds(): Set<String> {
        return (unchanged + toSchedule).mapTo(mutableSetOf()) { it.alarmId }
    }

    /** What [AlarmScheduler] holds as registered once this plan is applied without any failure. */
    private fun AlarmScheduler.AlarmSyncPlan.registered(): Map<String, AlarmScheduler.AlarmRegistration> {
        return (unchanged + toSchedule).associateBy { it.alarmId }
    }

    @Test
    fun `all-day alarms keep the event's days whatever the time zone`() {
        val alarm = testAlarm(
            id = "all-day",
            firesAtMs = 2_000_000L,
            bounds = EventBounds.AllDay(start = LocalDate(2026, 11, 19), endInclusive = LocalDate(2026, 11, 20)),
        )

        val plan = AlarmScheduler.computeAlarmSyncPlan(
            upcomingAlarms = listOf(alarm),
            previouslyScheduledIds = emptySet(),
            registeredAlarms = emptyMap(),
            nowMs = 1_000_000L,
            timeZone = TimeZone.of("America/Los_Angeles"),
        )

        assertEquals(LocalDate(2026, 11, 19)..LocalDate(2026, 11, 20), plan.toSchedule.single().allDayDates)
    }

    private fun testAlarm(
        id: String,
        firesAtMs: Long,
        title: String = "Test Event $id",
        hasMeetRoom: Boolean = false,
        location: String? = null,
        hasPlace: Boolean = false,
        bounds: EventBounds = EventBounds.Zoned(
            start = ZonedWallClock(LocalDateTime(2026, 9, 18, 10, 0), TimeZone.UTC),
            end = ZonedWallClock(LocalDateTime(2026, 9, 18, 11, 0), TimeZone.UTC),
        ),
    ): UpcomingAlarm {
        val event = EventSummary(
            occurrenceId = OccurrenceId.Master(EventId("event://$id")),
            calendarId = CalendarId("calendar://main"),
            title = title,
            location = location,
            status = null,
            colors = EventColors.from(eventSourceColor = 0, calendarSourceColor = 0),
            timing = EventTiming(bounds = bounds),
            hasAttendees = false,
            hasMeetRoom = hasMeetRoom,
            hasPlace = hasPlace,
            isBookable = false,
            isRecurring = false,
            myStatus = null,
            canEdit = true,
        )
        return UpcomingAlarm(
            id = createUpcomingAlarmId(id),
            firesAt = Instant.fromEpochMilliseconds(firesAtMs),
            alarm = EventAlarm(AlarmAction.Display, AlarmTrigger.Relative(Duration.ZERO, TriggerRelation.Start)),
            event = event,
        )
    }

    private fun createUpcomingAlarmId(value: String): UpcomingAlarmId {
        val constructor = UpcomingAlarmId::class.java.getDeclaredConstructor(String::class.java)
        constructor.isAccessible = true
        return constructor.newInstance(value)
    }
}
