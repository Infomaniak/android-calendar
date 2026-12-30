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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.model.timeOfDay
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.foundation.component.CurrentTimeLine
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatCompactTimeLabel
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme.extendedColorScheme
import kotlinx.datetime.LocalDateTime

internal val LocalDateTime.minuteOfDay: Int get() = hour * MINUTES_PER_HOUR + minute

@Composable
internal fun CurrentTimeIndicator(
    minuteOfDay: Int,
    state: TimelineState,
    modifier: Modifier = Modifier,
    isDotInside: Boolean = false,
) {
    CurrentTimeLine(modifier = modifier, isDotInside = isDotInside, lineY = { state.verticalOffsetOf(minuteOfDay).toPx() })
}

/**
 * The current time in a pill of the [CurrentTimeIndicator]'s color, meant to sit beside its dot. Purely visual like
 * the line, so it carries no semantics either. Its text shrinks rather than overflow the width it is given.
 */
@Composable
internal fun CurrentTimeLabel(minuteOfDay: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.extendedColorScheme
    val style = MaterialTheme.typography.labelMedium

    Text(
        text = timeOfDay(minuteOfDay).formatCompactTimeLabel(),
        style = style,
        color = colors.onDatavizPink,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize),
        modifier = modifier
            .clearAndSetSemantics {}
            .background(colors.datavizPink, CircleShape)
            .padding(horizontal = EsdsTheme.spacing.xs, vertical = EsdsTheme.spacing.twoXs),
    )
}

/** Room for the dot, which hangs off the start edge. */
private val PreviewStartPadding = 16.dp

@Preview(heightDp = 240)
@Composable
private fun CurrentTimeIndicatorPreview() {
    val state = rememberDayTimelineState({})
    CurrentTimeIndicator(
        minuteOfDay = 90,
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PreviewStartPadding),
    )
}

@Preview
@Composable
private fun CurrentTimeLabelPreview() {
    CurrentTimeLabel(minuteOfDay = 14 * MINUTES_PER_HOUR + 4)
}

@Preview(heightDp = 240)
@Composable
private fun CurrentTimeIndicatorWithBackgroundPreview() {
    Surface {
        val state = rememberDayTimelineState({})

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = PreviewStartPadding),
        ) {
            HourLines(state = state, modifier = Modifier.fillMaxWidth())
            CurrentTimeIndicator(minuteOfDay = 90, state = state, modifier = Modifier.matchParentSize())
        }
    }
}
