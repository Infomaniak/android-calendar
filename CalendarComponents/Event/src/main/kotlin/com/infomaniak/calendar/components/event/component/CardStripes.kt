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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.event.EventItemStatus
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The hatching of a tentative event's card, shared by the calendar views and widgets, which draw it themselves. */
object CardStripes {
    val StripeWidth: Dp = 8.dp
    val StripeSpacing: Dp = 4.dp
    const val RotationDegrees: Float = 45f

    /** Calls [line] with both ends of every stripe crossing a [width] × [height] area. */
    fun forEachLine(
        width: Float,
        height: Float,
        stripeWidth: Float,
        spacing: Float,
        rotationDegrees: Float = RotationDegrees,
        line: (startX: Float, startY: Float, endX: Float, endY: Float) -> Unit,
    ) {
        val step = stripeWidth + spacing
        if (step <= 0f) return
        val angle = Math.toRadians(rotationDegrees.toDouble())
        val directionX = cos(angle).toFloat()
        val directionY = sin(angle).toFloat()
        val halfLength = hypot(width, height)
        var offset = -halfLength
        while (offset <= halfLength) {
            // Each stripe goes through the centre moved along its perpendicular (-sin, cos).
            val baseX = width / 2f - directionY * offset
            val baseY = height / 2f + directionX * offset
            line(
                baseX - directionX * halfLength, baseY - directionY * halfLength,
                baseX + directionX * halfLength, baseY + directionY * halfLength,
            )
            offset += step
        }
    }
}

@Composable
fun Modifier.cardStripes(status: EventItemStatus): Modifier {
    val stripesColor = status.stripesColor()
    return then(if (stripesColor != null) Modifier.diagonalStripes(stripesColor) else Modifier)
}

/**
 * Draws diagonal stripes on top of the existing background, behind the content.
 */
private fun Modifier.diagonalStripes(color: Color, rotationDegrees: Float = 45f): Modifier = drawWithContent {
    val stripeWidth = CardStripes.StripeWidth.toPx()
    CardStripes.forEachLine(
        size.width,
        size.height,
        stripeWidth,
        CardStripes.StripeSpacing.toPx(),
        rotationDegrees,
    ) { startX, startY, endX, endY ->
        drawLine(color, Offset(startX, startY), Offset(endX, endY), strokeWidth = stripeWidth)
    }

    drawContent()
}

@Preview
@Composable
private fun Preview() {
    Box(
        modifier = Modifier
            .size(200.dp)
            .background(Color.Gray)
            .diagonalStripes(Color.DarkGray),
    )
}
