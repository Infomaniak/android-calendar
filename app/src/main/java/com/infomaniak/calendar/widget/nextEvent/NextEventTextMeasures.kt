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

import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext
import kotlin.math.ceil

// Glance can't measure its texts, so the widget estimates them from Roboto's metrics, checked against drawn widgets.
// A line is 1.172 em high, and a TextView keeps 0.155 em of font padding above its first line and below its last. The
// pixel its height is rounded to is left out: a fraction of a dp, it only eats into the card's padding.
private const val LineHeight = 1.172f
private const val FontPadding = 0.155f
// Wider than Roboto's average characters, so a text rather gets a line too many than too few.
private const val CharWidth = 0.55f
private const val BoldCharWidth = 0.6f

/** This font size in dp, scaled like the widget's texts by the user's font size. */
@Composable
internal fun TextUnit.toScaledDp(): Dp {
    val displayMetrics = LocalContext.current.resources.displayMetrics
    return (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, displayMetrics) / displayMetrics.density).dp
}

/** The height of a text of [lines] lines at [fontSize], already scaled to dp. */
internal fun textHeight(fontSize: Dp, lines: Int): Dp = when {
    lines <= 0 -> 0.dp
    else -> fontSize * (LineHeight * lines + FontPadding)
}

/** The lines [text] takes at [fontSize] in a [width] wide text, estimated from its length. */
internal fun estimatedLines(text: String, fontSize: Dp, width: Dp, isBold: Boolean = false): Int {
    if (width <= 0.dp) return 1
    val textWidth = fontSize * (if (isBold) BoldCharWidth else CharWidth) * text.length
    return ceil(textWidth / width).toInt().coerceAtLeast(1)
}
