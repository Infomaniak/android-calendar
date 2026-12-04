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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

/**
 * The last value observed for one key at a time, so a new observation of the same key can start from it rather than from
 * nothing while its own first value is late.
 */
internal class LastKnownValue<K, V> {
    @Volatile
    private var last: Pair<K, V>? = null

    /** [values], each kept as the last known one for [key]. */
    fun recording(key: K, values: Flow<V>): Flow<V> = values.onEach { last = key to it }

    /** The last value [recording] saw for [key], `null` when it's another key's. */
    fun of(key: K): V? = last?.takeIf { it.first == key }?.second

    /** Drops the value known for [key], once it no longer holds. */
    fun forget(key: K) {
        if (last?.first == key) last = null
    }
}
