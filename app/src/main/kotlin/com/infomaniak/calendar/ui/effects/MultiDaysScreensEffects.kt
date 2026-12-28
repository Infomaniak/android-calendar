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
package com.infomaniak.calendar.ui.effects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.state.VisibleDayState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Turns a jump request, such as tapping a day in the calendar, into a change of visible date. The
 * pager then animates to it on its own, since it follows the visible date.
 */
@Composable
fun ApplyJumpRequests(visibleDayState: VisibleDayState) {
    LaunchedEffect(visibleDayState) {
        for (request in visibleDayState.jumpCommand) visibleDayState.updateVisibleDate(request.date)
    }
}

/** Like [ApplyJumpRequests], also centring [timelineState] on the current time when asked to. */
@Composable
fun ApplyJumpRequests(visibleDayState: VisibleDayState, timelineState: TimelineState) {
    val timeZone = LocalTimeZone.current
    val density = LocalDensity.current

    LaunchedEffect(visibleDayState, timelineState, timeZone, density) {
        var centering: Job? = null
        for (request in visibleDayState.jumpCommand) {
            visibleDayState.updateVisibleDate(request.date)
            if (!request.toCurrentTime) continue

            val now = Clock.System.now().toLocalDateTime(timeZone).time
            centering?.cancel()
            // In its own job, so a user gesture interrupting the scroll doesn't stop the requests from being handled.
            centering = launch { timelineState.animateScrollToCenter(now.hour * MINUTES_PER_HOUR + now.minute, density) }
        }
    }
}
