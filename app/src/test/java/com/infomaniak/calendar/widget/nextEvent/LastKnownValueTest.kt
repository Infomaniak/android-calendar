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

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class LastKnownValueTest {

    @Test
    fun `a value read too late for one observation starts the next one of the same key`() = runBlocking {
        val lastKnown = LastKnownValue<String, String?>()
        fun observe(key: String): Flow<String?> {
            return lastKnown.recording(key, slowRead("url of $key")).startingWithin(Timeout) { lastKnown.of(key) }
        }

        // The persistent observation, first shown without the value, then with it once read.
        assertEquals(listOf(null, "url of a"), observe("a").take(2).toList())

        // A refresh's own observation is just as slow, but starts from the value read before.
        assertEquals("url of a", observe("a").first())
        assertNull(observe("b").first())
    }

    @Test
    fun `only the last key's value is kept, a null one included`() = runBlocking {
        val lastKnown = LastKnownValue<String, String?>()

        lastKnown.recording("a", flow { emit("url") }).toList()
        lastKnown.recording("b", flow { emit("other url") }).toList()
        assertNull(lastKnown.of("a"))
        assertEquals("other url", lastKnown.of("b"))

        lastKnown.recording("b", flow { emit(null) }).toList()
        assertNull(lastKnown.of("b"))
    }

    @Test
    fun `a forgotten key starts again from nothing, another key's value stays`() = runBlocking {
        val lastKnown = LastKnownValue<String, String?>()

        lastKnown.recording("a", flow { emit("removed url") }).toList()
        lastKnown.forget("b")
        assertEquals("removed url", lastKnown.of("a"))

        lastKnown.forget("a")
        assertNull(lastKnown.of("a"))
    }

    // A read always slower than the timeout, which then keeps observing.
    private fun slowRead(value: String) = flow {
        delay(Timeout * 3)
        emit(value)
        awaitCancellation()
    }

    private companion object {
        val Timeout = 50.milliseconds
    }
}
