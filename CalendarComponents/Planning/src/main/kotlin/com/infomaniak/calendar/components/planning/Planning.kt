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
package com.infomaniak.calendar.components.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.infomaniak.calendar.components.event.EventItem
import com.infomaniak.calendar.components.event.EventItemDefaults
import com.infomaniak.calendar.components.event.EventQuickAction
import com.infomaniak.calendar.components.event.EventQuickActionsBox
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.models.YearWeek
import com.infomaniak.calendar.components.foundation.state.DateState
import com.infomaniak.calendar.components.foundation.state.rememberCurrentInstant
import com.infomaniak.calendar.components.foundation.state.rememberToday
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDayNameUppercase
import com.infomaniak.calendar.components.planning.component.DayCurrentTimeLine
import com.infomaniak.calendar.components.planning.component.DayIndicator
import com.infomaniak.calendar.components.planning.component.DayIndicatorWidth
import com.infomaniak.calendar.components.planning.component.currentTimeIndex
import com.infomaniak.calendar.components.planning.component.emptyState.OtherDayEmptyState
import com.infomaniak.calendar.components.planning.component.emptyState.TodayEmptyState
import com.infomaniak.calendar.components.planning.preview.PlanningPreviewParameter
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Composable
fun Planning(
    timeline: PlanningTimeline,
    eventsOf: (LocalDate) -> List<EventSummaryUi>?,
    goToEventCreation: (LocalDate) -> Unit,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
    showWeekNumbers: Boolean,
    modifier: Modifier = Modifier,
    lazyListState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    val today by rememberToday()
    val currentInstant = rememberCurrentInstant()

    LazyColumn(
        state = lazyListState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.md),
    ) {
        items(
            count = timeline.itemCount,
            contentType = { index -> if (timeline.isWeekHeader(index)) ContentType.WeekHeader else ContentType.Day },
        ) { index ->
            if (timeline.isWeekHeader(index)) {
                WeekHeader(
                    week = timeline.weekAt(index),
                    showWeekNumbers = showWeekNumbers,
                    modifier = Modifier.padding(bottom = EsdsTheme.spacing.xl),
                )
            } else {
                val date = timeline.dateAt(index)
                Day(
                    date = date,
                    events = eventsOf(date),
                    today = today,
                    currentInstant = currentInstant::value,
                    lazyListState = lazyListState,
                    index = index,
                    goToEventCreation = goToEventCreation,
                    onEventClick = onEventClick,
                    onEventQuickAction = onEventQuickAction,
                )
            }
        }
    }
}

@Composable
private fun Day(
    date: LocalDate,
    events: List<EventSummaryUi>?,
    today: LocalDate,
    currentInstant: () -> Instant,
    lazyListState: LazyListState,
    index: Int,
    goToEventCreation: (LocalDate) -> Unit,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
) {
    Row(
        modifier = Modifier.padding(bottom = EsdsTheme.spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.lg),
    ) {
        DayIndicator(
            dayName = date.formatShortDayNameUppercase(),
            dayNumber = date.day,
            state = if (date == today) DateState.Today else DateState.None,
            modifier = Modifier.stickyDayIndicator(lazyListState, index),
        )

        events?.let {
            Column {
                val currentTimeIndex = if (date == today) events.currentTimeIndex(now = currentInstant()) else null

                events.forEachIndexed { index, event ->
                    when {
                        index == currentTimeIndex -> DayCurrentTimeLine()
                        index > 0 -> Spacer(Modifier.height(EsdsTheme.spacing.md))
                    }
                    key(event.id) { DayEvent(event, date, goToEventCreation, onEventClick, onEventQuickAction) }
                }

                if (currentTimeIndex == events.size) DayCurrentTimeLine()
            }

        }
    }
}

@Composable
private fun DayEvent(
    event: EventSummaryUi,
    date: LocalDate,
    goToEventCreation: (LocalDate) -> Unit,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    onEventQuickAction: (EventSummaryUi.Normal, EventQuickAction) -> Unit,
) {
    when (event) {
        is EventSummaryUi.Normal -> EventQuickActionsBox(
            canEdit = event.canEdit,
            onQuickActionClick = { onEventQuickAction(event, it) },
            modifier = Modifier.fillMaxWidth(),
        ) { onLongClick ->
            EventItem(
                event = event,
                onClick = { onEventClick(event) },
                onLongClick = onLongClick,
                allDayTrailingContent = EventItemDefaults.AllDayLabel,
            )
        }
        is EventSummaryUi.TodayEmptyState -> TodayEmptyState(onClick = { goToEventCreation(date) }, Modifier.fillMaxWidth())
        is EventSummaryUi.EmptyState -> OtherDayEmptyState(onClick = { goToEventCreation(date) }, Modifier.fillMaxWidth())
    }
}

private enum class ContentType { WeekHeader, Day }

/** The week number in the column of the day indicators below, then the week's dates beside it, where the events are. */
@Composable
private fun WeekHeader(week: YearWeek, showWeekNumbers: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.lg),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.width(DayIndicatorWidth)) {
            if (showWeekNumbers) {
                Text(
                    text = stringResource(R.string.weekHeaderWeekNumber, week.weekNumber),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = with(week) {
                stringResource(R.string.weekHeaderDateRange, firstDay.day, lastDay.day, monthDisplayName, year)
            },
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun PreviewPlanning(
    @PreviewParameter(PlanningPreviewParameter::class) eventsByDate: Map<LocalDate, List<EventSummaryUi>>,
) {
    val timeline = remember { PlanningTimeline(WeekNumbering.ISO_8601) }

    Surface {
        Planning(
            timeline = timeline,
            eventsOf = eventsByDate::get,
            goToEventCreation = {},
            onEventClick = {},
            onEventQuickAction = { _, _ -> },
            showWeekNumbers = true,
            lazyListState = rememberLazyListState(timeline.indexOf(eventsByDate.keys.min())),
        )
    }
}
