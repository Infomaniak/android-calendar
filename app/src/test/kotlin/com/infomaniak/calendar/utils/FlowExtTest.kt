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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class FlowExtTest {

    private val timeSource = TestTimeSource()

    @Test
    fun `first value is emitted immediately`() = runTest {
        assertEquals(listOf(1), flowOf(1).discardOnCooldown(1.minutes, timeSource).toList())
    }

    @Test
    fun `values during the cooldown are dropped and do not extend it`() = runTest(UnconfinedTestDispatcher()) {
        val source = MutableSharedFlow<Int>()
        val received = mutableListOf<Int>()
        backgroundScope.launch { source.discardOnCooldown(1.minutes, timeSource).collect { received += it } }

        source.emit(1)
        timeSource += 59.seconds
        source.emit(2)
        timeSource += 1.seconds
        source.emit(3)

        assertEquals(listOf(1, 3), received)
    }

    @Test
    fun `a value after the cooldown is accepted and restarts it`() = runTest(UnconfinedTestDispatcher()) {
        val source = MutableSharedFlow<Int>()
        val received = mutableListOf<Int>()
        backgroundScope.launch { source.discardOnCooldown(1.minutes, timeSource).collect { received += it } }

        source.emit(1)
        timeSource += 1.minutes
        source.emit(2)
        timeSource += 30.seconds
        source.emit(3)

        assertEquals(listOf(1, 2), received)
    }

    @Test
    fun `a value buffered while the collector is busy is dropped even if the work outlasted the cooldown`() = runTest {
        val source = MutableSharedFlow<Int>(extraBufferCapacity = 1)
        val received = mutableListOf<Int>()
        backgroundScope.launch {
            source.discardOnCooldown(1.minutes, timeSource).collect {
                received += it
                if (it == 1) {
                    source.emit(2) // Requested while busy
                    timeSource += 2.minutes // The work outlasts the cooldown
                }
            }
        }
        testScheduler.runCurrent()

        source.emit(1)
        testScheduler.runCurrent()

        assertEquals(listOf(1), received)
    }

    @Test
    fun `a bypassing value is emitted during the cooldown and restarts it`() = runTest(UnconfinedTestDispatcher()) {
        val source = MutableSharedFlow<Int>()
        val received = mutableListOf<Int>()
        backgroundScope.launch {
            source.discardOnCooldown(1.minutes, timeSource, bypassCooldown = { it == 2 }).collect { received += it }
        }

        source.emit(1)
        timeSource += 30.seconds
        source.emit(2)
        timeSource += 59.seconds
        source.emit(3)

        assertEquals(listOf(1, 2), received)
    }
}
