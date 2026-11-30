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

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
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
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import com.infomaniak.calendar.components.resources.R as RComponents

private val CreateEventButtonSize = 32.dp
private val CompactCreateEventButtonSize = 24.dp
private val CreateEventIconSize = 20.dp

/**
 * The next event widget: today's date with a button creating an event, over the next event to come, or an empty state.
 * Without a [state] yet, only the empty state is shown.
 */
@Composable
fun NextEventWidgetContent(
    state: NextEventWidgetState?,
    onDayClick: Action,
    onCreateEventClick: Action,
    onEventClick: (NextEventUi) -> Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val isCompact = LocalSize.current.height < NextEventWidgetRegularHeight
    val isNarrow = LocalSize.current.width < NextEventWidgetWideWidth

    Column(
        modifier = modifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(
                imageProvider = ImageProvider(R.drawable.widget_background),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.surface),
            )
            .padding(if (isCompact) 6.dp else 12.dp),
    ) {
        if (state != null) {
            Header(
                day = if (isNarrow) state.today.formatWidgetShortDay(locale) else state.today.formatWidgetDay(locale),
                isCompact = isCompact,
                onDayClick = onDayClick,
                onCreateEventClick = onCreateEventClick,
            )
            Spacer(GlanceModifier.height(if (isCompact) 2.dp else 8.dp))
        }

        val event = state?.event
        if (event == null) {
            EmptyState(modifier = GlanceModifier.defaultWeight().fillMaxWidth().clickable(onDayClick))
        } else {
            val day = state.eventDate?.formatWidgetEventDay(context, locale, state.today)
            // Too long for a line: the dates of an event lasting several days, or "08:00 AM - 09:00 AM" in a narrow widget.
            val isTimingWrapping = !event.isAllDay &&
                (event.start.date != event.end.date || isNarrow && !DateFormat.is24HourFormat(context))
            NextEventCard(
                event = event,
                day = day,
                timing = event.formatWidgetTiming(context, locale, isNarrow),
                onClick = onEventClick(event),
                isCompact = isCompact,
                timingMaxLines = 2,
                // The compact layout only has room for 3 lines below the title.
                showLocation = !isCompact || day == null || !isTimingWrapping,
                modifier = GlanceModifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Header(day: String, isCompact: Boolean, onDayClick: Action, onCreateEventClick: Action) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = day,
            modifier = GlanceModifier.defaultWeight().clickable(onDayClick),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        CreateEventButton(
            size = if (isCompact) CompactCreateEventButtonSize else CreateEventButtonSize,
            onClick = onCreateEventClick,
        )
    }
}

@Composable
private fun CreateEventButton(size: Dp, onClick: Action) {
    Box(
        modifier = GlanceModifier
            .size(size)
            .background(
                imageProvider = ImageProvider(R.drawable.widget_circle),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
            )
            .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_plus),
            contentDescription = LocalContext.current.getString(RComponents.string.contentDescriptionCreateEvent),
            modifier = GlanceModifier.size(CreateEventIconSize),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
        )
    }
}

@Composable
private fun EmptyState(modifier: GlanceModifier = GlanceModifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = LocalContext.current.getString(R.string.nextEventWidgetEmpty),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center),
            maxLines = 2,
        )
    }
}

//region Previews
@Composable
private fun PreviewContent(state: NextEventWidgetState?) {
    CalendarWidgetTheme {
        NextEventWidgetContent(
            state = state,
            onDayClick = actionStartActivity<MainActivity>(),
            onCreateEventClick = actionStartActivity<MainActivity>(),
            onEventClick = { actionStartActivity<MainActivity>() },
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun TodayPreview() = PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event()))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun TomorrowPreview() {
    val tomorrow = NextEventPreviewData.today.plus(1, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event(date = tomorrow)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun LaterAllDayPreview() {
    val later = NextEventPreviewData.today.plus(2, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event(isAllDay = true, location = null, date = later)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun LongTextsPreview() {
    val event = NextEventPreviewData.event(
        title = "Quarterly planning with the whole product team",
        location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
    )
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactLaterPreview() {
    val later = NextEventPreviewData.today.plus(2, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event(date = later)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 170)
@Composable
private fun NarrowTomorrowPreview() {
    val tomorrow = NextEventPreviewData.today.plus(1, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event(date = tomorrow)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactSeveralDaysPreview() {
    val later = NextEventPreviewData.today.plus(2, DateTimeUnit.DAY)
    val event = NextEventPreviewData.event(date = later)
    PreviewContent(NextEventPreviewData.state(event.copy(end = LocalDateTime(later.plus(1, DateTimeUnit.DAY), event.end.time))))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactTodayPreview() = PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event()))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun EmptyPreview() = PreviewContent(NextEventPreviewData.state(event = null))
//endregion
