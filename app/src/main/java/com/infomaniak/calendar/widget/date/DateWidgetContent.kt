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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatFullDateWithYear
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatStandaloneShortDayName
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatStandaloneShortMonthName
import com.infomaniak.calendar.ui.theme.CalendarTypography
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import com.infomaniak.calendar.widget.fontWeightAdjustmentCompat
import com.infomaniak.calendar.widget.toScaledDp
import com.infomaniak.calendar.widget.toUnscaledSp
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.datetime.LocalDate

/**
 * The weekday and month line's style, Figma's `headline/large-emphasized`. Glance only takes its font size from it,
 * scaled by the font scale unless the widget is too small for it, its weight being [HeaderFontWeight]: it can't set
 * the line height or the tracking (0, Glance's default), and the launcher's font, which the texts are measured with,
 * stands for the family.
 */
private val HeaderTextStyle = CalendarTypography.headlineLargeEmphasized

/** [HeaderTextStyle]'s Medium weight, as Glance's own [FontWeight]: Compose's can't be passed to Glance. */
private val HeaderFontWeight = FontWeight.Medium

/** Below this width or height, about a single cell, the widget gets smaller margins. */
private val DateWidgetRegularSize = 100.dp

/**
 * The date widget: the abbreviated weekday and month over the day of the month, as large as the widget allows, the
 * whole widget opening [onClick].
 */
@Composable
fun DateWidgetContent(today: LocalDate, onClick: Action, modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val size = LocalSize.current
    val padding = if (minOf(size.width, size.height) < DateWidgetRegularSize) EsdsTheme.spacing.sm else EsdsTheme.spacing.md
    val backgroundModifier = modifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(
            imageProvider = ImageProvider(R.drawable.widget_background),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.surface),
        )
        .clickable(onClick = onClick, rippleOverride = R.drawable.widget_background_ripple)

    val configuration = context.resources.configuration
    val locale = configuration.locales[0]
    val weekday = today.formatStandaloneShortDayName(locale)
    val month = today.formatStandaloneShortMonthName(locale)
    val day = today.day.toString()
    val fullDate = today.formatFullDateWithYear(locale)
    // Built again with the settings it measures with, as the context's resources change in place.
    val measurer = remember(context, configuration.fontScale, configuration.fontWeightAdjustmentCompat, configuration.densityDpi) {
        measuringTextWidth(context)
    }
    // The weekday and month are Medium, measured bold so a wider launcher font never clips them.
    val sizes = dateWidgetTextSizes(
        width = size.width,
        height = size.height,
        padding = padding,
        headerFontSize = HeaderTextStyle.fontSize.toScaledDp(),
        headerWidthPerFontSize = measurer.widthPerFontSize(weekday, isBold = true) +
            measurer.widthPerFontSize(month, isBold = true),
        dayWidthPerFontSize = measurer.widthPerFontSize(day, isBold = false),
    )
    val headerFontSize = sizes.headerFontSize.toUnscaledSp()

    Column(
        modifier = backgroundModifier
            .padding(padding)
            .semantics { contentDescription = fullDate },
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = weekday,
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = headerFontSize, fontWeight = HeaderFontWeight),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(sizes.headerGap))
            Text(
                text = month,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = headerFontSize, fontWeight = HeaderFontWeight),
                maxLines = 1,
            )
        }
        Text(
            text = day,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = sizes.dayFontSize.toUnscaledSp(),
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

//region Previews
private val PreviewToday = LocalDate(2026, 12, 21)

@Composable
private fun PreviewContent(today: LocalDate = PreviewToday) {
    CalendarWidgetTheme {
        DateWidgetContent(today = today, onClick = actionStartActivity<MainActivity>())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 150, heightDp = 150)
@Composable
private fun SquarePreview() = PreviewContent()

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 70, heightDp = 70)
@Composable
private fun SingleCellPreview() = PreviewContent()

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
private fun WidePreview() = PreviewContent()

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 250)
@Composable
private fun TallPreview() = PreviewContent()
//endregion
