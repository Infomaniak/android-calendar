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
package com.infomaniak.calendar.components.calendar.component.expanded

import androidx.compose.animation.animateContentSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.calendar.component.CalendarHeaderState
import com.infomaniak.calendar.components.calendar.component.Day
import com.infomaniak.calendar.components.calendar.component.VisibleBand
import com.infomaniak.calendar.components.calendar.component.DaysOfWeekTitle
import com.infomaniak.calendar.components.foundation.state.DateState
import com.infomaniak.calendar.components.calendar.component.rememberCalendarHeaderState
import com.infomaniak.calendar.components.calendar.modifier.FollowExternalSelection
import com.infomaniak.calendar.components.calendar.modifier.SyncHeaderOffset
import com.infomaniak.calendar.components.calendar.modifier.pagedSwipe
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.state.rememberToday
import com.infomaniak.calendar.components.foundation.utils.startOfWeek
import com.infomaniak.core.common.utils.today
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlin.time.Clock

/** Margins held on each side at startup, so the first swipes never have to grow the range. */
private const val INITIAL_MARGINS = 2

/**
 * @param notMonthFraction how far the days borrowed from the neighbouring months are set apart from the others.
 * @param visibleDates the days the host's view shows, drawn as a band, or `null` for none.
 */
@Composable
internal fun ExpandedCalendar(
    monthMargin: Int,
    selectedDate: () -> LocalDate,
    weekNumbering: WeekNumbering,
    onDayClick: (LocalDate) -> Unit,
    eventsDots: () -> Map<LocalDate, List<EventColorsUi>>,
    modifier: Modifier = Modifier,
    headerState: CalendarHeaderState = rememberCalendarHeaderState(),
    notMonthFraction: () -> Float = { 1f },
    visibleDates: () -> ClosedRange<LocalDate>? = { null },
) {
    val firstDayOfWeek = weekNumbering.firstDayOfWeek
    // Creates a new state for each first day of week: a restored state keeps the first day of week it was saved with.
    val monthState = key(firstDayOfWeek) {
        val initialMonth = remember { selectedDate().yearMonth }
        rememberCalendarState(
            startMonth = remember { initialMonth.minus(INITIAL_MARGINS * monthMargin, DateTimeUnit.MONTH) },
            endMonth = remember { initialMonth.plus(INITIAL_MARGINS * monthMargin, DateTimeUnit.MONTH) },
            firstVisibleMonth = initialMonth,
            firstDayOfWeek = firstDayOfWeek,
        )
    }
    val pager = rememberMonthPager(state = monthState, monthMargin = monthMargin)

    val today by rememberToday()

    FollowExternalSelection(pager = pager, selectedDate = selectedDate)

    SyncHeaderOffset(
        scrollableState = monthState,
        headerState = headerState,
        layoutInfo = { monthState.layoutInfo },
        setOffsetSource = { headerState.setExpandedOffsetSource(it) },
    )

    HorizontalCalendar(
        state = monthState,
        calendarScrollPaged = false,
        userScrollEnabled = false,
        monthHeader = {
            DaysOfWeekTitle(
                firstDayOfWeek = firstDayOfWeek,
                modifier = Modifier
                    .alpha(0f) // Reserves the space to keep the swiping on header
                    .clearAndSetSemantics {},
            )
        },
        dayContent = { day ->
            DayContent(
                day = day,
                selectedDate = selectedDate,
                today = { today },
                onDayClick = onDayClick,
                dotsFor = { eventsDots()[day.date].orEmpty() },
                notMonthFraction = notMonthFraction,
                visibleDates = visibleDates,
                firstDayOfWeek = firstDayOfWeek,
            )
        },
        modifier = modifier
            .pagedSwipe(pager = pager, onPageSwiped = onDayClick)
            .animateContentSize(),
    )
}

@Composable
private fun DayContent(
    day: CalendarDay,
    selectedDate: () -> LocalDate,
    today: () -> LocalDate,
    onDayClick: (LocalDate) -> Unit,
    dotsFor: () -> List<EventColorsUi>,
    notMonthFraction: () -> Float,
    visibleDates: () -> ClosedRange<LocalDate>?,
    firstDayOfWeek: DayOfWeek,
) {
    val currentVisibleDates by rememberUpdatedState(visibleDates)
    val band by remember(day, firstDayOfWeek) {
        derivedStateOf {
            val range = currentVisibleDates()?.takeIf { day.date in it } ?: return@derivedStateOf null
            val nextDay = day.date.plus(1, DateTimeUnit.DAY)
            VisibleBand.of(
                isStart = day.date == range.start || day.date == day.date.startOfWeek(firstDayOfWeek),
                isEnd = day.date == range.endInclusive || nextDay == nextDay.startOfWeek(firstDayOfWeek),
            )
        }
    }
    val dateState by remember(day) {
        derivedStateOf {
            val isInMonth = day.position == DayPosition.MonthDate
            DateState.of(
                isSelected = isInMonth && day.date == selectedDate(),
                isToday = day.date == today(),
                isDimmed = !isInMonth,
            )
        }
    }

    Day(
        date = day.date,
        dateState = dateState,
        onClick = { onDayClick(day.date) },
        dotsFor = dotsFor,
        notMonthFraction = notMonthFraction,
        band = band,
    )
}

@Composable
@Preview
private fun ExpandedCalendarPreview() {
    Surface {
        ExpandedCalendar(
            monthMargin = 12,
            selectedDate = { Clock.today() },
            onDayClick = {},
            weekNumbering = WeekNumbering.ISO_8601,
            eventsDots = { emptyMap() },
        )
    }
}
