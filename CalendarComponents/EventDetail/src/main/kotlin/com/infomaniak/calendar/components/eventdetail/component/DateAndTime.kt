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
package com.infomaniak.calendar.components.eventdetail.component

import android.os.Parcelable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIconDefaults
import com.infomaniak.calendar.components.eventdetail.models.EventDetailTiming
import com.infomaniak.calendar.components.eventdetail.state.DateAndTimeState
import com.infomaniak.calendar.components.eventdetail.state.rememberDateAndTimeState
import com.infomaniak.calendar.components.eventdetail.state.rememberTimeSession
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDateTimeRange
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDateTimeRangeWithZone
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatEventDateTime
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.core.common.utils.today
import com.infomaniak.core.ui.compose.basics.onlyHorizontal
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.parcelize.Parcelize
import kotlin.time.Clock

@Composable
internal fun DateAndTime(
    start: EventDetailTiming,
    end: EventDetailTiming,
    isAllDay: Boolean,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    val localStart = start.atLocale
    val localEnd = end.atLocale
    val hasPreciseBounds = start is EventDetailTiming.Precise && end is EventDetailTiming.Precise
    val showZones = !isAllDay && hasPreciseBounds &&
            (start.utcOffsetAtTimeZone != start.utcOffsetAtLocale || end.utcOffsetAtTimeZone != end.utcOffsetAtLocale)
    val isMultiDay = localStart.date != localEnd.date || start.atTimeZone.date != end.atTimeZone.date

    if (isMultiDay) {
        SegmentedListItem(
            shapes = shapes,
            colors = CustomColors.EventFormItemColors,
            contentPadding = PaddingValues(
                top = ListItemDefaults.ContentPadding.calculateTopPadding(),
                bottom = ListItemDefaults.ContentPadding.calculateBottomPadding(),
            ),
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.lg)) {
                    DateAndTimeBound(start, end, isStart = true, isAllDay = isAllDay, showZones = showZones)
                    DateAndTimeBound(end, start, isStart = false, isAllDay = isAllDay, showZones = showZones)
                }
            },
            modifier = modifier,
        )
    } else {
        SegmentedListItem(
            leadingContent = { ItemIcon(EsdsIcons.Clock) },
            shapes = shapes,
            colors = CustomColors.EventFormItemColors,
            content = {
                Text(
                    text = if (isAllDay) {
                        localStart.formatEventDateTime(isAllDay = true)
                    } else {
                        formatDateTimeRange(localStart, localEnd)
                    },
                )
            },
            supportingContent = if (showZones) {
                {
                    Text(
                        text = formatDateTimeRangeWithZone(
                            start = start.atTimeZone,
                            startUtcOffset = start.utcOffsetAtTimeZone,
                            end = end.atTimeZone,
                            endUtcOffset = end.utcOffsetAtTimeZone,
                        ),
                    )
                }
            } else {
                null
            },
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
        )
    }
}

@Composable
private fun DateAndTimeBound(
    timing: EventDetailTiming,
    other: EventDetailTiming,
    isStart: Boolean,
    isAllDay: Boolean,
    showZones: Boolean,
) {
    ListItem(
        leadingContent = {
            if (isStart) ItemIcon(EsdsIcons.Clock) else Spacer(Modifier.width(ItemIconDefaults.size))
        },
        overlineContent = { Text(stringResource(if (isStart) R.string.startLabel else R.string.endLabel)) },
        supportingContent = if (showZones && timing is EventDetailTiming.Precise) {
            {
                Text(
                    timing.atTimeZone.formatEventDateTime(
                        utcOffset = timing.utcOffsetAtTimeZone,
                        otherDate = other.atTimeZone.date,
                    ),
                )
            }
        } else {
            null
        },
        verticalAlignment = Alignment.CenterVertically,
        // The enclosing segment already draws the container and the vertical padding
        colors = ListItemDefaults.segmentedColors(containerColor = Color.Transparent),
        contentPadding = ListItemDefaults.ContentPadding.onlyHorizontal(),
        // A non-zero min height opts out of ListItem's default one, which would space both bounds apart
        modifier = Modifier.heightIn(min = 1.dp),
        content = { Text(timing.atLocale.formatEventDateTime(isAllDay = isAllDay, otherDate = other.atLocale.date)) },
    )
}

/**
 * [dateAndTimeState] can be null so it can be initialized in two steps after the data has been read from disk. The item will be
 * empty but still take its final size as to not create a jarring experience when the data loads in dynamically.
 */
internal fun SectionScope.dateAndTimeEditable(
    dateAndTimeState: DateAndTimeState,
    isAllDay: () -> Boolean,
    selectedEntryState: SelectedEntryState,
    onTimeZoneClick: (isStart: Boolean) -> Unit,
    firstDayOfWeek: DayOfWeek,
) {
    var selectedButton by selectedEntryState.selectedEntry

    with(dateAndTimeState) {
        item { shapes ->
            LaunchedEffect(isAllDay) {
                snapshotFlow(isAllDay).collect {
                    if (it && selectedButton?.entryButton is EntryButton.Time) selectedButton = null
                }
            }
            val keyboardController = LocalSoftwareKeyboardController.current
            val timeSession = rememberTimeSession(start, isOpen = selectedButton == DateAndTimeEntry.Start(EntryButton.Time))

            DateAndTimeEntry(
                label = stringResource(R.string.startLabel),
                entry = start,
                isAllDay = isAllDay,
                selectedButton = { (selectedButton as? DateAndTimeEntry.Start)?.entryButton },
                onSelectButton = {
                    selectedButton = it?.let { entryButton -> DateAndTimeEntry.Start(entryButton) }
                    keyboardController?.hide()
                },
                onDatePicked = { start.pickDate(it) },
                onTimePicked = { timeSession.pickTime(it) },
                onTimeZoneClick = { onTimeZoneClick(true) },
                firstDayOfWeek = firstDayOfWeek,
                shapes = shapes,
            )
        }

        item { shapes ->
            val keyboardController = LocalSoftwareKeyboardController.current
            val timeSession = rememberTimeSession(end, isOpen = selectedButton == DateAndTimeEntry.End(EntryButton.Time))

            DateAndTimeEntry(
                label = stringResource(R.string.endLabel),
                entry = end,
                isAllDay = isAllDay,
                selectedButton = { (selectedButton as? DateAndTimeEntry.End)?.entryButton },
                onSelectButton = {
                    selectedButton = it?.let { entryButton -> DateAndTimeEntry.End(entryButton) }
                    keyboardController?.hide()
                },
                onDatePicked = { end.pickDate(it) },
                onTimePicked = { timeSession.pickTime(it) },
                onTimeZoneClick = { onTimeZoneClick(false) },
                firstDayOfWeek = firstDayOfWeek,
                shapes = shapes,
            )
        }
    }
}

