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

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.model.HOURS_PER_DAY
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.model.MinuteSpan
import com.infomaniak.calendar.components.days.model.timeOfDay
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.TimelinePadding
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.foundation.theme.ComponentColors
import com.infomaniak.calendar.components.foundation.theme.Dimens
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatMinutesLabel
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortTimeLabel
import kotlinx.datetime.LocalTime

private const val FIRST_LABELLED_HOUR = 0

private val HourLabelStyle: TextStyle
    @Composable @ReadOnlyComposable get() = MaterialTheme.typography.bodyMedium

/**
 * How far the first and last labels stick out past the grid. Each label is centred on the line it
 * names, so half of midnight's sits above the very first line, where there is no grid left to hold
 * it: the timeline has to keep this much room around the grid, or the label is cut in half by the
 * edge of the screen.
 */
internal val HourLabelOverhang: Dp
    @Composable @ReadOnlyComposable get() = with(LocalDensity.current) { HourLabelStyle.lineHeight.toDp() / 2 }

/**
 * Scrolls the day vertically, with room above and below for midnight's labels, plus the [contentPadding] the host
 * keeps clear of its own overlays.
 *
 * A pinch reads its own y as an hour, so any [pinchToZoom][com.infomaniak.calendar.components.days.pinchToZoom]
 * goes after this modifier, inside the padding: it has to start counting where the first hour line
 * is drawn, not where the padding begins.
 *
 * Several of them can share the same [state], as long as they are all as tall: they then scroll as
 * one. Each would stretch on its own on reaching an end though, so [overscrollEffect] is better left
 * out for them.
 */
@Composable
internal fun Modifier.verticalTimelineScroll(
    state: TimelineState,
    contentPadding: PaddingValues,
    overscrollEffect: OverscrollEffect? = rememberOverscrollEffect(),
    enabled: Boolean = true,
): Modifier {
    val padding = TimelinePadding(
        gridTop = HourLabelOverhang + contentPadding.calculateTopPadding(),
        visibleTop = contentPadding.calculateTopPadding(),
        visibleBottom = contentPadding.calculateBottomPadding(),
    )
    SideEffect { state.padding = padding }

    return this
        .verticalScroll(state.scrollState, overscrollEffect, enabled = enabled && !state.isPinching)
        .padding(
            top = padding.gridTop,
            bottom = HourLabelOverhang + contentPadding.calculateBottomPadding(),
        )
}

/**
 * A line at every hour, across the whole width it is given. Midnight is drawn again at the bottom so the grid closes on a line.
 */
@Composable
internal fun HourLines(state: TimelineState, modifier: Modifier = Modifier) {
    val color = ComponentColors.GridDividerColor

    Box(
        modifier = modifier
            .timelineHeight(state)
            .drawBehind {
                for (hour in FIRST_LABELLED_HOUR..HOURS_PER_DAY) {
                    val y = state.verticalOffsetOf(hour * MINUTES_PER_HOUR).toPx()

                    drawLine(
                        color = color,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = Dimens.GridLineThickness.toPx(),
                    )
                }
            },
    )
}

/**
 * The hour labels alone, each centred on the line it names, across the width it is given: usually
 * [TimelineDefaults.HourGutterWidth]. Midnight is labelled again at the bottom. Pair it with
 * [HourLines] sharing the same [state]. The edges of [markedSpan] off the hour get their minutes
 * labelled too, ending where the widest hour label ends, hiding the hour labels they overlap.
 *
 * Given a [currentMinute], the current time is labelled too, in a [CurrentTimeLabel] ending
 * [currentTimeEndPadding] short of the gutter's end (beside the dot of a [CurrentTimeIndicator]),
 * hiding the hour labels it overlaps. It may reach up to [currentTimeOverhang] before the gutter's start, its text
 * shrinking to fit there, and gives way to the minute labels it would cover.
 */
