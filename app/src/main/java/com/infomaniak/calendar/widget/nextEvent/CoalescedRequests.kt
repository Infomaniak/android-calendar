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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet

/**
 * Requests to run some work, coalesced: [process] runs it one time after another, each run covering every request made
 * before it began, so requests made during a run lead to a single next run rather than one each.
 */
internal class CoalescedRequests {
    private val requestedCount = MutableStateFlow(0L)
    private val completedCount = MutableStateFlow(0L)

    fun request() {
        requestedCount.updateAndGet { it + 1 }
    }

    /** Requests a run and waits for it, or for a later one, to complete. */
    suspend fun requestAndAwait() {
        val request = requestedCount.updateAndGet { it + 1 }
        completedCount.first { it >= request }
    }

    /** Runs [work] once, then again whenever requested. Exceptions thrown by [work] end the processing. */
    suspend fun process(work: suspend () -> Unit): Nothing = requestedCount.collect { request ->
        try {
            work()
        } finally {
            completedCount.value = request
        }
    }
}