@Composable
internal fun rememberSelectedEntryState(): SelectedEntryState {
    val selectedButton = rememberSaveable { mutableStateOf<DateAndTimeEntry?>(null) }
    return remember { SelectedEntryState(selectedEntry = selectedButton) }
}

internal data class SelectedEntryState(
    val selectedEntry: MutableState<DateAndTimeEntry?>,
)

internal sealed interface DateAndTimeEntry : Parcelable {
    val entryButton: EntryButton

    @Parcelize
    data class Start(override val entryButton: EntryButton) : DateAndTimeEntry
    @Parcelize
    data class End(override val entryButton: EntryButton) : DateAndTimeEntry
}

internal sealed interface EntryButton : Parcelable {
    @Parcelize
    data object Date : EntryButton
    @Parcelize
    data object Time : EntryButton
}

@Preview(device = "spec:width=1080px,height=3840px,dpi=440")
@Composable
private fun PreviewDateAndTime() {
    val localTimeZone = TimeZone.currentSystemDefault()
    val parisTimeZone = TimeZone.of("Europe/Paris")
    val tokyoTimeZone = TimeZone.of("Asia/Tokyo")
    val today = LocalDateTime.parse("2026-05-20T08:00:00")
    val laterToday = LocalDateTime.parse("2026-05-20T09:00:00")
    val tomorrow = LocalDateTime.parse("2026-05-21T09:00:00")

    // A null time zone represents a floating (timezone-less) side of the event.
    @Composable
    fun DateAndTimeComponent(
        startTimeZone: TimeZone? = localTimeZone,
        endTimeZone: TimeZone? = localTimeZone,
        start: LocalDateTime = today,
        end: LocalDateTime = laterToday,
        isAllDay: Boolean = false,
    ) {
        DateAndTime(
            start = if (isAllDay || startTimeZone == null) {
                EventDetailTiming.Floating(start)
            } else {
                EventDetailTiming.Precise(start.toInstant(startTimeZone), startTimeZone)
            },
            end = if (isAllDay || endTimeZone == null) {
                EventDetailTiming.Floating(end)
            } else {
                EventDetailTiming.Precise(end.toInstant(endTimeZone), endTimeZone)
            },
            isAllDay = isAllDay,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }

    @Composable
    fun PreviewSectionHeadline(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }

    MaterialTheme {
        Surface {
            Column(
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                PreviewSectionHeadline("Same day")
                DateAndTimeComponent(start = Clock.today().atTime(8, 0), end = Clock.today().atTime(9, 0))

                PreviewSectionHeadline("Same day but different timezones")
                DateAndTimeComponent(
                    start = Clock.today().atTime(8, 0),
                    end = Clock.today().atTime(9, 0),
                    startTimeZone = tokyoTimeZone,
                )
                DateAndTimeComponent(
                    startTimeZone = parisTimeZone,
                    endTimeZone = tokyoTimeZone,
                    end = today.date.atTime(16, 0),
                )

                PreviewSectionHeadline("Multi days")
                DateAndTimeComponent(end = tomorrow)
                DateAndTimeComponent(end = tomorrow, endTimeZone = tokyoTimeZone)

                CompositionLocalProvider(LocalTimeZone provides parisTimeZone) {
                    DateAndTimeComponent(
                        startTimeZone = parisTimeZone,
                        endTimeZone = tokyoTimeZone,
                        start = today.date.atTime(18, 0),
                        end = tomorrow.date.atTime(2, 0),
                    )
                }

                PreviewSectionHeadline("All day")
                DateAndTimeComponent(startTimeZone = parisTimeZone, endTimeZone = parisTimeZone, isAllDay = true)
                DateAndTimeComponent(
                    startTimeZone = parisTimeZone,
                    endTimeZone = parisTimeZone,
                    end = LocalDateTime.parse("2027-05-22T09:00:00"),
                    isAllDay = true,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditable() {
    val dateAndTimeState = rememberDateAndTimeState(
        startDate = LocalDate(2026, 5, 20),
        startTime = LocalTime(8, 10),
        startTimeZone = TimeZone.currentSystemDefault(),
        endDate = LocalDate(2026, 5, 20),
        endTime = LocalTime(9, 0),
        endTimeZone = TimeZone.currentSystemDefault(),
    )

    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            val state = rememberSelectedEntryState()
            Section {
                dateAndTimeEditable(
                    dateAndTimeState = dateAndTimeState,
                    isAllDay = { false },
                    selectedEntryState = state,
                    onTimeZoneClick = {},
                    firstDayOfWeek = DayOfWeek.MONDAY,
                )
            }
        }
    }
}
