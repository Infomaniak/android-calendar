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

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import androidx.glance.unit.ColorProvider as FixedColorProvider

private val AccentBarWidth = 4.dp

/**
 * The widget's event, drawn like the calendar views' event cards, under the [day] it happens when not today.
 * [isCompact] tightens it for the widget's smallest heights.
 */
@Composable
fun NextEventCard(
    event: NextEventUi,
    day: String?,
    timing: String,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    isCompact: Boolean = false,
    timingMaxLines: Int = 2,
    showLocation: Boolean = true,
) {
    Column(modifier = modifier) {
        day?.let {
            Text(
                text = it,
                modifier = GlanceModifier.padding(bottom = if (isCompact) 0.dp else 4.dp),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }

        // Glance can't clip a child to rounded corners: the accent bar is the card's own background, left uncovered.
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(
                    imageProvider = ImageProvider(R.drawable.widget_event_card_accent),
                    colorFilter = ColorFilter.tint(FixedColorProvider(Color(event.colors.accentColor))),
                )
                .padding(start = AccentBarWidth)
                .clickable(onClick),
        ) {
            EventCardContent(event, timing, isCompact, timingMaxLines, showLocation)
        }
    }
}

@Composable
private fun EventCardContent(
    event: NextEventUi,
    timing: String,
    isCompact: Boolean,
    timingMaxLines: Int,
    showLocation: Boolean,
) {
    val contentColor = ColorProvider(
        day = Color(event.colors.onContainerLightColor),
        night = Color(event.colors.onContainerDarkColor),
    )
    val detailStyle = TextStyle(color = contentColor, fontSize = 12.sp)

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(
                imageProvider = ImageProvider(R.drawable.widget_event_card_content),
                colorFilter = ColorFilter.tint(FixedColorProvider(Color(event.colors.containerColor))),
            )
            .padding(horizontal = 8.dp, vertical = if (isCompact) 2.dp else 6.dp),
    ) {
        Text(
            text = event.title,
            style = TextStyle(color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(text = timing, style = detailStyle, maxLines = timingMaxLines)
        if (showLocation) event.location?.let { Text(text = it, style = detailStyle, maxLines = 1) }
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 100)
@Composable
private fun Preview() {
    CalendarWidgetTheme {
        NextEventCard(
            event = NextEventPreviewData.event(),
            day = "Tomorrow",
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 100)
@Composable
private fun LongTextsPreview() {
    CalendarWidgetTheme {
        NextEventCard(
            event = NextEventPreviewData.event(
                title = "Quarterly planning with the whole product team",
                location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
            ),
            day = null,
            timing = "Nov 19, 10:30 - Nov 20, 11:30",
            onClick = actionStartActivity<MainActivity>(),
        )
    }
}
