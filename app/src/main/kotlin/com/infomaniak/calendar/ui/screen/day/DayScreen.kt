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
package com.infomaniak.calendar.ui.screen.day

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.calendar.component.ExpandableCalendar
import com.infomaniak.calendar.components.calendar.component.collapseCalendarOnScroll
import com.infomaniak.calendar.components.calendar.component.rememberCalendarExpansionState
import com.infomaniak.calendar.components.days.DayPager
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.event.EventQuickAction
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.state.VisibleDayState
import com.infomaniak.calendar.components.foundation.state.rememberVisibleDayState
import com.infomaniak.calendar.components.foundation.utils.NAVIGABLE_DATES
import com.infomaniak.calendar.ui.component.OverlaidTopBarScaffold
import com.infomaniak.calendar.ui.component.topAppBar.CalendarTopAppBar
import com.infomaniak.calendar.ui.effects.ApplyJumpRequests
import com.infomaniak.calendar.ui.model.TimelineUiState
import com.infomaniak.calendar.ui.model.occurrenceId
import com.infomaniak.calendar.ui.modifier.backgroundBlur
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.calendar.ui.screen.eventQuickActions.EventQuickActionViewModel
import com.infomaniak.calendar.ui.screen.eventQuickActions.EventQuickActionsHost
import com.infomaniak.calendar.ui.state.LocalVisibleDayState
import com.infomaniak.calendar.ui.state.LocalWeekNumbering
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.datetime.LocalDate

@Composable
fun DayScreen(
    goToEventCreation: (EventCreationMode) -> Unit,
    goToEventDetail: (occurrenceId: OccurrenceId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DayViewModel = viewModel(),
    quickActionsViewModel: EventQuickActionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoadingEvents by viewModel.isLoadingEvents.collectAsStateWithLifecycle(initialValue = false)
    val eventDots by viewModel.eventDots.collectAsStateWithLifecycle()
    val showWeekNumbers by viewModel.showWeekNumbers.collectAsStateWithLifecycle()

    val visibleDayState = LocalVisibleDayState.current ?: return
    // The timeline scrolls to its opening hour as soon as it is measured, and counts that scroll in
    // hour heights: it is built once the stored height is known, or it would open hours off.
    val storedHourHeight by viewModel.hourHeight.collectAsStateWithLifecycle()
    val timelineState = rememberDayTimelineState(
        initialHourHeight = storedHourHeight ?: return,
        onHourHeightSaveRequest = viewModel::saveHourHeight,
    )

    ApplyJumpRequests(visibleDayState)

    @SuppressLint("ComposeViewModelForwarding")
    EventQuickActionsHost(
        viewModel = quickActionsViewModel,
        goToEventDuplication = { goToEventCreation(EventCreationMode.Duplicate(it, visibleDayState.visibleDate)) },
    )

    DayScreen(
        goToEventDetail = goToEventDetail,
        onEventQuickAction = quickActionsViewModel::onEventQuickAction,
        uiState = { uiState },
        isLoadingEvents = { isLoadingEvents },
        eventsDots = { eventDots },
        showWeekNumbers = { showWeekNumbers },
        visibleDayState = visibleDayState,
        timelineState = timelineState,
        modifier = modifier,
    )
}

@Composable
private fun DayScreen(
    goToEventDetail: (occurrenceId: OccurrenceId) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
    uiState: () -> TimelineUiState,
    isLoadingEvents: () -> Boolean,
    eventsDots: () -> Map<LocalDate, List<EventColorsUi>>,
    showWeekNumbers: () -> Boolean,
    visibleDayState: VisibleDayState,
    timelineState: TimelineState,
    modifier: Modifier = Modifier,
) {
    val calendarExpansionState = rememberCalendarExpansionState()
    val hazeState = rememberHazeState()

    OverlaidTopBarScaffold(
        topBar = {
            CalendarTopAppBar(
                isLoadingEvents = isLoadingEvents,
                onToggleCalendar = calendarExpansionState::toggle,
                calendarExpansionProgress = { calendarExpansionState.progress },
                hazeState = hazeState,
                calendar = {
                    ExpandableCalendar(
                        visibleDayState = visibleDayState,
                        expansionState = calendarExpansionState,
                        weekNumbering = LocalWeekNumbering.current,
                        eventsDots = eventsDots,
                    )
                },
            )
        },
        modifier = modifier,
    ) { contentPadding ->
        DayPager(
            dateRange = NAVIGABLE_DATES,
            selectedDate = { visibleDayState.visibleDate },
            eventsOf = { uiState().eventsOf(it) },
            state = timelineState,
            weekNumbering = LocalWeekNumbering.current,
            showWeekNumbers = showWeekNumbers(),
            onVisibleDateChanged = { visibleDayState.updateVisibleDate(it) },
            onEventClick = { goToEventDetail(it.occurrenceId) },
            onEventQuickAction = onEventQuickAction,
            headerModifier = Modifier.backgroundBlur(TopAppBarDefaults.topAppBarColors().containerColor, hazeState),
            timelineModifier = Modifier.hazeSource(hazeState),
            contentPadding = contentPadding + PaddingValues(bottom = Dimens.FloatingToolbarClearance),
            //TODO[eventDragAndDrop]: Move the whole event by the shift it was dragged by
            onEventMoved = { event, move -> Log.d("EventDragAndDrop", "${event.title} moved: $move") },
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
            DayScreen(
                goToEventDetail = {},
                onEventQuickAction = { _, _ -> },
                uiState = { TimelineUiState.Success(emptyMap()) },
                isLoadingEvents = { false },
                eventsDots = { emptyMap() },
                showWeekNumbers = { true },
                visibleDayState = visibleDayState,
                timelineState = rememberDayTimelineState({}),
            )
        }
    }
}
