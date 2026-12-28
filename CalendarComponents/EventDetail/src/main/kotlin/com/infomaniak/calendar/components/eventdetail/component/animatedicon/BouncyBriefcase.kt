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
package com.infomaniak.calendar.components.eventdetail.component.animatedicon

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview

/** A briefcase whose flap opens, as its clasp rises, when [isOpened]. */
@Composable
internal fun BouncyBriefcase(isOpened: Boolean, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    BouncyIcon(isToggled = isOpened, iconPath = ::briefcasePath, modifier = modifier, tint = tint)
}

private fun briefcasePath(progress: Float): Path {
    val t = progress.coerceAtLeast(0f)
    val p = ClosedFlap.zip(OpenFlap) { closed, open -> lerp(closed, open, t) }

    return Path().apply {
        // Handle
        moveTo(8f, 6f)
        lineTo(8f, 4f)
        cubicTo(8f, 2.895f, 8.895f, 2f, 10f, 2f)
        lineTo(14f, 2f)
        cubicTo(15.105f, 2f, 16f, 2.895f, 16f, 4f)
        lineTo(16f, 6f)

        // Body, its sides joining the flap wherever its edges are
        val leftTop = yAtX(2f, p[11], p[12], p[13], p[14])
        val rightTop = yAtX(22f, p[8], p[9], p[10], p[11])
        moveTo(2f, leftTop)
        lineTo(2f, 18f)
        cubicTo(2f, 19.105f, 2.895f, 20f, 4f, 20f)
        lineTo(20f, 20f)
        cubicTo(21.105f, 20f, 22f, 19.105f, 22f, 18f)
        lineTo(22f, rightTop)

        // Flap
        moveTo(p[0])
        lineTo(p[1])
        cubicTo(p[2], p[3], p[4])
        lineTo(p[5])
        cubicTo(p[6], p[7], p[8])
        cubicTo(p[9], p[10], p[11])
        cubicTo(p[12], p[13], p[14])
        cubicTo(p[15], p[16], p[17])
        lineTo(p[18])
        cubicTo(p[19], p[20], p[21])
        close()

        // Clasp
        val claspY = 12f + (9.5f - 12f) * t
        moveTo(12f, claspY)
        lineTo(12.01f, claspY)
    }
}

/** The y of the cubic Bézier curve from [p0] to [p3] where it crosses [x], the curve going one way along x. */
private fun yAtX(x: Float, p0: Offset, p1: Offset, p2: Offset, p3: Offset): Float {
    fun point(s: Float): Offset {
        val u = 1f - s
        return p0 * (u * u * u) + p1 * (3f * u * u * s) + p2 * (3f * u * s * s) + p3 * (s * s * s)
    }

    val isDecreasing = p3.x < p0.x
    var low = 0f
    var high = 1f
    repeat(24) {
        val mid = (low + high) / 2f
        if ((point(mid).x > x) == isDecreasing) low = mid else high = mid
    }

    return point((low + high) / 2f).y
}

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)
private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)
private fun Path.cubicTo(control1: Offset, control2: Offset, end: Offset) {
    cubicTo(control1.x, control1.y, control2.x, control2.y, end.x, end.y)
}

private val ClosedFlap = listOf(
    Offset(4f, 6f), Offset(20f, 6f),
    Offset(21.105f, 6f), Offset(22f, 6.895f), Offset(22f, 8f),
    Offset(22f, 13f),
    Offset(22f, 13f), Offset(22f, 13f), Offset(22f, 13f),
    Offset(19.033f, 14.959f), Offset(15.556f, 16.003f), Offset(12f, 16.003f),
    Offset(8.444f, 16.003f), Offset(4.967f, 14.959f), Offset(2f, 13f),
    Offset(2f, 13f), Offset(2f, 13f), Offset(2f, 13f),
    Offset(2f, 8f),
    Offset(2f, 6.895f), Offset(2.895f, 6f), Offset(4f, 6f),
)

private val OpenFlap = listOf(
    Offset(4.5f, 6f), Offset(19.5f, 6f),
    Offset(20.35f, 6f), Offset(21.05f, 6.42f), Offset(21.48f, 7.2f),
    Offset(22.7f, 9.43f),
    Offset(23.02f, 10.01f), Offset(22.95f, 10.45f), Offset(22.4f, 10.7f),
    Offset(18.9333f, 12.2667f), Offset(15.4667f, 13.05f), Offset(12f, 13.05f),
    Offset(8.5333f, 13.05f), Offset(5.0667f, 12.2667f), Offset(1.6f, 10.7f),
    Offset(1.05f, 10.45f), Offset(0.98f, 10.01f), Offset(1.3f, 9.43f),
    Offset(2.52f, 7.2f),
    Offset(2.95f, 6.42f), Offset(3.65f, 6f), Offset(4.5f, 6f),
)

/** Run it in interactive mode and toggle it to see the briefcase animate. */
@Preview
@Composable
private fun Preview() {
    var isOpened by remember { mutableStateOf(true) }
    MaterialTheme {
        Surface {
            Column {
                BouncyBriefcase(isOpened)
                Button(onClick = { isOpened = !isOpened }) { Text("Toggle") }
            }
        }
    }
}
