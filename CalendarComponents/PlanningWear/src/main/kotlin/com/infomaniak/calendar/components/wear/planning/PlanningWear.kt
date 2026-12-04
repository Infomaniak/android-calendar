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
package com.infomaniak.calendar.components.wear.planning

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.YearWeek
import com.infomaniak.calendar.components.foundation.state.rememberToday
import com.infomaniak.calendar.components.resources.R
import kotlinx.datetime.LocalDate

// `wear-tooling-preview` device ids, inlined: the library is debugImplementation-only, so
// referencing `WearDevices` here would break the release variants.
private const val SmallRoundDevice = "id:wearos_small_round"
private const val SquareDevice = "id:wearos_square"

/**
 * The planning view for Wear OS: a [TransformingLazyColumn] of ISO week headers, day headers and
 * per-day event rows, mirroring the phone `Planning` component but sized for a round watch face.
 *
 * Consumes the same input contract as the phone component — a map of weeks to days to [EventSummaryUi]s,
 * both sorted ascending, where every day is guaranteed non-empty (a free day carries an
 * [EventSummaryUi.EmptyState] / [EventSummaryUi.TodayEmptyState] placeholder) — so both platforms derive identical
 * rows from identical data. There is no event creation on the watch, so empty states are not clickable.
 *
 * Every row is wired with the [rememberTransformationSpec] scaling so items shrink as they approach
 * the round screen edges.
 */
@Composable
fun PlanningWear(
    weekEvents: () -> Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>,
    onEventClick: (EventSummaryUi.Normal) -> Unit,
    modifier: Modifier = Modifier,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    contentPadding: PaddingValues = ScreenScaffoldDefaults.contentPadding,
) {
    val today by rememberToday()
    val transformationSpec = rememberTransformationSpec()

    TransformingLazyColumn(
        state = listState,
        contentPadding = contentPadding,
        flingBehavior = TransformingLazyColumnDefaults.snapFlingBehavior(listState),
        rotaryScrollableBehavior = RotaryScrollableDefaults.snapBehavior(listState),
        modifier = modifier,
    ) {
        weekEvents().forEach { (week, days) ->
            item(key = week, contentType = WeekHeaderContentType) {
                ListHeader(
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier
                        .transformedHeight(this@item, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                ) {
                    Text(text = week.wearLabel, style = MaterialTheme.typography.titleMedium)
                }
            }

            days.forEach { (date, events) ->
                item(key = date, contentType = DayHeaderContentType) {
                    DayHeaderWear(date = date, isToday = date == today)
                }

                itemsIndexed(
                    events,
                    key = { _, event -> event.id },
                    contentType = { _, _ -> EventRowContentType },
                ) { _, event ->
                    when (event) {
                        is EventSummaryUi.Normal -> EventItemWear(
                            event = event,
                            onClick = { onEventClick(event) },
                            transformation = SurfaceTransformation(transformationSpec),
                            modifier = Modifier.transformedHeight(this@itemsIndexed, transformationSpec),
                        )
                        is EventSummaryUi.TodayEmptyState -> NothingPlannedRowWear(
                            isToday = true,
                            modifier = Modifier
                                .transformedHeight(this@itemsIndexed, transformationSpec)
                                .padding(top = 2.dp),
                        )
                        is EventSummaryUi.EmptyState -> NothingPlannedRowWear(
                            isToday = false,
                            modifier = Modifier
                                .transformedHeight(this@itemsIndexed, transformationSpec)
                                .padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** `"W49 - 30–6 December 2026"`, the exact wording of the phone week header. */
private val YearWeek.wearLabel: String
    @Composable get() {
        val week = stringResource(R.string.weekHeaderWeekNumber, weekNumber)
        val dateRange = stringResource(R.string.weekHeaderDateRange, firstDay.day, lastDay.day, monthDisplayName, year)
        return "$week - $dateRange"
    }

@Composable
private fun NothingPlannedRowWear(isToday: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.planningNothingPlanned),
        style = MaterialTheme.typography.bodySmall,
        color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

private const val WeekHeaderContentType = "weekHeader"
private const val DayHeaderContentType = "dayHeader"
private const val EventRowContentType = "eventRow"

@Preview(device = SmallRoundDevice)
@Composable
private fun PreviewPlanningRound(@PreviewParameter(WeekEventsWearPreviewParameter::class) weekEvents: Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>) {
    MaterialTheme {
        PlanningWear(weekEvents = { weekEvents }, onEventClick = {})
    }
}

@Preview(device = SquareDevice)
@Composable
private fun PreviewPlanningSquare(@PreviewParameter(WeekEventsWearPreviewParameter::class) weekEvents: Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>) {
    MaterialTheme {
        PlanningWear(weekEvents = { weekEvents }, onEventClick = {})
    }
}
