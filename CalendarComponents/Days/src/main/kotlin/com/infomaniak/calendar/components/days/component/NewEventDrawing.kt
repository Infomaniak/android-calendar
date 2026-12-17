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
package com.infomaniak.calendar.components.days.component

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.model.MinuteSpan
import com.infomaniak.calendar.components.days.model.TimedEvent
import com.infomaniak.calendar.components.days.model.newEventSpan
import com.infomaniak.calendar.components.days.model.stretchedRange
import com.infomaniak.calendar.components.days.model.stretchedTo
import com.infomaniak.calendar.components.days.model.toRange
import com.infomaniak.calendar.components.days.state.NewEventDraft
import com.infomaniak.calendar.components.days.state.NewEventState
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.preview.LocalEventColorsUiFactory
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme.extendedColorScheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toInstant
import kotlin.math.abs

private val OutlineWidth = 2.dp

/**
 * Draws a new event on [date] from a long press on this spot of the hour grid, laid under the events so that theirs wins.
 * The event starts on the quarter of an hour nearest to the press, then stretches its start or end under the finger until
 * it lifts, scrolling the timeline while the finger nears its top or bottom.
 */
@Composable
internal fun NewEventDrawingArea(
    date: LocalDate,
    state: NewEventState,
    timelineState: TimelineState,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .onPlaced { coordinates.value = it }
            .pointerInput(date, state, timelineState) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                        val area = coordinates.value ?: return@awaitEachGesture

                        val minuteHeight = timelineState.hourHeight.toPx() / MINUTES_PER_HOUR
                        val minDuration = TimelineDefaults.EventMinDuration.inWholeMinutes.toInt()
                        val step = TimelineDefaults.EventTimeStep.inWholeMinutes.toInt()
                        val pressedMinute = longPress.position.y / minuteHeight
                        val initialSpan = newEventSpan(pressedMinute, state.durationMinutes, minDuration, step)
                        state.draw(date, initialSpan)
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        longPress.consume()

                        val pressY = area.localToWindow(longPress.position).y
                        val pressScroll = timelineState.scrollState.value
                        var fingerY = pressY
                        var autoScroll: Job? = null
                        var stretchedSpan = initialSpan

                        fun followFinger() {
                            val scrolled = timelineState.scrollState.value - pressScroll
                            val movedMinutes = (fingerY - pressY + scrolled) / minuteHeight
                            val fingerMinute = pressedMinute + movedMinutes
                            if (fingerMinute >= initialSpan.end) {
                                stretchedSpan = MinuteSpan(initialSpan.start, initialSpan.start + minDuration)
                            }
                            state.draw(
                                date = date,
                                span = stretchedSpan.stretchedTo(fingerMinute, step),
                                outline = stretchedSpan.stretchedRange(fingerMinute),
                            )
                        }

                        try {
                            val isLifted = followEdge(longPress) { change ->
                                fingerY = area.localToWindow(change.position).y
                                if (autoScroll == null && abs(change.position.y - longPress.position.y) > viewConfiguration.touchSlop) {
                                    autoScroll = launch {
                                        timelineState.autoScrollNearEdges(
                                            density = this@pointerInput,
                                            fingerY = { fingerY },
                                            onScrolled = ::followFinger,
                                        )
                                    }
                                }
                                followFinger()
                            }
                            if (isLifted) state.release()
                        } finally {
                            autoScroll?.cancel()
                            if (state.isDrawing) state.cancel()
                        }
                    }
                }
            },
    )
}

/**
 * Reports each move of the [longPress] finger until it lifts, true then, or false once the gesture is cancelled or a
 * second finger lands.
 */
private suspend fun AwaitPointerEventScope.followEdge(
    longPress: PointerInputChange,
    onMoved: (PointerInputChange) -> Unit,
): Boolean {
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.count { it.pressed } > 1) return false
        val change = event.changes.firstOrNull { it.id == longPress.id } ?: return false
        if (change.isConsumed) return false
        change.consume()
        if (!change.pressed) return true
        onMoved(change)
    }
}

/** The [draft] laid on the hour grid as the event it creates, across the width it is given. */
@Composable
internal fun NewEventCard(draft: NewEventDraft, timelineState: TimelineState, modifier: Modifier = Modifier) {
    val color = MaterialTheme.extendedColorScheme.datavizPink
    val colors = LocalEventColorsUiFactory.current.create(color.toArgb())
    val title = stringResource(R.string.newEventTitle)
    val timeZone = LocalTimeZone.current
    val event = remember(draft, title, colors, timeZone) {
        val slot = draft.toTimeSlot()
        TimedEvent(
            event = SimpleEventSummaryUi(
                id = "",
                title = title,
                location = null,
                status = EventStatus.Confirmed,
                start = slot.start.toInstant(timeZone),
                end = slot.end.toInstant(timeZone),
                isAllDay = false,
                colors = colors,
                hasAttendees = false,
                myStatus = null,
                hasRoom = false,
            ),
            startMinuteOfDay = draft.span.start,
            endMinuteOfDay = draft.span.end,
        )
    }

    BoxWithConstraints(modifier = modifier) {
        val top = timelineState.verticalOffsetOf(draft.outline.start)
        val height = timelineState.verticalOffsetOf(draft.outline.endInclusive) - top
        val heightPx = with(LocalDensity.current) { height.toPx() }

        ResizableEventItem(
            timedEvent = event,
            titleSizing = titleSizingFor(visibleHeight = height, width = maxWidth),
            visibleHeight = { heightPx },
            onClick = null,
            modifier = Modifier
                .offset(y = top)
                .fillMaxWidth()
                .height(height)
                .border(OutlineWidth, color, MaterialTheme.shapes.small),
        )
    }
}

@Preview
@Composable
private fun NewEventCardPreview() {
    Surface {
        val initialScroll = with(LocalDensity.current) { (TimelineDefaults.HourHeight * 7).roundToPx() }
        val state = rememberDayTimelineState({}, scrollState = rememberScrollState(initial = initialScroll))
        val span = MinuteSpan(8 * MINUTES_PER_HOUR + 30, 10 * MINUTES_PER_HOUR)
        val gutterWidth = TimelineDefaults.HourGutterWidth
        val endPadding = TimelineDefaults.TimelineEndPadding

        Box(modifier = Modifier.verticalTimelineScroll(state = state, contentPadding = PaddingValues())) {
            HourLabels(state = state, markedSpan = span, modifier = Modifier.width(gutterWidth))
            HourLines(state = state, modifier = Modifier.fillMaxWidth().padding(start = gutterWidth, end = endPadding))
            NewEventCard(
                draft = NewEventDraft(LocalDate(2026, 12, 17), span, span.toRange()),
                timelineState = state,
                modifier = Modifier.matchParentSize().padding(start = gutterWidth, end = endPadding),
            )
        }
    }
}
