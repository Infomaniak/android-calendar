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
package com.infomaniak.calendar.components.foundation.state

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.infomaniak.core.common.utils.today
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

@Composable
@SuppressLint("ComposeMutableParameters")
fun rememberVisibleDayState(
    visibleDate: MutableState<LocalDate> = rememberSaveable { mutableStateOf(Clock.today()) },
): VisibleDayState = remember(visibleDate) { VisibleDayState(_visibleDate = visibleDate) }

@Stable
class VisibleDayState(private val _visibleDate: MutableState<LocalDate>) {
    val visibleDate by _visibleDate

    private val _jumpCommand = Channel<JumpRequest>(Channel.CONFLATED)
    val jumpCommand: ReceiveChannel<JumpRequest> = _jumpCommand

    fun updateVisibleDate(date: LocalDate) {
        _visibleDate.value = date
    }

    /** Requests navigation; the content reports the date it actually reaches. */
    fun jumpTo(date: LocalDate) = _jumpCommand.trySend(JumpRequest(date, toCurrentTime = false))

    /** Like [jumpTo] on [today], also bringing the current time into view in views showing the hours of the day. */
    fun jumpToNow(today: LocalDate) = _jumpCommand.trySend(JumpRequest(today, toCurrentTime = true))
}

/** A request to show [date], centred on the current time in views showing the hours of the day when [toCurrentTime]. */
@Immutable
data class JumpRequest(val date: LocalDate, val toCurrentTime: Boolean)
