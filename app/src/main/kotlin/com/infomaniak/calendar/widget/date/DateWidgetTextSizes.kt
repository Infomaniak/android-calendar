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
package com.infomaniak.calendar.widget.date

import android.content.Context
import android.text.TextPaint
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.widget.launcherTextView
import com.infomaniak.calendar.widget.orBold
import com.infomaniak.calendar.widget.textHeight

/** The largest font size the day number gets. */
internal val DateWidgetDayMaxFontSize = 112.dp

/** The share of the inner height the weekday and month line may take, so the day number always stays the largest. */
internal const val DateWidgetHeaderMaxHeightFraction = 0.3f
// The space between the weekday and the month, in em of their font size.
private const val HeaderGapEm = 0.25f
// Left free beside the texts, in case the launcher's font lays them out a bit wider than measured.
private val TextWidthMargin = 2.dp
// The font size texts are measured at: large enough for their width ratio to be precise.
private const val MeasuredTextSizePx = 100f

/** The widths of the widget's texts per dp of font size, as a launcher draws them. */
internal fun interface DateWidgetTextMeasurer {
    fun widthPerFontSize(text: String, isBold: Boolean): Float
}

/** Measures texts with a launcher-like TextView's paint, the user's bold text setting included. */
internal fun measuringTextWidth(context: Context): DateWidgetTextMeasurer {
    val basePaint = launcherTextView(context).paint
    return DateWidgetTextMeasurer { text, isBold ->
        val paint = TextPaint(basePaint).apply {
            textSize = MeasuredTextSizePx
            typeface = basePaint.typeface.orBold(isBold)
        }
        paint.measureText(text) / MeasuredTextSizePx
    }
}

/** The font sizes of the widget's texts, in dp, and the gap between the weekday and the month. */
internal data class DateWidgetTextSizes(val headerFontSize: Dp, val headerGap: Dp, val dayFontSize: Dp)

/**
 * Fits the texts in a widget of [width] × [height] with [padding] on each side: the weekday and month line at
 * [headerFontSize] (already scaled by the font scale) unless it doesn't fit, then the day number as large as the
 * height left allows, up to [DateWidgetDayMaxFontSize]. [headerWidthPerFontSize] is the weekday's and month's widths
 * added, [dayWidthPerFontSize] the day number's, both per dp of font size.
 */
internal fun dateWidgetTextSizes(
    width: Dp,
    height: Dp,
    padding: Dp,
    headerFontSize: Dp,
    headerWidthPerFontSize: Float,
    dayWidthPerFontSize: Float,
): DateWidgetTextSizes {
    val innerWidth = (width - padding * 2 - TextWidthMargin).coerceAtLeast(0.dp)
    val innerHeight = (height - padding * 2).coerceAtLeast(0.dp)
    val header = fittingFontSize(
        preferred = headerFontSize,
        widthPerFontSize = headerWidthPerFontSize + HeaderGapEm,
        maxWidth = innerWidth,
        maxHeight = innerHeight * DateWidgetHeaderMaxHeightFraction,
    )
    val day = fittingFontSize(
        preferred = DateWidgetDayMaxFontSize,
        widthPerFontSize = dayWidthPerFontSize,
        maxWidth = innerWidth,
        maxHeight = innerHeight - textHeight(header, lines = 1),
    )
    return DateWidgetTextSizes(headerFontSize = header, headerGap = header * HeaderGapEm, dayFontSize = day)
}

/** The largest font size up to [preferred] whose single line fits in [maxWidth] × [maxHeight]. */
private fun fittingFontSize(preferred: Dp, widthPerFontSize: Float, maxWidth: Dp, maxHeight: Dp): Dp {
    val byWidth = if (widthPerFontSize > 0f) maxWidth / widthPerFontSize else preferred
    val byHeight = maxHeight / textHeight(1.dp, lines = 1).value
    return minOf(preferred, byWidth, byHeight).coerceAtLeast(0.dp)
}
