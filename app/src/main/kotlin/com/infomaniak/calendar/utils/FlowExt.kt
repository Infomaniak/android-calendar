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
package com.infomaniak.calendar.utils

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Leading-edge throttle: emits a value only if [cooldown] has elapsed since the last emitted one was fully collected, dropping
 * the others.
 *
 * The cooldown starts once the downstream has finished handling a value, so a value buffered upstream while a slow collector
 * was busy is dropped instead of being handled right after it, however long that took.
 *
 * Values matching [bypassCooldown] are always emitted and restart the cooldown.
 */
fun <T> Flow<T>.discardOnCooldown(
    cooldown: Duration,
    timeSource: TimeSource = TimeSource.Monotonic,
    bypassCooldown: (T) -> Boolean = { false },
): Flow<T> = flow {
    var cooldownStart: TimeMark? = null
    collect { value ->
        if (!bypassCooldown(value) && cooldownStart?.let { it.elapsedNow() < cooldown } == true) return@collect
        emit(value)
        cooldownStart = timeSource.markNow()
    }
}
