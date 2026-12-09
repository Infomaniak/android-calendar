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
package com.infomaniak.calendar.components.days.component.allday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import kotlin.math.absoluteValue
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.component.DaysRow
import com.infomaniak.calendar.components.days.component.PagerAlignedPages
import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.model.DayPages
import com.infomaniak.calendar.components.days.preview.previewDayEvents
import com.infomaniak.calendar.components.event.hold.EventHoldState
import com.infomaniak.calendar.components.event.hold.eventDropTarget
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.core.common.utils.today
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * The all-day events of the days [pagerState] shows, stacked in their day's column and following the
 * pager as it is swiped. Like the single day's band, it is named from the hour gutter and shows two
 * rows of chips at most, the next one peeking, the rest scrolled to.
 *
 * With a [holdState], a long press holds a chip up to drag it, and every day's column is where an
 * event can be dropped on that day, all day long.
 */
@Composable
internal fun MultiDayAllDayBand(
    pagerState: PagerState,
    pages: DayPages,
    eventsOf: (LocalDate) -> DayEvents,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    modifier: Modifier = Modifier,
    textOverflow: TextOverflow = TextOverflow.Ellipsis,
    holdState: EventHoldState? = null,
) {
    Row(modifier = modifier) {
        AllDayLabel()

        Box(modifier = Modifier.weight(1f)) {
            holdState?.let {
                // The whole height of each day's column, chips or not, and below the scroll, which would
                // only make it as tall as the column's chips.
                DropTargets(pagerState, pages, holdState = it, modifier = Modifier.matchParentSize())
            }

            AllDayStrip(
                pagerState = pagerState,
                pages = pages,
                eventsOf = eventsOf,
                onEventClick = onEventClick,
                textOverflow = textOverflow,
                holdState = holdState,
                modifier = Modifier
                    .heightIn(max = AllDayBandMaxHeight)
                    .verticalScroll(rememberScrollState(), enabled = holdState?.isHeld != true),
            )
        }
    }
}

@Composable
private fun DropTargets(
    pagerState: PagerState,
    pages: DayPages,
    holdState: EventHoldState,
    modifier: Modifier = Modifier,
) {
    PagerAlignedPages(pagerState = pagerState, modifier = modifier) { page ->
        DaysRow(dates = pages.datesOf(page), modifier = Modifier.fillMaxHeight()) { date ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .eventDropTarget(holdState, date),
            )
        }
    }
}

/**
 * The all-day events of the days in view, each one a single chip over all the days it covers, packed in lanes
 * and scrolling with the pager. A chip that slides out shrinks against the start edge, keeping its rounded start and label
 * in view, down to its last day.
 */
