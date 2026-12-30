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
package com.infomaniak.calendar.components.days.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.layout.TimedEventsColumn
import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.pinchToZoom
import com.infomaniak.calendar.components.days.preview.previewDayEvents
import com.infomaniak.calendar.components.days.state.NewEventState
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.event.hold.EventHoldState
import com.infomaniak.calendar.components.event.hold.eventHoldArea
import com.infomaniak.calendar.components.foundation.component.CurrentTimeDotRadius
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.state.rememberCurrentDateTime
import com.infomaniak.core.common.utils.today
import com.infomaniak.core.ui.compose.basics.onlyHorizontal
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

/**
 * A single day's hour grid, carrying its timed events, under the hour gutter's labels. On today, the current time
 * line starts in the gutter, the current time written in a pill beside its dot.
 */
@Composable
internal fun DayTimeline(
    date: LocalDate,
    events: DayEvents,
    timelineState: TimelineState,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    holdState: EventHoldState? = null,
    newEventState: NewEventState? = null,
) {
    val currentDateTime by rememberCurrentDateTime()
    val gutterWidth = TimelineDefaults.HourGutterWidth
    val endPadding = TimelineDefaults.TimelineEndPadding
    val currentTimeDotStart = gutterWidth - EsdsTheme.spacing.md
    val isToday = currentDateTime.date == date

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding.onlyHorizontal())
            .verticalTimelineScroll(
                state = timelineState,
                contentPadding = contentPadding,
                enabled = holdState?.isHeld != true && newEventState?.isDrawing != true,
            )
            .pinchToZoom(timelineState), // Pinch to zoom after scroll which adds some more paddings
    ) {
        HourLabels(
            state = timelineState,
            markedSpan = { newEventState?.draftOn(date)?.span },
            currentMinute = { if (isToday) currentDateTime.minuteOfDay else null },
            currentTimeEndPadding = gutterWidth - currentTimeDotStart + CurrentTimeDotRadius + EsdsTheme.spacing.twoXs,
            currentTimeOverhang = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
            modifier = Modifier.width(gutterWidth),
        )

        HourLines(
            state = timelineState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = gutterWidth, end = endPadding),
        )

        newEventState?.let {
            NewEventArea(
                date = date,
                state = it,
                timelineState = timelineState,
                contentPadding = contentPadding,
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = gutterWidth, end = endPadding),
            )
        }

        TimedEventsColumn(
            events = events.timed,
            hourHeight = timelineState.hourHeight,
            onEventClick = onEventClick,
            modifier = Modifier
                .matchParentSize()
                .padding(start = gutterWidth, end = endPadding)
                .eventHoldArea()
                .then(holdState?.let { Modifier.timelineDropTarget(it, date) } ?: Modifier),
            holdState = holdState,
        )

        newEventState?.let { newEvent ->
            NewEventOutline(
                minutes = { newEvent.draftOn(date)?.outline },
                timelineState = timelineState,
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = gutterWidth, end = endPadding),
            )
        }

        if (isToday) {
            CurrentTimeIndicator(
                minuteOfDay = currentDateTime.minuteOfDay,
                state = timelineState,
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = currentTimeDotStart, end = endPadding),
            )
        }
    }
}

@Preview
@Composable
private fun DayTimelinePreview() {
    Surface {
        DayTimeline(
            date = Clock.today(),
            events = previewDayEvents,
            timelineState = rememberDayTimelineState({}, scrollState = rememberScrollState(initial = 430)),
            onEventClick = {},
        )
    }
}

@Preview
@Composable
private fun DayTimelineZoomedOutPreview() {
    Surface {
        DayTimeline(
            date = Clock.today(),
            events = previewDayEvents,
            timelineState = rememberDayTimelineState({}, initialHourHeight = TimelineDefaults.MinHourHeight),
            onEventClick = {},
        )
    }
}
