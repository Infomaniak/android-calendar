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
package com.infomaniak.calendar.widget.planning

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.TextDecoration
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.event.EventIcons
import com.infomaniak.calendar.components.event.EventItemStatus
import com.infomaniak.calendar.components.event.toEventIcons
import com.infomaniak.calendar.components.event.toEventItemStatus
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.widget.WidgetEventCardFrame
import com.infomaniak.calendar.widget.cardVerticalPadding
import com.infomaniak.calendar.widget.eventCardBackground
import com.infomaniak.calendar.widget.nextEvent.NextEventDetailFontSize
import com.infomaniak.calendar.widget.nextEvent.NextEventTitleFontSize
import com.infomaniak.calendar.widget.opaqueContainerColor
import com.infomaniak.calendar.widget.textHeight
import com.infomaniak.calendar.widget.toScaledDp
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import com.infomaniak.calendar.widget.isWidgetCardClipped
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.math.roundToInt
import androidx.glance.unit.ColorProvider as FixedColorProvider
import com.infomaniak.calendar.components.resources.R as RComponents

@Composable
internal fun PlanningEventCard(
    event: EventSummaryUi.Normal,
    time: String,
    stripes: Bitmap,
    height: Dp,
    isCompact: Boolean,
    showIcons: Boolean,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    val status = event.toEventItemStatus()
    val isPending = status is EventItemStatus.Pending
    val colors = event.colors
    val container = if (isPending) colors.containerVariantColor.toArgb() else colors.containerColor.toArgb()
    val onContainer = if (isPending) colors.onContainerVariantColors else colors.onContainerColors
    val contentColor = ColorProvider(day = Color(onContainer.light), night = Color(onContainer.dark))
    val decoration = if (status is EventItemStatus.Declined) TextDecoration.LineThrough else null

    WidgetEventCardFrame(
        accentColor = colors.calendarSourceColor.toArgb(),
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(height),
    ) {
        if (isPending) {
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .eventCardBackground(FixedColorProvider(colors.sourceColor), R.drawable.widget_event_card_content)
                    .padding(1.dp),
            ) {
                PlanningCardContent(
                    event,
                    time,
                    stripes,
                    container,
                    contentColor,
                    decoration,
                    isCompact,
                    showIcons,
                    status is EventItemStatus.Maybe,
                )
            }
        } else {
            PlanningCardContent(
                event,
                time,
                stripes,
                container,
                contentColor,
                decoration,
                isCompact,
                showIcons,
                status is EventItemStatus.Maybe,
            )
        }
    }
}

@Composable
private fun PlanningCardContent(
    event: EventSummaryUi.Normal,
    time: String,
    stripes: Bitmap,
    container: Int,
    contentColor: FixedColorProvider,
    decoration: TextDecoration?,
    isCompact: Boolean,
    showIcons: Boolean,
    hasStripes: Boolean,
) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .eventCardBackground(opaqueContainerColor(container), R.drawable.widget_event_card_content),
    ) {
        if (hasStripes) {
            Image(
                provider = ImageProvider(stripes),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(opaqueContainerColor(container, layers = 2)),
            )
        }
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(
                horizontal = EsdsTheme.spacing.md,
                vertical = cardVerticalPadding(isCompact),
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = event.title,
                    style = TextStyle(
                        color = contentColor,
                        fontSize = NextEventTitleFontSize,
                        fontWeight = FontWeight.Bold,
                        textDecoration = decoration,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = time,
                    style = TextStyle(
                        color = contentColor,
                        fontSize = NextEventDetailFontSize,
                        textDecoration = decoration,
                    ),
                    maxLines = 1,
                )
            }
            if (showIcons) {
                event.toEventIcons().forEach { icon ->
                    Image(
                        provider = ImageProvider(icon.widgetDrawable),
                        contentDescription = context.getString(icon.contentDescription),
                        modifier = GlanceModifier.padding(start = EsdsTheme.spacing.twoXs).size(EventIcons.TrailingIconSize),
                        colorFilter = ColorFilter.tint(contentColor),
                    )
                }
            }
        }
    }
}

@Composable
internal fun planningCardHeight(isCompact: Boolean): Dp =
    cardVerticalPadding(isCompact) * 2 +
        textHeight(NextEventTitleFontSize.toScaledDp(), 1) +
        textHeight(NextEventDetailFontSize.toScaledDp(), 1)

@get:DrawableRes
private val EventIcons.widgetDrawable: Int
    get() = when (this) {
        EventIcons.Location -> R.drawable.ic_widget_map_pin
        EventIcons.Room -> R.drawable.ic_widget_door_open
        EventIcons.Kmeet -> R.drawable.ic_widget_kmeet
        EventIcons.Attendees -> R.drawable.ic_widget_users_stacked
    }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 200, heightDp = 320)
@Composable
private fun StatusesPreview() = StatusesPreviewContent(isCompact = false)

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 300, heightDp = 320)
@Composable
private fun WideStatusesPreview() = StatusesPreviewContent(isCompact = false, showIcons = true)

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 200, heightDp = 220)
@Composable
private fun CompactStatusesPreview() = StatusesPreviewContent(isCompact = true)

@Composable
private fun StatusesPreviewContent(isCompact: Boolean, showIcons: Boolean = false) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val height = planningCardHeight(isCompact)
    val widthPx = ((LocalSize.current.width - EsdsTheme.spacing.xs).value * density).roundToInt()
    val stripes = stripesBitmap(widthPx, (height.value * density).roundToInt(), density, isWidgetCardClipped)
    CalendarWidgetTheme {
        Column(GlanceModifier.fillMaxSize()) {
            PlanningPreviewData.cardEvents().forEach { event ->
                PlanningEventCard(
                    event = event,
                    time = if (event.isAllDay) context.getString(RComponents.string.allDayLabel) else "09:00 - 10:00",
                    stripes = stripes,
                    height = height,
                    isCompact = isCompact,
                    showIcons = showIcons,
                    onClick = actionStartActivity<MainActivity>(),
                    modifier = GlanceModifier.padding(bottom = EsdsTheme.spacing.twoXs),
                )
            }
        }
    }
}