@Composable
internal fun HourLabels(
    state: TimelineState,
    modifier: Modifier = Modifier,
    markedSpan: () -> MinuteSpan? = { null },
    currentMinute: () -> Int? = { null },
    currentTimeEndPadding: Dp = 0.dp,
    currentTimeOverhang: Dp = 0.dp,
) {
    val markedMinutes by remember(markedSpan) {
        derivedStateOf { markedSpan().let { listOfNotNull(it?.start, it?.end) }.filter { it % MINUTES_PER_HOUR != 0 } }
    }
    val currentMinuteOfDay = currentMinute()

    Layout(
        modifier = modifier.timelineHeight(state),
        content = {
            for (hour in FIRST_LABELLED_HOUR..HOURS_PER_DAY) HourLabel(hour)
            markedMinutes.forEach { MinuteLabel(it, Modifier.layoutId(it)) }
            currentMinuteOfDay?.let { CurrentTimeLabel(it, Modifier.layoutId(CurrentTimeLabelId)) }
        },
    ) { measurables, constraints ->
        val labelConstraints = Constraints(maxWidth = constraints.maxWidth)
        val hourCount = HOURS_PER_DAY - FIRST_LABELLED_HOUR + 1
        val hourLabels = measurables.take(hourCount).map { it.measure(labelConstraints) }
        val (currentTimeMeasurables, minuteMeasurables) = measurables.drop(hourCount).partition {
            it.layoutId == CurrentTimeLabelId
        }
        val minuteLabels = minuteMeasurables.map { it.measure(labelConstraints) to it.layoutId as Int }
        val currentTimeEnd = constraints.maxWidth - currentTimeEndPadding.roundToPx()
        val currentTimeConstraints = Constraints(maxWidth = (currentTimeEnd + currentTimeOverhang.roundToPx()).coerceAtLeast(0))
        val currentTimeLabel = currentTimeMeasurables.firstOrNull()?.measure(currentTimeConstraints)

        val hourLabelsEnd = (constraints.maxWidth + hourLabels.maxOf { it.width }) / 2

        fun Placeable.boundsOn(minuteOfDay: Int, x: Int): IntRect {
            val y = state.verticalOffsetOf(minuteOfDay).roundToPx() - height / 2
            return IntRect(IntOffset(x, y), IntSize(width, height))
        }

        fun Placeable.centredOn(minuteOfDay: Int) = boundsOn(minuteOfDay, x = (constraints.maxWidth - width) / 2)

        val minuteBounds = minuteLabels.map { (label, minuteOfDay) ->
            label.boundsOn(minuteOfDay, x = hourLabelsEnd - label.width)
        }
        // The edited time matters more than the current one: the pill gives way to the minute labels it would cover.
        val currentTimeBounds = if (currentTimeLabel != null && currentMinuteOfDay != null) {
            currentTimeLabel.boundsOn(currentMinuteOfDay, x = currentTimeEnd - currentTimeLabel.width)
                .takeIf { bounds -> minuteBounds.none { it.overlaps(bounds) } }
        } else {
            null
        }
        val labelBounds = minuteBounds + listOfNotNull(currentTimeBounds)

        layout(constraints.maxWidth, constraints.maxHeight) {
            hourLabels.forEachIndexed { index, label ->
                val bounds = label.centredOn((index + FIRST_LABELLED_HOUR) * MINUTES_PER_HOUR)
                if (labelBounds.none { it.overlaps(bounds) }) label.placeRelative(bounds.topLeft)
            }
            minuteLabels.forEachIndexed { index, (label, _) -> label.placeRelative(minuteBounds[index].topLeft) }
            currentTimeBounds?.let { currentTimeLabel?.placeRelative(it.topLeft) }
        }
    }
}

private object CurrentTimeLabelId

/** Makes the composable as tall as the whole day at the zoom level of [state]. */
private fun Modifier.timelineHeight(state: TimelineState): Modifier = layout { measurable, constraints ->
    val height = state.timelineHeight.roundToPx()
    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))

    layout(placeable.width, placeable.height) { placeable.place(x = 0, y = 0) }
}

@Composable
private fun HourLabel(hour: Int, modifier: Modifier = Modifier) {
    Text(
        text = LocalTime(hour % HOURS_PER_DAY, 0).formatShortTimeLabel(),
        style = HourLabelStyle,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun MinuteLabel(minuteOfDay: Int, modifier: Modifier = Modifier) {
    Text(
        text = timeOfDay(minuteOfDay).formatMinutesLabel(),
        style = HourLabelStyle,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun TimelineGridPreview() {
    Surface {
        val state = rememberDayTimelineState({})

        Box {
            HourLabels(state = state, modifier = Modifier.width(TimelineDefaults.HourGutterWidth))
            HourLines(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = TimelineDefaults.HourGutterWidth, end = TimelineDefaults.TimelineEndPadding),
            )
        }
    }
}
