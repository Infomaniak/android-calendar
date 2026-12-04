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
package com.infomaniak.calendar.widget.nextEvent

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * This flow, emitting [fallback]'s value first when its own first value takes longer than [timeout], then all its values
 * as they come. [fallback] also ends a flow completing without any value.
 */
internal fun <T> Flow<T>.startingWithin(timeout: Duration, fallback: () -> T): Flow<T> {
    val upstream = this
    return flow {
        coroutineScope {
            val values = upstream.produceIn(this)
            val first = withTimeoutOrNull(timeout) { values.receiveCatching() }
            emit(if (first?.isSuccess == true) first.getOrThrow() else fallback())
            for (value in values) emit(value)
        }
    }
}
