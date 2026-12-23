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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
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
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatMonthAndYear
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.ChevronLeft
import com.infomaniak.designsystem.icons.symbols.ChevronRight
import com.infomaniak.scrollpicker.datePicker.DateScrollPicker
import com.infomaniak.scrollpicker.datePicker.SelectableDates
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonthRange
import kotlinx.datetime.yearMonth

private const val CHEVRON_EXPANDED_ROTATION = 90f
private val HeaderContentColor @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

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
    val months = state.months
    val pagerState = rememberPagerState(initialPage = months.pageOf(state.displayedMonth)) { months.monthCount }
    val today by rememberToday()
    val scope = rememberCoroutineScope()

    FollowSelectedPage(
        pagerState = pagerState,
        selectedPage = { months.pageOf(state.displayedMonth) },
        onPageChanged = { state.displayedMonth = months.monthAt(it) },
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.md)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MonthButton(state)

            if (state.displayMode == DisplayMode.Calendar) {
                PagerButtons(
                    canGoPrevious = { pagerState.canScrollBackward },
                    canGoNext = { pagerState.canScrollForward },
                    onPreviousClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    onNextClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                )
            }
        }

        val calendar: @Composable (PagerState) -> Unit = { calendarPagerState ->
            CalendarPager(
                pagerState = calendarPagerState,
                months = months,
                firstDayOfWeek = firstDayOfWeek,
                state = state,
                today = today,
            )
        }
        AnimatedContent(state.displayMode) {
            when (it) {
                DisplayMode.Calendar -> calendar(pagerState)
                // Centers the wheels in the calendar's height, so switching modes doesn't resize the picker. The hidden
                // calendar gets its own pager state, as the shown one's would be measured by two pagers during transitions.
                DisplayMode.Picker -> MatchHeight(
                    reference = { calendar(rememberPagerState { 1 }) },
                    content = { DatePicker(state) },
                )
            }
        }
    }
}

@Composable
private fun CalendarPager(
    pagerState: PagerState,
    months: YearMonthRange,
    firstDayOfWeek: DayOfWeek,
    state: CalendarDatePickerState,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        DaysOfWeekTitle(firstDayOfWeek = firstDayOfWeek)
        HorizontalPager(state = pagerState) { page ->
            DatePickerMonth(
                month = months.monthAt(page),
                firstDayOfWeek = firstDayOfWeek,
                selectedDate = { state.selectedDate },
                today = { today },
                isSelectable = state::isSelectable,
                onDateClick = state::selectAndShow,
            )
        }
    }
}

/**
 * Lays out [content] at least as tall as [reference], which is measured but never placed, so it's neither drawn, touched
 * nor seen by accessibility services.
 */
@Composable
private fun MatchHeight(reference: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(contents = listOf(reference, content)) { (referenceMeasurables, contentMeasurables), constraints ->
        val minHeight = referenceMeasurables.maxOfOrNull { it.measure(constraints).height } ?: 0
        val contentConstraints = constraints.copy(minHeight = minHeight.coerceIn(constraints.minHeight, constraints.maxHeight))
        val placeables = contentMeasurables.map { it.measure(contentConstraints) }
        val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = placeables.maxOfOrNull { it.height } ?: contentConstraints.minHeight

        layout(width, height) { placeables.forEach { it.place(0, 0) } }
    }
}

@Composable
private fun DatePicker(state: CalendarDatePickerState, modifier: Modifier = Modifier) {
    // Shows the month of the date picked on the wheels in the header, and on the grid once back to it. Skips the current
    // month, so opening the wheels keeps the month paged to.
    LaunchedEffect(state) {
        snapshotFlow { state.selectedDate }.drop(1).collect { state.displayedMonth = it.yearMonth }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        DateScrollPicker(state = state.dateScrollPickerState, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun MonthButton(state: CalendarDatePickerState, modifier: Modifier = Modifier) {
    val (nextMode, nextModeDescription) = when (state.displayMode) {
        DisplayMode.Calendar -> DisplayMode.Picker to stringResource(R.string.contentDescriptionSwitchToWheelInput)
        DisplayMode.Picker -> DisplayMode.Calendar to stringResource(R.string.contentDescriptionSwitchToCalendarInput)
    }

    val progress by animateFloatAsState(if (state.displayMode == DisplayMode.Picker) 1f else 0f)

    TextButton(
        onClick = { state.displayMode = nextMode },
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(contentColor = HeaderContentColor),
    ) {
        // Announces the displayed month as it changes, like Material, whether the arrows or a swipe change it.
        Text(
            text = state.displayedMonth.formatMonthAndYear(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )

        Spacer(modifier = Modifier.width(ButtonDefaults.ExtraSmallIconSpacing))

        Icon(
            imageVector = EsdsIcons.ChevronRight.Small,
            contentDescription = nextModeDescription,
            modifier = Modifier.graphicsLayer { rotationZ = CHEVRON_EXPANDED_ROTATION * progress },
        )
    }
}

@Composable
private fun PagerButtons(
    canGoPrevious: () -> Boolean,
    canGoNext: () -> Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        val colors = IconButtonDefaults.iconButtonColors(contentColor = HeaderContentColor)

        IconButton(onClick = onPreviousClick, enabled = canGoPrevious(), colors = colors) {
            Icon(EsdsIcons.ChevronLeft.Small, contentDescription = stringResource(R.string.contentDescriptionPreviousMonth))
        }
        IconButton(onClick = onNextClick, enabled = canGoNext(), colors = colors) {
            Icon(EsdsIcons.ChevronRight.Small, contentDescription = stringResource(R.string.contentDescriptionNextMonth))
        }
    }
}

/** The defaults of [CalendarDatePicker], like Material's `DatePickerDefaults`. */
object CalendarDatePickerDefaults {
    /** The years the calendar views let the user navigate. */
    val YearRange: IntRange = NAVIGABLE_MONTHS.start.year..NAVIGABLE_MONTHS.endInclusive.year

    val AllDates: SelectableDates = object : SelectableDates {}
    val Mode: DisplayMode = DisplayMode.Calendar
}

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
