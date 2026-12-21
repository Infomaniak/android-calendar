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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.component.allday.AllDayEventsBand
import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.preview.previewDayEvents
import com.infomaniak.calendar.components.days.state.NewEventState
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.event.hold.EventHoldState
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.event.hold.eventHoldArea
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.utils.HorizontalGridLine
import com.infomaniak.core.common.utils.today
import com.infomaniak.core.ui.compose.basics.onlyHorizontal
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

/**
 * A single day: its header, the all-day events pinned at the top, and the scrollable hour grid
 * carrying the timed events.
 */
@Composable
internal fun DayView(
    date: LocalDate,
    events: DayEvents,
    state: TimelineState,
    weekNumbering: WeekNumbering,
    showWeekNumbers: Boolean,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
    timelineModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    holdState: EventHoldState? = null,
    newEventState: NewEventState? = null,
    headerTrailingContent: @Composable () -> Unit = {},
    onHeaderHeightChanged: (Dp) -> Unit = {},
) {
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }
    val dayPadding = contentPadding + PaddingValues(horizontal = EsdsTheme.spacing.md)

    // Where a held all-day chip unfolds: across the whole day, since its band is too short to show it, but
    // beside the hour gutter, like a held timed event.
    val allDayHoldPadding = dayPadding.onlyHorizontal() + PaddingValues(
        start = TimelineDefaults.HourGutterWidth,
        end = TimelineDefaults.TimelineEndPadding,
    )
    Box(modifier = modifier.eventHoldArea(allDayHoldPadding)) {
        DayTimeline(
            date = date,
            events = events,
            timelineState = state,
            holdState = holdState,
            newEventState = newEventState,
            onEventClick = onEventClick,
            contentPadding = dayPadding + PaddingValues(top = headerHeight + EsdsTheme.spacing.md),
            modifier = timelineModifier.fillMaxSize(),
        )

        Column {
            Column(
                verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = contentPadding.calculateTopPadding())
                    .padding(paddingValues = contentPadding.onlyHorizontal())
                    .onSizeChanged {
                        headerHeight = with(density) { it.height.toDp() }
                        onHeaderHeightChanged(headerHeight)
                    }
                    .then(headerModifier),
            ) {
                DayHeader(
                    date = date,
                    weekNumbering = weekNumbering,
                    showWeekNumbers = showWeekNumbers,
                    trailing = headerTrailingContent,
                    modifier = Modifier.padding(horizontal = EsdsTheme.spacing.md),
                )

                AllDayEventsBand(
                    date = date,
                    events = events.allDay,
                    onEventClick = onEventClick,
                    holdState = holdState,
                    modifier = Modifier.padding(horizontal = EsdsTheme.spacing.md),
                )
            }

            if (events.allDay.isNotEmpty()) {
                HorizontalGridLine()
            }
        }
    }
}

@Preview
@Composable
private fun DayViewPreview() {
    Surface {
        DayView(
            date = Clock.today(),
            events = previewDayEvents,
            state = rememberDayTimelineState({}, scrollState = rememberScrollState(initial = 430)),
            weekNumbering = WeekNumbering.ISO_8601,
            showWeekNumbers = true,
            onEventClick = {},
        )
    }
}
