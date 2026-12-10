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
package com.infomaniak.calendar.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.LocalContext

// Glance doesn't measure its texts, so the widgets estimate their heights from the font's metrics, checked against drawn
// widgets, and measure their lines or widths with a launcher-like TextView (launcherTextView).
// A line is 1.172 em high, and a TextView keeps 0.155 em of font padding above its first line and below its last. The
// pixel its height is rounded to is left out: a fraction of a dp, it only eats into the widget's padding.
private const val LineHeight = 1.172f
private const val FontPadding = 0.155f

/** This font size in dp, scaled like the widget's texts by the user's font size. */
@Composable
internal fun TextUnit.toScaledDp(): Dp {
    val displayMetrics = LocalContext.current.resources.displayMetrics
    return (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, displayMetrics) / displayMetrics.density).dp
}

/** The font size drawing a text at this size in dp whatever the font scale, the inverse of [toScaledDp]. */
@Composable
internal fun Dp.toUnscaledSp(): TextUnit {
    val resources = LocalContext.current.resources
    val displayMetrics = resources.displayMetrics
    // From API 34, large fonts are scaled less than small ones: only the platform can invert its own curve.
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        TypedValue.deriveDimension(TypedValue.COMPLEX_UNIT_SP, value * displayMetrics.density, displayMetrics).sp
    } else {
        (value / resources.configuration.fontScale).sp
    }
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
 * A TextView of the device's default theme, like the ones a launcher draws the widgets' texts with: Glance's texts keep
 * its typeface (the user's bold text setting included), line breaking and hyphenation.
 */
internal fun launcherTextView(context: Context): TextView {
    // A configuration context, as the app's isn't one a view may be built from.
    val configurationContext = context.createConfigurationContext(context.resources.configuration)
    return TextView(ContextThemeWrapper(configurationContext, android.R.style.Theme_DeviceDefault))
}

/** This typeface, made bold for [isBold] unless it already is, e.g. by the user's bold text setting. */
internal fun Typeface?.orBold(isBold: Boolean): Typeface? {
    return if (isBold && this?.isBold != true) Typeface.create(this, Typeface.BOLD) else this
}
