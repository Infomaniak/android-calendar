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
package com.infomaniak.calendar.wear

import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.wear.WearDay
import com.infomaniak.calendar.components.wear.WearEvent
import com.infomaniak.calendar.components.wear.WearEventColors
import com.infomaniak.calendar.components.wear.WearEventStatus
import com.infomaniak.calendar.components.wear.WearParticipationStatus
import com.infomaniak.calendar.components.wear.WearPlanningData
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.calendar.components.wear.WearWeek
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.serialization.encodeToString

/**
 * Translation of the KMP day slices (the same source the phone planning consumes) into the compact
 * wire model pushed to the watch, kept in the standard flavor so fdroid builds carry no wear code.
 *
 * Weeks are resolved with [WeekNumbering.ISO_8601], like the phone planning. Every day of every
 * covered week yields a [WearDay], with an empty event list when the day is free; the watch derives
 * its own empty states. Multi-day events yield one [WearEvent] per covered day, carrying that day's
 * day-clamped display bounds.
 */
fun Map<LocalDate, List<EventDaySlice>>.toWearPlanningData(
    generatedAtEpochMs: Long,
    timeZone: TimeZone,
): WearPlanningData {
    val firstDate = keys.firstOrNull() ?: return WearPlanningData(generatedAtEpochMs = generatedAtEpochMs, weeks = emptyList())
    val lastDate = keys.last() // non-empty: guaranteed by the firstDate check above

    val weeks = buildList {
        for (week in WeekNumbering.ISO_8601.weeksBetween(firstDate, lastDate)) {
            val days = buildList {
                var date = week.firstDay
                while (date <= week.lastDay) {
                    val events = this@toWearPlanningData[date].orEmpty().map { it.toWearEvent(timeZone) }
                    add(WearDay(date = date.toString(), events = events))
                    date = date.plus(DatePeriod(days = 1))
                }
            }
            add(
                WearWeek(
                    firstDay = week.firstDay.toString(),
                    lastDay = week.lastDay.toString(),
                    weekNumber = week.weekNumber,
                    days = days,
                ),
            )
        }
    }

    return WearPlanningData(generatedAtEpochMs = generatedAtEpochMs, weeks = weeks)
}

fun EventDaySlice.toWearEvent(timeZone: TimeZone): WearEvent = WearEvent(
    occurrenceId = WearProtocolJson.json.encodeToString<OccurrenceId>(event.occurrenceId),
    dayOccurrenceId = "${event.occurrenceId.value}@$startDate",
    title = event.title,
    status = event.status.toWearEventStatus(),
    startEpochMs = displayStartInstant(timeZone).toEpochMilliseconds(),
    endEpochMs = displayEndInstant(timeZone).toEpochMilliseconds(),
    isAllDay = isAllDay,
    hasAttendees = event.hasAttendees,
    myStatus = event.myStatus?.toWearParticipationStatus(),
    colors = event.colors.toWearEventColors(),
)

private fun EventStatus?.toWearEventStatus(): String = when (this) {
    EventStatus.TENTATIVE -> WearEventStatus.TENTATIVE
    EventStatus.CANCELLED -> WearEventStatus.CANCELLED
    else -> WearEventStatus.CONFIRMED
}

private fun ParticipationStatus.toWearParticipationStatus(): String = when (this) {
    ParticipationStatus.Accepted -> WearParticipationStatus.ACCEPTED
    ParticipationStatus.Declined -> WearParticipationStatus.DECLINED
    ParticipationStatus.Tentative -> WearParticipationStatus.TENTATIVE
    // A delegated invitation is still unanswered for this attendee: keep the pending semantics
    ParticipationStatus.NeedsAction, ParticipationStatus.Delegated -> WearParticipationStatus.NEEDS_ACTION
}

private fun EventColors.toWearEventColors(): WearEventColors = WearEventColors(
    calendarSourceColor = calendarSourceColor.argb,
    sourceColor = sourceColor,
    containerColor = containerColor,
    onContainerLightColor = onContainerColor.light,
    onContainerDarkColor = onContainerColor.dark,
    containerVariantColor = containerVariantColor,
    onContainerVariantLightColor = onContainerVariantColor.light,
    onContainerVariantDarkColor = onContainerVariantColor.dark,
)