@Composable
private fun AllDayStrip(
    pagerState: PagerState,
    pages: DayPages,
    eventsOf: (LocalDate) -> DayEvents,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    textOverflow: TextOverflow,
    holdState: EventHoldState?,
    modifier: Modifier = Modifier,
) {
    val timeZone = LocalTimeZone.current
    val firstPage by remember(pagerState) {
        derivedStateOf { pagerState.layoutInfo.visiblePagesInfo.firstOrNull()?.index ?: pagerState.currentPage }
    }
    val lastPage by remember(pagerState) {
        derivedStateOf { pagerState.layoutInfo.visiblePagesInfo.lastOrNull()?.index ?: pagerState.currentPage }
    }
    val dates = remember(pages, firstPage, lastPage) { (firstPage..lastPage).flatMap { pages.datesOf(it) } }
    // Read here, as `eventsOf` is stable and reads state: the lanes follow the events it gives.
    val events = dates.flatMap { eventsOf(it).allDay }.distinctBy { it.id }
    // Each event's lane as last packed, kept while days enter or leave the view.
    val laneOfEvent = remember { mutableMapOf<String, Int>() }
    val lanes = remember(events, dates, timeZone) {
        packAllDaySpans(events, dates, timeZone, previousLanes = laneOfEvent).also { packed ->
            laneOfEvent.clear()
            packed.forEachIndexed { index, lane -> lane.forEach { laneOfEvent[it.event.id] = index } }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(AllDayEventSpacing), modifier = modifier.fillMaxWidth().clipToBounds()) {
        lanes.forEach { lane ->
            AllDayLane(
                lane = lane,
                pagerState = pagerState,
                daysPerPage = pages.daysPerPage,
                firstPage = firstPage,
                onEventClick = onEventClick,
                textOverflow = textOverflow,
                holdState = holdState,
            )
        }
    }
}

@Composable
private fun AllDayLane(
    lane: List<AllDaySpan>,
    pagerState: PagerState,
    daysPerPage: Int,
    firstPage: Int,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    textOverflow: TextOverflow,
    holdState: EventHoldState?,
) {
    val density = LocalDensity.current
    // How far a chip that runs on past the end is drawn out of sight, so no rounded end shows at the edge.
    val overflow = with(density) { 10.dp.roundToPx() }
    val gap = with(density) { 1.dp.roundToPx() }

    // Where the given column of the strip starts in the band, read as the pager scrolls. Columns are rounded as `DaysRow`'s
    // weighted ones are, so chips line up with the day columns.
    fun columnStart(column: Int): Int {
        val layoutInfo = pagerState.layoutInfo
        val first = layoutInfo.visiblePagesInfo.firstOrNull() ?: return 0
        val pageSize = layoutInfo.pageSize
        val page = firstPage + column / daysPerPage
        val pageStart = first.offset + (page - first.index) * (pageSize + layoutInfo.pageSpacing)
        return pageStart + columnStartInPage(column % daysPerPage, pageSize, daysPerPage)
    }

    // Kept at the band's start edge, so that the chip's rounded start stays in sight as it slides out, until only its last day
    // is left, which then slides out with it.
    fun leftOf(span: AllDaySpan): Int {
        val start = columnStart(span.startColumn)
        val lastDayStart = columnStart(span.endColumn)
        return (start + gap).coerceAtLeast(0).coerceAtMost(lastDayStart + gap)
    }

    fun widthOf(span: AllDaySpan): Int {
        val end = columnStart(span.endColumn + 1)
        val finish = if (span.continuesAfter) end + overflow else end - gap
        return (finish - leftOf(span)).coerceAtLeast(0)
    }

    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            lane.forEach { span ->
                key(span.event.id) {
                    AllDayEvent(
                        event = span.event,
                        onClick = { onEventClick(span.event) },
                        holdState = holdState,
                        textOverflow = textOverflow,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.mapIndexed { index, measurable ->
            val width = widthOf(lane[index])
            measurable.measure(Constraints(minWidth = width, maxWidth = width))
        }
        layout(constraints.maxWidth, placeables.maxOfOrNull { it.height } ?: 0) {
            placeables.forEachIndexed { index, placeable -> placeable.placeRelative(leftOf(lane[index]), 0) }
        }
    }
}

/** Where the [column]-th of [count] columns starts in a page [pageSize] wide, rounded as a `Row` of equally weighted children. */
private fun columnStartInPage(column: Int, pageSize: Int, count: Int): Int {
    val columnWidth = (pageSize.toFloat() / count).roundToInt()
    // The pixels the rounding gains or loses, taken back one per column from the first ones.
    val remainder = pageSize - columnWidth * count
    return column * columnWidth + remainder.sign * min(column, remainder.absoluteValue)
}

@Preview
@Composable
private fun ThreeDaysPreview() {
    MultiDayAllDayBandSample(daysPerPage = 3, textOverflow = TextOverflow.Ellipsis)
}

/** A week's narrow columns, cut without an ellipsis to keep the room for the few letters that fit. */
@Preview
@Composable
private fun WeekPreview() {
    MultiDayAllDayBandSample(daysPerPage = 7, textOverflow = TextOverflow.Clip)
}

@Composable
private fun MultiDayAllDayBandSample(daysPerPage: Int, textOverflow: TextOverflow) {
    val today = Clock.today()
    val pages = DayPages(today..today.plus(daysPerPage - 1, DateTimeUnit.DAY), daysPerPage)
    val pagerState = rememberPagerState { pages.count }
    val allDay = previewDayEvents.allDay

    Surface {
        Box {
            // The band only follows a pager: this one, empty, stands in for the timeline's.
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .padding(start = TimelineDefaults.HourGutterWidth)
                    .fillMaxWidth()
                    .height(0.dp),
            ) {}

            MultiDayAllDayBand(
                pagerState = pagerState,
                pages = pages,
                // A different number of chips every day, some none, to see the columns fill unevenly.
                eventsOf = { date ->
                    val count = pages.firstDateOf(0).daysUntil(date) * 2 % (allDay.size + 1)
                    DayEvents(allDay = allDay.take(count), timed = emptyList())
                },
                onEventClick = {},
                textOverflow = textOverflow,
            )
        }
    }
}
