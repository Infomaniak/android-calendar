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

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext

// Glance doesn't measure its texts, so the widget estimates their heights from the font's metrics, checked against drawn
// widgets, and measures their lines (measuringLineCounter).
// A line is 1.172 em high, and a TextView keeps 0.155 em of font padding above its first line and below its last. The
// pixel its height is rounded to is left out: a fraction of a dp, it only eats into the card's padding.
private const val LineHeight = 1.172f
private const val FontPadding = 0.155f
/** This font size in dp, scaled like the widget's texts by the user's font size. */
@Composable
internal fun TextUnit.toScaledDp(): Dp {
    val displayMetrics = LocalContext.current.resources.displayMetrics
    return (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, displayMetrics) / displayMetrics.density).dp
}

/** The weight added to the fonts by the user's bold text setting, which only exists from API 31. */
internal val Configuration.fontWeightAdjustmentCompat: Int
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) fontWeightAdjustment else 0

/** The height of a text of [lines] lines at [fontSize], already scaled to dp. */
internal fun textHeight(fontSize: Dp, lines: Int): Dp = when {
    lines <= 0 -> 0.dp
    else -> fontSize * (LineHeight * lines + FontPadding)
}

/**
 * Counts lines like a launcher lays the widget's texts out: a TextView of the device's default theme, whose typeface,
 * line breaking and hyphenation Glance's texts keep, the user's bold text setting included, made bold like the title's
 * style.
 */
internal fun measuringLineCounter(context: Context): NextEventLineCounter {
    val density = context.resources.displayMetrics.density
    // A configuration context, as the app's isn't one a view may be built from.
    val configurationContext = context.createConfigurationContext(context.resources.configuration)
    val textView = TextView(ContextThemeWrapper(configurationContext, android.R.style.Theme_DeviceDefault))
    val basePaint = textView.paint
    val breakStrategy = textView.breakStrategy
    val hyphenationFrequency = textView.hyphenationFrequency
    return NextEventLineCounter { text, fontSize, width, isBold ->
        val widthPx = (width.value * density).toInt()
        if (widthPx <= 0) return@NextEventLineCounter 1
        val paint = TextPaint(basePaint).apply {
            textSize = fontSize.value * density
            // The TextView's typeface already carries the user's bold text setting, which Glance's texts keep too.
            val baseTypeface = basePaint.typeface
            typeface = if (isBold && baseTypeface?.isBold != true) Typeface.create(baseTypeface, Typeface.BOLD) else baseTypeface
        }
        StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
            .setBreakStrategy(breakStrategy)
            .setHyphenationFrequency(hyphenationFrequency)
            .build()
            .lineCount
    }
}
