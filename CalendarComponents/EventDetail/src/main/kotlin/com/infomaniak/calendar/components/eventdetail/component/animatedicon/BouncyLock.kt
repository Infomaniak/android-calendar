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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview

/** A padlock whose shackle swings open when [isUnlocked]. */
@Composable
internal fun BouncyLock(isUnlocked: Boolean, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    BouncyIcon(isToggled = isUnlocked, iconPath = ::lockPath, modifier = modifier, tint = tint)
}

private fun lockPath(progress: Float): Path {
    val t = progress.coerceIn(0f, 1.15f)
    fun point(locked: Offset, unlocked: Offset) = lerp(locked, unlocked, t)
    fun Path.cubicTo(control1: Offset, control2: Offset, end: Offset) {
        cubicTo(control1.x, control1.y, control2.x, control2.y, end.x, end.y)
    }

    return Path().apply {
        addRoundRect(RoundRect(left = 3f, top = 11f, right = 21f, bottom = 22f, cornerRadius = CornerRadius(2f)))

        moveTo(7f, 11f)
        lineTo(7f, 7f)
        cubicTo(
            point(Offset(7f, 5.6193f), Offset(6.9988f, 5.7602f)),
            point(Offset(7.5596f, 4.3693f), Offset(7.4583f, 4.564f)),
            point(Offset(8.4645f, 3.4645f), Offset(8.2894f, 3.6438f)),
        )
        cubicTo(
            point(Offset(9.3693f, 2.5596f), Offset(9.1205f, 2.7236f)),
            point(Offset(10.6193f, 2f), Offset(10.2638f, 2.1451f)),
            point(Offset(12f, 2f), Offset(11.4975f, 2.0204f)),
        )
        cubicTo(
            point(Offset(13.3807f, 2f), Offset(12.7312f, 1.8958f)),
            point(Offset(14.6307f, 2.5596f), Offset(13.9671f, 2.2341f)),
            point(Offset(15.5355f, 3.4645f), Offset(14.9655f, 2.9695f)),
        )
        cubicTo(
            point(Offset(16.4404f, 4.3693f), Offset(15.9638f, 3.7049f)),
            point(Offset(17f, 5.6193f), Offset(16.6533f, 4.785f)),
            point(Offset(17f, 7f), Offset(16.9f, 6f)),
        )
        val legEnd = point(Offset(17f, 11f), Offset(16.9f, 6f))
        lineTo(legEnd.x, legEnd.y)
    }
}

/** Run it in interactive mode and toggle it to see the lock animate. */
@Preview
@Composable
private fun Preview() {
    var isUnlocked by remember { mutableStateOf(true) }
    MaterialTheme {
        Surface {
            Column {
                BouncyLock(isUnlocked)
                Button(onClick = { isUnlocked = !isUnlocked }) { Text("Toggle") }
            }
        }
    }
}
