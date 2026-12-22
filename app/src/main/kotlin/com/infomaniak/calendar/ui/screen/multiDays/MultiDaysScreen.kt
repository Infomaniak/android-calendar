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
package com.infomaniak.calendar.ui.screen.multiDays

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.calendar.component.ExpandableCalendar
import com.infomaniak.calendar.components.calendar.component.ExpandableCalendarDefaults
import com.infomaniak.calendar.components.calendar.component.collapseCalendarOnScroll
import com.infomaniak.calendar.components.calendar.component.rememberCalendarExpansionState
import com.infomaniak.calendar.components.days.MultiDayPager
import com.infomaniak.calendar.components.days.model.TimeSlot
import com.infomaniak.calendar.components.event.EventQuickAction
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.state.rememberVisibleDayState
import com.infomaniak.calendar.components.foundation.utils.NAVIGABLE_DATES
import com.infomaniak.calendar.ui.component.OverlaidTopBarScaffold
import com.infomaniak.calendar.ui.component.topAppBar.CalendarTopAppBar
import com.infomaniak.calendar.ui.model.occurrenceId
import com.infomaniak.calendar.ui.modifier.backgroundBlur
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.calendar.ui.screen.eventQuickActions.EventQuickActionViewModel
import com.infomaniak.calendar.ui.screen.eventQuickActions.EventQuickActionsHost
import com.infomaniak.calendar.ui.state.LocalVisibleDayState
import com.infomaniak.calendar.ui.state.LocalWeekNumbering
import com.infomaniak.calendar.ui.state.timeline.TimelineScreenState
import com.infomaniak.calendar.ui.state.timeline.previewTimelineScreenState
import com.infomaniak.calendar.ui.state.timeline.rememberTimelineScreenState
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus

private const val DAYS_PER_WEEK = 7

/**
 * A week when [dayCount] is a full week, swiped a week at a time, else [dayCount] days starting on the
 * visible date, swiped a day at a time.
 */
@Composable
fun MultiDaysScreen(
    dayCount: Int,
    goToEventCreation: (EventCreationMode) -> Unit,
    goToEventDetail: (occurrenceId: OccurrenceId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MultiDaysViewModel = viewModel(),
    quickActionsViewModel: EventQuickActionViewModel = viewModel(),
) {
    val state = rememberTimelineScreenState(viewModel.timeline) ?: return

    @SuppressLint("ComposeViewModelForwarding")
    EventQuickActionsHost(
        viewModel = quickActionsViewModel,
        goToEventDuplication = { goToEventCreation(EventCreationMode.Duplicate(it, state.visibleDayState.visibleDate)) },
    )

    MultiDaysScreen(
        dayCount = dayCount,
        goToEventDetail = goToEventDetail,
        goToTimeRangeCreation = { goToEventCreation(EventCreationMode.TimeRange(it.start, it.end)) },
        onEventQuickAction = quickActionsViewModel::onEventQuickAction,
        state = state,
        modifier = modifier,
    )
}

@Composable
private fun MultiDaysScreen(
    dayCount: Int,
    goToEventDetail: (occurrenceId: OccurrenceId) -> Unit,
    goToTimeRangeCreation: (TimeSlot) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
    state: TimelineScreenState,
    modifier: Modifier = Modifier,
) {
    val calendarExpansionState = rememberCalendarExpansionState()
    val hazeState = rememberHazeState()
    val weekNumbering = LocalWeekNumbering.current
    val isWeek = dayCount == DAYS_PER_WEEK

    OverlaidTopBarScaffold(
        topBar = {
            CalendarTopAppBar(
                isLoadingEvents = state.isLoadingEvents,
                onToggleCalendar = calendarExpansionState::toggle,
                calendarExpansionProgress = { calendarExpansionState.progress },
                hazeState = hazeState,
                calendar = {
                    ExpandableCalendar(
                        visibleDayState = state.visibleDayState,
                        expansionState = calendarExpansionState,
                        weekNumbering = weekNumbering,
                        eventsDots = state.eventDots,
                        visibleDates = {
                            val visibleDate = state.visibleDayState.visibleDate
                            // A week always shows from its first day, whichever of its days is selected.
                            if (isWeek) {
                                weekNumbering.weekOf(visibleDate).let { it.firstDay..it.lastDay }
                            } else {
                                visibleDate..visibleDate.plus(dayCount - 1, DateTimeUnit.DAY)
                            }
                        },
                        collapsedContent = ExpandableCalendarDefaults.None,
                    )
                },
            )
        },
        modifier = modifier,
    ) { contentPadding ->
        // A week is swiped as a whole, so its pages have to start on the first day of a week.
        val dateRange = remember(isWeek, weekNumbering) {
            if (isWeek) weekNumbering.weekOf(NAVIGABLE_DATES.start).firstDay..NAVIGABLE_DATES.endInclusive else NAVIGABLE_DATES
        }
        MultiDayPager(
            dateRange = dateRange,
            visibleDayCount = dayCount,
            daysPerPage = if (isWeek) DAYS_PER_WEEK else 1,
            selectedDate = { state.visibleDayState.visibleDate },
            eventsOf = state.eventsOf,
            state = state.timelineState,
            weekNumbering = weekNumbering,
            showWeekNumbers = state.showWeekNumbers(),
            onVisibleDateChanged = { state.visibleDayState.updateVisibleDate(it) },
            onEventClick = { goToEventDetail(it.occurrenceId) },
            onEventQuickAction = onEventQuickAction,
            headerModifier = Modifier.backgroundBlur(TopAppBarDefaults.topAppBarColors().containerColor, hazeState),
            timelineModifier = Modifier.hazeSource(hazeState),
            contentPadding = contentPadding + PaddingValues(bottom = Dimens.FloatingToolbarClearance),
            // A week's columns are too narrow for an ellipsis: it would take the room of the few letters that fit.
            eventTextOverflow = TextOverflow.Clip,
            //TODO[eventDragAndDrop]: Move the whole event by the shift it was dragged by
            onEventMoved = { event, move -> Log.d("EventDragAndDrop", "${event.title} moved: $move") },
            newEventDuration = state.newEventDuration(),
            onTimeSlotDrawn = goToTimeRangeCreation,
            // Placed here rather than on each page: the hour grid's vertical scroll reaches it through
            // the pager, which only consumes the horizontal axis.
            modifier = Modifier
                .fillMaxSize()
                .collapseCalendarOnScroll(calendarExpansionState),
        )
    }
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        val visibleDayState = rememberVisibleDayState()
        CompositionLocalProvider(LocalVisibleDayState provides visibleDayState) {
            MultiDaysScreen(
                dayCount = 3,
                goToEventDetail = {},
                goToTimeRangeCreation = {},
                onEventQuickAction = { _, _ -> },
                state = previewTimelineScreenState(visibleDayState),
            )
        }
    }
}
