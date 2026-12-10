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

import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.calendar.components.resources.R as RComponents

@Composable
internal fun Header(day: String, isCompact: Boolean, onDayClick: Action, onCreateEventClick: Action) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = day,
            modifier = GlanceModifier.defaultWeight().clickable(onDayClick),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = HeaderFontSize, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        CreateEventButton(size = createEventButtonSize(isCompact), isCompact = isCompact, onClick = onCreateEventClick)
    }
}

internal val HeaderFontSize = 16.sp

// The touch area reaches this far beyond each side of the "+" button's circle.
internal val CreateEventTouchMargin @Composable get() = EsdsTheme.spacing.xs

// The icon inside with an even margin around it: 24dp + 2 * 8dp, or 20dp + 2 * 2dp when compact.
@Composable
internal fun createEventButtonSize(isCompact: Boolean): Dp = when {
    isCompact -> EsdsTheme.icon.sizeSm + EsdsTheme.spacing.twoXs * 2
    else -> EsdsTheme.icon.sizeMd + EsdsTheme.spacing.md * 2
}

@Composable
internal fun headerHeight(isCompact: Boolean): Dp {
    return max(textHeight(HeaderFontSize.toScaledDp(), lines = 1), createEventButtonSize(isCompact))
}

@Composable
internal fun CreateEventButton(size: Dp, isCompact: Boolean, onClick: Action) {
    Box(
        modifier = GlanceModifier
            .width(max(LocalMinimumInteractiveComponentSize.current, size + CreateEventTouchMargin * 2))
            .height(size)
            // Its touch area is wider than the button: the button draws its own round ripple instead.
            .clickable(onClick, rippleOverride = R.drawable.widget_no_ripple),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(size)
                .background(
                    imageProvider = ImageProvider(R.drawable.widget_circle),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_plus),
                contentDescription = LocalContext.current.getString(RComponents.string.contentDescriptionCreateEvent),
                modifier = GlanceModifier.size(if (isCompact) EsdsTheme.icon.sizeSm else EsdsTheme.icon.sizeMd),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            )
            // Not clickable, so it's pressed with the touch area around it.
            Image(
                provider = ImageProvider(R.drawable.widget_circle_ripple),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun EmptyState(modifier: GlanceModifier = GlanceModifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = LocalContext.current.getString(RComponents.string.planningNothingPlanned),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center),
            maxLines = 2,
        )
    }
}

@Composable
internal fun calendarWidgetPadding(isCompact: Boolean): Dp =
    if (isCompact) EsdsTheme.spacing.sm else EsdsTheme.spacing.lg

@Composable
internal fun calendarWidgetHeaderSpacing(isCompact: Boolean): Dp =
    if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.md

/** The widgets' rounded surface, filling the widget. */
@Composable
internal fun GlanceModifier.calendarWidgetBackground(): GlanceModifier = fillMaxSize()
    .appWidgetBackground()
    .background(ImageProvider(R.drawable.widget_background), colorFilter = ColorFilter.tint(GlanceTheme.colors.surface))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
private fun HeaderPreview() = HeaderPreviewContent(isCompact = false)

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 60)
@Composable
private fun CompactHeaderPreview() = HeaderPreviewContent(isCompact = true)

@Composable
private fun HeaderPreviewContent(isCompact: Boolean) {
    CalendarWidgetTheme {
        Column(GlanceModifier.calendarWidgetBackground().padding(calendarWidgetPadding(isCompact))) {
            Header(
                day = if (isCompact) "Mon 21" else "Monday 21 December",
                isCompact = isCompact,
                onDayClick = actionStartActivity<MainActivity>(),
                onCreateEventClick = actionStartActivity<MainActivity>(),
            )
            Spacer(GlanceModifier.height(calendarWidgetHeaderSpacing(isCompact)))
            EmptyState(GlanceModifier.defaultWeight().fillMaxWidth())
        }
    }
}
