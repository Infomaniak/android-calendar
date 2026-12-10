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

import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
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
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.widget.toScaledDp
import com.infomaniak.calendar.widget.textHeight
import com.infomaniak.calendar.widget.fontWeightAdjustmentCompat
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatWidgetDay
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatWidgetShortDay
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlin.time.Duration.Companion.hours
import com.infomaniak.calendar.components.resources.R as RComponents

/**
 * The next event widget: today's date with a button creating an event, over the next event to come, or an empty state.
 * Without a [state] yet, only the empty state is shown. [onActionClick] is null for an action no app can open, which
 * the event's card then leaves out.
 */
@Composable
fun NextEventWidgetContent(
    state: NextEventWidgetState?,
    onDayClick: Action,
    onCreateEventClick: Action,
    onEventClick: (NextEventUi) -> Action,
    onActionClick: (NextEventAction) -> Action?,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val isCompact = LocalSize.current.height < NextEventWidgetRegularHeight
    val isNarrow = LocalSize.current.width < NextEventWidgetWideWidth
    val padding = if (isCompact) EsdsTheme.spacing.sm else EsdsTheme.spacing.lg
    val headerSpacing = if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.md

    Column(
        modifier = modifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(
                imageProvider = ImageProvider(R.drawable.widget_background),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.surface),
            )
            .padding(padding),
    ) {
        if (state != null) {
            Header(
                day = if (isNarrow) state.today.formatWidgetShortDay(locale) else state.today.formatWidgetDay(locale),
                isCompact = isCompact,
                onDayClick = onDayClick,
                onCreateEventClick = onCreateEventClick,
            )
            Spacer(GlanceModifier.height(headerSpacing))
        }

        val event = state?.event
        if (event == null) {
            EmptyState(modifier = GlanceModifier.defaultWeight().fillMaxWidth().clickable(onDayClick))
        } else {
            val day = state.eventDate?.formatWidgetEventDay(context, locale, state.today)
            val actions = event.actions.mapNotNull { action -> onActionClick(action)?.let { action to it } }.toMap()
            val timing = event.formatWidgetTiming(context, locale, isNarrow)
            val titleFontSize = NextEventTitleFontSize.toScaledDp()
            val detailFontSize = NextEventDetailFontSize.toScaledDp()
            // The card takes the widget's whole width and the height the header leaves.
            val textWidth = nextEventCardTextWidth(cardWidth = LocalSize.current.width - padding * 2)
            val cardHeight = LocalSize.current.height - padding * 2 - headerHeight(isCompact) - headerSpacing
            // Built again with the settings it measures with, as the context's resources change in place.
            val configuration = context.resources.configuration
            val lineCounter = remember(
                context,
                configuration.fontScale,
                configuration.fontWeightAdjustmentCompat,
                configuration.densityDpi,
            ) { measuringLineCounter(context) }
            // Measured from the timing as shown, so a long localized label or a large font gets its 2 lines' height. It is
            // never ellipsized, so it's measured a bit narrower, in case the launcher's font lays it out a bit wider.
            val timingLines = lineCounter.lines(timing, detailFontSize, textWidth - TimingWidthMargin, isBold = false)
                .coerceAtMost(NextEventTimingMaxLines)
            val hasSmallActions = nextEventHasSmallActions(actions.size, textWidth, isCompact)
            NextEventCard(
                event = event,
                day = day,
                timing = timing,
                onClick = onEventClick(event),
                actions = actions,
                isCompact = isCompact,
                hasSmallActions = hasSmallActions,
                layout = NextEventCardLayout.of(
                    title = event.title,
                    location = event.location,
                    timingLines = timingLines,
                    textWidth = textWidth,
                    textHeight = nextEventCardTextHeight(cardHeight, day, isCompact),
                    titleFontSize = titleFontSize,
                    detailFontSize = detailFontSize,
                    actionsWidth = nextEventActionsWidth(actions.size, hasSmallActions),
                    actionsHeight = if (actions.isEmpty()) 0.dp else actionButtonSize(hasSmallActions),
                    lineCounter = lineCounter,
                    // On a narrow widget, the directions button stands for the location, giving its lines to the buttons.
                    isLocationInActions = isNarrow && actions.keys.any { it is NextEventAction.OpenMap },
                ),
                // The card fills the rest of the widget, so its texts and actions get all the room left.
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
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
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = HeaderFontSize, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        CreateEventButton(size = createEventButtonSize(isCompact), isCompact = isCompact, onClick = onCreateEventClick)
    }
}

private val HeaderFontSize = 16.sp
private val TimingWidthMargin = 1.dp

// The touch area reaches this far beyond each side of the "+" button's circle.
private val CreateEventTouchMargin @Composable get() = EsdsTheme.spacing.xs

// The icon inside with an even margin around it: 24dp + 2 * 8dp, or 20dp + 2 * 2dp when compact.
@Composable
private fun createEventButtonSize(isCompact: Boolean): Dp = when {
    isCompact -> EsdsTheme.icon.sizeSm + EsdsTheme.spacing.twoXs * 2
    else -> EsdsTheme.icon.sizeMd + EsdsTheme.spacing.md * 2
}

@Composable
private fun headerHeight(isCompact: Boolean): Dp {
    return max(textHeight(HeaderFontSize.toScaledDp(), lines = 1), createEventButtonSize(isCompact))
}

@Composable
private fun CreateEventButton(size: Dp, isCompact: Boolean, onClick: Action) {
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
private fun EmptyState(modifier: GlanceModifier = GlanceModifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = LocalContext.current.getString(RComponents.string.planningNothingPlanned),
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
            onActionClick = { actionStartActivity<MainActivity>() },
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
    val end = LocalDateTime(later.plus(1, DateTimeUnit.DAY), event.end.time)
    PreviewContent(NextEventPreviewData.state(event.copy(end = end, duration = 25.hours)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactTodayPreview() = PreviewContent(NextEventPreviewData.state(NextEventPreviewData.event()))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun PlaceActionPreview() {
    val event = NextEventPreviewData.event(title = "Visite au D5", location = "Data center", mapsQuery = "Data center")
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun BothActionsPreview() {
    val tomorrow = NextEventPreviewData.today.plus(1, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.eventWithActions(date = tomorrow)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun BothActionsLongTextsPreview() {
    val event = NextEventPreviewData.eventWithActions(
        title = "Quarterly planning with the whole product team",
        location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
    )
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactBothActionsPreview() = PreviewContent(NextEventPreviewData.state(NextEventPreviewData.eventWithActions()))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 110)
@Composable
private fun WideCompactTomorrowBothActionsPreview() {
    val tomorrow = NextEventPreviewData.today.plus(1, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.eventWithActions(date = tomorrow)))
}

/** Without a line left for them, the actions are left out. */
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactSeveralDaysBothActionsPreview() {
    val later = NextEventPreviewData.today.plus(2, DateTimeUnit.DAY)
    val event = NextEventPreviewData.eventWithActions(date = later)
    val end = LocalDateTime(later.plus(1, DateTimeUnit.DAY), event.end.time)
    PreviewContent(NextEventPreviewData.state(event.copy(end = end, duration = 25.hours)))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactLaterMeetActionPreview() {
    val later = NextEventPreviewData.today.plus(2, DateTimeUnit.DAY)
    val event = NextEventPreviewData.event(date = later, location = null, meetUrl = NextEventPreviewData.MEET_URL)
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 170)
@Composable
private fun NarrowTomorrowBothActionsPreview() {
    val tomorrow = NextEventPreviewData.today.plus(1, DateTimeUnit.DAY)
    PreviewContent(NextEventPreviewData.state(NextEventPreviewData.eventWithActions(date = tomorrow)))
}

/** Taller, the title wraps over the room left, the directions button standing for the location on a narrow widget. */
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 130, heightDp = 210)
@Composable
private fun TallLongTextsBothActionsPreview() {
    val event = NextEventPreviewData.eventWithActions(
        title = "Quarterly planning with the whole product team",
        location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
    )
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 130, heightDp = 170)
@Composable
private fun NarrowPlaceActionPreview() {
    val event = NextEventPreviewData.event(title = "Visite au D5", location = "Data center", mapsQuery = "Data center")
    PreviewContent(NextEventPreviewData.state(event))
}

/** Without a directions button, a narrow widget keeps the location. */
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 130, heightDp = 170)
@Composable
private fun NarrowMeetActionPreview() {
    val event = NextEventPreviewData.event(location = "Data center", meetUrl = NextEventPreviewData.MEET_URL)
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactLongTextsPreview() {
    val event = NextEventPreviewData.event(
        title = "Quarterly planning with the whole product team",
        location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
    )
    PreviewContent(NextEventPreviewData.state(event))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 180, heightDp = 180)
@Composable
private fun EmptyPreview() = PreviewContent(NextEventPreviewData.state(event = null))
//endregion
