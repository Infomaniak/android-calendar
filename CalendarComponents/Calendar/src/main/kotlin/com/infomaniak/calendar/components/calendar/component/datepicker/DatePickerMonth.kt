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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.calendar.component.Day
import com.infomaniak.calendar.components.foundation.state.DateState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** The weeks of [month] as rows of days, spread over the whole width, each date selectable through [onDateClick]. */
@Composable
internal fun DatePickerMonth(
    month: YearMonth,
    firstDayOfWeek: DayOfWeek,
    selectedDate: () -> LocalDate?,
    today: () -> LocalDate,
    isSelectable: (LocalDate) -> Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weeks = remember(month, firstDayOfWeek) { weeksOf(month, firstDayOfWeek) }

    Column(modifier = modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DatePickerDay(
                        date = date,
                        month = month,
                        selectedDate = selectedDate,
                        today = today,
                        isSelectable = isSelectable(date),
                        onClick = { onDateClick(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** `[[Nov 30, Dec 1, …, Dec 6], …, [Jan 4, …, Jan 10]]` for December 2026 starting on Mondays, always 6 weeks long. */
internal fun weeksOf(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate>> {
    // TODO: Start from month.firstDay.startOfWeek(firstDayOfWeek) (Foundation's WeekUtils) and build the
    //  WEEKS_PER_MONTH * 7 following days with List(…) { start.plus(it, DateTimeUnit.DAY) }.chunked(7). Always
    //  filling 6 weeks, like Material does, keeps the picker's height from jumping between months.
    return emptyList()
}

@Composable
private fun DatePickerDay(
    date: LocalDate,
    month: YearMonth,
    selectedDate: () -> LocalDate?,
    today: () -> LocalDate,
    isSelectable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateState by remember(date, month, isSelectable) {
        derivedStateOf { dateStateOf(date, month, selectedDate(), today(), isSelectable) }
    }

    Day(
        date = date,
        dateState = dateState,
        onClick = onClick,
        dotsFor = { emptyList() },
        enabled = isSelectable,
        modifier = modifier,
    )
}

private fun dateStateOf(
    date: LocalDate,
    month: YearMonth,
    selectedDate: LocalDate?,
    today: LocalDate,
    isSelectable: Boolean,
): DateState {
    // TODO: Selected / SelectedNotToday first, so an initial selection that isn't selectable stays visible. Then
    //  NotMonth for the neighbouring months' days and for the unselectable ones, which keeps to the existing styles.
    //  Then Today, else None. ExpandedCalendar's DayContent holds the same when, so extract a shared DateState
    //  builder in Day.kt and use it from both rather than writing it a second time.
    return DateState.None
}

private const val WEEKS_PER_MONTH = 6

@Preview
@Composable
private fun Preview() {
    Surface {
        DatePickerMonth(
            month = YearMonth(2026, 12),
            firstDayOfWeek = DayOfWeek.MONDAY,
            selectedDate = { LocalDate(2026, 12, 8) },
            today = { LocalDate(2026, 12, 16) },
            isSelectable = { it >= LocalDate(2026, 12, 3) },
            onDateClick = {},
        )
    }
}
