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

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatTimeRange
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatWidgetDay
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatWidgetShortDay
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import com.infomaniak.calendar.widget.CalendarWidgetsState
import com.infomaniak.calendar.widget.EmptyState
import com.infomaniak.calendar.widget.Header
import com.infomaniak.calendar.widget.calendarWidgetBackground
import com.infomaniak.calendar.widget.calendarWidgetHeaderSpacing
import com.infomaniak.calendar.widget.calendarWidgetPadding
import com.infomaniak.calendar.widget.isWidgetCardClipped
import com.infomaniak.calendar.widget.nextEvent.NextEventDetailFontSize
import com.infomaniak.calendar.widget.nextEvent.NextEventWidgetRegularHeight
import com.infomaniak.calendar.widget.nextEvent.NextEventWidgetWideWidth
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.math.roundToInt
import com.infomaniak.calendar.components.resources.R as RComponents

/** From this width (4 cells), the cards show their trailing icons. */
internal val PlanningWidgetWideWidth = 250.dp

/** Today's date with a button creating an event, over the scrollable events of the next 7 days or an empty state. */
@Composable
fun PlanningWidgetContent(
    state: CalendarWidgetsState?,
    onDayClick: Action,
    onCreateEventClick: Action,
    onEventClick: (EventSummaryUi.Normal) -> Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val size = LocalSize.current
    val isCompact = size.height < NextEventWidgetRegularHeight
    val padding = calendarWidgetPadding(isCompact)

    Column(modifier = modifier.calendarWidgetBackground().padding(padding)) {
        if (state != null) {
            val isNarrow = size.width < NextEventWidgetWideWidth
            Header(
                day = if (isNarrow) state.today.formatWidgetShortDay(locale) else state.today.formatWidgetDay(locale),
                isCompact = isCompact,
                onDayClick = onDayClick,
                onCreateEventClick = onCreateEventClick,
            )
            Spacer(GlanceModifier.height(calendarWidgetHeaderSpacing(isCompact)))
        }

        val rows = state?.planning?.toRows(state.today).orEmpty()
        if (state == null || rows.isEmpty()) {
            EmptyState(modifier = GlanceModifier.defaultWeight().fillMaxWidth().clickable(onDayClick))
            return@Column
        }

        val tomorrow = state.today.plus(1, DateTimeUnit.DAY)
        val is24Hour = DateFormat.is24HourFormat(context)
        val cardHeight = planningCardHeight(isCompact)
        val density = context.resources.displayMetrics.density
        val widthPx = ((size.width - padding * 2 - EsdsTheme.spacing.xs).value * density).roundToInt()
        val heightPx = (cardHeight.value * density).roundToInt()
        val stripes = remember(widthPx, heightPx) { stripesBitmap(widthPx, heightPx, density, isWidgetCardClipped) }
        val spacing = EsdsTheme.spacing.twoXs
        val labelStyle = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = NextEventDetailFontSize,
            fontWeight = FontWeight.Medium,
        )

        LazyColumn(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
            itemsIndexed(rows, itemId = { _, row -> row.itemId }) { index, row ->
                val top = if (index == 0) 0.dp else spacing
                when (row) {
                    is PlanningWidgetRow.DayLabel -> Text(
                        text = if (row.date == tomorrow) {
                            context.getString(R.string.nextEventWidgetTomorrow)
                        } else {
                            row.date.formatWidgetDay(locale)
                        },
                        modifier = GlanceModifier.fillMaxWidth()
                            .padding(top = if (index == 0) 0.dp else EsdsTheme.spacing.sm, bottom = spacing),
                        style = labelStyle,
                        maxLines = 1,
                    )
                    is PlanningWidgetRow.Event -> Box(GlanceModifier.fillMaxWidth().padding(top = top)) {
                        val event = row.event
                        PlanningEventCard(
                            event = event,
                            time = if (event.isAllDay) {
                                context.getString(RComponents.string.allDayLabel)
                            } else {
                                formatTimeRange(event.start, event.end, locale, state.timeZone, is24Hour)
                            },
                            stripes = stripes,
                            height = cardHeight,
                            isCompact = isCompact,
                            showIcons = size.width >= PlanningWidgetWideWidth,
                            onClick = onEventClick(event),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewContent(state: CalendarWidgetsState?) {
    CalendarWidgetTheme {
        PlanningWidgetContent(
            state = state,
            onDayClick = actionStartActivity<MainActivity>(),
            onCreateEventClick = actionStartActivity<MainActivity>(),
            onEventClick = { actionStartActivity<MainActivity>() },
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun CompactPreview() = PreviewContent(PlanningPreviewData.state())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
private fun WidePreview() = PreviewContent(PlanningPreviewData.state())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 250)
@Composable
private fun LargePreview() = PreviewContent(PlanningPreviewData.state())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
private fun EmptyPreview() = PreviewContent(PlanningPreviewData.emptyState())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 250)
@Composable
private fun StatusesPreview() = PreviewContent(PlanningPreviewData.statusesState())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 250)
@Composable
private fun LongListPreview() = PreviewContent(PlanningPreviewData.longListState())
