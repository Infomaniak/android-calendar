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
// Character widths in em, rounded up from Roboto's (0.562 em digits, about 0.5 em lowercase letters, 0.65 em capitals,
// 1 em ideographs), so a text rather gets a line too many than too few. Bold is about 8 % wider.
private const val SpaceWidth = 0.25f
private const val NarrowPunctuationWidth = 0.3f
private const val DigitWidth = 0.57f
private const val LowercaseWidth = 0.55f
private const val UppercaseWidth = 0.7f
private const val OtherWidth = 0.6f
private const val WideWidth = 1f
private const val BoldFactor = 1.1f
private const val NarrowPunctuation = ".,:;'|!-"
// From CJK radicals on, Basic Multilingual Plane characters are full-width ideographs, kana or hangul.
private const val FirstWideChar = '\u2E80'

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

/**
 * The lines [text] takes at [fontSize] in a [width] wide text: each of its lines, between its explicit line breaks, wraps
 * as its characters' estimated widths need.
 */
internal fun estimatedLines(text: String, fontSize: Dp, width: Dp, isBold: Boolean = false): Int {
    if (width <= 0.dp) return 1
    val factor = if (isBold) BoldFactor else 1f
    return text.lines().sumOf { line ->
        val lineWidth = fontSize * factor * line.fold(0f) { sum, char -> sum + char.estimatedWidth() }
        ceil(lineWidth / width).toInt().coerceAtLeast(1)
    }
}

private fun Char.estimatedWidth(): Float = when {
    isWhitespace() -> SpaceWidth
    this in NarrowPunctuation -> NarrowPunctuationWidth
    isDigit() -> DigitWidth
    this >= FirstWideChar && !isSurrogate() -> WideWidth
    isUpperCase() -> UppercaseWidth
    isLetter() -> LowercaseWidth
    else -> OtherWidth
}
