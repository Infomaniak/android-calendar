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
package com.infomaniak.calendar.components.month

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.infomaniak.calendar.components.event.hold.HeldEventOverlay
import com.infomaniak.calendar.components.event.hold.releaseHoldOnSecondPointer
import com.infomaniak.calendar.components.event.hold.rememberEventHoldState
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.utils.FollowSelectedPage
import com.infomaniak.calendar.components.month.component.MonthPage
import com.infomaniak.calendar.components.month.model.MonthUi
import com.infomaniak.calendar.components.month.preview.mockPreviewMonth
import com.infomaniak.calendar.components.month.preview.previewFiveWeeksMonth
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.onDay
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/**
 * Pages through the months of [monthRange], laid out by [monthOf], following the month of [selectedDate], which is marked.
 *
 * @param showWeekNumbers Whether each week is numbered beside the grid, as [weekNumbering] counts them.
 * @param onEventMoved Called when an event held up by a long press is dragged and dropped, with the day it now
 * starts on: the one under the finger, which the dragged chip's first day is held over.
 */
@Composable
fun MonthPager(
    monthRange: ClosedRange<YearMonth>,
    selectedDate: () -> LocalDate,
    monthOf: (YearMonth) -> MonthUi,
    onVisibleMonthChanged: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    weekNumbering: WeekNumbering,
    showWeekNumbers: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onEventMoved: ((EventSummaryUi.Normal, newStartDate: LocalDate) -> Unit)? = null,
) {
    val pageCount = remember(monthRange) { monthRange.monthCount }
    val selectedMonth = { selectedDate().yearMonth }
    val pagerState = rememberPagerState(initialPage = monthRange.pageOf(selectedMonth())) { pageCount }

    FollowSelectedPage(
        pagerState = pagerState,
        selectedPage = { monthRange.pageOf(selectedMonth()) },
        onPageChanged = { onVisibleMonthChanged(monthRange.monthAt(it)) },
    )

    val holdState = rememberEventHoldState(
        onEventDropped = onEventMoved?.let { moved ->
            { event, drop -> if (drop.date != event.eventStart.date) moved(event, drop.date) }
        },
    )

    // The held event is drawn over the pager, so neither the neighbouring days nor the page edge hide it.
    Box(modifier = modifier.releaseHoldOnSecondPointer(holdState), propagateMinConstraints = true) {
        HorizontalPager(state = pagerState, userScrollEnabled = !holdState.isHeld) { page ->
            MonthPage(
                month = monthOf(monthRange.monthAt(page)),
                selectedDate = selectedDate,
                onDayClick = onDayClick,
                onEventClick = onEventClick,
                contentPadding = contentPadding,
                holdState = holdState,
                weekNumbering = weekNumbering.takeIf { showWeekNumbers },
            )
        }

        HeldEventOverlay(holdState, modifier = Modifier.matchParentSize(), contentPadding = contentPadding)
    }
}

private val ClosedRange<YearMonth>.monthCount: Int get() = start.monthsUntil(endInclusive) + 1
private fun ClosedRange<YearMonth>.pageOf(month: YearMonth): Int = start.monthsUntil(month)
private fun ClosedRange<YearMonth>.monthAt(page: Int): YearMonth = start.plus(page, DateTimeUnit.MONTH)

@Preview
@Composable
private fun Preview() {
    PreviewMonthPager()
}

@Preview(name = "Right to left")
@Composable
private fun PreviewRtl() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PreviewMonthPager()
    }
}

@Composable
private fun PreviewMonthPager() {
    MaterialTheme {
        Surface {
            MonthPager(
                monthRange = previewFiveWeeksMonth.minus(1, DateTimeUnit.MONTH)..
                        previewFiveWeeksMonth.plus(1, DateTimeUnit.MONTH),
                selectedDate = { previewFiveWeeksMonth.onDay(20) },
                monthOf = ::mockPreviewMonth,
                onVisibleMonthChanged = {},
                onDayClick = {},
                onEventClick = {},
                weekNumbering = WeekNumbering.ISO_8601,
                showWeekNumbers = true,
            )
        }
    }
}
