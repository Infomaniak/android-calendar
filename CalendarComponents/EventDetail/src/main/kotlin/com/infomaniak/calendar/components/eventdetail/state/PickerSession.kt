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
package com.infomaniak.calendar.components.eventdetail.state

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

/**
 * Keeps the initial duration because a wheel picks every row it passes. Otherwise, the duration shrinks to zero
 * as the start and end meet.
 */
internal class PickerSession(
    private val state: DateAndTimeState,
    private val entry: DateAndTimeState.Entry,
    private val isTyping: Boolean = false,
) {
    private var initialRange = state.range()
    private var previousRange = initialRange

    fun pickDate(date: LocalDate) = pick { entry.date = date }

    fun pickTime(time: LocalTime) = pick { entry.time = time }

    private fun pick(change: () -> Unit) = with(state) {
        val currentRange = range()
        if (currentRange != previousRange) initialRange = currentRange

        // Undoes the prefix's corrections because each typed value replaces the previous one.
        if (isTyping) restore(initialRange)

        entry.edit(initialRange, change)
        previousRange = range()
    }
}

private fun DateAndTimeState.range() = start.instant to end.instant

private fun DateAndTimeState.restore(range: Pair<Instant, Instant>) {
    start.instant = range.first
    end.instant = range.second
}
