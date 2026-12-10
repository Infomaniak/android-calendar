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
package com.infomaniak.calendar.components.foundation.utils.timeFormatter

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Tests [formatAllDayOffset]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AllDayReminderOffsetTest {
    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun `the day itself reads On the day at the time`() {
        assertEquals("On the day at 09:00 AM", allDayText(9.hours))
    }

    @Test
    fun `midnight of the day itself`() {
        assertEquals("On the day at 12:00 AM", allDayText(Duration.ZERO))
    }

    @Test
    fun `a day before at a time`() {
        assertEquals("1 day before at 09:00 AM", allDayText(-1.days + 9.hours))
    }

    @Test
    fun `several days before at a time`() {
        assertEquals("3 days before at 05:30 PM", allDayText(-3.days + 17.hours + 30.minutes))
    }

    @Test
    fun `a week before at a time`() {
        assertEquals("1 week before at 09:00 AM", allDayText(-7.days + 9.hours))
    }

    @Test
    fun `a whole number of days before at midnight`() {
        assertEquals("2 days before at 12:00 AM", allDayText(-2.days))
    }

    @Test
    fun `a time late the evening before`() {
        assertEquals("1 day before at 11:59 PM", allDayText(-1.days + 23.hours + 59.minutes))
    }

    @Test
    fun `days after at a time`() {
        assertEquals("2 days after at 09:00 AM", allDayText(2.days + 9.hours))
    }

    @Test
    fun `an offset of whole days after does not crash`() {
        assertEquals("3 days after at 12:00 AM", allDayText(3.days))
    }

    @Test
    fun `a week after at a time`() {
        assertEquals("1 week after at 09:00 AM", allDayText(7.days + 9.hours))
    }

    private fun allDayText(offset: Duration): String {
        var text: String? = null
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.setContent { text = offset.formatAllDayOffset() }
        shadowOf(Looper.getMainLooper()).idle()

        return checkNotNull(text) { "Nothing was composed" }
    }
}
