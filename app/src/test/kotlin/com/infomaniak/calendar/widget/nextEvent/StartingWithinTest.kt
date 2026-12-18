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

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class StartingWithinTest {

    @Test
    fun `a first value in time is emitted as is, null included`() = runBlocking {
        assertEquals(listOf("a", "b"), flowOf("a", "b").startingWithin(5.seconds, fallback = { "fallback" }).toList())
        assertEquals(listOf(null, "b"), flowOf(null, "b").startingWithin(5.seconds, fallback = { "fallback" }).toList())
    }

    @Test
    fun `a late first value comes after the fallback, as do the next ones`() = runBlocking {
        val release = CompletableDeferred<Unit>()
        val values = flow {
            release.await()
            emit("late")
            emit("later")
        }

        val emitted = mutableListOf<String>()
        withTimeout(5.seconds) {
            values.startingWithin(50.milliseconds, fallback = { "fallback" }).collect { value ->
                emitted += value
                release.complete(Unit)
            }
        }

        assertEquals(listOf("fallback", "late", "later"), emitted)
    }

    @Test
    fun `a flow never emitting still gives the fallback in time`() = runBlocking {
        val first = withTimeout(5.seconds) {
            flow<String> { awaitCancellation() }.startingWithin(50.milliseconds, fallback = { "fallback" }).take(1).toList()
        }

        assertEquals(listOf("fallback"), first)
    }

    @Test
    fun `a flow ending without value gives the fallback`() = runBlocking {
        assertEquals(listOf("fallback"), flowOf<String>().startingWithin(5.seconds, fallback = { "fallback" }).toList())
    }
}
