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
package com.infomaniak.calendar.components.event.component

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class CardStripesTest {

    @Test
    fun `nothing is drawn without width nor spacing`() {
        var lines = 0

        CardStripes.forEachLine(
            width = 100f,
            height = 100f,
            stripeWidth = 0f,
            spacing = 0f,
        ) { _, _, _, _ -> lines++ }

        assertEquals(0, lines)
    }

    @Test
    fun `stripes are 12 apart along their perpendicular`() {
        val starts = mutableListOf<Pair<Float, Float>>()
        CardStripes.forEachLine(
            width = 100f,
            height = 100f,
            stripeWidth = 8f,
            spacing = 4f,
        ) { startX, startY, _, _ -> starts += startX to startY }

        val angle = Math.toRadians(CardStripes.RotationDegrees.toDouble())
        val perpendicularX = -sin(angle).toFloat()
        val perpendicularY = cos(angle).toFloat()
        val distance = (starts[1].first - starts[0].first) * perpendicularX +
            (starts[1].second - starts[0].second) * perpendicularY

        assertEquals(12f, distance, 0.01f)
    }
}
