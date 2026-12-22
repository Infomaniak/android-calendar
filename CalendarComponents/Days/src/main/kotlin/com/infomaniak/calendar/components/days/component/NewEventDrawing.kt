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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.model.MinuteSpan
import com.infomaniak.calendar.components.days.model.newEventSpan
import com.infomaniak.calendar.components.days.model.stretchedRange
import com.infomaniak.calendar.components.days.model.stretchedTo
import com.infomaniak.calendar.components.days.model.toRange
import com.infomaniak.calendar.components.days.state.NewEventState
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme.extendedColorScheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.math.abs

/**
 * Draws a new event on [date] from a long press on this spot of the hour grid, laid under the events so that theirs wins.
 * The event starts on the [TimelineDefaults.EventTimeStep] nearest to the press, then stretches its start or end under the finger until
 * it lifts, scrolling the timeline while the finger nears its top or bottom. Unlike `detectDragGesturesAfterLongPress`, a
 * second finger drops the event to hand over to the pinch, like a held event card.
 */
@Composable
internal fun NewEventDrawingArea(
    date: LocalDate,
    state: NewEventState,
    timelineState: TimelineState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val visibleTop = contentPadding.calculateTopPadding()
    val gridTop = HourLabelOverhang + visibleTop
    val bottomPadding = contentPadding.calculateBottomPadding()

    Box(
        modifier = modifier
            .pointerInput(date, state, timelineState, gridTop, bottomPadding) {
                coroutineScope {
                    awaitEachGesture {
                        val gridTopPx = gridTop.toPx()
                        fun PointerInputChange.viewportY() = position.y + gridTopPx - timelineState.scrollState.value

                        val down = awaitFirstDown()
                        if (down.viewportY() < visibleTop.toPx()) return@awaitEachGesture
                        val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture

                        val minuteHeight = timelineState.hourHeight.toPx() / MINUTES_PER_HOUR
                        val minDuration = TimelineDefaults.EventMinDuration.inWholeMinutes.toInt()
                        val step = TimelineDefaults.EventTimeStep.inWholeMinutes.toInt()
                        val pressedMinute = longPress.position.y / minuteHeight
                        val initialSpan = newEventSpan(pressedMinute, state.durationMinutes, minDuration, step)
                        state.draw(date, initialSpan)
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        longPress.consume()

                        var fingerY = longPress.viewportY()
                        var autoScroll: Job? = null
                        var stretchedSpan = initialSpan

                        fun followFinger() {
                            val fingerMinute = (fingerY - gridTopPx + timelineState.scrollState.value) / minuteHeight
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
                                fingerY = change.viewportY()
                                if (autoScroll == null && abs(change.position.y - longPress.position.y) > viewConfiguration.touchSlop) {
                                    autoScroll = this@coroutineScope.launch {
                                        timelineState.autoScrollNearEdges(
                                            density = this@pointerInput,
                                            visibleTop = visibleTop.toPx(),
                                            visibleBottom = timelineState.scrollState.viewportSize - bottomPadding.toPx(),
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
                            state.cancel()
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

/** The [minutes] of a new event outlined on the hour grid, across the width it is given, nothing while they are null. */
@Composable
internal fun NewEventOutline(
    minutes: () -> ClosedFloatingPointRange<Float>?,
    timelineState: TimelineState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val range = minutes() ?: return@layout layout(constraints.maxWidth, constraints.maxHeight) {}
                val top = timelineState.verticalOffsetOf(range.start).roundToPx()
                val height = timelineState.verticalOffsetOf(range.endInclusive).roundToPx() - top
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))

                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x = 0, y = top) }
            }
            .editingFrame(
                color = MaterialTheme.extendedColorScheme.datavizPink,
                handleColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                handleInset = EsdsTheme.spacing.threeXl,
            ),
    )
}

@Preview
@Composable
private fun NewEventOutlinePreview() {
    Surface {
        val initialScroll = with(LocalDensity.current) { (TimelineDefaults.HourHeight * 7).roundToPx() }
        val state = rememberDayTimelineState({}, scrollState = rememberScrollState(initial = initialScroll))
        val span = MinuteSpan(8 * MINUTES_PER_HOUR + 30, 10 * MINUTES_PER_HOUR)
        val gutterWidth = TimelineDefaults.HourGutterWidth
        val endPadding = TimelineDefaults.TimelineEndPadding

        Box(modifier = Modifier.verticalTimelineScroll(state = state, contentPadding = PaddingValues())) {
            HourLabels(state = state, markedSpan = { span }, modifier = Modifier.width(gutterWidth))
            HourLines(state = state, modifier = Modifier.fillMaxWidth().padding(start = gutterWidth, end = endPadding))
            NewEventOutline(
                minutes = { span.toRange() },
                timelineState = state,
                modifier = Modifier.matchParentSize().padding(start = gutterWidth, end = endPadding),
            )
        }
    }
}
