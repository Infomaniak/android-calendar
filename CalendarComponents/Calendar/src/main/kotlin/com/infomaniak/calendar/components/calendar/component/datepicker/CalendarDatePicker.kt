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
package com.infomaniak.calendar.components.calendar.component.datepicker

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.calendar.component.DaysOfWeekTitle
import com.infomaniak.calendar.components.foundation.state.rememberToday
import com.infomaniak.calendar.components.foundation.utils.FollowSelectedPage
import com.infomaniak.calendar.components.foundation.utils.NAVIGABLE_MONTHS
import com.infomaniak.calendar.components.foundation.utils.monthAt
import com.infomaniak.calendar.components.foundation.utils.monthCount
import com.infomaniak.calendar.components.foundation.utils.pageOf
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatMonthAndOptionalYear
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/**
 * A date picker shown within a screen's content, filling the role of Material's `DatePicker` with the app's own
 * calendar look. Its weekday header and swipeable month grid spread over the whole width it's given.
 *
 * Picking a date updates [CalendarDatePickerState.selectedDate], which callers observe, like Material's.
 *
 * @param firstDayOfWeek The day each week starts on, which should follow the user's settings.
 */
@Composable
fun CalendarDatePicker(
    state: CalendarDatePickerState,
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
) {
    val months = remember(state.yearRange) { state.yearRange.months }
    val pagerState = rememberPagerState(initialPage = months.pageOf(state.displayedMonth)) { months.monthCount }
    val today by rememberToday()

    FollowSelectedPage(
        pagerState = pagerState,
        selectedPage = { months.pageOf(state.displayedMonth) },
        onPageChanged = { state.displayedMonth = months.monthAt(it) },
    )

    val displayedMonthText = state.displayedMonth.formatMonthAndOptionalYear()

    Column(modifier = modifier) {
        DaysOfWeekTitle(firstDayOfWeek = firstDayOfWeek)
        // Announces the displayed month as it changes, like Material, until a header shows it.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = displayedMonthText
            },
        ) { page ->
            DatePickerMonth(
                month = months.monthAt(page),
                firstDayOfWeek = firstDayOfWeek,
                selectedDate = { state.selectedDate },
                today = { today },
                isSelectable = state::isSelectable,
                onDateClick = { date ->
                    state.selectedDate = date
                    // Pages to the date's month, even from the same month. Otherwise, picking a neighbouring
                    // month's day leaves the selection off screen.
                    state.displayedMonth = date.yearMonth
                },
            )
        }
    }
}

/** The defaults of [CalendarDatePicker], like Material's `DatePickerDefaults`. */
object CalendarDatePickerDefaults {
    /** The years the calendar views let the user navigate. */
    val YearRange: IntRange = NAVIGABLE_MONTHS.start.year..NAVIGABLE_MONTHS.endInclusive.year

    val AllDates: SelectableDates = object : SelectableDates {}
}

private val IntRange.months: ClosedRange<YearMonth> get() = YearMonth(first, Month.JANUARY)..YearMonth(last, Month.DECEMBER)

@Preview
@Composable
private fun Preview() {
    Surface {
        CalendarDatePicker(
            state = rememberCalendarDatePickerState(initialSelectedDate = LocalDate(2026, 12, 8)),
            firstDayOfWeek = DayOfWeek.MONDAY,
        )
    }
}

@Preview(name = "From the selected date, starting on Sundays")
@Composable
private fun PreviewSelectableDates() {
    val startDate = LocalDate(2026, 12, 8)
    Surface {
        CalendarDatePicker(
            state = rememberCalendarDatePickerState(
                initialSelectedDate = startDate,
                selectableDates = remember {
                    object : SelectableDates {
                        override fun isSelectableDate(date: LocalDate) = date >= startDate
                        override fun isSelectableYear(year: Int) = year >= startDate.year
                    }
                },
            ),
            firstDayOfWeek = DayOfWeek.SUNDAY,
        )
    }
}

@Preview(name = "Nothing selected")
@Composable
private fun PreviewNoSelection() {
    Surface {
        CalendarDatePicker(state = rememberCalendarDatePickerState(), firstDayOfWeek = DayOfWeek.MONDAY)
    }
}

@Preview(name = "Wide", widthDp = 720)
@Composable
private fun PreviewWide() {
    Surface {
        CalendarDatePicker(
            state = rememberCalendarDatePickerState(initialSelectedDate = LocalDate(2026, 12, 8)),
            firstDayOfWeek = DayOfWeek.MONDAY,
        )
    }
}
