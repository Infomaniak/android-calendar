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
package com.infomaniak.calendar.components.days

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.component.DayView
import com.infomaniak.calendar.components.days.component.rememberDayHoldState
import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.model.DayPages
import com.infomaniak.calendar.components.days.model.EventMove
import com.infomaniak.calendar.components.days.model.TimeSlot
import com.infomaniak.calendar.components.days.preview.previewDayEvents
import com.infomaniak.calendar.components.days.state.CenterOnRequestedTime
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.days.state.rememberNewEventState
import com.infomaniak.calendar.components.event.EventQuickAction
import com.infomaniak.calendar.components.event.hold.HeldEventOverlay
import com.infomaniak.calendar.components.event.hold.releaseHoldOnSecondPointer
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.utils.FollowSelectedPage
import com.infomaniak.core.common.utils.today
import kotlin.time.Clock
import kotlin.time.Duration
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * One day per page, swiped a day at a time.
 *
 * @param onEventMoved Called when an event held up by a long press, timed or all-day, is dragged and
 * dropped: on an hour grid, an [EventMove.Timed] starting on the day under the finger at the
 * [TimelineDefaults.EventTimeStep] nearest to the card's top; on the all-day events, an [EventMove.AllDay] starting on the day under the
 * finger. Whichever of its days is grabbed, the dragged card is the event's first day, its start under the finger.
 * @param newEventDuration How long the event drawn by a long press on an empty spot of the hour grid, starting on the
 * [TimelineDefaults.EventTimeStep] nearest to the press, first lasts. Null to leave the grid alone, e.g. while it is unknown.
 * @param onTimeSlotDrawn Called when that long press lifts after dragging the event's edge up or down, or on a simple
 * press, with a slot starting on the same step and lasting [newEventDuration].
 */
@Composable
fun DayPager(
    dateRange: ClosedRange<LocalDate>,
    selectedDate: () -> LocalDate,
    eventsOf: (LocalDate) -> DayEvents,
    state: TimelineState,
    weekNumbering: WeekNumbering,
    showWeekNumbers: Boolean,
    onVisibleDateChanged: (LocalDate) -> Unit,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
    timelineModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    headerTrailingContent: @Composable () -> Unit = {},
    onEventMoved: ((EventSummaryUi.Normal, EventMove) -> Unit)? = null,
    newEventDuration: Duration? = null,
    onTimeSlotDrawn: (TimeSlot) -> Unit = {},
) {
    val pages = remember(dateRange) { DayPages(dateRange, daysPerPage = 1) }
    val pagerState = rememberPagerState(initialPage = pages.pageOf(selectedDate())) { pages.count }

    FollowSelectedPage(
        pagerState = pagerState,
        selectedPage = { pages.pageOf(selectedDate()) },
        onPageChanged = { onVisibleDateChanged(pages.firstDateOf(it)) },
    )

    CenterOnRequestedTime(state, pagerState, pageOf = pages::pageOf)

    val holdState = rememberDayHoldState(onEventMoved, onEventQuickAction)
    val newEventState = rememberNewEventState(newEventDuration, onTimeSlotDrawn)

    // Each page's header height, by page, so the held event of the shown one is kept under its header.
    val headerHeights = remember { mutableStateMapOf<Int, Dp>() }

    // The held event is drawn over the pager, so neither the page edge nor the header hides it.
    Box(modifier = modifier.releaseHoldOnSecondPointer(holdState), propagateMinConstraints = true) {
        HorizontalPager(state = pagerState, userScrollEnabled = !holdState.isHeld && newEventState?.isDrawing != true) { page ->
            val date = pages.firstDateOf(page)

            DayView(
                date = date,
                events = eventsOf(date),
                state = state,
                holdState = holdState,
                newEventState = newEventState,
                weekNumbering = weekNumbering,
                showWeekNumbers = showWeekNumbers,
                onEventClick = onEventClick,
                headerModifier = headerModifier,
                timelineModifier = timelineModifier,
                contentPadding = contentPadding,
                headerTrailingContent = headerTrailingContent,
                onHeaderHeightChanged = { headerHeights[page] = it },
            )

            DisposableEffect(page) { onDispose { headerHeights.remove(page) } }
        }

        HeldEventOverlay(
            state = holdState,
            modifier = Modifier.matchParentSize(),
            contentPadding = contentPadding + PaddingValues(top = headerHeights[pagerState.currentPage] ?: 0.dp),
        )
    }
}

@Preview
@Composable
private fun DayPagerPreview() {
    val today = Clock.today()

    Surface {
        DayPager(
            dateRange = today.minus(1, DateTimeUnit.DAY)..today.plus(1, DateTimeUnit.DAY),
            selectedDate = { today },
            eventsOf = { previewDayEvents },
            state = rememberDayTimelineState({}),
            weekNumbering = WeekNumbering.ISO_8601,
            showWeekNumbers = true,
            onVisibleDateChanged = {},
            onEventClick = {},
            onEventQuickAction = { _, _ -> },
        )
    }
}
