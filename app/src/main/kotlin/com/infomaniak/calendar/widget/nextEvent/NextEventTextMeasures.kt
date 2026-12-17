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
import android.text.StaticLayout
import android.text.TextPaint
import com.infomaniak.calendar.widget.launcherTextView
import com.infomaniak.calendar.widget.orBold

/**
 * Counts lines like a launcher lays the widget's texts out: a TextView of the device's default theme, whose typeface,
 * line breaking and hyphenation Glance's texts keep, the user's bold text setting included, made bold like the title's
 * style.
 */
internal fun measuringLineCounter(context: Context): NextEventLineCounter {
    val density = context.resources.displayMetrics.density
    val textView = launcherTextView(context)
    val basePaint = textView.paint
    val breakStrategy = textView.breakStrategy
    val hyphenationFrequency = textView.hyphenationFrequency
    return NextEventLineCounter { text, fontSize, width, isBold ->
        val widthPx = (width.value * density).toInt()
        if (widthPx <= 0) return@NextEventLineCounter 1
        val paint = TextPaint(basePaint).apply {
            textSize = fontSize.value * density
            // The TextView's typeface already carries the user's bold text setting, which Glance's texts keep too.
            typeface = basePaint.typeface.orBold(isBold)
        }
        StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
            .setBreakStrategy(breakStrategy)
            .setHyphenationFrequency(hyphenationFrequency)
            .build()
            .lineCount
    }
}
